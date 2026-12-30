package net.anas.hollowstar.mind;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The star comes down. Somebody calls it, or on the last day it comes on its own. While it is here nothing else falls from the
 * sky, and nothing hangs in it. If it wins it goes back up; if it dies, that was the end of all of it.
 */
public final class Descent {
    /** Where the star is. */
    public static final int ABOVE = 0;
    public static final int HERE = 1;
    public static final int GONE = 2;

    /** From here on it is close enough to hear a call. */
    public static final Phase HEARS = Phase.MASS_MUTATION;

    /** The one that is here, and when somebody saw it last. */
    public record Mind(UUID id, BlockPos pos, long seen) {
        public static final Codec<Mind> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Mind::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Mind::pos),
                Codec.LONG.fieldOf("seen").forGetter(Mind::seen)).apply(i, Mind::new));
    }

    public enum Answer {
        COMES, TOO_FAR, HERE_ALREADY, NOBODY, WRONG_WORLD, NO_SKY;

        public Component text() {
            return Component.translatable("message.hollowstar.lure." + this.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.DARK_PURPLE);
        }
    }

    private static final int LOOK = 20;
    private static final double HEIGHT = 74;
    /** If nobody has seen it for so long, it has gone back up. */
    private static final int FORGOTTEN = 6000;
    /** Without its voice a parasite loses this share of its health every two seconds. */
    private static final float WITHERS = 0.06F;

    private Descent() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() == Level.OVERWORLD && level.getGameTime() % LOOK == 13) {
                look(level);
            }
        });
    }

    // ------------------------------------------------------------ where it is

    /** The same on the server and on every client. */
    public static int star(Level level) {
        return level.globalAttachments().getAttachedOrElse(ModAttachments.STAR, ABOVE);
    }

    static void star(MinecraftServer server, int where) {
        if (where == ABOVE) {
            server.globalAttachments().removeAttached(ModAttachments.STAR);
        } else {
            server.globalAttachments().setAttached(ModAttachments.STAR, where);
        }
    }

    public static boolean isHere(Level level) {
        return star(level) == HERE;
    }

    /** Somebody has killed it. Nothing holds the parasites together any more. */
    public static boolean isOver(Level level) {
        return star(level) == GONE;
    }

    /** The outbreak begins once more, because of a new star or because somebody wants it to. */
    public static void again(MinecraftServer server) {
        if (star(server.overworld()) == GONE) {
            star(server, ABOVE);
        }
    }

    // ------------------------------------------------------------ coming down

    /** Somebody stands under the open sky and calls. */
    public static Answer call(ServerLevel level, ServerPlayer player) {
        if (isOver(level)) {
            return Answer.NOBODY;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return Answer.WRONG_WORLD;
        }
        if (isHere(level)) {
            return Answer.HERE_ALREADY;
        }
        if (!Outbreak.phase(level).reached(HEARS)) {
            return Answer.TOO_FAR;
        }
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) > player.getY() + 1) {
            return Answer.NO_SKY;
        }
        return come(level, place(level, player, 16)) == null ? Answer.NO_SKY : Answer.COMES;
    }

    /** Whatever the phase is. False if it is here already or cannot come down here. */
    public static boolean fall(ServerPlayer player) {
        ServerLevel level = player.level();
        if (isHere(level) || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        again(level.getServer());
        return come(level, place(level, player, 24)) != null;
    }

    /** Sends it back up. False if it is not here. */
    public static boolean rise(ServerLevel level) {
        if (!isHere(level)) {
            return false;
        }
        List.copyOf(level.getEntities(ModEntities.HIVE_MIND, mind -> true)).forEach(mind -> {
            Infection.burst(mind, 200);
            mind.discard();
        });
        leave(level);
        return true;
    }

    /** In front of somebody, on top of whatever is there. */
    private static Vec3 place(ServerLevel level, ServerPlayer player, double far) {
        Vec3 at = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(far));
        return new Vec3(at.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z)), at.z);
    }

    /** It lets go of the sky and falls slowly on this place. */
    public static @Nullable HiveMind come(ServerLevel level, Vec3 at) {
        HiveMind mind = ModEntities.HIVE_MIND.create(level, EntitySpawnReason.EVENT);
        if (mind == null) {
            return null;
        }
        mind.snapTo(at.x, at.y + HEIGHT, at.z, level.getRandom().nextFloat() * 360, 0);
        mind.fall(at.y);
        if (!level.addFreshEntity(mind)) {
            return null;
        }
        here(level, mind);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            show(player, Component.translatable("message.hollowstar.mind.comes").withStyle(ChatFormatting.DARK_RED), Component.translatable("message.hollowstar.mind.comes.below").withStyle(ChatFormatting.GRAY));
            Outbreak.hear(player, ModSounds.MIND_FALL, 1);
        }
        return mind;
    }

    static void show(ServerPlayer player, Component title, Component below) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 90, 50));
        player.connection.send(new ClientboundSetSubtitleTextPacket(below));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    static void here(ServerLevel level, HiveMind mind) {
        MinecraftServer server = level.getServer();
        star(server, HERE);
        server.overworld().setAttached(ModAttachments.MIND, new Mind(mind.getUUID(), mind.blockPosition(), level.getGameTime()));
    }

    /** Whether there is another one already. There is only one star. */
    static boolean isAnother(ServerLevel level, HiveMind mind) {
        Mind known = level.getServer().overworld().getAttached(ModAttachments.MIND);
        return known != null && !known.id().equals(mind.getUUID());
    }

    /** Nobody is left to look at. */
    static void leave(ServerLevel level) {
        MinecraftServer server = level.getServer();
        server.overworld().removeAttached(ModAttachments.MIND);
        server.overworld().setAttached(ModAttachments.NEXT_MIND, (long) (Outbreak.DAY * Pace.slower(server.overworld())));
        star(server, ABOVE);
        server.getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(Component.translatable("message.hollowstar.mind.leaves").withStyle(ChatFormatting.DARK_PURPLE)));
    }

    private static void look(ServerLevel level) {
        Mind mind = level.getAttached(ModAttachments.MIND);
        if (mind != null) {
            if (level.getGameTime() - mind.seen() > FORGOTTEN) {
                leave(level);
            }
            return;
        }
        if (isHere(level)) { // it was removed by hand
            star(level.getServer(), ABOVE);
        }
        if (Outbreak.phase(level) != Phase.DOOMSDAY || level.getDifficulty() == Difficulty.PEACEFUL || isOver(level)) {
            return;
        }
        List<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).toList();
        if (players.isEmpty()) {
            return;
        }
        long left = level.getAttachedOrElse(ModAttachments.NEXT_MIND, (long) (Outbreak.DAY / 2 * Pace.slower(level))) - LOOK;
        if (left <= 0) {
            ServerPlayer player = players.get(level.getRandom().nextInt(players.size()));
            left = level.canSeeSky(player.blockPosition().above()) && come(level, place(level, player, 26)) != null ? (long) (Outbreak.DAY * Pace.slower(level)) : 600;
        }
        level.setAttached(ModAttachments.NEXT_MIND, left);
    }

    // ------------------------------------------------------------ the end

    /** It is dead. This is how the outbreak ends. */
    static void fallen(ServerLevel level, HiveMind mind) {
        MinecraftServer server = level.getServer();
        server.overworld().removeAttached(ModAttachments.MIND);
        server.overworld().removeAttached(ModAttachments.NEXT_MIND);
        Outbreak.set(server, Phase.QUIET);
        star(server, GONE);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            show(player, Component.translatable("message.hollowstar.mind.dead").withStyle(ChatFormatting.WHITE), Component.translatable("message.hollowstar.mind.dead.below").withStyle(ChatFormatting.GRAY));
            player.sendSystemMessage(Component.translatable("message.hollowstar.mind.dead.after").withStyle(ChatFormatting.GREEN));
        }
    }

    /** Called for every parasite once the mind is gone. None of them knows how to live on its own. */
    public static void wither(ServerLevel level, Mob mob) {
        if (mob instanceof HiveMind || Infection.isBoss(mob) || mob.isNoAi() || (mob.tickCount + mob.getId()) % 40 != 0) {
            return;
        }
        RandomSource random = level.getRandom();
        Infection.particles(mob, ModParticles.BLOOD, 6);
        if (random.nextInt(4) == 0) {
            mob.playSound(ModSounds.voice(mob.getType()).hurt(), 0.7F, 0.8F + random.nextFloat() * 0.2F);
        }
        float left = mob.getHealth() - mob.getMaxHealth() * WITHERS;
        if (left > 0) {
            mob.setHealth(left);
        } else {
            if (mob instanceof Brood) {
                mob.setTarget(null);
            }
            mob.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    /** Throws everybody away from the place where it has come down. */
    static void shove(ServerLevel level, HiveMind mind, double reach) {
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, mind.getBoundingBox().inflate(reach), LivingEntity::isAlive)) {
            if (other == mind || Infection.isParasite(other)) {
                continue;
            }
            Vec3 way = other.position().subtract(mind.position()).multiply(1, 0, 1);
            Vec3 push = (way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(1.3);
            other.setDeltaMovement(push.x, 0.55, push.z);
            other.needsSync = true;
            other.syncVelocity = true;
            other.hurtServer(level, level.damageSources().mobAttack(mind), 6);
        }
        mind.move(MoverType.SELF, Vec3.ZERO);
    }
}
