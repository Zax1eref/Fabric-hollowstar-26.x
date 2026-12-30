package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The heart of a hive. It beats at the same moment as its sound, and faster when it is afraid. */
public class HeartRenderer extends WholeRenderer<HiveHeart> {
    private static final float WIDEST_LOOK = 48;

    public HeartRenderer(EntityRendererProvider.Context context) {
        super(context, "hive_heart", 1, HiveHeart.OLDEST);
    }

    @Override
    public void extractRenderState(HiveHeart heart, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(heart, state, partialTick);
        state.stage = heart.age();
        state.seed = heart.getId();
        state.loose = 0;
        state.time = state.ageInTicks;
        state.flow = heart.flow(partialTick);
        state.rage = heart.rage(partialTick);
        state.attack = heart.getSwingAnimation(partialTick);
        state.yRot = Mth.clamp(state.yRot, -WIDEST_LOOK, WIDEST_LOOK);
        state.xRot = Mth.clamp(state.xRot, -30, 30);
        state.hasRedOverlay = heart.hurtTime > 0;
    }

    /** It empties, sinks together and runs apart. */
    @Override
    protected void scale(ParasiteRenderState state, PoseStack pose) {
        super.scale(state, pose);
        if (state.deathTime > 0) {
            float gone = ParasiteRenderState.smooth(state.deathTime / Hives.DEATH);
            float cramp = 0.05F * (1 - gone) * Mth.sin(state.deathTime * 0.42F);
            pose.scale(1 + 0.3F * gone + cramp, 1 - 0.72F * gone - cramp, 1 + 0.3F * gone + cramp);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(HiveHeart heart, float partialTick) {
        return heart.outline();
    }
}
