package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.block.MeteoriteBlock;
import net.anas.hollowstar.entity.Meteor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** A tumbling lump of the same rock that will lie in the crater, with a tail of fire behind it. */
public class MeteorRenderer extends EntityRenderer<Meteor, MeteorRenderer.State> {
    private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
    private static final int SIDES = 8;
    private static final int RINGS = 10;

    public static class State extends EntityRenderState {
        final BlockModelRenderState rock = new BlockModelRenderState();
        int size;
        Vector3f way = new Vector3f(0, -1, 0);
    }

    /** One layer of fire: how wide it is around the rock, how long, and its colour. */
    private record Flame(float width, float length, int red, int green, int blue, int alpha) {
    }

    /** These cover what is behind them. Light alone would turn white in front of a blue sky. */
    private static final List<Flame> FIRE = List.of(new Flame(1.75F, 11, 225, 60, 10, 105), new Flame(1.45F, 8, 255, 125, 20, 130));
    private static final List<Flame> GLOW = List.of(new Flame(1.2F, 5, 255, 180, 70, 130));

    private final BlockModelResolver models;

    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.models = context.getBlockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected boolean affectedByCulling(Meteor entity) {
        return false; // the tail can be in sight when the rock is not
    }

    @Override
    public void extractRenderState(Meteor entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.size();
        Vec3 way = entity.getDeltaMovement();
        if (way.lengthSqr() > 1.0E-4) {
            state.way = way.normalize().toVector3f();
        }
        this.models.update(state.rock, ModBlocks.METEORITE_ROCK.defaultBlockState().setValue(MeteoriteBlock.HEAT, MeteoriteBlock.HOTTEST), CONTEXT);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float radius = Meteor.radius(state.size);
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationAxis(state.ageInTicks * 0.13F, new Vector3f(0.5F, 0.3F, 0.8F).normalize()));
        for (BlockPos block : lump(radius)) {
            pose.pushPose();
            pose.translate(block.getX() - 0.5F, block.getY() - 0.5F, block.getZ() - 0.5F);
            state.rock.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
        pose.popPose();

        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), state.way)); // the tail points up in here
        collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (matrix, buffer) -> {
            for (Flame flame : FIRE) {
                fire(matrix, buffer, flame, radius, state.ageInTicks, false);
            }
        });
        collector.order(1).submitCustomGeometry(pose, RenderTypes.lightning(), (matrix, buffer) -> {
            for (Flame flame : GLOW) {
                fire(matrix, buffer, flame, radius, state.ageInTicks, true);
            }
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    /** The blocks on the outside of the rock. */
    private static List<BlockPos> lump(float radius) {
        List<BlockPos> blocks = new ArrayList<>();
        int reach = (int) Math.ceil(radius);
        double inside = (radius - 1.3) * (radius - 1.3);
        for (BlockPos pos : BlockPos.betweenClosed(-reach, -reach, -reach, reach, reach, reach)) {
            double d = pos.distSqr(BlockPos.ZERO);
            if (d <= (radius - 0.1) * (radius - 0.1) && (d >= inside || radius < 1.3)) {
                blocks.add(pos.immutable());
            }
        }
        return blocks;
    }

    private static void fire(PoseStack.Pose matrix, VertexConsumer buffer, Flame flame, float radius, float time, boolean behind) {
        for (int ring = 0; ring < RINGS; ring++) {
            for (int side = 0; side < SIDES; side++) {
                corner(matrix, buffer, flame, radius, time, ring, side);
                corner(matrix, buffer, flame, radius, time, ring, side + 1);
                corner(matrix, buffer, flame, radius, time, ring + 1, side + 1);
                corner(matrix, buffer, flame, radius, time, ring + 1, side);
                if (!behind) {
                    continue;
                }
                // and the same from behind, because the camera can be inside the tail
                corner(matrix, buffer, flame, radius, time, ring + 1, side);
                corner(matrix, buffer, flame, radius, time, ring + 1, side + 1);
                corner(matrix, buffer, flame, radius, time, ring, side + 1);
                corner(matrix, buffer, flame, radius, time, ring, side);
            }
        }
    }

    private static void corner(PoseStack.Pose matrix, VertexConsumer buffer, Flame flame, float radius, float time, int ring, int side) {
        float t = (float) ring / RINGS;
        double angle = side % SIDES * Math.PI * 2 / SIDES;
        // closed in front of the rock, widest around it, then narrowing to nothing
        float bulge = t < 0.12F ? (float) Math.sqrt(t / 0.12F) : 1 - (t - 0.12F) / 0.88F;
        float flicker = 1 + 0.14F * (float) Math.sin(time * 1.9 + side % SIDES * 2.4 + ring * 1.3) * (0.3F + t);
        float width = radius * flame.width * bulge * flicker;
        float height = radius * (-1.25F * flame.width * (1 - Math.min(1, t / 0.12F)) + flame.length * t);
        float fade = (float) Math.pow(1 - t, 1.4);
        buffer.addVertex(matrix, (float) Math.cos(angle) * width, height, (float) Math.sin(angle) * width)
                .setColor(flame.red, flame.green, flame.blue, (int) (flame.alpha * fade));
    }
}
