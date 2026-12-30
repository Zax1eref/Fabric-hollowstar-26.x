package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SquidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The twenty seconds in which a larva takes a body over. The bite makes it arch, then it is ill and something wanders under its skin.
 * Its legs give way, and while it lies there the new body breaks out of it, push by push. In the end it is not the host that gets up:
 * it is pulled up by its back, with its limbs hanging down. How it goes down depends on how it walks, see {@link Gait}.
 */
public final class Turning {
    private static final Map<ModelPart, List<Bone>> BONES = new WeakHashMap<>();
    private static final Map<ModelPart, Float> GIRTHS = new WeakHashMap<>();
    /** Ticks from the moment the legs give way until the body hits the ground. */
    private static final float FALL = 26;

    private enum Kind {
        HEAD, ARM, LEG, WING, BODY
    }

    /** @param at where it is in the model, from 0 for the first bone to 1 for the last */
    private record Bone(ModelPart part, Kind kind, boolean left, boolean front, float at) {
    }

    /**
     * What happens at one moment, each from 0 to 1.
     *
     * @param shock  the bite
     * @param ill    can hardly stand
     * @param heave  has to be sick
     * @param knees  the legs give way
     * @param lies   on the ground
     * @param push   something breaks out
     * @param hang   hangs in the air by its back
     * @param scream the head flies back
     */
    private record Moment(float t, float shock, float ill, float heave, float knees, float lies, float push, float hang, float scream) {
        static Moment of(float t) {
            float up = ParasiteRenderState.smooth((t - Infection.RISES) / 26);
            float heave = 0;
            for (int at : Infection.HEAVES) {
                heave += bump(t, at, at + 10, at + 36);
            }
            float push = 0;
            for (int at : Infection.PUSHES) {
                push += bump(t, at, at + 11, at + 32);
            }
            return new Moment(t, bump(t, 1, 12, 42), ParasiteRenderState.smooth((t - 24) / 110) * (1 - ParasiteRenderState.smooth((t - Infection.FALLS) / 30)), heave,
                    ParasiteRenderState.smooth((t - Infection.FALLS + 16) / 26) * (1 - up), landing((t - Infection.FALLS - 6) / FALL) * (1 - up), push,
                    Mth.sin(Mth.PI * Math.clamp((t - Infection.RISES + 2) / 34, 0, 1)), bump(t, Infection.RISES + 6, Infection.RISES + 22, Infection.TURNING_TICKS));
        }

        /** Faster and faster, and then it bounces once, as heavy things do. */
        private static float landing(float x) {
            return x <= 0 ? 0 : x < 1 ? x * x : 1 - 0.1F * (float) Math.exp(-3.2F * (x - 1)) * Mth.abs(Mth.sin((x - 1) * 5));
        }

        private static float bump(float t, float from, float top, float to) {
            return t <= from || t >= to ? 0 : t < top ? ParasiteRenderState.smooth((t - from) / (top - from)) : 1 - ParasiteRenderState.smooth((t - top) / (to - top));
        }
    }

    private Turning() {
    }

    /** What the body still does by itself: less and less, until it belongs to somebody else. */
    static void extract(InfectedLook look, LivingEntityRenderState state, ParasiteRenderState motion) {
        Moment m = Moment.of(look.age());
        float awake = 1 - m.lies;
        motion.loose = ParasiteRenderState.smooth(m.t / 40) * (0.25F + 0.75F * awake);
        state.xRot = motion.xRot = motion.xRot * awake;
        state.yRot = motion.yRot = motion.yRot * awake;
        motion.lift += 0.6F * m.push - 0.3F * m.lies + 0.5F * m.scream;
        motion.fold += 0.5F * m.lies * (1 - m.push);
        motion.bite += 0.8F * m.push + m.scream;
        motion.heave += 0.6F * m.hang;
        if (m.lies > 0.5F) {
            state.deathTime = 0; // it dies where it lies
        }
    }

    /** Moves the whole body. The origin is at the feet, up is y and the front is -z. `h` is its height before it is scaled. */
    public static void pose(PoseStack pose, InfectedLook look, LivingEntityRenderState state, ModelPart root, float h) {
        Moment m = Moment.of(look.age());
        Gait gait = Gait.of(state.entityType);
        float side = side(look);
        float hip = Gait.hips(state.entityType, root, h);
        boolean boss = state.entityType == EntityTypes.WITHER;
        float lies = boss ? 0.2F * m.lies : m.lies;
        float middle = !(state instanceof SquidRenderState) ? h * 0.5F : state.isBaby ? 0.6F : 1.2F; // the game hangs a squid from its middle
        switch (gait) {
            case SHAMBLE -> { // on its knees, then on its face
                float a = (84 - 11 * m.push) * lies - 12 * m.scream;
                pose.translate(0, h * (0.09F * lies + 0.26F * m.hang) - hip * (1 - Mth.cos(kneel(m))), 0.42F * h * Mth.sin(a * Mth.DEG_TO_RAD));
                pose.rotateDegrees(Axis.XP, -a);
            }
            case SCUTTLE -> { // on its back, like every spider that dies
                float over = Mth.sin(Mth.PI * Math.clamp(lies, 0, 1));
                pose.translate(0, middle + h * (0.45F * over - 0.12F * lies + 0.05F * m.push), 0);
                pose.rotateDegrees(Axis.ZP, side * 180 * lies);
                pose.translate(0, -middle, 0);
            }
            case FLOAT -> {
                pose.translate(0, middle + h * (0.2F * m.hang - 0.2F * lies), 0);
                pose.rotateDegrees(Axis.ZP, side * (34 * lies - 10 * m.push));
                pose.rotateDegrees(Axis.XP, -30 * lies + 14 * m.push + 14 * m.scream);
                pose.translate(0, -middle, 0);
            }
            case SWIM -> { // belly up. On land the game lays it on its side already
                if (state.isInWater) {
                    pose.translate(0, middle + 0.1F * h * lies, 0);
                    pose.rotateDegrees(Axis.ZP, side * (168 * lies - 16 * m.push));
                    pose.translate(0, -middle, 0);
                }
            }
            case SQUIRM -> { // runs out like dough, and boils
                float flat = 0.42F * lies - 0.22F * m.push - 0.2F * m.hang;
                pose.scale(1 + 0.7F * flat, 1 - flat, 1 + 0.7F * flat);
            }
            default -> { // the front legs first, then it falls on its side
                float a = side * (86 - 10 * m.push) * lies;
                float sin = Mth.sin(a * Mth.DEG_TO_RAD);
                pose.translate(0.42F * h * sin, girth(root) * Mth.abs(sin) + 0.3F * h * m.hang - hip * (1 - Mth.cos(kneel(m))), 0);
                pose.rotateDegrees(Axis.ZP, a);
                pose.rotateDegrees(Axis.XP, 12 * m.scream);
            }
        }
        float grown = state.isBaby ? 1 + 0.8F * ParasiteRenderState.smooth((m.t - Infection.PUSHES[0]) / (Infection.RISES - Infection.PUSHES[0])) : 1; // it has no patience for a child
        float stretch = 0.07F * m.shock - 0.08F * m.heave + 0.05F * m.push + 0.08F * m.hang;
        float wide = grown * (1 - 0.6F * stretch) * (1 + 0.05F * m.push);
        pose.scale(wide, grown * (1 + stretch), wide);
        float low = gait.stands ? hip : middle;
        pose.translate(0, low, 0);
        pose.rotateDegrees(Axis.ZP, roll(m, look));
        pose.rotateDegrees(Axis.XP, -pitch(m, gait));
        pose.translate(0, -low, 0);
    }

    private static float side(InfectedLook look) {
        return (look.seed() & 2) == 0 ? 1 : -1;
    }

    /** How far the legs are folded, in radians. */
    private static float kneel(Moment m) {
        return m.knees * (1 - Math.min(1, m.lies));
    }

    /** How far it bends over, in degrees. */
    private static float pitch(Moment m, Gait gait) {
        float tall = gait == Gait.SHAMBLE ? 1 : 0.5F;
        return tall * (-24 * m.shock + (13 + 5 * Mth.sin(m.t * 0.052F)) * m.ill + 27 * m.heave * (1 - 0.6F * m.shock));
    }

    /** How far it leans to one side, in degrees: as if the ground was a ship. */
    private static float roll(Moment m, InfectedLook look) {
        return m.ill * (6 * Mth.sin(m.t * 0.058F + look.seed()) + 3 * Mth.sin(m.t * 0.031F));
    }

    // ------------------------------------------------------------ the bones of the host

    /** Before the look of the new body changes anything. Also for its armour and its wool, which have the same bones. */
    static void bend(Model<?> model, EntityRenderState state) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (look == null || !look.isTurning() || motion == null) {
            return;
        }
        Moment m = Moment.of(look.age());
        Gait gait = Gait.of(state.entityType);
        float side = side(look);
        float own = 1 - look.grown(); // the rest is done by the new body
        float lies = m.lies;
        float standing = 1 - Math.min(1, lies);
        float pitch = pitch(m, gait) * Mth.DEG_TO_RAD + motion.pitch * own;
        float roll = roll(m, look) * Mth.DEG_TO_RAD + motion.roll * own;
        float fallen = gait == Gait.SHAMBLE ? 84 * lies * Mth.DEG_TO_RAD : 0;
        // a lump under the skin that wanders from one end of the body to the other
        float lump = Mth.frac(m.t * 0.0135F + look.seed() * 0.37F) * 1.5F - 0.25F;
        float under = ParasiteRenderState.smooth((m.t - 24) / 40) * (1 - ParasiteRenderState.smooth((m.t - Infection.RISES) / 20));
        for (Bone bone : BONES.computeIfAbsent(model.root(), Turning::bones)) {
            ModelPart part = bone.part;
            float out = bone.left ? 1 : -1;
            float phase = bone.at * 5 + out;
            float near = (bone.at - lump) / 0.15F;
            float swell = 0.16F * under * (float) Math.exp(-near * near) + (bone.kind == Kind.BODY ? 0.05F * m.push : 0);
            part.xScale *= 1 + swell;
            part.yScale *= 1 + 0.4F * swell;
            part.zScale *= 1 + swell;
            switch (bone.kind) {
                case LEG -> {
                    part.xRot -= pitch;
                    part.zRot -= roll;
                    if (gait == Gait.SCUTTLE) {
                        part.zRot += out * (0.95F - 0.6F * m.push) * lies;
                    } else if (gait == Gait.SHAMBLE) {
                        part.xRot += 1.1F * kneel(m) - 0.55F * m.hang + (0.12F + 0.25F * m.push) * lies;
                        part.zRot -= out * 0.1F * lies;
                    } else {
                        part.xRot += (bone.front ? 1 : -0.6F) * kneel(m) + lies * ((bone.front ? -0.4F : 0.45F) * (1 + 0.9F * m.push) + 0.13F * Mth.sin(m.t * 0.055F + phase)) + 0.3F * m.hang;
                    }
                }
                case ARM -> {
                    part.xRot += standing * (-0.5F * m.ill - 0.35F * m.heave + 0.5F * m.shock);
                    part.zRot -= out * standing * 0.22F * m.ill;
                    // one hand reaches out, the other lies where it fell
                    part.xRot = Mth.lerp(Math.min(1, lies), part.xRot, out == side ? -3 + 0.3F * m.push : 0.12F + 0.12F * m.push);
                    part.xRot = Mth.lerp(m.hang, part.xRot, -fallen - 0.15F);
                }
                case HEAD -> {
                    part.xRot += 0.3F * m.ill + 0.4F * m.heave - 0.7F * m.shock - 0.4F * m.push - 0.9F * m.scream;
                    part.zRot += 0.2F * m.ill * Mth.sin(m.t * 0.045F) + (gait.stands && gait != Gait.SHAMBLE ? side * 0.22F * lies : 0);
                    // slowly round, to where no head should look
                    part.yRot += side * lies * (gait == Gait.SHAMBLE ? 2.35F : 0.35F) * ParasiteRenderState.smooth((m.t - Infection.PUSHES[0]) / 75);
                }
                case WING -> part.zRot -= out * (0.55F * lies + 0.5F * m.push);
                case BODY -> {
                }
            }
        }
    }

    private static List<Bone> bones(ModelPart root) {
        List<ModelPart> parts = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<Boolean> loose = new ArrayList<>();
        bones(root, false, parts, names, loose);
        List<Bone> out = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            String name = names.get(i);
            Kind kind = !loose.get(i) ? Kind.BODY : kind(name);
            out.add(new Bone(parts.get(i), kind, name.startsWith("left"), name.contains("front"), (float) i / Math.max(1, parts.size() - 1)));
        }
        return out;
    }

    /** Whatever hangs on a limb goes with it. */
    private static void bones(ModelPart part, boolean inside, List<ModelPart> parts, List<String> names, List<Boolean> loose) {
        ((ModelPartAccessor) (Object) part).hollowstar$children().forEach((name, child) -> {
            if (name.equals(Joint.BENT)) {
                return; // goes with its limb, and the game does not put it back after every picture
            }
            boolean limb = kind(name) != Kind.BODY;
            if (limb && !inside || !((ModelPartAccessor) (Object) child).hollowstar$cubes().isEmpty()) {
                parts.add(child);
                names.add(name);
                loose.add(limb && !inside);
            }
            bones(child, inside || limb, parts, names, loose);
        });
    }

    private static Kind kind(String name) {
        return Limb.isHostLeg(name) ? Kind.LEG : name.equals("right_arm") || name.equals("left_arm") ? Kind.ARM : name.equals("head") || name.equals("head_parts") || name.equals("neck") || name.endsWith("_head") ? Kind.HEAD
                : name.startsWith("right_wing") || name.startsWith("left_wing") ? Kind.WING : Kind.BODY;
    }

    /** How far its legs are from the middle, in blocks: that is how high it lies on its side. */
    private static float girth(ModelPart root) {
        return GIRTHS.computeIfAbsent(root, r -> {
            float girth = girth(r, new Matrix4f(), false);
            return girth == 0 ? 0.25F : girth;
        });
    }

    private static float girth(ModelPart part, Matrix4f at, boolean leg) {
        PartPose rest = part.getInitialPose();
        Matrix4f here = new Matrix4f(at).mul(Limb.matrix(rest));
        ModelPartAccessor inside = (ModelPartAccessor) (Object) part;
        float most = 0;
        if (leg) {
            for (ModelPart.Cube cube : inside.hollowstar$cubes()) {
                for (float x : new float[]{cube.minX, cube.maxX}) {
                    most = Math.max(most, Math.abs(here.transformPosition(new Vector3f(x, cube.minY, cube.minZ)).x) / 16);
                }
            }
        }
        for (Map.Entry<String, ModelPart> child : inside.hollowstar$children().entrySet()) {
            most = Math.max(most, girth(child.getValue(), here, leg || Limb.isHostLeg(child.getKey())));
        }
        return most;
    }
}
