package net.anas.hollowstar.mixin;

import net.anas.hollowstar.infection.Infection;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(MoveControl.class)
abstract class MoveControlMixin {
    @Shadow
    @Final
    protected Mob mob;

    /** All but the first one, which steps aside while it shoots. The others walk to a place and jump up on the way. */
    @ModifyArg(method = "tick", require = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;setSpeed(F)V"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;setSpeed(F)V", ordinal = 1)))
    private float hollowstar$run(float speed) {
        return Infection.hurry(this.mob, speed);
    }
}
