package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** The Hollow. How they walk is in {@link Gait}, and how slowly everything on them follows is in {@link Momentum}. */
public class ApexRenderer extends WholeRenderer<Apex> {
    private final ApexKind kind;

    public ApexRenderer(EntityRendererProvider.Context context, ApexKind kind) {
        super(context, kind.id, Apex.FIRST, Apex.LAST);
        this.kind = kind;
    }

    @Override
    public void extractRenderState(Apex apex, ParasiteRenderState state, float partialTick) {
        state.stage = apex.stage();
        super.extractRenderState(apex, state, partialTick);
        state.fall = Math.min(1, state.deathTime / apex.collapse());
        state.hasRedOverlay = apex.hurtTime > 0;
    }

    /** First what carried it gives way, then it comes down with all of its weight, and then it runs apart. */
    @Override
    protected void scale(ParasiteRenderState state, PoseStack pose) {
        super.scale(state, pose);
        if (state.fall == 0) {
            return;
        }
        boolean wheel = this.kind == ApexKind.BEASTS && state.stage == Apex.FIRST;
        float side = (state.seed & 1) == 0 ? 1 : -1;
        float down = Math.min(1, state.fall * (wheel ? 1.5F : 1.8F));
        down *= down * (wheel ? down : 1);
        float after = Math.max(0, state.fall - 0.6F) * 18;
        float settle = down < 1 ? 0 : 0.12F * (float) Math.exp(-after) * Mth.sin(after * 2.4F); // swings back once
        float gone = ParasiteRenderState.smooth((state.fall - 0.55F) / 0.45F);
        if (wheel) { // it stops, leans, and falls over like a coin
            pose.rotateDegrees(Axis.ZP, side * 80 * (down - settle));
        } else {
            pose.translate(0, 0.1F * state.boundingBoxHeight / state.scale * (down - settle), 0);
            pose.rotateDegrees(Axis.ZP, side * (this.kind.flies() ? 26 : 11) * (down - settle));
            pose.rotateDegrees(Axis.XP, (this.kind.flies() ? 18 : 8) * (down - settle));
        }
        float flat = 1 - 0.16F * down - 0.5F * gone;
        float wide = 1 + 0.05F * down + 0.2F * gone;
        pose.scale(wheel ? flat : wide, wheel ? wide : flat, wide);
    }
}
