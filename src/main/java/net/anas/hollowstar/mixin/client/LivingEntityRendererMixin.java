package net.anas.hollowstar.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.client.Gait;
import net.anas.hollowstar.client.InfectedLook;
import net.anas.hollowstar.client.ParasiteRenderState;
import net.anas.hollowstar.client.ParasiteRenderer;
import net.anas.hollowstar.client.Pods;
import net.anas.hollowstar.client.Sculpt;
import net.anas.hollowstar.client.Stances;
import net.anas.hollowstar.client.Turning;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.moves.Performance;
import net.anas.hollowstar.moves.Tether;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Shadow
    protected EntityModel<?> model;

    /** A cocoon hides the mob inside it. */
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void hollowstar$cocoon(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        if (look != null && look.cocoon() >= 0) {
            Pods.submitCocoon(state, look, pose, collector);
            ci.cancel();
        }
        Stances stance = state.getData(Stances.KEY);
        if (stance != null) {
            stance.submitTether(state, pose, collector);
            if (stance.isGone()) {
                ci.cancel();
            }
        }
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (motion != null) {
            motion.fromCamera = ParasiteRenderer.isFromCamera(state, pose, camera);
            InfectedLook.drop(state);
        }
    }

    /** The body carries its own weight, and special moves turn all of it. */
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", shift = At.Shift.AFTER))
    private void hollowstar$stance(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (look == null || state.deathTime > 0 && !(motion != null && motion.huge)) {
            return;
        }
        float h = state.boundingBoxHeight / state.scale;
        Stances stance = state.getData(Stances.KEY);
        if (stance != null) {
            stance.pose(pose, h);
        }
        if (motion != null) {
            if (look.isTurning()) {
                Turning.pose(pose, look, state, this.model.root(), h);
            }
            Gait.sway(pose, motion, state, this.model.root(), h);
        } else if (look.turning() > 0) {
            Gait.retch(pose, look);
        }
    }

    /** Things held in the hand or worn on the back follow the new shape of the body. */
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void hollowstar$pose(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        Sculpt.pose(this.model, state);
    }

    /** Horns and limbs reach well past the hitbox. */
    @Inject(method = "getBoundingBoxForCulling(Lnet/minecraft/world/entity/LivingEntity;F)Lnet/minecraft/world/phys/AABB;", at = @At("RETURN"), cancellable = true)
    private void hollowstar$reach(LivingEntity entity, float partialTick, CallbackInfoReturnable<AABB> cir) {
        int stage = Infection.stage(entity);
        if (stage > 0) {
            Sculpt sculpt = Sculpt.of(entity.getType(), stage);
            Performance performance = Moves.performance(entity);
            double line = performance != null && performance.tether() != Tether.NONE ? 16 : 0;
            cir.setReturnValue(cir.getReturnValue().inflate(line).inflate(Math.max(0.3 * stage * Math.max(entity.getBbWidth(), entity.getBbHeight() * 0.6), sculpt == null ? 0 : sculpt.reach)));
        } else if (Infection.isTurning(entity)) {
            cir.setReturnValue(cir.getReturnValue().inflate(Math.max(entity.getBbWidth(), entity.getBbHeight()))); // it lies down, and something grows out of it
        }
    }
}
