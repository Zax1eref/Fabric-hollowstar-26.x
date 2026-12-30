package net.anas.hollowstar.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.anas.hollowstar.client.BentCube;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

/** Lunar Client with Sodium draws models in a way of its own that only knows plain boxes, so limbs that bend would be missing there. */
@Mixin(ModelPart.class)
abstract class ModelPartMixin {
    @Shadow
    public boolean visible;
    @Shadow
    public boolean skipDraw;
    @Shadow
    @Final
    private List<ModelPart.Cube> cubes;
    @Shadow
    @Final
    private Map<String, ModelPart> children;
    /** How many there were when this was looked up. */
    @Unique
    private int hollowstar$seen = -1;
    @Unique
    private boolean hollowstar$own;

    @Shadow
    public abstract void translateAndRotate(PoseStack pose);

    @Unique
    private boolean hollowstar$hasBentCubes() {
        if (this.hollowstar$seen != BentCube.made) {
            this.hollowstar$seen = BentCube.made;
            this.hollowstar$own = this.cubes.stream().anyMatch(BentCube.class::isInstance)
                    || this.children.values().stream().anyMatch(child -> ((ModelPartMixin) (Object) child).hollowstar$hasBentCubes());
        }
        return this.hollowstar$own;
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"), cancellable = true)
    private void hollowstar$draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (!this.visible || !this.hollowstar$hasBentCubes()) {
            return;
        }
        ci.cancel();
        pose.pushPose();
        this.translateAndRotate(pose);
        if (!this.skipDraw) {
            this.cubes.forEach(cube -> cube.compile(pose.last(), buffer, light, overlay, color));
        }
        this.children.values().forEach(child -> child.render(pose, buffer, light, overlay, color));
        pose.popPose();
    }
}
