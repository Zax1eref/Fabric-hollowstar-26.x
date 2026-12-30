package net.anas.hollowstar.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * A knee or an elbow for a leg or an arm of the game, which is one stiff box. The limb bends softly round its middle, and both of
 * its ends stay on the line on which the game holds it, so feet stay on the ground and hands keep what they hold.
 *
 * <p>All of this is worked out for a limb that hangs straight down (y) and whose end goes back (z) when it bends. `in` leads there.
 */
final class Joint {
    private static final Map<ModelPart, Optional<Joint>> ALL = new WeakHashMap<>();
    /** The part of a limb that is drawn instead of the stiff box. */
    static final String BENT = "hollowstar_bent";
    /** Limbs that have joints of their own in the file. */
    private static final Set<String> JOINTED = Set.of("leg", "stilt", "thigh", "arm", "bigarm", "club");
    private static final float SHORTEST = 5;
    private static final float SLIM = 1.4F;
    private static final float LONG = 4;
    private static final int STEPS = 8;

    private final boolean arm;
    /** Legs of spiders, which reach out to the side. */
    private final boolean aside;
    private final float step;
    private final float leap;
    private final float phase;
    private final Matrix4f in;
    private final Matrix4f out;
    /** Where the bend begins and ends. */
    private final float from;
    private final float to;
    /** Any further and the inside of the bend would fold over itself. */
    private final float most;
    private final float thick;
    private final float[] down = new float[STEPS + 1];
    private final float[] back = new float[STEPS + 1];
    private final float[] turned = new float[STEPS + 1];

    private Joint(String name, boolean aside, boolean right, float length, float thick) {
        this.arm = name.endsWith("_arm");
        this.aside = aside;
        this.step = this.arm ? name.startsWith("left") ? 0 : Mth.PI : Limb.step(name);
        this.leap = Limb.leap(name);
        this.phase = (name.hashCode() * 0x9E3779B9 >>> 20) / 4096F * Mth.TWO_PI;
        this.in = aside ? new Matrix4f(0, right ? -1 : 1, 0, 0, 0, 0, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1) : new Matrix4f();
        this.out = this.in.invert(new Matrix4f());
        this.from = length * 0.2F;
        this.to = length * 0.8F;
        this.thick = thick;
        this.most = 1.2F * (this.to - this.from) / thick;
        this.bend(0);
    }

    /** The joint of a limb of the game, or null if it is too short or no limb at all. `length` is that of the limb below it if this is only something worn over it, otherwise 0. */
    static @Nullable Joint of(ModelPart limb, String name, float length) {
        return ALL.computeIfAbsent(limb, l -> Optional.ofNullable(make(l, name, length))).orElse(null);
    }

    private static @Nullable Joint make(ModelPart limb, String name, float length) {
        if (cubes(limb).isEmpty()) { // the sleeves of boots
            return null;
        }
        float[] low = {99, 99, 99};
        float[] high = {-99, -99, -99};
        for (ModelPart.Cube cube : cubes(limb)) {
            float[] a = {cube.minX, cube.minY, cube.minZ};
            float[] b = {cube.maxX, cube.maxY, cube.maxZ};
            for (int k = 0; k < 3; k++) {
                low[k] = Math.min(low[k], a[k]);
                high[k] = Math.max(high[k], b[k]);
            }
        }
        float x = high[0] - low[0];
        float y = high[1] - low[1];
        float z = high[2] - low[2];
        boolean right = -low[0] > high[0];
        boolean aside = x > y;
        float end = Math.max(length, aside ? right ? -low[0] : high[0] : high[1]);
        if (end < SHORTEST || length == 0 && (aside ? x < SLIM * Math.max(y, z) : y < SLIM * Math.max(x, z))) {
            return null;
        }
        Joint joint = new Joint(name, aside, right, end, aside ? y : z);
        return joint.cover(limb) ? joint : null;
    }

    static boolean isLimb(String name) {
        return Limb.isHostLeg(name) || name.equals("right_arm") || name.equals("left_arm");
    }

    /** Whether what grows on a limb has joints already. The stiff limb below it is gone then. */
    static boolean isJointed(@Nullable JsonObject grown) {
        if (grown == null || !grown.has("children")) {
            return false;
        }
        for (JsonElement e : grown.getAsJsonArray("children")) {
            JsonObject child = e.getAsJsonObject();
            String name = child.get("name").getAsString();
            String base = Limb.base(name);
            if (JOINTED.contains(base) && Limb.next(child, base) != null || name.endsWith("_growth") && isJointed(child)) {
                return true;
            }
        }
        return false;
    }

    private static List<ModelPart.Cube> cubes(ModelPart part) {
        return ((ModelPartAccessor) (Object) part).hollowstar$cubes();
    }

    private static Map<String, ModelPart> children(ModelPart part) {
        return ((ModelPartAccessor) (Object) part).hollowstar$children();
    }

    /** How far the limb reaches down. */
    float length() {
        return this.from + this.to;
    }

    // ------------------------------------------------------------ the stiff box

    /** Gives a part a second set of boxes that bend. They are not drawn before {@link #show}. */
    private boolean cover(ModelPart limb) {
        List<ModelPart.Cube> bent = new ArrayList<>();
        cubes(limb).forEach(cube -> bent.add(new BentCube(cube, this, this.in, Float.NaN)));
        ModelPart part = new ModelPart(bent, Map.of());
        part.visible = false;
        try {
            children(limb).put(BENT, part);
            return true;
        } catch (UnsupportedOperationException e) { // a model of another mod
            return false;
        }
    }

    /** The same for sleeves and trousers, which hang on the limb. */
    void coverClothes(ModelPart limb, List<ModelPart> found) {
        for (ModelPart child : List.copyOf(children(limb).values())) {
            PartPose rest = child.getInitialPose();
            if (!cubes(child).isEmpty() && rest.equals(PartPose.ZERO) && !(cubes(child).getFirst() instanceof BentCube) && (children(child).containsKey(BENT) || this.cover(child))) {
                found.add(child);
            }
        }
    }

    static void show(ModelPart limb, boolean bent) {
        ModelPart part = children(limb).get(BENT);
        if (part != null) {
            limb.skipDraw = bent;
            part.visible = bent;
        }
    }

    // ------------------------------------------------------------ what grows on it

    /** One thing that grew on the limb. It goes where the skin below it goes. */
    record Carried(Joint joint, ModelPart part, Matrix4f place, Matrix4f back, float y) {
        /** After it has moved on its own. */
        void follow() {
            Matrix4f by = new Matrix4f(this.back).mul(this.joint.at(this.y)).mul(this.place);
            Vector3f at = by.transformPosition(new Vector3f(this.part.x, this.part.y, this.part.z));
            Vector3f way = by.getNormalizedRotation(new Quaternionf()).mul(new Quaternionf().rotationZYX(this.part.zRot, this.part.yRot, this.part.xRot)).getEulerAnglesZYX(new Vector3f());
            this.part.setPos(at.x, at.y, at.z);
            this.part.setRotation(way.x, way.y, way.z);
        }
    }

    /**
     * Takes along everything that hangs on `grown`, or on the limb itself if that is null: `parts`. Whatever lies on the limb bends
     * with it. All else stays as it is, and so does what sits on it: `bones` tell what does.
     */
    void carry(Collection<ModelPart> parts, @Nullable ModelPart grown, List<RigModel.Bone> bones, List<Carried> out) {
        Matrix4f place = grown == null ? new Matrix4f() : Limb.matrix(grown.getInitialPose());
        Matrix4f back = place.invert(new Matrix4f());
        Matrix4f to = new Matrix4f(this.in).mul(place);
        Map<ModelPart, ModelPart> holders = new IdentityHashMap<>();
        bones.stream().filter(bone -> bone.held() != null).forEach(bone -> holders.put(bone.part(), bone.held().holder()));
        for (ModelPart part : parts) {
            ModelPart from = part;
            for (ModelPart next = holders.get(from); next != null && parts.contains(next) && !this.lies(next, to); next = holders.get(from)) {
                from = next;
            }
            float y = new Matrix4f(to).mul(Limb.matrix(from.getInitialPose())).getTranslation(new Vector3f()).y;
            out.add(new Carried(this, part, place, back, y));
            if (from == part && this.lies(part, to)) {
                each(part, to, (one, rest) -> cubes(one).replaceAll(cube -> new BentCube(cube, this, rest, y)));
            }
        }
    }

    /** Whether something is long enough to have to bend, and near the bone of the limb and not sticking out. */
    private boolean lies(ModelPart part, Matrix4f to) {
        float[] sum = {0, 0, Float.MAX_VALUE, -Float.MAX_VALUE};
        each(part, to, (one, rest) -> {
            for (ModelPart.Cube cube : cubes(one)) {
                float volume = 0.01F + (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
                Vector3f middle = rest.transformPosition(new Vector3f(cube.minX + cube.maxX, cube.minY + cube.maxY, cube.minZ + cube.maxZ).div(2));
                sum[0] += volume;
                sum[1] += volume * (float) Math.hypot(middle.x, middle.z);
                for (int corner = 0; corner < 8; corner++) {
                    float y = rest.transformPosition(new Vector3f((corner & 1) == 0 ? cube.minX : cube.maxX, (corner & 2) == 0 ? cube.minY : cube.maxY, (corner & 4) == 0 ? cube.minZ : cube.maxZ)).y;
                    sum[2] = Math.min(sum[2], y);
                    sum[3] = Math.max(sum[3], y);
                }
            }
        });
        return sum[3] - sum[2] > LONG && sum[1] / sum[0] < 1 + 0.9F * this.thick;
    }

    /** A part and all that hangs on it, with what leads from there to the straight limb. */
    private static void each(ModelPart part, Matrix4f above, BiConsumer<ModelPart, Matrix4f> what) {
        Matrix4f rest = new Matrix4f(above).mul(Limb.matrix(part.getInitialPose()));
        what.accept(part, rest);
        children(part).values().forEach(child -> each(child, rest, what));
    }

    // ------------------------------------------------------------ bending

    /** `grown` is less than 1 while a larva is still taking over. */
    void move(ParasiteRenderState s, float grown) {
        float idle = Mth.sin(s.flow * 0.045F + this.phase);
        float by;
        if (this.arm) { // the hand goes forward
            by = Math.min(-0.06F, -0.42F - 0.1F * idle - 0.3F * s.stride * (0.5F + 0.5F * Mth.sin(s.gait + this.step)) - 0.4F * s.run - 0.7F * Math.max(0, s.fold) - 0.3F * s.eat + 0.35F * Math.max(0, s.fore));
        } else { // bends while the foot is in the air
            float raise = Math.max(0, Mth.sin(s.gait + this.step + s.gallop * this.leap)) * Math.min(1, 2 * s.step) * (1 + 0.4F * s.run);
            by = (this.aside ? 0.95F : 0.24F) + 0.06F * idle + (this.aside ? 0.4F : 0.95F) * raise + 0.45F * Math.max(0, s.fold);
        }
        this.bend(by * grown * s.loose);
    }

    boolean isBent() {
        return this.turned[STEPS] != 0;
    }

    private void bend(float by) {
        by = Math.clamp(by, -this.most, this.most);
        float span = (this.to - this.from) / STEPS;
        this.turned[0] = -by / 2;
        this.down[0] = this.from * Mth.cos(by / 2);
        this.back[0] = this.from * Mth.sin(-by / 2);
        for (int i = 1; i <= STEPS; i++) {
            float middle = by * (ParasiteRenderState.smooth((i - 0.5F) / STEPS) - 0.5F);
            this.turned[i] = by * (ParasiteRenderState.smooth(i / (float) STEPS) - 0.5F);
            this.down[i] = this.down[i - 1] + span * Mth.cos(middle);
            this.back[i] = this.back[i - 1] + span * Mth.sin(middle);
        }
    }

    /** Where the middle of the limb is that was at this height, and how far it is turned there: down, back and the angle. */
    void find(float y, Vector3f out) {
        float t = Math.clamp((y - this.from) / (this.to - this.from) * STEPS, 0, STEPS);
        int i = Math.min((int) t, STEPS - 1);
        float angle = Mth.lerp(t - i, this.turned[i], this.turned[i + 1]);
        float beyond = y < this.from ? y - this.from : Math.max(0, y - this.to);
        out.set(Mth.lerp(t - i, this.down[i], this.down[i + 1]) + beyond * Mth.cos(angle), Mth.lerp(t - i, this.back[i], this.back[i + 1]) + beyond * Mth.sin(angle), angle);
    }

    /** What the bend does to a thing that sits at this height. */
    private Matrix4f at(float y) {
        Vector3f now = new Vector3f();
        this.find(y, now);
        return new Matrix4f(this.out).translate(0, now.x, now.y).rotateX(now.z).translate(0, -y, 0).mul(this.in);
    }

    /** The other way round, for boxes that already hang on something that sits there. */
    Matrix4f undo(float y) {
        Vector3f now = new Vector3f();
        this.find(y, now);
        return new Matrix4f().translate(0, y, 0).rotateX(-now.z).translate(0, -now.x, -now.y);
    }
}
