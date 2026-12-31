package net.anas.hollowstar.mixin;

import net.anas.hollowstar.food.Rot;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StonecutterMenu.class)
abstract class StonecutterMenuMixin {
    @Shadow
    @Final
    private Slot inputSlot;
    @Shadow
    @Final
    private Slot resultSlot;
    @Shadow
    @Final
    private DataSlot selectedRecipeIndex;

    @Shadow
    private void setupResultSlot(int index) {
        throw new AssertionError();
    }

    /** Half a stone is not better than a whole one. */
    @Inject(method = "setupResultSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/StonecutterMenu;broadcastChanges()V"))
    private void hollowstar$cut(int index, CallbackInfo ci) {
        if (Rot.is(this.inputSlot.getItem())) {
            Rot.infected(this.resultSlot.getItem());
        }
    }

    /** An infected stone instead of a healthy one is the same to the game. */
    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void hollowstar$swapped(Container container, CallbackInfo ci) {
        if (this.resultSlot.hasItem() && Rot.is(this.resultSlot.getItem()) != Rot.is(this.inputSlot.getItem())) {
            this.setupResultSlot(this.selectedRecipeIndex.get());
        }
    }
}
