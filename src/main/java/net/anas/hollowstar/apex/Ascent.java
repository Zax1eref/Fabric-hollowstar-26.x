package net.anas.hollowstar.apex;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Pace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * How the Hollow come about. Three full stage 4 bodies of one kin melt into one. Which of the three of that kin comes out
 * depends on how far the world has fallen: at first only the smallest, later also those that build hives, and near the end one
 * as large as a hill, of which there is only one at a time.
 */
public final class Ascent {
    /** What a body has to eat altogether before it melts, on Hard. */
    public static final int MELTS = 300;

    private static final double GATHERS = 32;
    private static final double TOGETHER = 6.5;
    private static final int BODIES = 3;
    /** So many large ones live side by side. */
    private static final int MOST = 2;
    private static final double AROUND = 96;
    private static final int LOOK = 100;
    private static final int BUILDS = 4200;
    private static final int NEAREST = 72;
    private static final int FARTHEST = 112;
    /** After this time without a sign of it, it does not count any more. */
    private static final int LOST = 3 * Outbreak.DAY;

    /** The one giant of this world. */
    public record Last(UUID id, BlockPos pos, long seen) {
        public static final Codec<Last> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Last::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Last::pos), Codec.LONG.fieldOf("seen").forGetter(Last::seen)).apply(i, Last::new));
    }

    private Ascent() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % LOOK == 61) {
                look(level);
            }
        });
    }

    // ------------------------------------------------------------ every tick

    /** Called for everything from stage 4 on. */
    public static void tick(ServerLevel level, Mob mob) {
        if (mob instanceof Apex apex) {
            live(level, apex);
        } else if (mob.tickCount % 20 == 0 && isFull(mob)) {
            gather(level, mob);
        }
    }

    /** Whether a grown body goes on eating so that it can melt together with others. */
    public static boolean isHungry(Mob mob) {
        return ApexKind.of(mob) != null && !isFull(mob) && Outbreak.phase(mob.level()).reached(Phase.MASS_MUTATION);
    }

    private static boolean isFull(Mob mob) {
        return mob.getAttachedOrElse(ModAttachments.BIOMASS, 0) >= MELTS * Pace.slower(mob.level());
    }

    private static boolean isReady(Mob mob, ApexKind kind) {
        return mob.isAlive() && Infection.stage(mob) == Infection.MAX_STAGE && ApexKind.of(mob) == kind && !Infection.isCocoon(mob) && !Moves.isBusy(mob) && !mob.isNoAi();
    }

    /** A full one calls two of its kin, and when they are together they stop being three. */
    private static void gather(ServerLevel level, Mob mob) {
        ApexKind kind = ApexKind.of(mob);
        if (kind == null || !isReady(mob, kind) || !Outbreak.phase(level).reached(Phase.MASS_MUTATION) || !isRoom(level, mob.position())) {
            return;
        }
        List<Mob> kin = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(GATHERS, 12, GATHERS), other -> other != mob && isReady(other, kind)).stream()
                .sorted(Comparator.comparingDouble(mob::distanceToSqr)).limit(BODIES - 1).toList();
        if (kin.size() < BODIES - 1) {
            return;
        }
        if (kin.stream().allMatch(other -> other.closerThan(mob, TOGETHER + other.getBbWidth()))) {
            List<Mob> three = new ArrayList<>(kin);
            three.addFirst(mob);
            Chrysalis.melt(level, kind, three);
            return;
        }
        for (Mob other : kin) {
            other.setTarget(null);
            other.setAttached(ModAttachments.MARCH, March.at(mob.blockPosition()));
        }
        mob.getNavigation().stop();
    }

    /** Melts these together whether they have eaten or not, and returns how many it took. The first one decides what comes out. */
    public static int merge(ServerLevel level, Collection<? extends Entity> chosen) {
        List<Mob> mobs = new ArrayList<>();
        for (Entity one : chosen) {
            if (one instanceof Mob mob && mob.isAlive() && ApexKind.of(mob) != null && mobs.size() < BODIES) {
                mobs.add(mob);
            }
        }
        return mobs.isEmpty() || Chrysalis.melt(level, ApexKind.of(mobs.getFirst()), mobs) == null ? 0 : mobs.size();
    }

    /** One that carries a hive leaves others behind, and everybody knows where the giant was last seen. */
    private static void live(ServerLevel level, Apex apex) {
        if (apex.isLast()) {
            if (apex.tickCount % 200 == 0) {
                level.getServer().overworld().setAttached(ModAttachments.LAST, new Last(apex.getUUID(), apex.blockPosition(), level.getGameTime()));
            }
        } else if (apex.isLord() && --apex.builds <= 0) {
            apex.builds = build(level, apex, Outbreak.phase(level)) ? BUILDS + level.getRandom().nextInt(BUILDS / 2) : 600;
        }
    }

    // ------------------------------------------------------------ who is already there

    /** Whether another large one would be too many here. */
    public static boolean isRoom(ServerLevel level, Vec3 at) {
        return level.getEntitiesOfClass(Mob.class, AABB.ofSize(at, 2 * AROUND, 2 * AROUND, 2 * AROUND), other -> other instanceof Apex || other instanceof Chrysalis).size() < MOST;
    }

    private static boolean hasLord(ServerLevel level, Vec3 at) {
        return !level.getEntitiesOfClass(Apex.class, AABB.ofSize(at, 2 * AROUND, 2 * AROUND, 2 * AROUND), other -> other.isAlive() && other.isLord()).isEmpty();
    }

    /** Whether the giant walks this world. */
    public static boolean isEnding(ServerLevel level) {
        Last last = level.getServer().overworld().getAttached(ModAttachments.LAST);
        return last != null && Math.abs(level.getGameTime() - last.seen()) < LOST;
    }

    public static @Nullable Last last(ServerLevel level) {
        return isEnding(level) ? level.getServer().overworld().getAttached(ModAttachments.LAST) : null;
    }

    // ------------------------------------------------------------ getting up

    /** Which of the three of a kin comes out. The larger ones need a world that is further gone. */
    public static int outcome(ServerLevel level, Vec3 at) {
        Phase phase = Outbreak.phase(level);
        int luck = level.getRandom().nextInt((int) (12 * Pace.slower(level)));
        if (luck == 0 && phase.reached(Phase.CATACLYSM) && !isEnding(level)) {
            return Apex.LAST;
        }
        return luck < 5 && phase.reached(Phase.HIVE_LORDS) && !hasLord(level, at) ? Apex.FIRST + 1 : Apex.FIRST;
    }

    /** Puts one into the world. */
    public static @Nullable Apex stand(ServerLevel level, ApexKind kind, int stage, Vec3 at, float turn) {
        Apex apex = ModEntities.APEXES.get(kind).create(level, EntitySpawnReason.EVENT);
        if (apex == null) {
            return null;
        }
        apex.snapTo(at.x, at.y, at.z, turn, 0);
        apex.setYBodyRot(turn);
        apex.setYHeadRot(turn);
        apex.setStage(stage);
        apex.harden(Outbreak.phase(level).strength());
        level.addFreshEntity(apex);
        rose(level, apex);
        return apex;
    }

    /** Everybody near hears it, and the giant is heard everywhere. */
    public static void rose(ServerLevel level, Apex apex) {
        SoundEvent cry = apex.isLast() ? ModSounds.CATACLYSM : apex.isLord() ? ModSounds.LORD : ModSounds.APEX_RISE;
        if (apex.isLast()) {
            level.getServer().overworld().setAttached(ModAttachments.LAST, new Last(apex.getUUID(), apex.blockPosition(), level.getGameTime()));
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), cry, SoundSource.HOSTILE, 1, 1);
                player.sendSystemMessage(Component.translatable("message.hollowstar.apex.last", apex.getDisplayName()).withStyle(ChatFormatting.DARK_RED));
            }
            return;
        }
        level.playSound(null, apex.getX(), apex.getY(), apex.getZ(), cry, SoundSource.HOSTILE, 3, 1);
        if (apex.isLord()) {
            tell(level, apex, Component.translatable("message.hollowstar.apex.lord", apex.getDisplayName()).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    private static void tell(ServerLevel level, LivingEntity near, Component text) {
        for (ServerPlayer player : level.players()) {
            if (player.closerThan(near, AROUND + 32)) {
                player.sendSystemMessage(text);
            }
        }
    }

    private static boolean build(ServerLevel level, Apex lord, Phase phase) {
        if (Hives.all(level).size() >= Hives.most(phase) + 2 || lord.getTarget() != null) {
            return false;
        }
        BlockPos place = Hunts.place(level, lord.blockPosition(), 8, 26, pos -> Hives.isRoom(level, pos));
        return place != null && Hives.found(level, place, 2) != null;
    }

    private static void look(ServerLevel level) {
        Phase phase = Outbreak.phase(level);
        if (Descent.isHere(level) || !phase.reached(Phase.CATACLYSM) || !Hunts.reaches(level, phase) || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
            return;
        }
        RandomSource random = level.getRandom();
        List<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).toList();
        if (level == level.getServer().overworld() && !players.isEmpty() && !isEnding(level)) {
            long left = level.getAttachedOrElse(ModAttachments.NEXT_LAST, (long) (Outbreak.DAY / 2 * Pace.slower(level))) - LOOK;
            if (left <= 0) {
                left = comeFor(level, players.get(random.nextInt(players.size())), null) == null ? 1200 : pause(level);
            }
            level.setAttached(ModAttachments.NEXT_LAST, left);
        }
    }

    private static long pause(ServerLevel level) {
        return (long) (Outbreak.DAY * (Outbreak.phase(level) == Phase.DOOMSDAY ? 1 : 2) * (0.8 + 0.4 * level.getRandom().nextDouble()) * Pace.slower(level));
    }

    /** The giant comes over the horizon. */
    public static @Nullable Apex comeFor(ServerLevel level, ServerPlayer player, @Nullable ApexKind kind) {
        BlockPos place = Hunts.place(level, player.blockPosition(), NEAREST, FARTHEST, pos -> true);
        if (place == null) {
            return null;
        }
        ApexKind[] kinds = ApexKind.values();
        ApexKind which = kind == null ? kinds[level.getRandom().nextInt(kinds.length)] : kind;
        double high = place.getY();
        for (int i = 0; i < 9; i++) { // on top of whatever is there, not inside it
            high = Math.max(high, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place.getX() + (i % 3 - 1) * 4, place.getZ() + (i / 3 - 1) * 4));
        }
        Vec3 at = new Vec3(place.getX() + 0.5, high, place.getZ() + 0.5);
        Vec3 way = player.position().subtract(at);
        Apex apex = stand(level, which, Apex.LAST, at, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        if (apex != null) {
            apex.setAttached(ModAttachments.MARCH, March.AT_PLAYERS);
        }
        return apex;
    }

    /** One that comes with a pack. */
    public static @Nullable Apex lead(ServerLevel level, BlockPos place, Phase phase) {
        ApexKind[] kinds = ApexKind.values();
        ApexKind kind = kinds[level.getRandom().nextInt(kinds.length)];
        int stage = Math.min(outcome(level, Vec3.atCenterOf(place)), Apex.FIRST + 1); // the giant comes alone
        if (kind.lies(stage)) {
            kind = ApexKind.BEASTS; // that one does not go anywhere
        }
        return stand(level, kind, stage, Vec3.atBottomCenterOf(place).add(0, kind.flies() ? 8 : 0, 0), level.getRandom().nextFloat() * 360);
    }

    // ------------------------------------------------------------ the end of one

    /** What was still moving inside comes out, and the world gets some time back. */
    static void fallen(ServerLevel level, Apex apex, boolean byPlayer) {
        for (int i = 0; i < 3 + 2 * (apex.stage() - Apex.FIRST); i++) {
            Parasite larva = ModEntities.PARASITES.get(ParasiteKind.LARVA).create(level, EntitySpawnReason.TRIGGERED);
            if (larva != null) {
                larva.snapTo(apex.getX(), apex.getY(0.4), apex.getZ(), level.getRandom().nextFloat() * 360, 0);
                larva.setDeltaMovement((level.getRandom().nextDouble() - 0.5) * 1.2, 0.3, (level.getRandom().nextDouble() - 0.5) * 1.2);
                level.addFreshEntity(larva);
            }
        }
        if (byPlayer && apex.isLord()) {
            Outbreak.push(level, apex.isLast() ? -2 * Outbreak.DAY : -Outbreak.DAY);
        }
        if (apex.isLast()) {
            Component text = Component.translatable("message.hollowstar.apex.last.dead", apex.getDisplayName()).withStyle(ChatFormatting.GREEN);
            level.getServer().getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(text));
        } else if (apex.isLord()) {
            tell(level, apex, Component.translatable("message.hollowstar.apex.lord.dead", apex.getDisplayName()).withStyle(ChatFormatting.GREEN));
        }
    }

    /** It is not in this world any more. */
    static void gone(ServerLevel level, Apex apex) {
        ServerLevel overworld = level.getServer().overworld();
        Last last = overworld.getAttached(ModAttachments.LAST);
        if (last != null && last.id().equals(apex.getUUID())) {
            overworld.removeAttached(ModAttachments.LAST);
            overworld.setAttached(ModAttachments.NEXT_LAST, pause(level));
        }
    }
}
