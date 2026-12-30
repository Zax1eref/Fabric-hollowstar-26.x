package net.anas.hollowstar.hive;

import net.anas.hollowstar.infection.Infection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hangs from the roof of a hive and holds on to whoever walks into it. */
public class HiveTendrilBlock extends Block {
    public static final BooleanProperty END = BooleanProperty.create("end");
    private static final VoxelShape SHAPE = Block.column(8, 0, 16);
    private static final VoxelShape TIP = Block.column(8, 3, 16);
    private static final Vec3 STICKY = new Vec3(0.6, 0.85, 0.6);

    public HiveTendrilBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(END, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(END);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(END) ? TIP : SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(END, !context.getLevel().getBlockState(context.getClickedPos().below()).is(this));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
        return side == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : side == Direction.DOWN ? state.setValue(END, !neighbourState.is(this)) : state;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (entity instanceof LivingEntity && !Infection.isParasite(entity)) {
            entity.makeStuckInBlock(state, STICKY);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!Hives.isFed(level, pos)) {
            level.destroyBlock(pos, false);
        }
    }
}
