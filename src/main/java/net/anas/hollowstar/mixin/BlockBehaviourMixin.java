package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.ore.Harvest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(BlockBehaviour.class)
abstract class BlockBehaviourMixin {
    /** What grew in a block is also in everything that comes out of it. */
    @ModifyReturnValue(method = "getDrops", at = @At("RETURN"))
    private List<ItemStack> hollowstar$harvest(List<ItemStack> drops, BlockState state, LootParams.Builder how) {
        return Harvest.of(state, how, drops);
    }
}
