package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.moves.BlightKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Draws a picture that lies on the blocks, and what stands on it or comes out of it. */
public class BlightRenderer extends EntityRenderer<Blight, BlightRenderer.State> {
    private static final int FULL_LIGHT = 0xF000F0;
    /** How long something needs to break out of the ground and to sink back. */
    private static final float RISE = 3;
    private static final float SINK = 6;
    /** Ticks and blocks that something needs to come down from the sky. */
    private static final float FALL = 5;
    private static final float SKY = 18;

    public static class State extends ParasiteRenderState {
        BlightKind kind = BlightKind.ACID;
        float radius;
        float age;
        float life;
        float turn;
        /** Lower corner of the area that `heights` covers, as seen from the middle. */
        double x0;
        double z0;
        int side;
        /** Height of the ground in every column as seen from the middle, or NaN. */
        float[] heights = {};
    }

    private final Map<BlightKind, ParasiteLook> looks = new EnumMap<>(BlightKind.class);

    public BlightRenderer(EntityRendererProvider.Context context) {
        super(context);
        for (BlightKind kind : BlightKind.values()) {
            String look = kind.look();
            if (look != null) {
                this.looks.put(kind, ParasiteLook.load(context, look, 1));
            }
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(Blight blight, float partialTick) {
        double r = blight.radius() + 1;
        double up = blight.kind().shape == BlightKind.Shape.DROP ? SKY + 12 : 4 * r;
        return new AABB(blight.position(), blight.position()).inflate(r, 1, r).expandTowards(0, up, 0);
    }

    @Override
    public void extractRenderState(Blight blight, State state, float partialTick) {
        super.extractRenderState(blight, state, partialTick);
        state.kind = blight.kind();
        state.radius = blight.radius();
        state.age = blight.age(partialTick);
        state.life = blight.life();
        state.turn = blight.getYRot();
        state.seed = blight.getId();
        state.time = state.ageInTicks + blight.getId() % 50;
        state.flow = state.time;
        int west = Mth.floor(blight.getX() - state.radius);
        int north = Mth.floor(blight.getZ() - state.radius);
        state.side = Mth.floor(blight.getX() + state.radius) - west + 1;
        int deep = Mth.floor(blight.getZ() + state.radius) - north + 1;
        state.side = Math.max(state.side, deep);
        state.x0 = west - blight.getX();
        state.z0 = north - blight.getZ();
        state.heights = new float[state.side * state.side];
        for (int i = 0; i < state.heights.length; i++) {
            state.heights[i] = ground(blight.level(), west + i % state.side, blight.getY(), north + i / state.side);
        }
    }

    /** The top of the ground in one column, close to the height of the middle. */
    private static float ground(Level level, int x, double y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, Mth.floor(y + 1), z);
        for (int i = 0; i < 4; i++, pos.move(Direction.DOWN)) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                return top > y + 1.3 ? Float.NaN : (float) (top - y);
            }
        }
        return Float.NaN;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float warned = state.age < 0 ? Math.clamp(1 + state.age / 20, 0, 1) : 1;
        switch (state.kind.shape) {
            case POOL -> {
                if (state.age < 0) {
                    this.warning(state, pose, collector, warned, 1);
                } else {
                    float grown = Math.min(1, 0.3F + state.age / 6) * Math.clamp((state.life - state.age) / 12, 0.01F, 1);
                    boolean soft = state.kind == BlightKind.GAS || state.kind == BlightKind.FOG || state.kind == BlightKind.SPORES;
                    float beat = state.kind == BlightKind.WEB || state.kind == BlightKind.FROST ? 1 : 1 + 0.03F * Mth.sin(state.time * 0.2F);
                    decal(state, pose, collector, state.kind.texture(), state.radius * grown * beat, 0.02F, -1, state.kind == BlightKind.FIRE ? FULL_LIGHT : state.lightCoords, true);
                    if (soft) { // a cloud is not flat
                        for (int i = 1; i < 4; i++) {
                            sheet(state, pose, collector, state.radius * grown * (1 - 0.12F * i), 0.42F * i + 0.06F * Mth.sin(state.time * 0.1F + i), i);
                        }
                    }
                }
            }
            case TRAP -> {
                float size = state.radius / 2 * (state.age < 0 && state.kind == BlightKind.MINE ? 0.4F + 0.6F * warned : 1);
                boolean flash = state.kind == BlightKind.CHARGE && Mth.sin((float) Math.pow(Math.max(0, 24 + state.age), 1.55) * 0.35F) > 0.3F;
                if (state.kind == BlightKind.CHARGE) {
                    this.warning(state, pose, collector, warned, 1);
                    size *= 0.8F + 0.35F * warned;
                }
                stand(state, pose, collector, size, 0, flash);
            }
            case ERUPTION -> {
                if (state.age < 0) {
                    this.warning(state, pose, collector, warned, 1);
                } else {
                    float up = Math.min(state.age / RISE, (state.life - state.age) / SINK);
                    float over = state.age < RISE * 2 ? 1 + 0.12F * Mth.sin(Math.min(1, state.age / (RISE * 2)) * Mth.PI) : 1;
                    stand(state, pose, collector, state.radius * over, Math.clamp(1 - up, 0, 1), false);
                }
            }
            case DROP -> {
                float left = state.life - state.age;
                if (state.age < 0 || left > 0) {
                    this.shadow(state, pose, collector, warned, state.age < 0 ? 1 : Math.min(1, left / SINK));
                }
                if (state.kind != BlightKind.MARK && state.age > -FALL && left > 0) {
                    float up = state.age < 0 ? -state.age / FALL : left < SINK ? Mth.square(1 - left / SINK) : 0;
                    pose.pushPose();
                    pose.translate(0, up * SKY, 0);
                    stand(state, pose, collector, state.radius / 1.35F, 0, false);
                    pose.popPose();
                }
            }
        }
        super.submit(state, pose, collector, camera);
    }

    /** Veins swell under the ground as far as it is going to reach, and blood comes up until it is too late. */
    private void warning(State state, PoseStack pose, SubmitNodeCollector collector, float progress, float alpha) {
        float beat = 1 + 0.035F * (float) Math.pow(Math.max(0, Mth.sin(state.time * (0.35F + 0.5F * progress))), 3);
        int light = dim(state.lightCoords);
        decal(state, pose, collector, "stain", state.radius * Math.max(0.05F, progress) * 1.03F, 0.03F, ARGB.white(0.4F + 0.6F * alpha * progress), light, true);
        decal(state, pose, collector, "veins", state.radius * beat, 0.045F, ARGB.white(alpha), light, true);
    }

    /** Something hangs above this place, and it is coming closer. */
    private void shadow(State state, PoseStack pose, SubmitNodeCollector collector, float progress, float alpha) {
        int light = dim(state.lightCoords);
        decal(state, pose, collector, "veins", state.radius, 0.03F, ARGB.white(0.55F * alpha), light, true);
        decal(state, pose, collector, "shadow", state.radius * (0.5F + 0.6F * progress), 0.045F, ARGB.white((0.45F + 0.55F * progress) * alpha), light, true);
    }

    /** Never quite black, so that it can be seen at night. */
    private static int dim(int light) {
        return LightCoordsUtil.withBlock(light, Math.max(LightCoordsUtil.block(light), 7));
    }

    /** A picture that follows the shape of the ground. */
    private static void decal(State state, PoseStack pose, SubmitNodeCollector collector, String name, float r, float above, int colour, int light, boolean fallback) {
        Identifier texture = HollowStar.id("textures/entity/moves/" + name + ".png");
        int quarter = Math.floorMod((int) (state.turn / 90), 4);
        float lift = above + state.seed % 7 * 0.002F; // two of them in the same place do not flicker
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(texture), (matrix, buffer) -> {
            boolean any = false;
            for (int i = 0; i < state.heights.length; i++) {
                float y = state.heights[i];
                if (Float.isNaN(y)) {
                    continue;
                }
                double x = state.x0 + i % state.side;
                double z = state.z0 + i / state.side;
                any |= tile(matrix, buffer, x, z, x + 1, z + 1, y + lift, r, quarter, light, colour);
            }
            if (!any && fallback) { // in the air or in deep water
                tile(matrix, buffer, -r, -r, r, r, lift, r, quarter, light, colour);
            }
        });
    }

    private static boolean tile(PoseStack.Pose matrix, VertexConsumer buffer, double x0, double z0, double x1, double z1, float y, float r, int quarter, int light, int colour) {
        double a = Math.max(x0, -r);
        double b = Math.min(x1, r);
        double c = Math.max(z0, -r);
        double d = Math.min(z1, r);
        if (a >= b || c >= d) {
            return false;
        }
        corner(matrix, buffer, a, y, c, r, quarter, light, colour);
        corner(matrix, buffer, a, y, d, r, quarter, light, colour);
        corner(matrix, buffer, b, y, d, r, quarter, light, colour);
        corner(matrix, buffer, b, y, c, r, quarter, light, colour);
        return true;
    }

    private static void corner(PoseStack.Pose matrix, VertexConsumer buffer, double x, float y, double z, float r, int quarter, int light, int colour) {
        double u = x / r;
        double v = z / r;
        for (int i = 0; i < quarter; i++) {
            double w = u;
            u = -v;
            v = w;
        }
        Stances.vertex(matrix, buffer, new Vec3(x, y, z), (float) (u * 0.498 + 0.5), (float) (v * 0.498 + 0.5), light, colour);
    }

    private static void sheet(State state, PoseStack pose, SubmitNodeCollector collector, float r, float y, int quarter) {
        Identifier texture = HollowStar.id("textures/entity/moves/" + state.kind.texture() + ".png");
        collector.order(1).submitCustomGeometry(pose, RenderTypes.entityTranslucent(texture),
                (matrix, buffer) -> tile(matrix, buffer, -r, -r, r, r, y, r, quarter, state.lightCoords, 0x90FFFFFF));
    }

    private void stand(State state, PoseStack pose, SubmitNodeCollector collector, float size, float sunk, boolean flash) {
        pose.pushPose();
        pose.translate(0, -2.5F * size * sunk, 0);
        pose.rotateDegrees(Axis.YP, state.turn);
        pose.scale(size, size, size);
        Pods.submit(this.looks.get(state.kind), state, pose, collector, state.lightCoords, flash ? OverlayTexture.pack(OverlayTexture.u(0.7F), OverlayTexture.v(false)) : OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
