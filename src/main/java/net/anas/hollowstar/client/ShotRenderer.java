package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.moves.ShotKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.util.EnumMap;
import java.util.Map;

public class ShotRenderer extends EntityRenderer<Shot, ShotRenderer.State> {
    public static class State extends ParasiteRenderState {
        ShotKind kind = ShotKind.SPINE;
        float yaw;
        float pitch;
        float grown;
    }

    private final Map<ShotKind, ParasiteLook> looks = new EnumMap<>(ShotKind.class);

    public ShotRenderer(EntityRendererProvider.Context context) {
        super(context);
        for (ShotKind kind : ShotKind.values()) {
            this.looks.put(kind, ParasiteLook.load(context, kind.look(), 1));
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Shot shot, State state, float partialTick) {
        super.extractRenderState(shot, state, partialTick);
        state.kind = shot.kind();
        state.yaw = shot.getYRot(partialTick);
        state.pitch = shot.getXRot(partialTick);
        state.seed = shot.getId();
        state.time = state.ageInTicks + shot.getId() % 50;
        state.flow = state.time;
        state.grown = shot.isWaiting() ? Math.min(1, state.ageInTicks / 5) : 1;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, state.boundingBoxHeight / 2, 0);
        pose.rotateDegrees(Axis.YP, state.yaw + 180); // the point of a model is at -z
        pose.rotateDegrees(Axis.XP, state.pitch);
        pose.scale(state.grown, state.grown, state.grown);
        Pods.submit(this.looks.get(state.kind), state, pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
