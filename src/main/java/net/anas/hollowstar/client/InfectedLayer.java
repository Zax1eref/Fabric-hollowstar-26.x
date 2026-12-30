package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityTypes;

import java.util.function.Function;

/** Shows the infection on every mob that keeps its own body. */
public final class InfectedLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private final LivingEntityRenderer<?, S, M> renderer;

    InfectedLayer(LivingEntityRenderer<?, S, M> renderer) {
        super(renderer);
        this.renderer = renderer;
    }

    /** The infection on something the mob wears. */
    public static <S extends LivingEntityRenderState> void submitSkin(Model<? super S> model, Identifier texture, PoseStack pose, SubmitNodeCollector collector, int light, S state,
                                                                      int order, Function<Identifier, RenderType> type) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        InfectedSkins.Skin skin = look == null ? null : InfectedSkins.get(texture, look, Sculpt.of(state), false);
        if (skin != null && !state.isInvisible) {
            collector.order(order).submitModel(model, state, pose, type.apply(skin.overlay()), light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        }
    }

    /** Everything that grew out of the mob. */
    private static <S extends EntityRenderState> void submitGrowth(EntityModel<? super S> model, Sculpt sculpt, PoseStack pose, SubmitNodeCollector collector, int light, int overlay,
                                                                   S state, ParasiteRenderState motion, RenderType type, int color) {
        boolean far = motion.fromCamera && state.distanceToCameraSq > ParasiteRenderer.FAR * ParasiteRenderer.FAR;
        TakenGrowth<S> growth = TakenGrowth.of(model, sculpt, far ? TakenGrowth.Detail.FAR : TakenGrowth.Detail.NEAR);
        collector.order(1).submitModel(growth, state, pose, type, light, overlay, color, null, state.outlineColor);
        collector.order(2).submitModel(TakenGrowth.of(model, sculpt, TakenGrowth.Detail.GLOW), state, pose, RenderTypes.eyes(sculpt.growthGlow), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }

    /** The ender dragon, which is drawn in a way of its own and falls apart when it dies. */
    public static void submitDragon(EnderDragonModel model, Identifier texture, Identifier exploding, PoseStack pose, SubmitNodeCollector collector, EnderDragonRenderState state) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        if (look == null) {
            return;
        }
        Sculpt sculpt = Sculpt.of(state);
        boolean dying = state.deathTime > 0;
        int light = state.lightCoords;
        int overlay = OverlayTexture.pack(0, state.hasRedOverlay && !dying);
        int color = dying ? ARGB.white(1 - state.deathTime / 200) : -1;
        Function<Identifier, RenderType> type = dying ? skin -> RenderTypes.entityCutoutDissolve(skin, exploding) : RenderTypes::entityCutout;
        InfectedSkins.Skin skin = InfectedSkins.get(texture, look, sculpt, true);
        if (skin != null) {
            collector.order(1).submitModel(model, state, pose, type.apply(skin.overlay()), light, overlay, color, null, state.outlineColor);
            if (!look.isTurning()) {
                collector.order(2).submitModel(model, state, pose, RenderTypes.eyes(skin.glow()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (sculpt != null && motion != null) {
            submitGrowth(model, sculpt, pose, collector, light, overlay, state, motion, type.apply(sculpt.growthTexture), color);
        }
    }

    /** The arm of the player at the screen. */
    public static void submitOwnArm(ModelPart arm, Identifier texture, PoseStack pose, SubmitNodeCollector collector, int light) {
        LocalPlayer player = Minecraft.getInstance().player;
        InfectedLook look = player == null ? null : InfectedLook.of(player, 0);
        InfectedSkins.Skin skin = look == null ? null : InfectedSkins.get(texture, look.skin(), look.stage() == 0 ? null : Sculpt.of(EntityTypes.PLAYER, look.stage()), false);
        if (skin != null) {
            collector.order(1).submitModelPart(arm, pose, RenderTypes.entityTranslucent(skin.overlay()), light, OverlayTexture.NO_OVERLAY, null);
        }
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        if (look == null || state.isInvisible) {
            return;
        }
        M model = this.getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        Sculpt sculpt = Sculpt.of(state);
        InfectedSkins.Skin skin = InfectedSkins.get(this.renderer.getTextureLocation(state), look, sculpt, true);
        if (skin != null) {
            // The type the mob itself is drawn with, or see-through mobs would be drawn over their infection.
            collector.order(1).submitModel(model, state, pose, model.renderType(skin.overlay()), light, overlay, state.outlineColor);
            if (look.stage() > 1) {
                collector.order(2).submitModel(model, state, pose, RenderTypes.eyes(skin.glow()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (sculpt != null && motion != null) {
            submitGrowth(model, sculpt, pose, collector, light, overlay, state, motion, RenderTypes.entityCutout(sculpt.growthTexture), -1);
        } else if (look.stage() > 0) {
            HostGrowth<S> growth = HostGrowth.of(model, look.stage());
            collector.order(1).submitModel(growth, state, pose, RenderTypes.entityCutout(HostGrowth.TEXTURE), light, overlay, state.outlineColor);
            collector.order(2).submitModel(growth, state, pose, RenderTypes.eyes(HostGrowth.GLOW), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
