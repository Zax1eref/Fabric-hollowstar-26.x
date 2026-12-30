package net.anas.hollowstar.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.client.InfectedLayer;
import net.anas.hollowstar.client.InfectedLook;
import net.anas.hollowstar.client.ParasiteRenderState;
import net.anas.hollowstar.client.ParasiteRenderer;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The dragon is not drawn like other mobs, so it gets its infection here. */
@Mixin(EnderDragonRenderer.class)
abstract class EnderDragonRendererMixin {
    @Shadow
    @Final
    private static Identifier DRAGON_TEXTURE_LOCATION;

    @Shadow
    @Final
    private static Identifier DRAGON_EXPLODING_LOCATION;

    @Shadow
    @Final
    private EnderDragonModel model;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;F)V", at = @At("TAIL"))
    private void hollowstar$look(EnderDragon dragon, EnderDragonRenderState state, float partialTick, CallbackInfo ci) {
        InfectedLook look = InfectedLook.of(dragon, partialTick);
        state.setData(InfectedLook.KEY, look);
        if (look != null && look.moves()) {
            look.extractDragon(dragon, state, partialTick);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"))
    private void hollowstar$camera(EnderDragonRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (motion != null) {
            motion.fromCamera = ParasiteRenderer.isFromCamera(state, pose, camera);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;III)V", shift = At.Shift.AFTER))
    private void hollowstar$infect(EnderDragonRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        InfectedLayer.submitDragon(this.model, DRAGON_TEXTURE_LOCATION, DRAGON_EXPLODING_LOCATION, pose, collector, state);
    }
}
