package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Models without a mob: the cocoon and the carcass. */
public final class Pods {
    /** Size of the cocoon model in blocks. */
    private static final float COCOON_WIDTH = 1;
    private static final float COCOON_HEIGHT = 1.5F;

    private static ParasiteLook cocoon;
    private static ParasiteLook carcass;

    private Pods() {
    }

    static void load(EntityRendererProvider.Context context) {
        cocoon = ParasiteLook.load(context, "cocoon", 1);
        carcass = ParasiteLook.load(context, "carcass", 1);
    }

    public static void submitCocoon(LivingEntityRenderState mob, InfectedLook look, PoseStack pose, SubmitNodeCollector collector) {
        ParasiteRenderState state = new ParasiteRenderState();
        // The heartbeat of what is inside gets faster before it comes out.
        state.time = look.time() + 2 * Math.max(0, look.cocoon() - 0.75F) * Infection.COCOON_TICKS; // something stirs in it near the end
        state.flow = state.time;
        state.seed = look.seed();
        float grow = 0.75F + 0.25F * Math.min(1, look.cocoon() * 12);
        float width = Math.max(0.5F, mob.boundingBoxWidth) * 1.35F / COCOON_WIDTH * grow;
        float height = Math.max(0.5F, mob.boundingBoxHeight) * 1.15F / COCOON_HEIGHT * grow;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, look.seed() * 47 % 360);
        pose.scale(width, height, width);
        submit(cocoon, state, pose, collector, mob.lightCoords, LivingEntityRenderer.getOverlayCoords(mob, 0), mob.outlineColor);
        pose.popPose();
    }

    static void submitCarcass(ParasiteRenderState state, float size, float turn, PoseStack pose, SubmitNodeCollector collector) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, turn);
        pose.scale(size, size, size);
        submit(carcass, state, pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }

    static void submit(ParasiteLook look, ParasiteRenderState state, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline) {
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        collector.submitModel(look.growth(), state, pose, RenderTypes.entityCutout(look.growthTexture()), light, overlay, outline);
        collector.order(1).submitModel(look.growthGlow(), state, pose, RenderTypes.eyes(look.growthGlowTexture()), light, OverlayTexture.NO_OVERLAY, outline);
    }
}
