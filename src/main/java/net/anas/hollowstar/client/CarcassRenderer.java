package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.entity.Carcass;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class CarcassRenderer extends EntityRenderer<Carcass, CarcassRenderer.State> {
    public static class State extends ParasiteRenderState {
        float size;
        float turn;
    }

    public CarcassRenderer(EntityRendererProvider.Context context) {
        super(context);
        // Renderers are made again when resource packs change, and these belong to the old packs.
        InfectedSkins.clear();
        HostGrowth.clear();
        Sculpt.clear();
        TakenGrowth.clear();
        Pods.load(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Carcass entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.size();
        state.turn = entity.getYRot();
        state.seed = entity.getId();
        state.time = state.ageInTicks;
        state.flow = state.time;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Pods.submitCarcass(state, state.size, state.turn, pose, collector);
        super.submit(state, pose, collector, camera);
    }
}
