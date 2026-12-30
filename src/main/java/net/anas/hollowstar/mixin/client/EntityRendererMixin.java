package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.client.InfectedLook;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Not in extractRenderState: Lunar Client skips that but for the first picture of every tick, and bodies then moved in 20 steps per second. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;finalizeRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)V"))
    private void hollowstar$look(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir, @Local EntityRenderState state) {
        if (entity instanceof LivingEntity living && state instanceof LivingEntityRenderState body && (Object) this instanceof LivingEntityRenderer<?, ?, ?> renderer) {
            InfectedLook.extract(living, body, renderer.getModel().root(), partialTick);
        }
    }
}
