package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.infection.Infection;
import net.minecraft.client.renderer.entity.PufferfishRenderer;
import net.minecraft.client.renderer.entity.state.PufferfishRenderState;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What grows on it only fits the small body. */
@Mixin(PufferfishRenderer.class)
abstract class PufferfishRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/fish/Pufferfish;Lnet/minecraft/client/renderer/entity/state/PufferfishRenderState;F)V", at = @At("TAIL"))
    private void hollowstar$small(Pufferfish fish, PufferfishRenderState state, float partialTick, CallbackInfo ci) {
        if (Infection.stage(fish) > 0) {
            state.puffState = 0;
        }
    }
}
