package net.anas.hollowstar.mixin;

import net.anas.hollowstar.food.Rot;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void hollowstar$lies(CallbackInfo ci) {
        Rot.lying((ItemEntity) (Object) this);
    }
}
