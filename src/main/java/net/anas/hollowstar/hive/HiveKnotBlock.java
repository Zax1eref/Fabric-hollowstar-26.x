package net.anas.hollowstar.hive;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where a nerve of the heart ends. It looks at whoever comes close, and the heart cannot die while it lives. */
public class HiveKnotBlock extends Block {
    public static final BooleanProperty AWAKE = BooleanProperty.create("awake");
    private static final VoxelShape SHAPE = Block.column(14, 0, 14);
    private static final int CHECK = 10;
    private static final double SIGHT = 11;

    public HiveKnotBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AWAKE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, CHECK);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, CHECK);
        boolean seen = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SIGHT, true) != null;
        if (seen != state.getValue(AWAKE)) {
            level.setBlock(pos, state.setValue(AWAKE, seen), UPDATE_CLIENTS);
            level.playSound(null, pos, seen ? ModSounds.KNOT_WAKE : ModSounds.STRUGGLE, SoundSource.HOSTILE, 1, 0.9F + random.nextFloat() * 0.2F);
        } else if (!seen && random.nextInt(60) == 0 && !Hives.isFed(level, pos)) {
            level.destroyBlock(pos, false);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        if (!level.getBlockState(pos).is(this)) {
            level.playSound(null, pos, ModSounds.KNOT_BREAK, SoundSource.HOSTILE, 1.5F, 1);
            level.sendParticles(ModParticles.BLOOD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 60, 0.3, 0.4, 0.3, 0.2);
            level.sendParticles(Infection.crumbs(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.1);
        }
    }
}
