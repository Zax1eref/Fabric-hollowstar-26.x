package net.anas.hollowstar.infection;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.BiPredicate;

/** Stage 3 climbs and breaks wood and glass. Stage 4 also breaks stone and heals by itself. When the villages fall even the smaller ones break doors. */
public final class StagePowers {
    /** Deepslate is 3 and a block of iron is 5. */
    private static final float HARDEST = 4.5F;
    private static final int TICKS_PER_BLOCK = 12;
    /** A door holds this many blows on average. */
    private static final int DOOR_HOLDS = 7;

    private StagePowers() {
    }

    static void tick(ServerLevel level, Mob mob, int stage, @Nullable LivingEntity target) {
        if (stage >= 4 && mob.tickCount % 40 == 0 && !mob.isOnFire() && mob.getHealth() < mob.getMaxHealth()) {
            mob.heal(1 + mob.getMaxHealth() * 0.01F);
        }
        if (target != null) {
            reach(level, mob, stage, target);
        }
    }

    /** For hunters whose target only their goal knows. */
    public static void chase(ServerLevel level, Mob mob, LivingEntity target) {
        if (mob.getTarget() == null) {
            reach(level, mob, Infection.stage(mob), target);
        }
    }

    private static void reach(ServerLevel level, Mob mob, int stage, LivingEntity target) {
        if (target.isAlive()) {
            knock(level, mob, stage, target.position());
            if (stage >= 3 && pushes(mob)) {
                push(level, mob, stage, target);
            }
        }
    }

    /** On the way to somebody it has not seen yet, or too small to break more than a door. */
    public static void breakThrough(ServerLevel level, Mob mob, int stage, Vec3 goal) {
        knock(level, mob, stage, goal);
        if (stage >= 3 && pushes(mob)) {
            push(level, mob, stage, goal);
        }
    }

    /** Whether it is made for walls at all. A vex goes right through them. */
    private static boolean pushes(Mob mob) {
        return !(mob instanceof Vex) && (!(mob instanceof Brood brood) || brood.kind().breaksWalls());
    }

    /** From the third stage on doors are no obstacle, and after the fall of the villages for none of them. Only larvae and faces are too small. */
    public static boolean breaksDoors(Mob mob) {
        return mob.level() instanceof ServerLevel level && !Infection.isLarva(mob) && !(mob instanceof Brood brood && brood.kind() == BroodKind.HUGGER) && level.getGameRules().get(GameRules.MOB_GRIEFING)
                && (Infection.stage(mob) >= 3 || Outbreak.phase(level).reached(Phase.FALLEN_VILLAGES));
    }

    private static void knock(ServerLevel level, Mob mob, int stage, Vec3 goal) {
        if (!mob.horizontalCollision || mob.tickCount % TICKS_PER_BLOCK != 0 || !breaksDoors(mob)) {
            return;
        }
        BlockPos door = doorAhead(level, mob, goal);
        if (door != null) {
            boolean gives = stage >= 3 || mob.getRandom().nextInt(DOOR_HOLDS) == 0;
            level.playSound(null, door, ModSounds.DOOR, SoundSource.HOSTILE, 1, gives ? 0.75F : 0.95F + mob.getRandom().nextFloat() * 0.15F);
            if (gives) {
                level.destroyBlock(door, true, mob);
            }
        }
    }

    /** The door on its path, which is not always on the straight line to its goal. */
    private static @Nullable BlockPos doorAhead(ServerLevel level, Mob mob, Vec3 goal) {
        Path path = mob.getNavigation().getPath();
        for (int i = path == null ? 0 : path.getNextNodeIndex(); path != null && i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 2); i++) {
            BlockPos step = path.getNodePos(i);
            if (isDoor(level.getBlockState(step), step) && step.closerToCenterThan(mob.position().add(0, 0.5, 0), 1.2 + mob.getBbWidth())) {
                return step;
            }
        }
        return inTheWay(level, mob, goal, StagePowers::isDoor);
    }

    private static boolean isDoor(BlockState state, BlockPos pos) {
        return state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WOODEN_TRAPDOORS);
    }

    /** Over the obstacle or through it. */
    private static void push(ServerLevel level, Mob mob, int stage, LivingEntity target) {
        if (!mob.getBoundingBox().inflate(1).intersects(target.getBoundingBox())) {
            push(level, mob, stage, target.position());
        }
    }

    private static void push(ServerLevel level, Mob mob, int stage, Vec3 target) {
        boolean stuck = mob.horizontalCollision || mob.getNavigation().isDone();
        if (!stuck || mob.isNoAi()) {
            return;
        }
        if (mob.horizontalCollision && target.y > mob.getY() + 0.8) {
            Vec3 speed = mob.getDeltaMovement();
            mob.setDeltaMovement(speed.x, Math.max(speed.y, 0.2), speed.z);
        }
        if (mob.tickCount % TICKS_PER_BLOCK == 0 && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            BlockPos block = inTheWay(level, mob, target, (state, pos) -> breaks(level, state, pos, stage));
            if (block != null) {
                level.destroyBlock(block, true, mob);
            }
        }
    }

    /** Runs right through everything that its stage can break. */
    public static void smash(ServerLevel level, Mob mob, int stage, Vec3 way) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        AABB body = mob.getBoundingBox();
        AABB front = new AABB(body.minX, body.minY + 0.1, body.minZ, body.maxX, Math.min(body.maxY, body.minY + 4), body.maxZ).deflate(0.05, 0, 0.05).expandTowards(way.x * 1.2, 0, way.z * 1.2);
        for (BlockPos pos : BlockPos.betweenClosed(front)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && breaks(level, state, pos, stage) && !state.getCollisionShape(level, pos).isEmpty()) {
                level.destroyBlock(pos, true, mob);
            }
        }
    }

    private static @Nullable BlockPos inTheWay(ServerLevel level, Mob mob, Vec3 target, BiPredicate<BlockState, BlockPos> gives) {
        Vec3 way = target.subtract(mob.position());
        Direction ahead = Direction.getApproximateNearest(way.x, 0, way.z);
        double floor = target.y < mob.getY() - 1 ? -0.9 : 0.1; // dig down only when the prey is below
        AABB body = mob.getBoundingBox();
        AABB front = new AABB(body.minX + 0.1, body.minY + floor, body.minZ + 0.1, body.maxX - 0.1, body.maxY - 0.05, body.maxZ - 0.1)
                .expandTowards(ahead.getStepX() * 0.9, 0, ahead.getStepZ() * 0.9);
        for (BlockPos pos : BlockPos.betweenClosed(front)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && gives.test(state, pos) && !state.getCollisionShape(level, pos).isEmpty()) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** What gives way to something that is too large to look for a way round it. The ground itself it walks over. */
    public static boolean givesWay(ServerLevel level, BlockState state, BlockPos pos) {
        return !state.is(ModTags.HOLDS_APEX) && !HiveBlocks.isHive(state) && (breaks(level, state, pos, Infection.MAX_STAGE) || state.getCollisionShape(level, pos).isEmpty() && !state.liquid() && state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity());
    }

    /** Chests and other blocks with contents are spared, so nobody loses a storage room to a horde. */
    private static boolean breaks(ServerLevel level, BlockState state, BlockPos pos, int stage) {
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && !state.hasBlockEntity() && (state.is(ModTags.BROKEN_BY_HUNTERS) || stage >= 4 && hardness <= HARDEST);
    }
}
