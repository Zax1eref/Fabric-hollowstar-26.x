package net.anas.hollowstar.outbreak;

import java.util.EnumSet;
import java.util.Set;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.anas.hollowstar.mind.Descent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** Packs that set out to look for the players. At first only larvae at night, later everything at any time and in every world. */
public final class Hunts {
    private static final int LOOK = 20;
    private static final int NEAREST = 30;
    private static final int FARTHEST = 58;
    private static final int TRY_AGAIN = 400;
    /** Around a player nobody counts farther than this. */
    public static final int AROUND = 64;
    private static final int ROOF = 24;
    /** How many of a pack never had a host: instead of a body, instead of a larva, and out of a womb. */
    private static final float PURE = 0.18F;
    private static final float PURE_LARVA = 0.4F;
    private static final float PURE_BORN = 0.35F;
    private static final float MOTHER = 0.12F;
    /** Two of these in one pack would be too much. */
    private static final Set<BroodKind> ALONE = EnumSet.of(BroodKind.SCREAMER, BroodKind.HEALER, BroodKind.BULWARK);

    /** The game time at which the next pack sets out for a player. Not saved: whoever joins has a moment of peace. */
    private static final Map<ServerPlayer, Long> NEXT = new WeakHashMap<>();

    private Hunts() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % LOOK == 7) {
                look(level);
            }
        });
    }

    private static void look(ServerLevel level) {
        Phase phase = Outbreak.phase(level);
        if (Descent.isHere(level) || phase.pack == 0 || level.getDifficulty() == Difficulty.PEACEFUL || !reaches(level, phase)
                || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            long now = level.getGameTime();
            long next = NEXT.computeIfAbsent(player, p -> now + pause(phase, level.getRandom()) / 2);
            if (now < next) {
                continue;
            }
            boolean time = phase.reached(Phase.PACKS) || level.isDarkOutside() || isDeep(level, player);
            boolean sent = time && crowd(level, player) < phase.crowd && !send(level, player, phase).isEmpty();
            NEXT.put(player, now + (sent ? pause(phase, level.getRandom()) : TRY_AGAIN));
        }
    }

    /** The overworld falls first, then the Nether, then the End. */
    public static boolean reaches(Level level, Phase phase) {
        return level.dimension() == Level.OVERWORLD || phase.reached(level.dimension() == Level.NETHER ? Phase.HIVE_LORDS : Phase.CATACLYSM);
    }

    private static int pause(Phase phase, RandomSource random) {
        return (int) (phase.pause * (0.6 + 0.8 * random.nextDouble()));
    }

    /** Parasites around somebody. */
    public static int crowd(ServerLevel level, Entity center) {
        return crowd(level, center.getBoundingBox());
    }

    public static int crowd(ServerLevel level, AABB center) {
        return level.getEntitiesOfClass(Mob.class, center.inflate(AROUND), Infection::isParasite).size();
    }

    // ------------------------------------------------------------ a pack

    /** Lets a pack appear out of sight. Returns its members, or nothing if there is no place for them. */
    public static List<Mob> send(ServerLevel level, ServerPlayer player, Phase phase) {
        RandomSource random = level.getRandom();
        BlockPos place = place(level, player.blockPosition(), NEAREST, FARTHEST, pos -> !seen(level, pos));
        if (place == null) {
            return List.of();
        }
        int size = Math.max(2, Math.round(phase.pack * (0.7F + 0.6F * random.nextFloat())));
        List<Mob> pack = gather(level, place, phase, size, March.AT_PLAYERS);
        if (!pack.isEmpty() && !Infection.isLarva(pack.getFirst())) {
            level.playSound(null, place, ModSounds.PACK, SoundSource.HOSTILE, 1, 0.95F + 0.1F * random.nextFloat());
        }
        return pack;
    }

    /** Brings parasites together around a place and sends them on their way. */
    static List<Mob> gather(ServerLevel level, BlockPos place, Phase phase, int size, March march) {
        RandomSource random = level.getRandom();
        double slower = Pace.slower(level);
        List<Mob> pack = new ArrayList<>();
        List<EntityType<?>> bodies = new ArrayList<>();
        Set<BroodKind> came = EnumSet.noneOf(BroodKind.class);
        for (int i = 0; i < 1 + size / 4; i++) { // a pack is made of a few kinds only
            EntityType<?> body = body(level, place, random);
            if (body != null) {
                bodies.add(body);
            }
        }
        for (int i = 0; i < size; i++) {
            BlockPos spot = i == 0 ? place : place(level, place, 1, 6, pos -> true);
            if (spot == null) {
                continue;
            }
            boolean flyer = phase.reached(Phase.BLOOD_SKY) && level.dimension() == Level.OVERWORLD && i % 4 == 3 && level.canSeeSky(spot);
            boolean larva = !phase.reached(Phase.OUTBREAK) || bodies.isEmpty() || !flyer && i % 4 == 2;
            BroodKind pure = i > 0 && random.nextFloat() * slower < (larva ? PURE_LARVA : PURE) ? BroodKind.any(phase, random, kind -> !came.contains(kind) || !ALONE.contains(kind)) : null;
            if (pure != null) {
                came.add(pure);
            }
            Mob one = pure != null ? brood(level, pure, pure.body == BroodKind.Body.FLIES && level.canSeeSky(spot) ? spot.above(10) : spot) : larva ? larva(level, spot) : host(level, flyer ? EntityTypes.PHANTOM : bodies.get(random.nextInt(bodies.size())), flyer ? spot.above(14) : spot, stage(phase, i == 0, random, slower));
            if (one != null) {
                one.setAttached(ModAttachments.MARCH, march);
                pack.add(one);
            }
        }
        if (!pack.isEmpty() && phase.reached(Phase.HIVE_LORDS) && random.nextFloat() * slower < MOTHER && queens(level, place) == 0) { // the pack belongs to her
            Mob queen = brood(level, BroodKind.QUEEN, place);
            if (queen != null) {
                queen.setAttached(ModAttachments.MARCH, march);
                pack.add(queen);
            }
        }
        if (!pack.isEmpty() && random.nextFloat() * slower < phase.led()) { // something large walks behind them
            Apex apex = Ascent.isRoom(level, Vec3.atBottomCenterOf(place)) ? Ascent.lead(level, place, phase) : null;
            if (apex != null) {
                apex.setAttached(ModAttachments.MARCH, march);
                pack.add(apex);
            }
        }
        return pack;
    }

    /** The first of a pack has seen more than the others. */
    private static int stage(Phase phase, boolean leader, RandomSource random, double slower) {
        int stage = phase.firstStage();
        while (stage < phase.maxStage() && random.nextFloat() * slower < (leader ? 0.6F : 0.25F)) {
            stage++;
        }
        return Math.min(stage, phase.maxStage());
    }

    /** Somebody who has been inside a womb for a while. Null means that only larvae were. */
    public static @Nullable Mob birth(ServerLevel level, BlockPos womb, Phase phase) {
        RandomSource random = level.getRandom();
        double slower = Pace.slower(level);
        BroodKind pure = random.nextFloat() * slower < PURE_BORN ? BroodKind.any(phase, random, kind -> kind.body != BroodKind.Body.FLIES) : null;
        if (pure != null) {
            return brood(level, pure, womb.above());
        }
        EntityType<?> body = random.nextInt(3) == 0 ? null : body(level, womb, random);
        return body == null ? null : host(level, body, womb.above(), stage(phase, false, random, slower));
    }

    /** One of the small Hollow. It is as strong as the world is far gone. */
    public static @Nullable Brood brood(ServerLevel level, BroodKind kind, BlockPos pos) {
        return add(level, ModEntities.BROODS.get(kind), pos) instanceof Brood brood ? brood : null;
    }

    private static int queens(ServerLevel level, BlockPos place) {
        return level.getEntitiesOfClass(Brood.class, new AABB(place).inflate(2 * AROUND), brood -> brood.kind() == BroodKind.QUEEN).size();
    }

    private static @Nullable Mob larva(ServerLevel level, BlockPos pos) {
        return add(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), pos);
    }

    private static @Nullable Mob host(ServerLevel level, EntityType<?> type, BlockPos pos, int stage) {
        Mob host = add(level, type, pos);
        return host == null ? null : Infection.take(host, stage);
    }

    private static @Nullable Mob add(ServerLevel level, EntityType<?> type, BlockPos pos) {
        if (!(type.create(level, EntitySpawnReason.EVENT) instanceof Mob mob)) {
            return null;
        }
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        if (!level.noCollision(mob)) {
            return null;
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }

    /** Whatever lives in this place anyway: more often monsters than animals. */
    private static @Nullable EntityType<?> body(ServerLevel level, BlockPos pos, RandomSource random) {
        MobSpawnSettings locals = level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos);
        for (int i = 0; i < 8; i++) {
            MobCategory category = random.nextInt(5) < 3 ? MobCategory.MONSTER : MobCategory.CREATURE;
            EntityType<?> type = locals.getMobsToSpawn(category).getRandom(random).map(MobSpawnSettings.SpawnerData::type).orElse(null);
            if (type != null && type.canSummon() && !type.builtInRegistryHolder().is(ModTags.RESISTS_INFECTION) && type != EntityTypes.GHAST) {
                return type;
            }
        }
        return null;
    }

    // ------------------------------------------------------------ where

    /** A free spot at some distance: on the surface, or on the same level in caves and in worlds with a roof. */
    public static @Nullable BlockPos place(ServerLevel level, BlockPos center, int nearest, int farthest, Predicate<BlockPos> wanted) {
        RandomSource random = level.getRandom();
        boolean deep = isDeep(level, center);
        for (int i = 0; i < 40; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), nearest, farthest);
            int x = Mth.floor(center.getX() + 0.5 + Math.cos(angle) * distance);
            int z = Mth.floor(center.getZ() + 0.5 + Math.sin(angle) * distance);
            if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) {
                continue;
            }
            BlockPos spot = deep ? floor(level, new BlockPos(x, center.getY() + 7, z), 16) : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (spot != null && isFree(level, spot) && level.getWorldBorder().isWithinBounds(spot) && wanted.test(spot)) {
                return spot;
            }
        }
        return null;
    }

    private static @Nullable BlockPos floor(ServerLevel level, BlockPos top, int depth) {
        BlockPos.MutableBlockPos pos = top.mutable();
        for (int i = 0; i < depth; i++, pos.move(0, -1, 0)) {
            if (isFree(level, pos)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Room to stand on something solid, with dry feet. */
    private static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        return pos.getY() > level.getMinY() && ground.isFaceSturdy(level, pos.below(), Direction.UP) && ground.getFluidState().isEmpty()
                && isOpen(level, pos) && isOpen(level, pos.above());
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
    }

    private static boolean isDeep(ServerLevel level, Entity entity) {
        return isDeep(level, entity.blockPosition());
    }

    /** Far below the surface, or in a world without one. */
    private static boolean isDeep(ServerLevel level, BlockPos pos) {
        return level.dimensionType().hasCeiling() || level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY() > ROOF;
    }

    private static boolean seen(ServerLevel level, BlockPos pos) {
        Vec3 spot = Vec3.atBottomCenterOf(pos).add(0, 1.4, 0);
        for (ServerPlayer player : level.players()) {
            Vec3 way = spot.subtract(player.getEyePosition());
            if (way.lengthSqr() < NEAREST * NEAREST) {
                return true;
            }
            boolean ahead = way.normalize().dot(player.getLookAngle()) > 0.3;
            if (ahead && level.clip(new ClipContext(player.getEyePosition(), spot, ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }
}
