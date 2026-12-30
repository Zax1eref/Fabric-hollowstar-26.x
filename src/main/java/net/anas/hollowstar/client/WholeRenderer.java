package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Draws things that have no host left in them: all of the model is growth. */
abstract class WholeRenderer<T extends Mob> extends MobRenderer<T, ParasiteRenderState, RigModel> {
    private final ParasiteLook[] looks;
    private final int first;

    /** Loads the looks `first` to `last` of `name`. */
    WholeRenderer(EntityRendererProvider.Context context, String name, int first, int last) {
        ParasiteLook[] looks = new ParasiteLook[last - first + 1];
        for (int i = 0; i < looks.length; i++) {
            looks[i] = ParasiteLook.load(context, name, first + i);
        }
        super(context, looks[0].growth(), 0);
        this.looks = looks;
        this.first = first;
        this.addLayer(new Glow(this));
    }

    ParasiteLook look(int stage) {
        return this.looks[stage - this.first];
    }

    @Override
    public ParasiteRenderState createRenderState() {
        return new ParasiteRenderState();
    }

    @Override
    public void submit(ParasiteRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        state.fromCamera = ParasiteRenderer.isFromCamera(state, pose, camera);
        ParasiteLook look = this.look(state.stage);
        double far = ParasiteRenderer.FAR * state.scale;
        this.model = state.fromCamera && state.distanceToCameraSq > far * far ? look.farGrowth() : look.growth();
        super.submit(state, pose, collector, camera);
    }

    @Override
    public Identifier getTextureLocation(ParasiteRenderState state) {
        return this.look(state.stage).growthTexture();
    }

    /** They do not simply fall over. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    /** The light goes out before the body falls. */
    protected boolean shines(ParasiteRenderState state) {
        return state.deathTime == 0;
    }

    private static final class Glow extends RenderLayer<ParasiteRenderState, RigModel> {
        private final WholeRenderer<?> renderer;

        private Glow(WholeRenderer<?> renderer) {
            super(renderer);
            this.renderer = renderer;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ParasiteRenderState state, float yRot, float xRot) {
            if (!state.isInvisible && this.renderer.shines(state) && state.alpha > 0.6F) {
                ParasiteLook look = this.renderer.look(state.stage);
                collector.order(1).submitModel(look.growthGlow(), state, pose, RenderTypes.eyes(look.growthGlowTexture()), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
    }
}
