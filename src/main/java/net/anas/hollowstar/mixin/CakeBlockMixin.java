package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CakeBlock.class)
abstract class CakeBlockMixin {
    @WrapMethod(method = "eat")
    private static InteractionResult hollowstar$slice(LevelAccessor level, BlockPos pos, BlockState state, Player player, Operation<InteractionResult> original) {
        boolean taken = level instanceof ServerLevel server && Taint.stage(server, pos) > 0;
        InteractionResult result = original.call(level, pos, state, player);
        if (taken && result.consumesAction()) {
            Rot.slice((ServerLevel) level, player);
        }
        return result;
    }
}
