package net.anas.hollowstar.mixin;

import net.anas.hollowstar.ore.Harvest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Block.class)
abstract class BlockMixin {
    /** Berries and everything else that somebody takes from a block without breaking it. */
    @ModifyVariable(method = {"popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
            "popResourceFromFace(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/item/ItemStack;)V"}, at = @At("HEAD"), argsOnly = true)
    private static ItemStack hollowstar$picked(ItemStack drop, Level level, BlockPos pos) {
        return level instanceof ServerLevel server ? Harvest.picked(server, pos, drop) : drop;
    }
}
