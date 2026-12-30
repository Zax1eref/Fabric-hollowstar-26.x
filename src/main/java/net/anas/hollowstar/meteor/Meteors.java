package net.anas.hollowstar.meteor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Meteor;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Decides when and where the next star falls. Only the overworld has a sky for that. */
public final class Meteors {
    /** @param left ticks until the next one, @param fallen how many came down so far, @param seen world clock at the last look */
    public record Clock(long left, int fallen, long seen) {
        public static final Codec<Clock> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("left").forGetter(Clock::left),
                Codec.INT.fieldOf("fallen").forGetter(Clock::fallen),
                Codec.LONG.fieldOf("seen").forGetter(Clock::seen)).apply(i, Clock::new));
    }

    public static final GameRule<Boolean> RULE = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.SPAWNING).buildAndRegister(HollowStar.id("meteors"));

    private static final int DAY = 24000;
    /** The shortest average break between two meteors. */
    private static final int SHORTEST = 8000;
    private static final int LOOK = 20;
    private static final int TRY_AGAIN = 600;

    public static final int NEAREST = 48;
    private static final int FARTHEST = 112;
    /** Nobody loses the house they sleep in to a rock that was thrown by dice. */
    public static final int BED_DISTANCE = 72;
    private static final int BUILDING_DISTANCE = 20;

    private static final int HEIGHT = 150;
    private static final int SLANT = 75;
    private static final double HEARD = 320;
    private static final String[] DIRECTIONS = {"east", "south_east", "south", "south_west", "west", "north_west", "north", "north_east"};

    private Meteors() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() == Level.OVERWORLD && level.getGameTime() % LOOK == 0) {
                look(level);
            }
        });
    }

    // ------------------------------------------------------------ when

    public static Clock clock(ServerLevel level) {
        Clock clock = level.getAttached(ModAttachments.METEOR_CLOCK);
        if (clock == null) {
            Pace pace = level.getGameRules().get(Outbreak.PACE);
            clock = new Clock(level.getRandom().nextIntBetweenInclusive(pace.earliest, pace.latest), 0, level.getOverworldClockTime());
            level.setAttached(ModAttachments.METEOR_CLOCK, clock);
        }
        return clock;
    }

    /** Every meteor shortens the average break, from one and a half days down to a third of a day. This is for {@link Pace#HARD}. */
    public static long pause(int fallen, RandomSource random) {
        double average = Math.max(SHORTEST, DAY * 1.5 * Math.pow(0.85, fallen));
        return (long) (average * (0.7 + 0.6 * random.nextDouble()));
    }

    private static void look(ServerLevel level) {
        List<ServerPlayer> players = level.players().stream().filter(player -> !player.isSpectator() && player.isAlive()).toList();
        if (players.isEmpty() || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(RULE) || Descent.star(level) != Descent.ABOVE) {
            return;
        }
        Clock clock = clock(level);
        long now = level.getOverworldClockTime();
        long left = clock.left() - Outbreak.passed(now, clock.seen());
        int fallen = clock.fallen();
        if (left <= 0) {
            if (launchNear(level, players.get(level.getRandom().nextInt(players.size())), fallen)) {
                left = (long) (pause(++fallen, level.getRandom()) * level.getGameRules().get(Outbreak.PACE).slower);
            } else {
                left = TRY_AGAIN;
            }
        }
        level.setAttached(ModAttachments.METEOR_CLOCK, new Clock(left, fallen, now));
    }

    // ------------------------------------------------------------ where

    /** Looks for open ground around a player. False when there is none, for example far out at sea. */
    public static boolean launchNear(ServerLevel level, ServerPlayer player, int fallen) {
        BlockPos site = site(level, player);
        if (site == null) {
            return false;
        }
        int size = fallen == 0 ? 2 : Math.min(3, 1 + level.getRandom().nextInt(3) + (fallen > 6 ? 1 : 0));
        launch(level, site, size, 1 + size + Math.min(4, fallen / 2), size + Math.min(3, fallen / 4));
        return true;
    }

    public static BlockPos site(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 48; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = NEAREST + 8 + random.nextDouble() * (FARTHEST - NEAREST - 8);
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            if (level.isPositionEntityTicking(new BlockPos(x, 0, z)) && isOpen(level, x, z)) {
                return new BlockPos(x, Crater.ground(level, x, z), z);
            }
        }
        return null;
    }

    /** Dry ground, away from everybody's bed and from anything with a chest, a furnace or the like in it. */
    private static boolean isOpen(ServerLevel level, int x, int z) {
        int ground = Crater.ground(level, x, z);
        if (ground < level.getMinY() || !level.getFluidState(new BlockPos(x, ground + 1, z)).isEmpty() || !level.getWorldBorder().isWithinBounds(new BlockPos(x, ground, z))) {
            return false;
        }
        for (ServerPlayer player : level.players()) {
            ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
            boolean home = bed != null && bed.respawnData().dimension() == level.dimension()
                    && Math.hypot(bed.respawnData().pos().getX() - x, bed.respawnData().pos().getZ() - z) < BED_DISTANCE;
            if (home || Math.hypot(player.getX() - x, player.getZ() - z) < NEAREST) {
                return false;
            }
        }
        for (int cx = x - BUILDING_DISTANCE >> 4; cx <= x + BUILDING_DISTANCE >> 4; cx++) {
            for (int cz = z - BUILDING_DISTANCE >> 4; cz <= z + BUILDING_DISTANCE >> 4; cz++) {
                if (!level.hasChunk(cx, cz) || level.getChunk(cx, cz).getBlockEntities().keySet().stream().anyMatch(pos ->
                        pos.getY() > ground - 12 && Math.hypot(pos.getX() - x, pos.getZ() - z) < BUILDING_DISTANCE)) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------ the fall

    public static Meteor launch(ServerLevel level, BlockPos site, int size, int eggs, int larvae) {
        Vec3 target = Vec3.atCenterOf(site);
        Vec3 start = start(level, target);
        Meteor meteor = ModEntities.METEOR.create(level, EntitySpawnReason.EVENT);
        meteor.load(size, eggs, larvae);
        meteor.snapTo(start.x, start.y, start.z, 0, 0);
        meteor.setDeltaMovement(target.subtract(start).normalize().scale(Meteor.SPEED));
        level.addFreshEntity(meteor);
        level.playSound(null, start.x, target.y + 60, start.z, ModSounds.METEOR_ROAR, SoundSource.HOSTILE, 14, 1);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(target) < HEARD) {
                player.sendOverlayMessage(Component.translatable("message.hollowstar.meteor_falling"));
            }
        }
        return meteor;
    }

    /** High up and to one side, in a chunk that is awake and with nothing but trees in between. Straight up if there is no such place. */
    private static Vec3 start(ServerLevel level, Vec3 target) {
        double turn = level.getRandom().nextDouble() * Math.PI * 2;
        for (int slant = SLANT; slant > 0; slant -= 25) {
            for (int i = 0; i < 8; i++) {
                double angle = turn + i * Math.PI / 4;
                Vec3 start = target.add(Math.cos(angle) * slant, HEIGHT, Math.sin(angle) * slant);
                if (level.isPositionEntityTicking(BlockPos.containing(start))) {
                    BlockPos first = Meteor.firstGround(level, start, target);
                    if (first == null || first.closerToCenterThan(target, 4)) {
                        return start;
                    }
                }
            }
        }
        return target.add(0, HEIGHT, 0);
    }

    public static void announceImpact(ServerLevel level, BlockPos hit) {
        Outbreak.arrived(level);
        for (ServerPlayer player : level.players()) {
            double dx = hit.getX() + 0.5 - player.getX();
            double dz = hit.getZ() + 0.5 - player.getZ();
            double distance = Math.hypot(dx, dz);
            if (distance < HEARD) {
                String direction = DIRECTIONS[Math.floorMod(Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8)];
                player.sendOverlayMessage(Component.translatable("message.hollowstar.meteor_landed", Math.round(distance), Component.translatable("direction.hollowstar." + direction)));
            }
        }
    }
}
