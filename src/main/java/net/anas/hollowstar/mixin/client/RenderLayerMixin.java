package net.anas.hollowstar.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.client.InfectedLayer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wool, clothes and other second skins are infected too. */
@Mixin(RenderLayer.class)
abstract class RenderLayerMixin {
    @Inject(method = "renderColoredCutoutModel", at = @At("TAIL"))
    private static <S extends LivingEntityRenderState> void hollowstar$infect(Model<? super S> model, Identifier texture, PoseStack pose, SubmitNodeCollector collector,
                                                                             int light, S state, int color, int order, CallbackInfo ci) {
        InfectedLayer.submitSkin(model, texture, pose, collector, light, state, order + 1, RenderTypes::entityCutout);
    }
}
