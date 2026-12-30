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
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    /** What is planted comes up again, and so does what is in it. */
    @WrapMethod(method = "place")
    private InteractionResult hollowstar$plant(BlockPlaceContext context, Operation<InteractionResult> original) {
        boolean rotten = Rot.is(context.getItemInHand());
        BlockPos pos = context.getClickedPos().immutable();
        InteractionResult result = original.call(context);
        if (rotten && result.consumesAction() && context.getLevel() instanceof ServerLevel level) {
            Taint.set(level, pos, Taint.canTake(level.getBlockState(pos)) ? 2 : 0);
        }
        return result;
    }
}
