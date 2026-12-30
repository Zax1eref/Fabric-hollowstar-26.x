package net.anas.hollowstar.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.client.InfectedLayer;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The jelly around a slime. */
@Mixin(SlimeOuterLayer.class)
abstract class SlimeOuterLayerMixin {
    @Shadow
    @Final
    private SlimeModel model;

    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SlimeRenderState;FF)V", at = @At("TAIL"))
    private void hollowstar$infect(PoseStack pose, SubmitNodeCollector collector, int light, SlimeRenderState state, float yRot, float xRot, CallbackInfo ci) {
        InfectedLayer.submitSkin(this.model, SlimeRenderer.SLIME_LOCATION, pose, collector, light, state, 2, RenderTypes::entityTranslucent);
    }
}
