package net.anas.hollowstar.entity;

import net.anas.hollowstar.meteor.Crater;
import net.anas.hollowstar.meteor.Meteors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A burning rock on its way down. It flies in a straight line, so both sides move it on their own. */
public class Meteor extends Entity {
    public static final double SPEED = 1.7;
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(Meteor.class, EntityDataSerializers.INT);

    private int eggs;
    private int larvae;

    public Meteor(EntityType<? extends Meteor> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setDeltaMovement(0, -SPEED, 0);
        this.load(1, 3, 2);
    }

    /** @param size 1 to 3 */
    public void load(int size, int eggs, int larvae) {
        this.entityData.set(SIZE, Mth.clamp(size, 1, 3));
        this.eggs = eggs;
        this.larvae = larvae;
    }

    public int size() {
        return this.entityData.get(SIZE);
    }

    /** Radius of the rock in blocks. */
    public static float radius(int size) {
        return 0.9F + 0.6F * size;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(SIZE, 1);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = this.position();
        Vec3 way = this.getDeltaMovement();
        if (this.level() instanceof ServerLevel level) {
            BlockPos ground = firstGround(level, from, from.add(way));
            if (ground != null) {
                this.discard();
                Crater.strike(level, this, ground, this.size(), this.eggs, this.larvae);
                Meteors.announceImpact(level, ground);
                return;
            }
            if (from.y < level.getMinY() - 16) {
                this.discard();
                return;
            }
        } else {
            this.trail(from, way);
        }
        this.setPos(from.add(way));
    }

    /** The first block on the way that stops a meteor. Trees do not. */
    public static BlockPos firstGround(Level level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        int steps = Math.max(1, Mth.ceil(way.length() * 2));
        BlockPos last = null;
        for (int i = 1; i <= steps; i++) {
            BlockPos pos = BlockPos.containing(from.add(way.scale((double) i / steps)));
            if (!pos.equals(last) && level.isInsideBuildHeight(pos.getY()) && level.isLoaded(pos) && isGround(level, pos)) {
                return pos;
            }
            last = pos;
        }
        return null;
    }

    public static boolean isGround(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && !state.getCollisionShape(level, pos).isEmpty();
    }

    private void trail(Vec3 from, Vec3 way) {
        float radius = radius(this.size());
        for (int i = 0; i < 3 + this.size() * 2; i++) {
            Vec3 at = from.add(way.scale(this.random.nextDouble())).add(this.offset(radius), this.offset(radius), this.offset(radius));
            this.level().addAlwaysVisibleParticle(this.random.nextInt(3) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.LARGE_SMOKE, true,
                    at.x, at.y, at.z, 0, 0.02, 0);
            this.level().addAlwaysVisibleParticle(ParticleTypes.FLAME, true, at.x, at.y, at.z, this.offset(0.06), 0.02, this.offset(0.06));
        }
        if (this.random.nextInt(2) == 0) {
            this.level().addAlwaysVisibleParticle(ParticleTypes.LAVA, true, from.x, from.y, from.z, 0, 0, 0);
        }
    }

    private double offset(double most) {
        return (this.random.nextDouble() * 2 - 1) * most;
    }

    /** It lights up the sky, so distance does not hide it. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.load(input.getIntOr("Size", 1), input.getIntOr("Eggs", 3), input.getIntOr("Larvae", 2));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Size", this.size());
        output.putInt("Eggs", this.eggs);
        output.putInt("Larvae", this.larvae);
    }
}
