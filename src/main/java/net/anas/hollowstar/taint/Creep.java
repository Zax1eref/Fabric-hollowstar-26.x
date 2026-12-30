package net.anas.hollowstar.taint;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * How the infection creeps from block to block. It has no end: it only gets faster, the deeper the world has fallen.
 * What it costs is the same in every world, because only the blocks at its edge are awake, and only so many of them in one tick.
 */
public final class Creep {
    /** In percent. 0 stops it. */
    public static final GameRule<Integer> SPEED = GameRuleBuilder.forInteger(100).range(0, 10000).category(GameRuleCategory.UPDATES).buildAndRegister(HollowStar.id("block_infection_speed"));

    /** So many blocks it gets ahead in one day, for each phase. */
    private static final double[] PACE = {0, 4, 6, 10, 15, 22, 30, 40, 52, 70, 100};
    /** A block that wakes up once a day makes the edge go this far. Measured. */
    private static final double STRIDE = 0.38;
    /** How often the blocks of land that gets well wake up in one tick: when a heart has died, and when the star has. */
    private static final double HEALS = 0.0067;
    private static final double HEALS_OVER = 0.004;

    /** A chunk has its turn this often at most, so that players are not told about every block on its own. */
    private static final int BEAT = 40;
    private static final int CHUNKS = 6;
    /** So many blocks wake up in one tick at most. */
    private static final int MOST = 600;
    /** Nothing takes hold this close to a fire that burns. */
    public static final int WARMTH = 3;
    /** One in so many wakings of a block at the edge throws a spore, from this phase on. */
    private static final int SPORES = 160;
    private static final Phase SPORED = Phase.PACKS;
    private static final int CLEARING = 1800;

    /** Percent for every second that a healthy player stands on taken ground, for each of its stages, and once it has taken hold. */
    private static final float CLINGS = 0.6F;
    private static final float SEEPS = 0.16F;
    /** How likely it gets into a mob in one second, for each stage of the ground. */
    private static final float MOB_TAKEN = 0.1F;

    private static final int[][] STEPS = new int[14][];

    static {
        int i = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int y = -1; y <= 1; y++) {
                STEPS[i++] = new int[]{side.getStepX(), y, side.getStepZ()};
            }
        }
        STEPS[i++] = new int[]{0, 1, 0};
        STEPS[i] = new int[]{0, -1, 0};
    }

    /** The blocks of one chunk that may still do something. */
    private static final class Edge {
        private final IntArrayList blocks = new IntArrayList();
        private final IntOpenHashSet known = new IntOpenHashSet();
        private long last;

        private void add(int block) {
            if (this.known.add(block)) {
                this.blocks.add(block);
            }
        }

        private void drop(int i) {
            this.known.remove(this.blocks.getInt(i));
            int last = this.blocks.removeInt(this.blocks.size() - 1);
            if (i < this.blocks.size()) {
                this.blocks.set(i, last);
            }
        }
    }

    /** Land around a dead heart. */
    private record Clearing(BlockPos center, double reach, long until) {
        private boolean holds(int x, int z, double more) {
            double dx = x - this.center.getX();
            double dz = z - this.center.getZ();
            return dx * dx + dz * dz <= (this.reach + more) * (this.reach + more);
        }
    }

    private static final class Land {
        private final Long2ObjectLinkedOpenHashMap<Edge> edges = new Long2ObjectLinkedOpenHashMap<>();
        private final List<Clearing> clearings = new ArrayList<>();
        private boolean over;
    }

    private static final Map<ServerLevel, Land> LANDS = new IdentityHashMap<>();

    private Creep() {
    }

    static void register() {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> {
            if (chunk.hasAttached(ModAttachments.TAINT)) {
                wakeAll(level, chunk);
            }
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            Land land = LANDS.get(level);
            if (land != null) {
                land.edges.remove(chunk.getPos().pack());
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(Creep::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LANDS.clear());
    }

    // ------------------------------------------------------------ who is awake

    /** Something about this taken block or around it has changed. */
    static void wake(ServerLevel level, LevelChunk chunk, int x, int y, int z) {
        edge(level, chunk).add(pack(x, y, z));
    }

    /** What was taken next to this block has something new to look at. */
    static void wakeAround(ServerLevel level, LevelChunk chunk, TaintMap map, BlockPos pos) {
        for (int[] step : STEPS) {
            int x = pos.getX() + step[0];
            int y = pos.getY() + step[1];
            int z = pos.getZ() + step[2];
            if (x >> 4 == chunk.getPos().x() && z >> 4 == chunk.getPos().z() && map.get(x, y, z) > 0) {
                wake(level, chunk, x, y, z);
            }
        }
    }

    private static void wakeAll(ServerLevel level, LevelChunk chunk) {
        TaintMap map = chunk.getAttached(ModAttachments.TAINT);
        if (map == null || map.count() == 0) {
            return;
        }
        Edge edge = edge(level, chunk);
        map.sections().forEach((section, bits) -> {
            for (int i = 0; i < bits.length; i++) {
                for (int k = 0; bits[i] != 0 && k < 4; k++) {
                    int index = i << 2 | k;
                    if (TaintMap.read(bits, index) > 0) {
                        edge.add(pack(index & 15, (section << 4) + (index >> 8), index >> 4 & 15));
                    }
                }
            }
        });
    }

    private static Edge edge(ServerLevel level, LevelChunk chunk) {
        return LANDS.computeIfAbsent(level, l -> new Land()).edges.computeIfAbsent(chunk.getPos().pack(), c -> {
            Edge edge = new Edge();
            edge.last = level.getGameTime();
            return edge;
        });
    }

    private static int pack(int x, int y, int z) {
        return y << 8 | (z & 15) << 4 | x & 15;
    }

    /** How many blocks in the loaded part of this world are awake. */
    public static int awake(ServerLevel level) {
        Land land = LANDS.get(level);
        return land == null ? 0 : land.edges.values().stream().mapToInt(edge -> edge.blocks.size()).sum();
    }

    // ------------------------------------------------------------ time

    /** How often one block wakes up in one tick. */
    private static double rate(ServerLevel level) {
        return isStopped(level) ? 0 : PACE[Outbreak.phase(level).number()] / STRIDE / Outbreak.DAY * level.getGameRules().get(SPEED) / 100;
    }

    private static boolean isStopped(ServerLevel level) {
        return level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.MOB_GRIEFING) || level.getGameRules().get(SPEED) == 0;
    }

    private static void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % 20 == 7) {
            touch(level, time);
        }
        Land land = LANDS.get(level);
        if (land == null) {
            return;
        }
        boolean over = Descent.isOver(level);
        if (over && !land.over) {
            chunks(level, land).forEach(chunk -> wakeAll(level, chunk));
        }
        land.over = over;
        for (Clearing clearing : List.copyOf(land.clearings)) {
            if (time > clearing.until) {
                land.clearings.remove(clearing);
                finish(level, land, clearing);
            }
        }
        double rate = over ? 0 : rate(level);
        int left = MOST;
        for (int i = 0; i < CHUNKS && left > 0 && !land.edges.isEmpty(); i++) {
            long key = land.edges.firstLongKey();
            Edge edge = land.edges.get(key);
            long passed = time - edge.last;
            if (passed >= 0 && passed < BEAT) {
                break;
            }
            land.edges.getAndMoveToLast(key);
            edge.last = time;
            left -= turn(level, land, key, edge, rate, over, (int) Math.clamp(passed, BEAT, 10 * BEAT), left);
        }
    }

    private static List<LevelChunk> chunks(ServerLevel level, Land land) {
        List<LevelChunk> chunks = new ArrayList<>();
        for (long key : land.edges.keySet().toLongArray()) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
            if (chunk != null) {
                chunks.add(chunk);
            }
        }
        return chunks;
    }

    /** One chunk has its turn. Returns how many of its blocks woke up. */
    private static int turn(ServerLevel level, Land land, long key, Edge edge, double rate, boolean over, int passed, int most) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
        TaintMap map = chunk == null ? null : chunk.getAttached(ModAttachments.TAINT);
        if (map == null) {
            land.edges.remove(key);
            return 0;
        }
        int middleX = chunk.getPos().getMiddleBlockX();
        int middleZ = chunk.getPos().getMiddleBlockZ();
        List<Clearing> clearings = land.clearings.stream().filter(clearing -> clearing.holds(middleX, middleZ, 12)).toList();
        double heals = over ? HEALS_OVER : clearings.isEmpty() ? 0 : HEALS;
        double all = Math.max(rate, heals);
        RandomSource random = level.getRandom();
        double wanted = edge.blocks.size() * all * passed;
        int count = (int) Math.min(most, Math.floor(wanted + random.nextDouble()));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < count && !edge.blocks.isEmpty(); i++) {
            int index = random.nextInt(edge.blocks.size());
            int block = edge.blocks.getInt(index);
            pos.set(chunk.getPos().getMinBlockX() + (block & 15), block >> 8, chunk.getPos().getMinBlockZ() + (block >> 4 & 15));
            int stage = map.get(pos.getX(), pos.getY(), pos.getZ());
            if (stage == 0) {
                edge.drop(index);
            } else if (over || clearings.stream().anyMatch(clearing -> clearing.holds(pos.getX(), pos.getZ(), 0))) {
                Taint.set(level, pos, stage - 1);
            } else if (rate > 0 && random.nextDouble() * all < rate && grow(level, pos, stage, random)) {
                edge.drop(index);
            }
        }
        return count;
    }

    // ------------------------------------------------------------ creeping

    /** One block gets worse and reaches for its neighbours. Returns true if there is nothing left for it to do. */
    private static boolean grow(ServerLevel level, BlockPos pos, int stage, RandomSource random) {
        if (stage < Taint.WHOLE && random.nextBoolean()) {
            Taint.set(level, pos, ++stage);
        }
        if (stage < 2) {
            return false;
        }
        boolean open = isOpen(level, pos);
        boolean took = false;
        for (int i = 0; i < 2; i++) {
            int[] step = STEPS[random.nextInt(STEPS.length)];
            BlockPos to = pos.offset(step[0], step[1], step[2]);
            if (isFood(level, to, open) && !isWarm(level, to)) {
                Taint.set(level, to, 1);
                took = true;
                if (random.nextInt(24) == 0) {
                    level.playSound(null, to, ModSounds.STRUGGLE, SoundSource.BLOCKS, 0.3F, 0.55F + random.nextFloat() * 0.3F);
                }
            }
        }
        if (took || stage < Taint.WHOLE) {
            return false;
        }
        if (random.nextInt(SPORES) == 0 && Outbreak.phase(level).reached(SPORED)) {
            spore(level, pos, random);
        }
        for (int[] step : STEPS) {
            BlockPos to = pos.offset(step[0], step[1], step[2]);
            if (level.getChunkSource().getChunkNow(to.getX() >> 4, to.getZ() >> 4) == null || isFood(level, to, open)) {
                return false;
            }
        }
        return true;
    }

    /** Rivers and ravines do not stop it. */
    private static void spore(ServerLevel level, BlockPos from, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2;
        double far = 4 + 9 * random.nextDouble();
        int x = from.getX() + (int) Math.round(Math.cos(angle) * far);
        int z = from.getZ() + (int) Math.round(Math.sin(angle) * far);
        if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
            return;
        }
        BlockPos to = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
        if (Math.abs(to.getY() - from.getY()) >= 12 || !isFood(level, to, false)) {
            return;
        }
        for (double t = 1; t > 0; t -= WARMTH / far) { // it burns on its way over a fire
            if (isWarm(level, BlockPos.containing(Mth.lerp(t, from.getX(), to.getX()) + 0.5, Mth.lerp(t, from.getY(), to.getY()) + 0.5, Mth.lerp(t, from.getZ(), to.getZ()) + 0.5))) {
                return;
            }
        }
        Taint.set(level, to, 1);
    }

    /**
     * Whether it can take this block. It keeps to what can be seen, and one block below that:
     * the inside of a mountain would be a thousand times as much for nobody to look at.
     */
    private static boolean isFood(ServerLevel level, BlockPos pos, boolean fromOpen) {
        LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || !Taint.canTake(chunk.getBlockState(pos))) {
            return false;
        }
        TaintMap map = chunk.getAttached(ModAttachments.TAINT);
        return (map == null || map.get(pos.getX(), pos.getY(), pos.getZ()) == 0) && (fromOpen && chunk.getFluidState(pos).isEmpty() || isOpen(level, pos));
    }

    /** Whether anybody could see it. Of water only the surface counts. */
    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        LevelChunk own = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (own == null) {
            return false;
        }
        if (own.getBlockState(pos).liquid()) {
            return own.getBlockState(pos.above()).isAir();
        }
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            LevelChunk chunk = level.getChunkSource().getChunkNow(next.getX() >> 4, next.getZ() >> 4);
            if (chunk != null && !chunk.getBlockState(next).isSolidRender()) {
                return true;
            }
        }
        return false;
    }

    /** It is afraid of fire. A ring of campfires keeps a house healthy for as long as they burn. */
    public static boolean isWarm(ServerLevel level, BlockPos pos) {
        for (int cx = pos.getX() - WARMTH >> 4; cx <= pos.getX() + WARMTH >> 4; cx++) {
            for (int cz = pos.getZ() - WARMTH >> 4; cz <= pos.getZ() + WARMTH >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                for (int cy = pos.getY() - WARMTH >> 4; chunk != null && cy <= pos.getY() + WARMTH >> 4; cy++) {
                    int section = chunk.getSectionIndexFromSectionY(cy);
                    if (section >= 0 && section < chunk.getSectionsCount() && isWarm(chunk.getSection(section), pos, cx << 4, cy << 4, cz << 4)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isWarm(LevelChunkSection section, BlockPos pos, int x0, int y0, int z0) {
        if (section.hasOnlyAir() || !section.maybeHas(Creep::burns)) {
            return false;
        }
        for (int x = Math.max(x0, pos.getX() - WARMTH); x <= Math.min(x0 + 15, pos.getX() + WARMTH); x++) {
            for (int y = Math.max(y0, pos.getY() - WARMTH); y <= Math.min(y0 + 15, pos.getY() + WARMTH); y++) {
                for (int z = Math.max(z0, pos.getZ() - WARMTH); z <= Math.min(z0 + 15, pos.getZ() + WARMTH); z++) {
                    if (burns(section.getBlockState(x & 15, y & 15, z & 15))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean burns(BlockState state) {
        return state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(state);
    }

    // ------------------------------------------------------------ where it begins

    /** What lives here leaks into the healthy blocks around it. */
    public static void leak(ServerLevel level, List<BlockPos> from, int tries) {
        if (rate(level) <= 0 || from.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < tries; i++) {
            int[] step = STEPS[random.nextInt(STEPS.length)];
            BlockPos to = from.get(random.nextInt(from.size())).offset(step[0], step[1], step[2]);
            if (isFood(level, to, false) && !isWarm(level, to)) {
                Taint.set(level, to, 1);
            }
        }
    }

    /** Something taken lies dead on this block. It begins in any phase of the world, but only creeps on from there when the world is ready for it. */
    public static void rot(ServerLevel level, BlockPos pos) {
        int stage = Taint.stage(level, pos);
        if (stage < Taint.WHOLE && !isStopped(level) && !Descent.isOver(level) && Taint.canTake(level.getBlockState(pos)) && !isWarm(level, pos)) {
            Taint.set(level, pos, stage + 1);
        }
    }

    /** Takes up to so many blocks around these places at once. The first ones are the worst. */
    public static int soak(ServerLevel level, Collection<BlockPos> from, int amount) {
        RandomSource random = level.getRandom();
        List<BlockPos> edge = new ArrayList<>(from);
        int taken = 0;
        for (int tries = amount * 60; tries > 0 && taken < amount && !edge.isEmpty(); tries--) {
            int[] step = STEPS[random.nextInt(STEPS.length)];
            BlockPos to = edge.get(random.nextInt(edge.size())).offset(step[0], step[1], step[2]);
            if (isFood(level, to, false)) {
                Taint.set(level, to, Math.max(1, Taint.WHOLE - (int) (Taint.WHOLE * (taken + random.nextInt(1 + amount / 4)) / (double) amount)));
                edge.add(to);
                taken++;
            }
        }
        return taken;
    }

    // ------------------------------------------------------------ where it ends

    /** The land around a dead heart gets well within a minute and a half. */
    public static void heal(ServerLevel level, BlockPos center, double reach) {
        Land land = LANDS.get(level);
        if (land != null) {
            Clearing clearing = new Clearing(center.immutable(), reach, level.getGameTime() + CLEARING);
            land.clearings.add(clearing);
            chunks(level, land).stream().filter(chunk -> clearing.holds(chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ(), 12)).forEach(chunk -> wakeAll(level, chunk));
        }
    }

    /** At once. Returns how many blocks were taken. */
    public static int clean(ServerLevel level, BlockPos center, int reach) {
        int cleaned = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (pos.distSqr(center) <= reach * reach && Taint.stage(level, pos) > 0) {
                Taint.set(level, pos, 0);
                cleaned++;
            }
        }
        return cleaned;
    }

    private static void finish(ServerLevel level, Land land, Clearing clearing) {
        for (LevelChunk chunk : chunks(level, land)) {
            Edge edge = land.edges.get(chunk.getPos().pack());
            if (edge == null || !clearing.holds(chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ(), 12)) {
                continue;
            }
            for (int block : edge.blocks.toIntArray()) {
                BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + (block & 15), block >> 8, chunk.getPos().getMinBlockZ() + (block >> 4 & 15));
                if (clearing.holds(pos.getX(), pos.getZ(), 0)) {
                    Taint.set(level, pos, 0);
                }
            }
        }
    }

    // ------------------------------------------------------------ those who walk on it

    /** It gets in through the feet, unless they are covered with chitin. */
    private static void touch(ServerLevel level, long time) {
        if (Descent.isOver(level) || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            int stage = below(level, player);
            if (stage > 0 && PlayerInfection.get(player) < PlayerInfection.TAKES_HOLD) {
                PlayerInfection.expose(player, CLINGS * stage);
            } else if (stage == Taint.WHOLE) {
                PlayerInfection.seep(player, SEEPS);
            }
        }
        List<Mob> taken = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob mob && Infection.canTake(mob) && level.getRandom().nextFloat() < MOB_TAKEN * below(level, mob)) {
                taken.add(mob);
            }
        }
        taken.forEach(Infection::infect);
    }

    /** How far the ground is taken that somebody touches with their feet. */
    private static int below(ServerLevel level, LivingEntity somebody) {
        return somebody.onGround() && !somebody.isSpectator() && !somebody.getItemBySlot(EquipmentSlot.FEET).is(ModTags.CHITIN_ARMOR) ? Taint.stage(level, somebody.getOnPos()) : 0;
    }
}
