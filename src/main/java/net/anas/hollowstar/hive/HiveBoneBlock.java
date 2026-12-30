package net.anas.hollowstar.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A round piece of a rib. The foot of a rib is thick and its tip thin. */
public class HiveBoneBlock extends RotatedPillarBlock {
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 2);
    /** Half of the width. The thickest ones look wider than a block, but nobody bumps into the part outside of it. */
    private static final double[] RADIUS = {4.5, 7, 8};
    private static final VoxelShape[][] SHAPES = new VoxelShape[3][3];

    static {
        for (Direction.Axis axis : Direction.Axis.values()) {
            for (int size = 0; size < 3; size++) {
                double a = 8 - RADIUS[size];
                double b = 8 + RADIUS[size];
                SHAPES[axis.ordinal()][size] = switch (axis) {
                    case X -> Block.box(0, a, a, 16, b, b);
                    case Y -> Block.box(a, 0, a, b, 16, b);
                    case Z -> Block.box(a, a, 0, b, b, 16);
                };
            }
        }
    }

    public HiveBoneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(SIZE, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SIZE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AXIS).ordinal()][state.getValue(SIZE)];
    }
}
