package net.anas.hollowstar.mixin;

import net.anas.hollowstar.outbreak.Mood;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class EnvironmentAttributeSystemBuilderMixin {
    /** After the time of day and the weather, so that nothing brightens the sky up again. */
    @Inject(method = "addDefaultLayers", at = @At("RETURN"))
    private void hollowstar$mood(Level level, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir) {
        Mood.addLayers((EnvironmentAttributeSystem.Builder) (Object) this, level);
    }
}
