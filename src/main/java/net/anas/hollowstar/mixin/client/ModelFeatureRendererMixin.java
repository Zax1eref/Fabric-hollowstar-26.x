package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.client.Sculpt;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Taken mobs stand differently and have lost parts of their body, whatever they wear. */
@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin {
    @Unique
    private List<ModelPart> hollowstar$hidden = List.of();

    @Inject(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void hollowstar$pose(ModelFeatureRenderer.Submit<?> submit, CallbackInfo ci) {
        Sculpt.pose(submit.model(), submit.state());
        this.hollowstar$hidden = Sculpt.hide(submit.model(), submit.state());
    }

    @Inject(method = "prepareModel", at = @At("TAIL"))
    private void hollowstar$show(ModelFeatureRenderer.Submit<?> submit, CallbackInfo ci) {
        Sculpt.show(this.hollowstar$hidden);
        this.hollowstar$hidden = List.of();
    }
}
