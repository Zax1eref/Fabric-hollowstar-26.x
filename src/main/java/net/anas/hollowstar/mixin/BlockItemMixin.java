package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    /** What is planted comes up again, and so does what is in it. */
    @WrapMethod(method = "place")
    private InteractionResult hollowstar$plant(BlockPlaceContext context, Operation<InteractionResult> original) {
        boolean rotten = Rot.is(context.getItemInHand());
        boolean food = context.getItemInHand().is(Rot.CAN_ROT);
        BlockPos pos = context.getClickedPos().immutable();
        InteractionResult result = original.call(context);
        if (rotten && result.consumesAction() && context.getLevel() instanceof ServerLevel level) {
            BlockState state = level.getBlockState(pos);
            Taint.set(level, pos, !Taint.canTake(state) ? 0 : food ? 2 : Taint.WHOLE);
            BlockPos half = state.getBlock() instanceof AbstractBedBlock ? pos.relative(AbstractBedBlock.getConnectedDirection(state)) : state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ? pos.above() : pos;
            if (!half.equals(pos) && level.getBlockState(half).is(state.getBlock())) {
                Taint.set(level, half, food ? 2 : Taint.WHOLE);
            }
        }
        return result;
    }
}
