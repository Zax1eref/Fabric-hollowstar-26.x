package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.apex.Chrysalis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** Three bodies in one skin. The longer it hangs, the further they press out of it. */
public class ChrysalisRenderer extends WholeRenderer<Chrysalis> {
    /** The skin draws itself up out of three bodies that ran together. */
    private static final float RISES = 26;
    /** Near the end it heaves in time with its beat, see {@link Chrysalis}. */
    private static final float BIRTH = 80;
    private static final float BEAT = 30;

    public ChrysalisRenderer(EntityRendererProvider.Context context) {
        super(context, "chrysalis", 1, 1);
    }

    @Override
    public void extractRenderState(Chrysalis chrysalis, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(chrysalis, state, partialTick);
        float ripe = chrysalis.ripe(partialTick);
        float age = ripe * Chrysalis.TIME;
        state.stage = 1;
        state.seed = chrysalis.getId();
        state.loose = 0;
        state.time = age;
        state.flow = age * (0.5F + 0.2F * ripe); // everything in it gets more restless
        state.rage = ripe * ripe;
        state.attack = 0;
        state.hasRedOverlay = chrysalis.hurtTime > 0;
    }

    @Override
    protected void scale(ParasiteRenderState state, PoseStack pose) {
        super.scale(state, pose);
        float up = 0.25F + 0.75F * ParasiteRenderState.smooth(state.time / RISES);
        float left = Chrysalis.TIME - state.time;
        float birth = ParasiteRenderState.smooth(1 - left / BIRTH);
        float heave = birth * 0.03F * Mth.sin(left / BEAT * Mth.TWO_PI);
        float gone = ParasiteRenderState.smooth(state.deathTime / 20);
        pose.scale(1.35F - 0.35F * up + heave + 0.3F * gone, up - heave - 0.6F * gone, 1.35F - 0.35F * up + heave + 0.3F * gone);
    }
}
