package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.infection.Infection;
import net.minecraft.client.renderer.entity.TropicalFishRenderer;
import net.minecraft.client.renderer.entity.state.TropicalFishRenderState;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What grows on it only fits the small kind of fish. */
@Mixin(TropicalFishRenderer.class)
abstract class TropicalFishRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/fish/TropicalFish;Lnet/minecraft/client/renderer/entity/state/TropicalFishRenderState;F)V", at = @At("TAIL"))
    private void hollowstar$small(TropicalFish fish, TropicalFishRenderState state, float partialTick, CallbackInfo ci) {
        if (Infection.stage(fish) > 0) {
            state.pattern = TropicalFish.Pattern.byId(TropicalFish.Base.SMALL.ordinal() | state.pattern.getPackedId() & 0xFF00);
        }
    }
}
