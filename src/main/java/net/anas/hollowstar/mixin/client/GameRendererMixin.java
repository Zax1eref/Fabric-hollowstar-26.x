package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.client.SickSight;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Shadow
    @Final
    private List<Identifier> requestedPostEffects;

    /** Blurs the world for infected players, but never the menus. */
    @Inject(method = "update", at = @At("TAIL"))
    private void hollowstar$sickSight(DeltaTracker delta, CallbackInfo ci) {
        Identifier blur = SickSight.blur(delta.getGameTimeDeltaPartialTick(false));
        if (blur != null) {
            this.requestedPostEffects.add(blur);
        }
    }
}
