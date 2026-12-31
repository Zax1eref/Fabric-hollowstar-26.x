package net.anas.hollowstar.hive;

import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.taint.Creep;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** How a hive eats its way through the land, what grows on it, and how all of it dies. */
final class HiveGrowth {
    private static final int CLEAR = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE;
    /** Where the flesh goes from one block: along the ground, up and down steps, and along walls. */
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

    /** Hives that are dying. The rot runs outwards from where the heart was. */
    private static final class Wave {
        private final ServerLevel level;
        private final BlockPos center;
        private final List<BlockPos> places;
        private final double speed;
        private int next;
        private int time;

        private Wave(ServerLevel level, HiveHeart heart) {
            this.level = level;
            this.center = heart.blockPosition();
            this.places = new ArrayList<>(heart.flesh);
            this.places.sort(Comparator.comparingDouble(pos -> pos.distSqr(this.center)));
            this.speed = Math.max(0.06, heart.reach() / 190.0);
        }

        /** False when it has reached the end. */
        private boolean run() {
            double reach = Mth.square(++this.time * this.speed);
            for (int i = 0; i < 60 && this.next < this.places.size() && this.places.get(this.next).distSqr(this.center) <= reach; i++) {
                BlockPos pos = this.places.get(this.next++);
                if (this.level.isLoaded(pos)) {
                    rot(this.level, pos);
                    if (i == 0 && this.time % 5 == 0) {
                        this.level.playSound(null, pos, ModSounds.TEAR, SoundSource.HOSTILE, 0.8F, 0.5F + this.level.getRandom().nextFloat() * 0.2F);
                    }
                }
            }
            return this.next < this.places.size();
        }
    }

    /** From this age on a hive has arms. */
    private static final int ARMED = 3;
    /** So far from its edge there are still plants. */
    private static final int AROUND = 6;
    /** How many plants guard a hive of each age. */
    private static final int[] GUARDS = {3, 5, 8, 12};
    private static final List<Wave> WAVES = new ArrayList<>();

    private HiveGrowth() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> WAVES.removeIf(wave -> wave.level == level && !wave.run()));
    }

    static void stop() {
        WAVES.clear();
    }

    private static boolean mayEat(ServerLevel level) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    /** So many blocks of flesh and no more. */
    static int most(HiveHeart heart) {
        return (int) (Math.PI * heart.reach() * heart.reach() * 1.2);
    }

    // ------------------------------------------------------------ growing

    /** Everything that a hive of this age already has. */
    static void establish(ServerLevel level, HiveHeart heart) {
        if (!mayEat(level)) {
            return;
        }
        root(level, heart);
        List<BlockPos> edge = new ArrayList<>(heart.flesh);
        RandomSource random = level.getRandom();
        int wanted = (int) (most(heart) * 0.75);
        while (!edge.isEmpty() && heart.flesh.size() < wanted) {
            int i = random.nextInt(edge.size());
            BlockPos from = edge.get(i);
            boolean done = true;
            for (int[] step : STEPS) {
                BlockPos to = from.offset(step[0], step[1], step[2]);
                if (random.nextInt(3) == 0) {
                    done = false; // later, or it would be a perfect circle
                } else if (eat(level, heart, to)) {
                    edge.add(to);
                }
            }
            if (done || random.nextInt(4) == 0) {
                edge.set(i, edge.getLast());
                edge.removeLast();
            }
        }
        Creep.soak(level, heart.flesh, 80 + 120 * heart.age());
        raise(level, heart, Integer.MAX_VALUE);
        while (heart.knots.size() < heart.wantedKnots() && tie(level, heart)) {
            continue;
        }
        for (int i = 0; i < 6 + 5 * heart.age(); i++) {
            sprout(level, heart);
            reach(level, heart);
        }
        for (int i = 0; i < GUARDS[heart.age() - 1]; i++) {
            guard(level, heart);
        }
    }

    /** What one beat of the heart does. */
    static void grow(ServerLevel level, HiveHeart heart) {
        if (!mayEat(level)) {
            return;
        }
        RandomSource random = level.getRandom();
        if (heart.flesh.isEmpty()) {
            root(level, heart);
            return;
        }
        for (int i = 0; i < 2 + 2 * heart.age() && heart.flesh.size() < most(heart); i++) {
            spread(level, heart);
        }
        Creep.leak(level, heart.flesh, 6 + 6 * heart.age());
        raise(level, heart, 2);
        if (random.nextInt(9) == 0) {
            sprout(level, heart);
            reach(level, heart);
            guard(level, heart);
        }
        // the first ones grow at once, and one that was cut needs minutes to come back
        if (heart.knots.size() < heart.wantedKnots() && heart.getTarget() == null && (!heart.bound || random.nextInt(80) == 0)) {
            tie(level, heart);
        }
    }

    /** The ground below the heart, and whatever is in its way. */
    private static void root(ServerLevel level, HiveHeart heart) {
        BlockPos.betweenClosedStream(heart.getBoundingBox().deflate(0.1)).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && (state.is(HiveBlocks.EDIBLE) || state.is(BlockTags.LEAVES) || isPlant(level, pos, state))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), CLEAR);
            }
        });
        BlockPos foot = heart.blockPosition().below();
        int r = Mth.ceil(heart.getBbWidth() / 2);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int y = 0; y > -4; y--) { // it does not hang over a slope
                    BlockPos pos = foot.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    boolean edible = state.is(HiveBlocks.EDIBLE);
                    if (edible || state.canBeReplaced() || isPlant(level, pos, state)) {
                        level.setBlock(pos, HiveBlocks.HIVE_FLESH.defaultBlockState(), CLEAR);
                        heart.flesh.add(pos);
                    }
                    if (edible || !state.canBeReplaced()) {
                        break;
                    }
                }
            }
        }
    }

    /** Some block of flesh swallows one of its neighbours. */
    private static void spread(ServerLevel level, HiveHeart heart) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 24 && !heart.flesh.isEmpty(); i++) {
            int index = random.nextInt(heart.flesh.size());
            BlockPos from = heart.flesh.get(index);
            if (!level.isLoaded(from)) {
                continue;
            }
            if (!isBody(level.getBlockState(from))) { // somebody got rid of it
                heart.flesh.set(index, heart.flesh.getLast());
                heart.flesh.removeLast();
                continue;
            }
            int[] step = STEPS[random.nextInt(STEPS.length)];
            BlockPos to = from.offset(step[0], step[1], step[2]);
            if (eat(level, heart, to)) {
                if (random.nextInt(3) == 0) {
                    level.playSound(null, to, ModSounds.STRUGGLE, SoundSource.HOSTILE, 0.5F, 0.7F + random.nextFloat() * 0.3F);
                }
                return;
            }
        }
    }

    private static boolean isBody(BlockState state) {
        return state.is(HiveBlocks.HIVE_FLESH) || state.is(HiveBlocks.HIVE_BONE);
    }

    /** Never a circle: some parts reach farther than others. */
    private static boolean inReach(HiveHeart heart, BlockPos pos) {
        BlockPos center = heart.blockPosition();
        double x = pos.getX() - center.getX();
        double z = pos.getZ() - center.getZ();
        double angle = Math.atan2(z, x);
        double turn = (center.getX() * 31 + center.getZ() * 17) % 628 / 100.0;
        double limit = heart.reach() * (0.84 + 0.1 * Math.sin(3 * angle + turn) + 0.06 * Math.sin(7 * angle - 2 * turn));
        return x * x + z * z <= limit * limit && Math.abs(pos.getY() - center.getY()) <= 5 + heart.reach() / 3;
    }

    /** False if there is nothing to eat. */
    private static boolean eat(ServerLevel level, HiveHeart heart, BlockPos pos) {
        if (!inReach(heart, pos) || !level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        boolean leaves = state.is(BlockTags.LEAVES);
        if (!leaves && !state.is(HiveBlocks.EDIBLE) || !level.getFluidState(pos.above()).isEmpty() || !isOpen(level, pos)) {
            return false;
        }
        RandomSource random = level.getRandom();
        if (leaves && random.nextInt(4) != 0) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), CLEAR); // the crown withers
            return false;
        }
        BlockPos above = pos.above();
        BlockState plant = level.getBlockState(above);
        if (isPlant(level, above, plant)) { // before the ground goes, or it would break off and drop its seeds
            pluck(level, above, plant);
        }
        boolean trunk = state.is(BlockTags.LOGS) && state.hasProperty(RotatedPillarBlock.AXIS);
        level.setBlock(pos, trunk ? HiveBlocks.HIVE_BONE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)) : HiveBlocks.HIVE_FLESH.defaultBlockState(), CLEAR);
        heart.flesh.add(pos);
        dress(level, pos, random);
        return true;
    }

    /** Air, or something that nobody can stand on, on at least one side. */
    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (level.isLoaded(next) && level.getBlockState(next).getCollisionShape(level, next).isEmpty() && level.getFluidState(next).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Grass, flowers, snow, torches and films. */
    private static boolean isPlant(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.is(HiveBlocks.HIVE_TENDRIL) && state.getCollisionShape(level, pos).isEmpty();
    }

    /** Takes a plant away, both halves of a tall one. The hive leaves nothing behind. */
    private static void pluck(ServerLevel level, BlockPos pos, BlockState plant) {
        if (plant.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            BlockPos other = plant.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (level.getBlockState(other).is(plant.getBlock())) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), CLEAR);
            }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), CLEAR);
    }

    /** A film on everything around it, and what hangs down. */
    private static void dress(ServerLevel level, BlockPos pos, RandomSource random) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (random.nextInt(5) < 2) {
                film(level, next.above(), Direction.DOWN);
            }
            if (random.nextInt(5) < 2) {
                film(level, pos.above(), side);
            }
        }
        int room = 0;
        while (room < 4 && level.isEmptyBlock(pos.below(room + 1))) {
            room++;
        }
        if (room > 2 && random.nextInt(3) == 0) {
            hang(level, pos, 1 + random.nextInt(room - 1));
        }
    }

    private static void film(ServerLevel level, BlockPos pos, Direction on) {
        BlockState state = level.getBlockState(pos);
        BlockPos wall = pos.relative(on);
        BlockState behind = level.getBlockState(wall);
        boolean film = state.is(HiveBlocks.HIVE_SKIN);
        boolean grass = !film && isPlant(level, pos, state) && state.canBeReplaced();
        if ((film || grass || state.isAir()) && !HiveBlocks.isHive(behind) && MultifaceBlock.canAttachTo(level, on, wall, behind)) {
            if (grass) {
                pluck(level, pos, state);
            }
            level.setBlock(pos, (film ? state : HiveBlocks.HIVE_SKIN.defaultBlockState()).setValue(MultifaceBlock.getFaceProperty(on), true), CLEAR);
        }
    }

    private static void hang(ServerLevel level, BlockPos from, int length) {
        for (int i = 1; i <= length; i++) {
            level.setBlock(from.below(i), HiveBlocks.HIVE_TENDRIL.defaultBlockState().setValue(HiveTendrilBlock.END, i == length), CLEAR);
        }
    }

    // ------------------------------------------------------------ what grows on it

    /** A block of flesh with room above it, at some distance from the heart (as shares of its reach). */
    private static @Nullable BlockPos bed(ServerLevel level, HiveHeart heart, double nearest, double farthest) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 30 && !heart.flesh.isEmpty(); i++) {
            BlockPos pos = heart.flesh.get(random.nextInt(heart.flesh.size()));
            double distance = Math.sqrt(Mth.square(pos.getX() + 0.5 - heart.getX()) + Mth.square(pos.getZ() + 0.5 - heart.getZ()));
            if (distance >= Math.max(nearest * heart.reach(), heart.getBbWidth() / 2 + 1.8) && distance <= farthest * heart.reach() && level.isLoaded(pos)
                    && level.getBlockState(pos).is(HiveBlocks.HIVE_FLESH) && isFree(level, pos.above()) && isFree(level, pos.above(2))) {
                return pos.above();
            }
        }
        return null;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(HiveBlocks.HIVE_SKIN);
    }

    private static void sprout(ServerLevel level, HiveHeart heart) {
        BlockPos pos = bed(level, heart, 0, 1);
        if (pos == null) {
            return;
        }
        int sacs = 0;
        int eggs = 0;
        for (BlockPos flesh : heart.flesh) {
            if (level.isLoaded(flesh)) {
                BlockState state = level.getBlockState(flesh.above());
                sacs += state.is(HiveBlocks.HIVE_SAC) ? 1 : 0;
                eggs += state.is(ModBlocks.PARASITE_EGG) ? 1 : 0;
            }
        }
        if (sacs < 2 + 2 * heart.age()) {
            level.setBlock(pos, HiveBlocks.HIVE_SAC.defaultBlockState().setValue(HiveSacBlock.FULL, level.getRandom().nextInt(3) > 0), CLEAR);
        } else if (eggs < 1 + heart.age()) {
            level.setBlock(pos, ModBlocks.PARASITE_EGG.defaultBlockState(), CLEAR);
        }
    }

    /** An old hive reaches for those who walk on it. */
    private static void reach(ServerLevel level, HiveHeart heart) {
        if (heart.age() < ARMED || level.getRandom().nextInt(4) != 0 || arms(level, heart).size() >= 2 * (heart.age() - ARMED + 1)) {
            return;
        }
        BlockPos pos = bed(level, heart, 0.35, 0.9);
        Brood arm = pos == null || !arms(level, heart).stream().allMatch(other -> other.blockPosition().distSqr(pos) > 36) ? null : Hunts.brood(level, BroodKind.TENDRIL, pos);
        if (arm != null) {
            arm.bury(true);
            arm.setPersistenceRequired();
        }
    }

    static List<Brood> arms(ServerLevel level, HiveHeart heart) {
        return rooted(level, heart, 4, kind -> kind == BroodKind.TENDRIL);
    }

    private static List<Brood> rooted(ServerLevel level, HiveHeart heart, int beyond, Predicate<BroodKind> which) {
        return level.getEntitiesOfClass(Brood.class, heart.getBoundingBox().inflate(heart.reach() + beyond, 12, heart.reach() + beyond), brood -> which.test(brood.kind()) && brood.isAlive());
    }

    /** What grows round it has eyes and teeth, on its own flesh and on the infected ground next to it. */
    private static void guard(ServerLevel level, HiveHeart heart) {
        List<Brood> plants = rooted(level, heart, AROUND + 2, BroodKind::isPlant);
        RandomSource random = level.getRandom();
        for (int i = 0; i < 16 && plants.size() < GUARDS[heart.age() - 1]; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), 0.7 * heart.reach(), heart.reach() + AROUND);
            BlockPos place = heart.blockPosition().offset(Mth.floor(Math.cos(angle) * distance), 0, Mth.floor(Math.sin(angle) * distance));
            if (!level.isLoaded(place)) {
                continue;
            }
            BlockPos pos = place.atY(ground(level, place));
            BlockState there = level.getBlockState(pos);
            if (!isBody(level.getBlockState(pos.below())) && Taint.stage(level, pos.below()) == 0 || !isFree(level, pos) && !isPlant(level, pos, there) || !isFree(level, pos.above()) && !isPlant(level, pos.above(), level.getBlockState(pos.above()))
                    || plants.stream().anyMatch(other -> other.blockPosition().distSqr(pos) < 20)) {
                continue;
            }
            BroodKind rarest = Stream.of(BroodKind.values()).filter(BroodKind::isPlant).min(Comparator.comparingLong(kind -> plants.stream().filter(plant -> plant.kind() == kind).count())).orElseThrow();
            Brood plant = Hunts.brood(level, rarest, pos);
            if (plant != null) {
                pluck(level, pos, there);
                plant.bury(true);
                plant.setPersistenceRequired();
                return;
            }
        }
    }

    /** A new nerve reaches out, as far from the other knots as it can. False if there is no place for it. */
    private static boolean tie(ServerLevel level, HiveHeart heart) {
        BlockPos best = null;
        double apart = Mth.square(heart.reach() * 0.3);
        for (int i = 0; i < 8; i++) {
            BlockPos pos = bed(level, heart, 0.5, 0.9);
            if (pos != null) {
                double next = heart.knots.stream().mapToDouble(knot -> knot.distSqr(pos)).min().orElse(1.0E6);
                if (next > apart) {
                    apart = next;
                    best = pos;
                }
            }
        }
        if (best == null) {
            return false;
        }
        level.setBlock(best, HiveBlocks.HIVE_KNOT.defaultBlockState(), CLEAR);
        heart.knots.add(best);
        heart.bound |= heart.knots.size() >= heart.wantedKnots();
        return true;
    }

    // ------------------------------------------------------------ ribs

    private record Bone(BlockPos pos, Direction.Axis axis, int size) {
    }

    /** Ribs that stand round the heart and bend over it. Every age adds a larger ring. */
    private static List<Bone> ribs(ServerLevel level, HiveHeart heart) {
        List<Bone> bones = new ArrayList<>();
        BlockPos center = heart.blockPosition();
        double turn = (center.getX() * 13 + center.getZ() * 7) % 628 / 100.0;
        for (int age = 2; age <= heart.age(); age++) {
            int count = 2 * age;
            double reach = switch (age) {
                case 2 -> 7;
                case 3 -> 12;
                default -> 17;
            };
            double top = 3.2 + 2.6 * age;
            for (int k = 0; k < count; k++) {
                double angle = turn + age + Mth.TWO_PI * k / count + 0.25 * Math.sin(k * 5.1 + turn);
                double tall = top * (0.85 + 0.3 * Math.abs(Math.sin(k * 2.7 + age)));
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                int ground = ground(level, center.offset(Mth.floor(cos * reach), 0, Mth.floor(sin * reach)));
                BlockPos last = null;
                int steps = (int) (reach + tall) * 2;
                for (int i = 0; i <= steps; i++) {
                    double t = (double) i / steps;
                    double r = reach * (1.04 + 0.12 * Math.sin(t * Math.PI) - 0.7 * t * t);
                    double y = tall * Math.sin(t * Math.PI * 0.52) - 1;
                    BlockPos pos = new BlockPos(Mth.floor(heart.getX() + cos * r), ground + Mth.floor(y), Mth.floor(heart.getZ() + sin * r));
                    if (pos.equals(last)) {
                        continue;
                    }
                    int size = t > 0.68 ? 0 : t < 0.4 && age > 2 ? 2 : 1;
                    if (last == null) {
                        bones.add(new Bone(pos, Direction.Axis.Y, size));
                    } else { // one side at a time, so that every piece touches the next: up first, and down last
                        BlockPos at = last;
                        while (!at.equals(pos)) {
                            Direction way = pos.getY() > at.getY() ? Direction.UP : pos.getX() != at.getX() ? pos.getX() > at.getX() ? Direction.EAST : Direction.WEST
                                    : pos.getZ() != at.getZ() ? pos.getZ() > at.getZ() ? Direction.SOUTH : Direction.NORTH : Direction.DOWN;
                            at = at.relative(way);
                            bones.add(new Bone(at, way.getAxis(), size));
                        }
                    }
                    last = pos;
                }
            }
        }
        return bones;
    }

    /** The first free block above the ground near this height. */
    private static int ground(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.above(6).mutable();
        for (int i = 0; i < 16; i++, at.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(at);
            if (!state.is(HiveBlocks.HIVE_BONE) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && state.isFaceSturdy(level, at, Direction.UP)) {
                return at.getY() + 1;
            }
        }
        return pos.getY();
    }

    private static void raise(ServerLevel level, HiveHeart heart, int amount) {
        if (heart.age() < 2) {
            return;
        }
        List<Bone> bones = ribs(level, heart);
        for (int i = 0; i < amount && heart.built < bones.size(); i++) {
            Bone bone = bones.get(heart.built++);
            BlockState state = level.isLoaded(bone.pos) ? level.getBlockState(bone.pos) : Blocks.BEDROCK.defaultBlockState();
            if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(HiveBlocks.EDIBLE) || isPlant(level, bone.pos, state)) {
                pluck(level, bone.pos, state);
                level.setBlock(bone.pos, HiveBlocks.HIVE_BONE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bone.axis).setValue(HiveBoneBlock.SIZE, bone.size), CLEAR);
                if (bone.axis != Direction.Axis.Y && level.getRandom().nextInt(3) == 0 && level.isEmptyBlock(bone.pos.below()) && level.isEmptyBlock(bone.pos.below(2))) {
                    hang(level, bone.pos, 1 + level.getRandom().nextInt(2));
                }
            }
        }
    }

    // ------------------------------------------------------------ alarm and death

    /** The wombs nearest to a place open. */
    static void openSacs(ServerLevel level, HiveHeart heart, BlockPos near, int amount) {
        heart.flesh.stream().map(BlockPos::above).filter(pos -> level.isLoaded(pos) && level.getBlockState(pos).is(HiveBlocks.HIVE_SAC) && level.getBlockState(pos).getValue(HiveSacBlock.FULL))
                .sorted(Comparator.comparingDouble(pos -> pos.distSqr(near))).limit(amount).toList()
                .forEach(pos -> HiveSacBlock.open(level, pos, level.getBlockState(pos), heart.getTarget()));
    }

    static void wither(ServerLevel level, HiveHeart heart) {
        if (!heart.flesh.isEmpty()) {
            WAVES.add(new Wave(level, heart));
            Creep.heal(level, heart.blockPosition(), heart.reach() + 12);
            rooted(level, heart, AROUND + 2, kind -> kind.body == BroodKind.Body.STANDS).forEach(each -> each.kill(level));
        }
    }

    private static void rot(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(HiveBlocks.HIVE_FLESH)) {
            HiveBlocks.dry(level, pos, state);
            if (level.getRandom().nextInt(6) == 0) {
                level.sendParticles(Infection.crumbs(), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.04);
            }
        }
        for (Direction side : Direction.values()) {
            for (int up = 0; up < (side.getAxis().isHorizontal() ? 2 : 1); up++) {
                BlockPos next = pos.relative(side).above(up);
                BlockState beside = level.getBlockState(next);
                if (beside.is(HiveBlocks.HIVE_SKIN)) {
                    level.setBlock(next, Blocks.AIR.defaultBlockState(), CLEAR);
                } else if (side != Direction.UP && beside.is(HiveBlocks.HIVE_TENDRIL) || side == Direction.UP && (HiveBlocks.isHive(beside) && !beside.is(HiveBlocks.HIVE_FLESH) || beside.is(ModBlocks.PARASITE_EGG))) {
                    level.destroyBlock(next, false);
                }
            }
        }
    }
}
