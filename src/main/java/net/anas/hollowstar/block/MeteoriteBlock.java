package net.anas.hollowstar.block;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Rock that arrives glowing and cools down over the next minutes, faster in rain or beside water. */
public class MeteoriteBlock extends Block {
    public static final int HOTTEST = 3;
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, HOTTEST);

    private final int slowness;

    /** @param slowness how many random ticks (a bit more than a minute each) one step of cooling takes on average */
    public MeteoriteBlock(int slowness, Properties properties) {
        super(properties.randomTicks());
        this.slowness = slowness;
        this.registerDefaultState(this.stateDefinition.any().setValue(HEAT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEAT);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HEAT) > 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean wet = isWet(level, pos);
        if (!wet && random.nextInt(this.slowness) != 0) {
            return;
        }
        level.setBlock(pos, state.setValue(HEAT, state.getValue(HEAT) - 1), UPDATE_CLIENTS);
        if (wet) {
            level.playSound(null, pos, ModSounds.SIZZLE, SoundSource.BLOCKS, 0.6F, 0.8F + random.nextFloat() * 0.3F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0.01);
        }
    }

    private static boolean isWet(ServerLevel level, BlockPos pos) {
        if (level.isRainingAt(pos.above())) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Parasites fell to earth on this and do not mind the heat. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (state.getValue(HEAT) > 1 && !entity.isSteppingCarefully() && entity instanceof LivingEntity && !Infection.isParasite(entity)) {
            entity.hurt(level.damageSources().hotFloor(), state.getValue(HEAT) - 1);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int heat = state.getValue(HEAT);
        if (heat > 0 && random.nextInt(12 / heat) == 0 && level.getBlockState(pos.above()).isAir()) {
            double x = pos.getX() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(random.nextInt(8) == 0 && heat > 1 ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE, x, pos.getY() + 1.05, z, 0, 0.02, 0);
            if (random.nextInt(24) == 0) {
                level.playLocalSound(x, pos.getY() + 1, z, ModSounds.SIZZLE, SoundSource.BLOCKS, 0.3F, 0.7F + random.nextFloat() * 0.3F, false);
            }
        }
    }
}
