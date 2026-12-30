package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.client.Sculpt;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game turns a body right round in one tick when it sets off, and long limbs become a blur. The further they reach, the slower they turn. */
@Mixin(Mob.class)
abstract class MobMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void hollowstar$turn(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (self.level().isClientSide() && Infection.isParasite(self)) {
            self.yBodyRot = Mth.approachDegrees(self.yBodyRotO, self.yBodyRot, Infection.TURN * Sculpt.ease(self));
            self.yHeadRot = Mth.rotateIfNecessary(self.yHeadRot, self.yBodyRot, self.getMaxHeadYRot());
        }
    }
}
