package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.entity.RisenPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;

/** Draws the body with the skin of the player it was. {@link InfectedLayer} adds what grows out of it. */
final class RisenRenderer extends MobRenderer<RisenPlayer, RisenRenderState, RisenModel> {
    private final RisenModel wide;
    private final RisenModel slim;

    RisenRenderer(EntityRendererProvider.Context context) {
        super(context, new RisenModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wide = this.model;
        this.slim = new RisenModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new Armour(this, context, false));
        this.addLayer(new Armour(this, context, true));
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache()));
        this.addLayer(new WingsLayer<>(this, context.getModelSet(), context.getEquipmentRenderer()));
        this.addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public RisenRenderState createRenderState() {
        return new RisenRenderState();
    }

    @Override
    public Identifier getTextureLocation(RisenRenderState state) {
        return state.skin.body().texturePath();
    }

    @Override
    public void extractRenderState(RisenPlayer body, RisenRenderState state, float partialTick) {
        super.extractRenderState(body, state, partialTick);
        HumanoidMobRenderer.extractHumanoidRenderState(body, state, partialTick, this.itemModelResolver);
        state.leftArmPose = pose(body, HumanoidArm.LEFT);
        state.rightArmPose = pose(body, HumanoidArm.RIGHT);
        state.skin = Minecraft.getInstance().playerSkinRenderCache().getOrDefault(body.profile()).playerSkin();
        state.seed = body.getId();
        state.lying = Mth.smoothstep(body.lying(partialTick));
        state.hunting = body.hunting(partialTick);
    }

    private static HumanoidModel.ArmPose pose(RisenPlayer body, HumanoidArm arm) {
        ItemStack item = body.getItemHeldByArm(arm);
        return HumanoidMobRenderer.usesSpearPose(item, arm, body) ? HumanoidModel.ArmPose.SPEAR : item.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
    }

    /** Until then the dead player lies in the same place. */
    @Override
    public boolean shouldRender(RisenPlayer body, Frustum frustum, double x, double y, double z, float partialTick) {
        return body.ticksToStand(partialTick) <= RisenPlayer.RISING_TICKS - RisenPlayer.FALLING_TICKS && super.shouldRender(body, frustum, x, y, z, partialTick);
    }

    @Override
    public void submit(RisenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = isSlim(state) ? this.slim : this.wide;
        super.submit(state, pose, collector, camera);
    }

    @Override
    protected void setupRotations(RisenRenderState state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, bodyRot, scale);
        float lying = state.lying;
        if (lying > 0) {
            pose.translate(0, 0.18F * lying, 0);
            pose.rotateDegrees(Axis.ZP, lying * this.getFlipDegrees());
        }
    }

    @Override
    protected void scale(RisenRenderState state, PoseStack pose) {
        pose.scale(0.9375F, 0.9375F, 0.9375F); // as for players
    }

    private static boolean isSlim(RisenRenderState state) {
        return state.skin.model() == PlayerModelType.SLIM;
    }

    private static final class Armour extends HumanoidArmorLayer<RisenRenderState, RisenModel, RisenModel> {
        private final boolean slim;

        Armour(RisenRenderer renderer, EntityRendererProvider.Context context, boolean slim) {
            super(renderer, ArmorModelSet.bake(slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new RisenModel(part, slim)), context.getEquipmentRenderer());
            this.slim = slim;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, RisenRenderState state, float yRot, float xRot) {
            if (isSlim(state) == this.slim) {
                super.submit(pose, collector, light, state, yRot, xRot);
            }
        }
    }
}
