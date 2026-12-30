package net.anas.hollowstar.mixin;

import net.anas.hollowstar.food.Rot;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownEgg.class)
abstract class ThrownEggMixin {
    /** What comes out of an infected egg is no chick. */
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void hollowstar$hatch(HitResult hit, CallbackInfo ci) {
        ThrownEgg egg = (ThrownEgg) (Object) this;
        if (Rot.is(egg.getItem())) {
            Rot.crack(egg);
            ci.cancel();
        }
    }
}
