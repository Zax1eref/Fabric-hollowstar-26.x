package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.anas.hollowstar.client.taint.TaintClient;
import net.minecraft.client.renderer.blockentity.CopperGolemStatueBlockRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CopperGolemStatueBlockRenderer.class)
abstract class CopperGolemStatueBlockRendererMixin {
    @ModifyExpressionValue(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/CopperGolemStatueRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/golem/CopperGolemOxidationLevel;texture()Lnet/minecraft/resources/Identifier;"))
    private Identifier hollowstar$taint(Identifier texture) {
        return TaintClient.statue(texture);
    }
}
