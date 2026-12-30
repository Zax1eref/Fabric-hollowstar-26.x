package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.client.taint.TaintClient;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SubmitNodeCollection.class)
abstract class SubmitNodeCollectionMixin {
    @ModifyVariable(method = "submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V",
            at = @At("HEAD"), argsOnly = true)
    private UvMapping hollowstar$taint(UvMapping texture) {
        return TaintClient.dress(texture);
    }
}
