package net.anas.hollowstar.hive;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Where the hives are, and when a new one takes root. */
public final class Hives {
    /** @param pos the foot of its heart */
    public record Hive(BlockPos pos, int age) {
        public static final Codec<Hive> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Hive::pos), Codec.INT.fieldOf("age").forGetter(Hive::age)).apply(i, Hive::new));
    }

    /** Ticks that a heart needs to die. */
    public static final int DEATH = 70;
    /** Flesh this far from every heart dries up. */
    static final int ALIVE = 40;

    private static final int LOOK = 100;
    private static final int NEAREST = 44;
    private static final int FARTHEST = 110;
    /** Between two hives. */
    private static final int APART = 150;
    /** Nobody finds one in front of their bed. */
    private static final int HOME = 64;
    private static final int TRY_AGAIN = 1200;
    private static final int KILLED = -Outbreak.DAY;
    private static final double STUNNED = 64;
    private static final int STUN = 200;
    /** Every living hive makes the end come this much sooner, in percent. */
    private static final int HASTE = 5;

    private Hives() {
    }

    public static void register() {
        HiveBlocks.init();
        HiveGrowth.register();
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % LOOK == 29) {
                look(level);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HiveGrowth.stop());
    }

    // ------------------------------------------------------------ the list

    public static List<Hive> all(ServerLevel level) {
        return level.getAttachedOrElse(ModAttachments.HIVES, List.of());
    }

    static void remember(ServerLevel level, HiveHeart heart) {
        List<Hive> hives = new ArrayList<>(all(level));
        hives.removeIf(hive -> hive.pos().equals(heart.blockPosition()));
        hives.add(new Hive(heart.blockPosition(), heart.age()));
        level.setAttached(ModAttachments.HIVES, List.copyOf(hives));
    }

    static void forget(ServerLevel level, BlockPos pos) {
        List<Hive> hives = new ArrayList<>(all(level));
        if (hives.removeIf(hive -> hive.pos().equals(pos))) {
            level.setAttached(ModAttachments.HIVES, List.copyOf(hives));
        }
    }

    public static @Nullable Hive nearest(ServerLevel level, BlockPos pos) {
        return all(level).stream().min(Comparator.comparingDouble(hive -> hive.pos().distSqr(pos))).orElse(null);
    }

    /** Whether the flesh here still has a heart. */
    public static boolean isFed(ServerLevel level, BlockPos pos) {
        Hive hive = nearest(level, pos);
        return hive != null && hive.pos().closerThan(pos, ALIVE);
    }

    /** The heart whose flesh somebody lies on. */
    public static @Nullable HiveHeart under(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(HiveBlocks.HIVE_FLESH) || level.getBlockState(pos).is(HiveBlocks.HIVE_FLESH) ? heart(level, pos) : null;
    }

    /** The heart that this place belongs to, if it is there. */
    public static @Nullable HiveHeart heart(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(HiveHeart.class, new AABB(pos).inflate(ALIVE), HiveHeart::isAlive).stream()
                .min(Comparator.comparingDouble(heart -> heart.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()))).orElse(null);
    }

    /** How much faster the world falls because of them, in percent. */
    public static int haste(MinecraftServer server) {
        int hives = 0;
        for (ServerLevel level : server.getAllLevels()) {
            hives += all(level).size();
        }
        return HASTE * Math.min(hives, 10);
    }

    // ------------------------------------------------------------ taking root

    /** So many at once in one world. */
    public static int most(Phase phase) {
        return phase.reached(Phase.OUTBREAK) ? Math.min(2 + (phase.number() - Phase.OUTBREAK.number()), 9) : 0;
    }

    /** No heart grows older than this. */
    public static int oldest(Phase phase) {
        return phase.reached(Phase.BLOOD_SKY) ? 4 : phase.reached(Phase.FALLEN_VILLAGES) ? 3 : 2;
    }

    /** Those that take root late start stronger. */
    private static int first(Phase phase, RandomSource random) {
        int age = phase.reached(Phase.HIVE_LORDS) ? 3 : phase.reached(Phase.FALLEN_VILLAGES) ? 2 : 1;
        return age > 1 && random.nextInt(3) == 0 ? age - 1 : age;
    }

    private static void look(ServerLevel level) {
        Phase phase = Outbreak.phase(level);
        if (most(phase) == 0 || !Hunts.reaches(level, phase) || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
            return;
        }
        List<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).toList();
        if (players.isEmpty() || all(level).size() >= most(phase)) {
            return;
        }
        long left = level.getAttachedOrElse(ModAttachments.NEXT_HIVE, (long) (Outbreak.DAY / 4 * Pace.slower(level))) - LOOK;
        if (left <= 0) {
            ServerPlayer player = players.get(level.getRandom().nextInt(players.size()));
            left = settle(level, player, phase) == null ? TRY_AGAIN : (long) (pause(phase, level.getRandom()) * Pace.slower(level));
        }
        level.setAttached(ModAttachments.NEXT_HIVE, left);
    }

    /** From a day and a half down to half a day. */
    private static long pause(Phase phase, RandomSource random) {
        double days = Mth.clampedMap(phase.number(), Phase.OUTBREAK.number(), Phase.LAST, 1.5, 0.5);
        return (long) (Outbreak.DAY * days * (0.7 + 0.6 * random.nextDouble()));
    }

    /** One of the parasites around a player lies down somewhere out of sight and never gets up again. */
    public static @Nullable HiveHeart settle(ServerLevel level, ServerPlayer near, Phase phase) {
        Mob mother = level.getEntitiesOfClass(Mob.class, near.getBoundingBox().inflate(FARTHEST, 40, FARTHEST), mob -> Infection.stage(mob) >= 2 && !(mob instanceof HiveHeart) && !(mob instanceof Apex) && !(mob instanceof Brood) && !Infection.isBoss(mob) && mob.onGround() && mob.getTarget() == null
                && mob.distanceToSqr(near) > NEAREST * NEAREST && isFree(level, mob.blockPosition())).stream().findAny().orElse(null);
        BlockPos place = mother != null ? mother.blockPosition() : Hunts.place(level, near.blockPosition(), NEAREST, FARTHEST, pos -> isFree(level, pos));
        if (place == null) {
            return null;
        }
        if (mother != null) {
            Infection.burst(mother, 60);
            mother.discard();
        }
        return found(level, place, first(phase, level.getRandom()));
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        Hive next = nearest(level, pos);
        return (next == null || !next.pos().closerThan(pos, APART)) && HiveHeart.fits(level, pos)
                && level.players().stream().noneMatch(player -> player.blockPosition().closerThan(pos, NEAREST) || isHome(level, player, pos));
    }

    /** For a hive that comes for another reason than time. */
    public static boolean isRoom(ServerLevel level, BlockPos pos) {
        Hive next = nearest(level, pos);
        return (next == null || !next.pos().closerThan(pos, ALIVE * 2)) && HiveHeart.fits(level, pos);
    }

    private static boolean isHome(ServerLevel level, ServerPlayer player, BlockPos pos) {
        ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
        return bed != null && bed.respawnData().dimension() == level.dimension() && bed.respawnData().pos().closerThan(pos, HOME);
    }

    /** A heart, and as much of a hive around it as fits its age. */
    public static @Nullable HiveHeart found(ServerLevel level, BlockPos pos, int age) {
        HiveHeart heart = HiveHeart.plant(level, pos, age);
        if (heart != null) {
            HiveGrowth.establish(level, heart);
            level.playSound(null, pos, ModSounds.HIVE_ROOT, SoundSource.HOSTILE, 5, 1);
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().closerThan(pos, FARTHEST + 40)) {
                    player.sendSystemMessage(Component.translatable("message.hollowstar.hive.root").withStyle(ChatFormatting.DARK_PURPLE));
                }
            }
        }
        return heart;
    }

    // ------------------------------------------------------------ the end of one

    static void died(ServerLevel level, HiveHeart heart, boolean byPlayer) {
        forget(level, heart.blockPosition());
        for (Mob kin : level.getEntitiesOfClass(Mob.class, heart.getBoundingBox().inflate(STUNNED, 24, STUNNED), other -> other != heart && Infection.isParasite(other))) {
            kin.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, STUN, 4, false, false, false));
            kin.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN, 2, false, false, false));
            Infection.sound(kin, ModSounds.voice(kin.getType()).hurt(), 0.8F);
        }
        if (byPlayer) {
            Outbreak.push(level, KILLED);
        }
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(heart.blockPosition(), FARTHEST)) {
                player.sendSystemMessage(Component.translatable("message.hollowstar.hive.dead").withStyle(ChatFormatting.GREEN));
            }
        }
    }
}
