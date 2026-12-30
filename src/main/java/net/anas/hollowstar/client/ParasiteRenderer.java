package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws every parasite. The host (or the larva itself) is the main model and {@link Growth} adds the rest. */
public class ParasiteRenderer extends MobRenderer<Parasite, ParasiteRenderState, RigModel> {
    /** Blocks from the camera beyond which small growths are left out. */
    static final double FAR = 40;

    private final ParasiteKind kind;
    private final ParasiteLook[] looks;

    public ParasiteRenderer(EntityRendererProvider.Context context, ParasiteKind kind) {
        ParasiteLook[] looks = new ParasiteLook[kind.stages()];
        for (int i = 0; i < looks.length; i++) {
            looks[i] = ParasiteLook.load(context, kind.id, i + 1);
        }
        super(context, body(looks[0]), 0);
        this.kind = kind;
        this.looks = looks;
        this.addLayer(new Growth(this));
    }

    private static RigModel body(ParasiteLook look) {
        return look.host() == null ? look.growth() : look.host().model();
    }

    private ParasiteLook look(ParasiteRenderState state) {
        return this.looks[state.stage - 1];
    }

    @Override
    public ParasiteRenderState createRenderState() {
        return new ParasiteRenderState();
    }

    @Override
    public void extractRenderState(Parasite entity, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.stage = entity.stage();
        state.depth = entity.depth(partialTick);
    }

    @Override
    public void submit(ParasiteRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        state.fromCamera = isFromCamera(state, pose, camera);
        this.model = body(this.look(state));
        super.submit(state, pose, collector, camera);
    }

    /** In the world a model sits where the entity is as seen from the camera. Menus put it somewhere else. */
    public static boolean isFromCamera(EntityRenderState state, PoseStack pose, CameraRenderState camera) {
        Matrix4f at = pose.last().pose();
        double distance = camera.pos.distanceTo(new Vec3(state.x, state.y, state.z));
        return Math.abs(new Vector3f(at.m30(), at.m31(), at.m32()).length() - distance) < 0.05;
    }

    @Override
    public Identifier getTextureLocation(ParasiteRenderState state) {
        ParasiteLook look = this.look(state);
        return look.host() == null ? look.growthTexture() : look.host().texture();
    }

    @Override
    protected int getModelTint(ParasiteRenderState state) {
        ParasiteLook look = this.look(state);
        return look.host() == null ? -1 : look.host().tint();
    }

    @Override
    protected float getShadowRadius(ParasiteRenderState state) {
        return state.boundingBoxWidth * 0.7F;
    }

    /** Tentacles and spikes reach well past the hitbox. */
    @Override
    protected AABB getBoundingBoxForCulling(Parasite entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(entity.getScale());
    }

    /** A larva on a host points its head down and sinks in. */
    @Override
    protected void setupRotations(ParasiteRenderState state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, bodyRot, scale);
        if (state.depth > 0) {
            float in = Math.min(1, state.depth * 4);
            pose.translate(0, 0.25F - 0.75F * state.depth, 0);
            pose.rotateDegrees(Axis.XP, -55 * in + 8 * in * Mth.sin(state.time * 0.31F));
            pose.rotateDegrees(Axis.ZP, 17 * in * Mth.sin(state.time * 0.23F)); // bores from side to side
            pose.rotateDegrees(Axis.YP, 24 * in * Mth.sin(state.time * 0.17F));
        }
    }

    @Override
    protected float getFlipDegrees() {
        return this.kind == ParasiteKind.SPIDER || this.kind == ParasiteKind.LARVA ? 180 : 90;
    }

    private static final class Growth extends RenderLayer<ParasiteRenderState, RigModel> {
        private final ParasiteRenderer renderer;

        private Growth(ParasiteRenderer renderer) {
            super(renderer);
            this.renderer = renderer;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ParasiteRenderState state, float yRot, float xRot) {
            if (state.isInvisible) {
                return;
            }
            ParasiteLook look = this.renderer.look(state);
            ParasiteLook.Host host = look.host();
            RigModel growth = state.fromCamera && state.distanceToCameraSq > FAR * FAR ? look.farGrowth() : look.growth();
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            if (host != null) {
                collector.order(1).submitModel(host.model(), state, pose, RenderTypes.entityCutout(host.overlay()), light, overlay, state.outlineColor);
                collector.order(1).submitModel(growth, state, pose, RenderTypes.entityCutout(look.growthTexture()), light, overlay, state.outlineColor);
                collector.order(2).submitModel(host.model(), state, pose, RenderTypes.eyes(host.overlayGlow()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
            collector.order(2).submitModel(look.growthGlow(), state, pose, RenderTypes.eyes(look.growthGlowTexture()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
