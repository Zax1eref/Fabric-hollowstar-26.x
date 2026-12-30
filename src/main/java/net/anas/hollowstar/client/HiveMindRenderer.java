package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The star. An arm that was torn off falls to the ground and melts there. */
public class HiveMindRenderer extends WholeRenderer<HiveMind> {
    /** Ticks from the tear until nothing is left of the arm. */
    private static final float FALLS = 34;
    private static final float MELTS = 90;
    /** From the middle of the eye to the ground, in pixels of the model. */
    private static final float HEIGHT = 74;

    public HiveMindRenderer(EntityRendererProvider.Context context) {
        super(context, "hive_mind", 1, 1);
        ParasiteLook look = this.look(1);
        this.dismember(look.growth());
        this.dismember(look.farGrowth());
        this.dismember(look.growthGlow());
    }

    private void dismember(RigModel model) {
        if (!model.root().hasChild("body")) {
            return;
        }
        ModelPart body = model.root().getChild("body");
        ApexKind[] kinds = ApexKind.values();
        ModelPart[] arms = new ModelPart[kinds.length];
        for (int i = 0; i < arms.length; i++) {
            String name = kinds[i].id.replace("apex_", "arm_");
            arms[i] = body.hasChild(name) ? body.getChild(name) : null;
        }
        Hanging house = Hanging.of(arms[ApexKind.THINGS.ordinal()]);
        StarDeath death = new StarDeath(body);
        model.after = state -> {
            if (house != null) {
                float torn = state.torn == null ? -1 : state.torn[ApexKind.THINGS.ordinal()];
                house.hang(torn < 0 ? 0 : Math.min(1, torn / FALLS));
            }
            for (int i = 0; i < arms.length; i++) {
                if (arms[i] == null) {
                    continue;
                }
                float torn = state.torn == null ? -1 : state.torn[i];
                arms[i].visible = torn < MELTS;
                if (torn >= 0 && torn < MELTS) {
                    fall(arms[i], torn, kinds[i] == ApexKind.THINGS ? 26 : 8);
                }
            }
            if (state.deathTime > 0) {
                death.apply(state.deathTime);
            }
        };
    }

    /** Those that pointed up fall outwards, and the others come to lie on their side. `thick` is how far its root stays above the ground. */
    private static void fall(ModelPart arm, float torn, float thick) {
        float down = Math.min(1, torn / FALLS);
        float deep = HEIGHT - thick - arm.y;
        float side = Math.signum(arm.x) * (arm.y < -8 ? 1 : -1);
        arm.y += deep * down * down;
        arm.x *= 1 + 0.5F * down;
        arm.xRot += 0.25F * down * down;
        arm.zRot += side * 0.85F * down * down;
        float gone = ParasiteRenderState.smooth((torn - FALLS) / (MELTS - FALLS));
        arm.yScale *= 1 - 0.9F * gone;
        arm.xScale *= 1 + 0.15F * gone;
        arm.zScale *= 1 - 0.3F * gone;
        arm.y += 10 * gone;
    }

    /** What hangs on the end of an arm. The arm carries it wherever it goes, and it still hangs down, a little behind. */
    private record Hanging(List<ModelPart> path, Matrix3f rest) {
        /** How far it tilts along with the arm. */
        private static final float DRAGGED = 0.28F;

        static @Nullable Hanging of(@Nullable ModelPart arm) {
            List<ModelPart> path = new ArrayList<>();
            if (arm == null || !search(arm, path)) {
                return null;
            }
            Matrix3f rest = new Matrix3f();
            for (ModelPart part : path.subList(0, path.size() - 1)) {
                PartPose pose = part.getInitialPose();
                rest.rotateZYX(pose.zRot(), pose.yRot(), pose.xRot());
            }
            return new Hanging(path, rest);
        }

        /** The way from the root of the arm to the ring. */
        private static boolean search(ModelPart part, List<ModelPart> path) {
            path.add(part);
            for (Map.Entry<String, ModelPart> child : ((ModelPartAccessor) (Object) part).hollowstar$children().entrySet()) {
                if (Limb.base(child.getKey()).equals("ring")) {
                    path.add(child.getValue());
                    return true;
                }
                if (search(child.getValue(), path)) {
                    return true;
                }
            }
            path.removeLast();
            return false;
        }

        /** `lies` is 1 when the arm lies on the ground and holds nothing up any more. */
        void hang(float lies) {
            Matrix3f now = new Matrix3f();
            for (ModelPart part : this.path.subList(0, this.path.size() - 1)) {
                now.rotateZYX(part.zRot, part.yRot, part.xRot);
            }
            ModelPart ring = this.path.getLast();
            Quaternionf turned = new Matrix3f(now).mul(new Matrix3f(this.rest).transpose()).getNormalizedRotation(new Quaternionf());
            Matrix3f way = new Matrix3f().rotation(new Quaternionf().slerp(turned, Mth.lerp(lies, DRAGGED, 1)));
            PartPose pose = ring.getInitialPose();
            Matrix3f own = now.transpose().mul(way).mul(this.rest).rotateZYX(pose.zRot(), pose.yRot(), pose.xRot());
            Vector3f turn = own.getNormalizedRotation(new Quaternionf()).getEulerAnglesZYX(new Vector3f());
            ring.setRotation(turn.x, turn.y, turn.z);
        }
    }

    @Override
    public void extractRenderState(HiveMind mind, ParasiteRenderState state, float partialTick) {
        state.stage = 1;
        super.extractRenderState(mind, state, partialTick);
        state.torn = new float[HiveMind.ARMS];
        for (int i = 0; i < HiveMind.ARMS; i++) {
            state.torn[i] = mind.torn(i, partialTick);
        }
        if (state.deathTime > 0) {
            StarDeath.look(mind, state);
        }
        state.hasRedOverlay = mind.hurtTime > 0;
    }

    /** Its own eye lights it, also when there is nothing left of the day. */
    @Override
    protected int getBlockLightLevel(HiveMind mind, BlockPos pos) {
        return Math.max(9, super.getBlockLightLevel(mind, pos));
    }

    /** Its arms reach much farther than its body. */
    @Override
    protected AABB getBoundingBoxForCulling(HiveMind mind, float partialTick) {
        return super.getBoundingBoxForCulling(mind, partialTick).inflate(11, 9, 11);
    }

    /** Its light goes out when the eye gives way, and not before. */
    @Override
    protected boolean shines(ParasiteRenderState state) {
        return state.deathTime < HiveMind.BURSTS;
    }

    @Override
    protected void scale(ParasiteRenderState state, PoseStack pose) {
        super.scale(state, pose);
        if (state.deathTime > 0) {
            StarDeath.pose(pose, state.deathTime);
        }
    }
}
