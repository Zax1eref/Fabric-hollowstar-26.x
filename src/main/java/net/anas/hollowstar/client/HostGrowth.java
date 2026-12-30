package net.anas.hollowstar.client;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tentacles, spikes, eyes and lumps for mobs that have no infected model of their own. They are placed on the boxes of
 * whatever model the mob has, so they fit any mob and move with its body. Later stages add to what was there before.
 */
final class HostGrowth<S extends LivingEntityRenderState> extends EntityModel<S> {
    static final Identifier TEXTURE = HollowStar.id("textures/entity/host_growth.png");
    static final Identifier GLOW = HollowStar.id("textures/entity/host_growth_glow.png");

    /** Growths on stages 1 to 4, and how big they are. */
    private static final int[] COUNT = {4, 9, 16, 26};
    private static final float[] SIZE = {0.8F, 1, 1.15F, 1.3F};
    private static final int TEXTURE_SIZE = 64;

    private static final Map<EntityModel<?>, HostGrowth<?>[]> CACHE = new WeakHashMap<>();

    private record Link(ModelPart host, ModelPart copy) {
    }

    /** One side of a host box: a corner, two edges and the direction it faces, all inside its part. */
    private record Side(ModelPart copy, Vector3f corner, Vector3f across, Vector3f along, Vector3f normal, float weight) {
    }

    private final EntityModel<? super S> host;
    private final List<Link> links;
    private final List<RigModel.Bone> bones;
    private final GrowthCube.View view;
    private final ParasiteRenderState motion = new ParasiteRenderState();

    private HostGrowth(EntityModel<? super S> host, ModelPart root, Builder builder) {
        super(root);
        this.host = host;
        this.links = builder.links;
        this.bones = builder.bones;
        this.view = builder.view;
    }

    static void clear() {
        CACHE.clear();
    }

    @SuppressWarnings("unchecked")
    static <S extends LivingEntityRenderState> HostGrowth<S> of(EntityModel<? super S> host, int stage) {
        HostGrowth<?>[] stages = CACHE.computeIfAbsent(host, h -> new HostGrowth<?>[COUNT.length]);
        if (stages[stage - 1] == null) {
            stages[stage - 1] = build(host, stage);
        }
        return (HostGrowth<S>) stages[stage - 1];
    }

    private static <S extends LivingEntityRenderState> HostGrowth<S> build(EntityModel<? super S> host, int stage) {
        host.resetPose();
        Builder builder = new Builder();
        ModelPart root = builder.copy(host.root(), new Matrix4f());
        builder.grow(COUNT[stage - 1], SIZE[stage - 1]);
        return new HostGrowth<>(host, root, builder);
    }

    @Override
    public void setupAnim(S state) {
        super.setupAnim(state);
        this.host.setupAnim(state);
        for (Link link : this.links) {
            ModelPart from = link.host;
            ModelPart to = link.copy;
            to.setPos(from.x, from.y, from.z);
            to.setRotation(from.xRot, from.yRot, from.zRot);
            to.xScale = from.xScale;
            to.yScale = from.yScale;
            to.zScale = from.zScale;
            to.visible = from.visible;
        }
        InfectedLook look = state.getData(InfectedLook.KEY);
        this.motion.time = look == null ? state.ageInTicks : look.time();
        this.motion.flow = 0.5F * this.motion.time;
        this.motion.seed = look == null ? 0 : look.seed();
        for (RigModel.Bone bone : this.bones) {
            for (RigModel.Motion motion : bone.motions()) {
                motion.apply(bone.part(), this.motion, 0, 0);
            }
        }
    }

    private static final class Builder {
        final List<Link> links = new ArrayList<>();
        final List<RigModel.Bone> bones = new ArrayList<>();
        final List<Side> sides = new ArrayList<>();
        final GrowthCube.View view = new GrowthCube.View();
        private final RandomSource random = RandomSource.create(7);
        private float volume;
        private int names;

        /** The skeleton of the host without its boxes. Notes the sides on which something could grow. */
        ModelPart copy(ModelPart host, Matrix4f above) {
            ModelPartAccessor inside = (ModelPartAccessor) (Object) host;
            Map<String, ModelPart> children = new LinkedHashMap<>();
            ModelPart copy = new ModelPart(List.of(), children);
            copy.setInitialPose(host.getInitialPose());
            this.links.add(new Link(host, copy));
            Matrix4f here = new Matrix4f(above).translate(host.x, host.y, host.z)
                    .rotate(new Quaternionf().rotationZYX(host.zRot, host.yRot, host.xRot)).scale(host.xScale, host.yScale, host.zScale);
            if (host.visible && !host.skipDraw) {
                for (ModelPart.Cube cube : inside.hollowstar$cubes()) {
                    this.sides(copy, cube, here);
                }
            }
            inside.hollowstar$children().forEach((name, child) -> children.put(name, this.copy(child, here)));
            return copy;
        }

        private void sides(ModelPart copy, ModelPart.Cube c, Matrix4f here) {
            float w = c.maxX - c.minX;
            float h = c.maxY - c.minY;
            float d = c.maxZ - c.minZ;
            if (w < 1 || h < 1 || d < 1) {
                return; // fins, wings and ears are flat
            }
            this.volume += w * h * d;
            for (Direction side : Direction.values()) {
                Vector3f normal = side.step();
                Vector3f seen = here.transformDirection(new Vector3f(normal)).normalize();
                // y points down in models: most things grow out of the back, nothing under the feet
                float weight = seen.y < -0.5F ? 1.6F : seen.y > 0.5F ? 0 : seen.z > 0.5F ? 0.9F : seen.z < -0.5F ? 0.35F : 0.8F;
                Vector3f across = side.getAxis() == Direction.Axis.X ? new Vector3f(0, h, 0) : new Vector3f(w, 0, 0);
                Vector3f along = side.getAxis() == Direction.Axis.Z ? new Vector3f(0, h, 0) : new Vector3f(0, 0, d);
                Vector3f corner = new Vector3f(side == Direction.EAST ? c.maxX : c.minX, side == Direction.UP ? c.maxY : c.minY, side == Direction.SOUTH ? c.maxZ : c.minZ);
                weight *= across.length() * along.length();
                if (weight > 0) {
                    this.sides.add(new Side(copy, corner, across, along, normal, weight));
                }
            }
        }

        void grow(int count, float size) {
            float total = 0;
            for (Side side : this.sides) {
                total += side.weight;
            }
            float unit = Mth.clamp((float) Math.cbrt(this.volume) / 14, 0.25F, 2.2F) * size;
            for (int i = 0; i < count && total > 0; i++) {
                float pick = this.random.nextFloat() * total;
                Side side = this.sides.getFirst();
                for (Side s : this.sides) {
                    side = s;
                    pick -= s.weight;
                    if (pick <= 0) {
                        break;
                    }
                }
                Vector3f at = new Vector3f(side.across).mul(0.15F + 0.7F * this.random.nextFloat())
                        .add(new Vector3f(side.along).mul(0.15F + 0.7F * this.random.nextFloat())).add(side.corner);
                Vector3f to = new Vector3f(side.normal).add((this.random.nextFloat() - 0.5F) * 0.8F, (this.random.nextFloat() - 0.7F) * 0.7F, (this.random.nextFloat() - 0.5F) * 0.8F).normalize();
                float room = Math.min(side.across.length(), side.along.length());
                switch (i % 6) {
                    case 0, 3 -> this.tentacle(side.copy, at, to, unit, 3 + this.random.nextInt(3));
                    case 1 -> this.eye(side.copy, at, side.normal, Math.min(room * 0.8F, 3.2F * unit));
                    case 2, 5 -> this.spike(side.copy, at, to, unit * (0.8F + this.random.nextFloat() * 0.7F));
                    default -> this.lump(side.copy, at, side.normal, Math.min(room * 0.9F, 4.5F * unit));
                }
            }
        }

        /** Everything grows along -y of its own part. */
        private ModelPart part(ModelPart parent, Vector3f at, Vector3f to, float roll, List<ModelPart.Cube> cubes) {
            Vector3f turn = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), to).rotateY(roll).getEulerAnglesZYX(new Vector3f());
            return this.part(parent, PartPose.offsetAndRotation(at.x, at.y, at.z, turn.x, turn.y, turn.z), cubes);
        }

        private ModelPart part(ModelPart parent, PartPose pose, List<ModelPart.Cube> cubes) {
            ModelPart part = new ModelPart(cubes, new LinkedHashMap<>());
            part.setInitialPose(pose);
            part.resetPose();
            ((ModelPartAccessor) (Object) parent).hollowstar$children().put("growth" + this.names++, part);
            return part;
        }

        /** The texture is a grid of four patches that look the same everywhere: flesh, chitin, bone and glowing sac, then the eye. */
        private ModelPart.Cube box(int u, int v, float w, float h, float d) {
            float free = Math.max(0, 31 - 2 * (w + d));
            return this.box(u + this.random.nextInt((int) free + 1), v, -w / 2, -h, -d / 2, w, h, d);
        }

        private ModelPart.Cube box(int u, int v, float x, float y, float z, float w, float h, float d) {
            return new GrowthCube(this.view, u, v, new float[]{x, y, z}, new float[]{w, h, d}, new float[3], false, TEXTURE_SIZE, TEXTURE_SIZE, EnumSet.allOf(Direction.class));
        }

        private void tentacle(ModelPart parent, Vector3f at, Vector3f to, float unit, int length) {
            float phase = this.random.nextFloat() * 6;
            float bend = (this.random.nextFloat() - 0.5F) * 0.7F;
            ModelPart part = null;
            for (int i = 0; i < length; i++) {
                float w = unit * Mth.lerp(i / (float) length, 2.3F, 0.7F);
                float h = unit * 3.1F;
                List<ModelPart.Cube> cubes = List.of(this.box(0, i == length - 1 ? 40 : 0, w, h + 0.2F, w));
                part = part == null ? this.part(parent, at, to, this.random.nextFloat() * 6, cubes)
                        : this.part(part, PartPose.offsetAndRotation(0, -unit * 3, 0, 0.28F, 0, bend), cubes);
                float reach = 0.09F + 0.06F * i;
                this.bones.add(new RigModel.Bone(part, List.of(
                        new RigModel.Motion(RigModel.Kind.SWAY, RigModel.Axis.X, reach, 0.11F, phase - i * 0.75F),
                        new RigModel.Motion(RigModel.Kind.SWAY, RigModel.Axis.Z, reach * 0.7F, 0.08F, phase * 1.7F - i * 0.6F))));
            }
        }

        private void spike(ModelPart parent, Vector3f at, Vector3f to, float unit) {
            float h = 3.4F * unit;
            ModelPart base = this.part(parent, at, to, this.random.nextFloat() * 6, List.of(this.box(0, 32, 2 * unit, h, 2 * unit)));
            this.part(base, PartPose.offsetAndRotation(0, -h + 0.1F, 0, 0.14F, 0, 0), List.of(this.box(0, 40, 1.1F * unit, h, 1.1F * unit)));
        }

        private void lump(ModelPart parent, Vector3f at, Vector3f normal, float size) {
            boolean sac = this.random.nextInt(3) == 0;
            float h = size * 0.65F;
            ModelPart part = this.part(parent, at, normal, this.random.nextFloat() * 0.8F, List.of(this.box(sac ? 32 : 0, sac ? 32 : 0, size, h, size)));
            this.part(part, PartPose.rotation(0.12F, 0.7F, -0.1F), List.of(this.box(sac ? 32 : 0, sac ? 32 : 0, size * 0.85F, h * 1.15F, size * 0.85F)));
            this.bones.add(new RigModel.Bone(part, List.of(new RigModel.Motion(RigModel.Kind.PULSE, RigModel.Axis.X, 0.06F, 0.16F, this.random.nextFloat() * 6))));
        }

        /** A fleshy lid with the eyeball in it. The eye looks away from the body. */
        private void eye(ModelPart parent, Vector3f at, Vector3f normal, float size) {
            ModelPart lid = this.part(parent, at, normal, 0, List.of(this.box(0, 0, size * 1.35F, size * 0.35F, size * 1.35F)));
            float scale = size / 4;
            ModelPart ball = this.part(lid, new PartPose(0, -size * 0.3F, 0, 0, 0, 0, scale, scale, scale), List.of(this.box(0, 52, -2, -1, -2, 4, 2, 4)));
            this.bones.add(new RigModel.Bone(ball, List.of(
                    new RigModel.Motion(RigModel.Kind.SWAY, RigModel.Axis.X, 0.14F, 0.05F, this.random.nextFloat() * 6),
                    new RigModel.Motion(RigModel.Kind.SWAY, RigModel.Axis.Z, 0.14F, 0.037F, this.random.nextFloat() * 6))));
        }
    }
}
