package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * What a grown part does with its body: legs step and bend their knees, arms reach and tear, tentacles and tails are dragged
 * along and swing on. All of it follows from the name of the part, where it grows and which way it points, so nothing has
 * to be written into the models. Angles are in radians, and directions are those of the model: down is y, the front is -z
 * and its left is x.
 */
final class Limb {
    private enum Role {
        LEG, ARM, BLADE, TENDRIL, TAIL, NECK, DRAPE, FINGER, HEAD, WING, HOST_LEG, HOST_ARM
    }

    /** Where a part hangs: the resting place of its parent, seen from the whole model. */
    record Place(Matrix4f at, @Nullable String hostLeg) {
        static final Place ROOT = new Place(new Matrix4f(), null);

        Place in(PartPose pose, String bone) {
            return new Place(new Matrix4f(this.at).mul(matrix(pose)), this.hostLeg == null && bone.contains("leg") ? bone : this.hostLeg);
        }

        Place in(JsonObject part) {
            String name = part.get("name").getAsString();
            return new Place(new Matrix4f(this.at).mul(matrix(pose(part))), this.hostLeg == null && isHostLeg(name) ? name : this.hostLeg);
        }
    }

    /** What all parts of one limb share. */
    private record Chain(String name, Role role, int length, float phase, float side, float step, float leap, boolean onLeg, float forward) {
    }

    private static final Set<String> TENDRILS = Set.of("tentacle", "root", "lip", "throat", "tongue", "vein", "marrow", "reacher", "coil", "sinew", "gut", "sting", "stinger", "feeler", "bow_string");
    private static final Set<String> DRAPES = Set.of("robe", "string", "strap", "weed", "frond", "web", "net", "rag", "skin", "drape", "hood", "banner", "strip", "thread", "strand", "antenna",
            "lure", "stalk", "stem", "ear", "kype", "wail", "drip", "lantern", "bell", "watch", "ware", "bug", "mushroom", "twig", "coral", "branch", "chain", "feather", "flap", "lapel", "fringe", "cage");
    private static final Set<String> HEADS = Set.of("head", "small_head", "hatchling", "beast", "visage", "somebody", "swine", "rider", "guest", "caught", "boar", "mule", "copy", "face");
    private static final Set<String> WINGS = Set.of("wing", "sail", "vane", "fin", "flipper", "fluke", "wing_bone", "pinion", "feathers");
    private static final Set<String> MOUTHS = Set.of("jaw", "lip", "petal", "petal_hinge", "petal_tip", "mandible", "tusk", "fang", "beak", "gape", "tongue", "nip", "pincer", "side_jaw", "ear_jaw", "lamprey", "maw", "lid");
    private static final Set<String> HANDS = Set.of("finger", "claw", "hand", "thumb", "talon", "nail", "wrist", "fist", "hook");

    private final Chain chain;
    private final int index;
    /** How far out on the limb this part is, from 0 to 1, and how much of the bend of the whole limb it takes. */
    private final float out;
    private final float share;
    private final float rest;
    // The axes to turn round, as seen by the parent: so that the end goes back, up, in, to its left, bends further, and those of the whole model.
    private final Vector3f back;
    private final Vector3f up;
    private final Vector3f in;
    private final Vector3f bend;
    private final Vector3f x;
    private final Vector3f y;
    private final Vector3f z;
    // Turns an angle round an axis into changes of the three rotations of the part.
    private final boolean steep;
    private final float cy;
    private final float sy;
    private final float cz;
    private final float sz;

    private Limb(Chain chain, int index, Matrix4f parent, PartPose pose, Vector3f end, Vector3f before) {
        this.chain = chain;
        this.index = index;
        int n = Math.max(1, chain.length);
        this.out = (index + 0.5F) / n;
        this.share = 2F * (index + 1) / (n * (n + 1));
        Matrix3f turned = parent.normal(new Matrix3f());
        for (int i = 0; i < 3; i++) {
            Vector3f column = turned.getColumn(i, new Vector3f());
            turned.setColumn(i, column.normalize());
        }
        Matrix3f seen = new Matrix3f(turned).transpose();
        float length = Math.max(1.0E-3F, end.length());
        this.back = seen.transform(new Vector3f(end).cross(0, 0, 1).div(length));
        this.up = seen.transform(new Vector3f(end).cross(0, -1, 0).div(length));
        this.in = seen.transform(new Vector3f(end).cross(-chain.side, 0, 0).div(length));
        this.x = seen.transform(new Vector3f(1, 0, 0));
        this.y = seen.transform(new Vector3f(0, 1, 0));
        this.z = seen.transform(new Vector3f(0, 0, 1));
        Vector3f along = new Matrix4f(parent).mul(matrix(pose)).transformDirection(new Vector3f(0, 1, 0)).normalize();
        Vector3f hinge = before.lengthSquared() < 1.0E-4 ? new Vector3f() : new Vector3f(before).normalize().cross(along);
        this.rest = (float) Math.asin(Math.min(1, hinge.length()));
        this.bend = seen.transform(hinge.length() < 0.06F ? new Vector3f(1, 0, 0) : hinge.normalize());
        this.cy = Mth.cos(pose.yRot());
        this.sy = Mth.sin(pose.yRot());
        this.cz = Mth.cos(pose.zRot());
        this.sz = Mth.sin(pose.zRot());
        this.steep = Mth.abs(this.cy) < 0.5F;
    }

    // ------------------------------------------------------------ finding out what it is

    static boolean isHostLeg(String name) {
        return (name.startsWith("right_") || name.startsWith("left_")) && name.endsWith("leg");
    }

    static String base(String name) {
        int cut = name.lastIndexOf('_');
        return cut > 0 && cut < name.length() - 1 && name.chars().skip(cut + 1).allMatch(Character::isDigit) ? name.substring(0, cut) : name;
    }

    private static @Nullable Role role(String base, int length, boolean moves) {
        return switch (base) {
            case "leg", "stilt", "thigh" -> Role.LEG;
            case "arm", "bigarm", "club" -> Role.ARM;
            case "scythe" -> Role.BLADE;
            case "tail" -> Role.TAIL;
            case "neck", "worm", "trunk" -> Role.NECK;
            case "finger", "thumb" -> Role.FINGER;
            case "right_arm", "left_arm" -> Role.HOST_ARM;
            default -> isHostLeg(base) ? Role.HOST_LEG : TENDRILS.contains(base) && length > 2 ? Role.TENDRIL : HEADS.contains(base) ? Role.HEAD
                    : WINGS.contains(base) ? Role.WING : DRAPES.contains(base) && (moves || length > 1) ? Role.DRAPE : null;
        };
    }

    /** The limb that begins or goes on with this part, or null. `parent` is that of the part it hangs on. */
    static @Nullable Limb of(JsonObject json, Place place, @Nullable JsonObject above, @Nullable Limb parent) {
        String base = base(json.get("name").getAsString());
        PartPose pose = pose(json);
        if (above != null && parent != null && parent.chain.name.equals(base)) {
            Vector3f before = parent.index == 0 && parent.chain.role != Role.FINGER && !above.has("boxes") ? new Vector3f() : place.at.transformDirection(new Vector3f(0, 1, 0));
            return new Limb(parent.chain, parent.index + 1, place.at, pose, end(json, place.at), before);
        }
        int length = length(json, base);
        Role role = role(base, length, json.has("anim"));
        if (role == null) {
            return null;
        }
        Matrix4f at = new Matrix4f(place.at).mul(matrix(pose));
        Vector3f from = at.getTranslation(new Vector3f());
        float side = Mth.abs(from.x) > 0.6F ? Math.signum(from.x) : 0;
        int hash = Mth.murmurHash3Mixer(Float.floatToIntBits(Math.round(from.x * 8)) * 31 + Float.floatToIntBits(Math.round(from.y * 8)) * 17 + Float.floatToIntBits(Math.round(from.z * 8)) + base.hashCode());
        float phase = (hash >>> 12 & 0xFFF) / 4096F * Mth.TWO_PI;
        String leg = place.hostLeg != null ? place.hostLeg : role == Role.HOST_LEG ? base : null;
        float step = leg != null ? step(leg) : (side > 0 ? Mth.PI : 0) + from.z * 0.4F;
        // things that reach forward can get at a meal
        Chain chain = new Chain(base, role, length, phase, side, step, leg != null ? leap(leg) : leap(side <= 0), place.hostLeg != null, Math.clamp(0.75F - from.z * 0.06F, 0.25F, 1));
        return new Limb(chain, 0, place.at, pose, end(json, place.at), new Vector3f());
    }

    /** When the game moves this leg: right hind legs go with left front legs. */
    static float step(String leg) {
        boolean right = leg.contains("right");
        boolean front = leg.contains("front") || leg.contains("mid") && !leg.contains("middle");
        return right == front ? Mth.PI : 0;
    }

    /** How much later it moves that leg in a gallop: the hind legs push off nearly together, and the front legs catch the body. */
    static float leap(String leg) {
        return leap(leg.contains("right"));
    }

    private static float leap(boolean right) {
        return right ? -0.3F : 0.3F - Mth.PI;
    }

    /** What takes a leg that the game has already moved from the walk to the gallop. */
    private static float gallop(ParasiteRenderState s, float step, float leap) {
        return s.gallop == 0 ? 0 : s.step * (Mth.cos(s.gait + step + s.gallop * leap) - Mth.cos(s.gait + step));
    }

    private static int length(JsonObject json, String base) {
        int n = 1;
        for (JsonObject next = next(json, base); next != null; next = next(next, base)) {
            n++;
        }
        return n;
    }

    static @Nullable JsonObject next(JsonObject json, String base) {
        if (json.has("children")) {
            for (JsonElement e : json.getAsJsonArray("children")) {
                if (base(e.getAsJsonObject().get("name").getAsString()).equals(base)) {
                    return e.getAsJsonObject();
                }
            }
        }
        return null;
    }

    /** From the start of a part to the far end of the limb, as seen from the whole model. */
    private static Vector3f end(JsonObject json, Matrix4f parent) {
        String base = base(json.get("name").getAsString());
        Matrix4f at = new Matrix4f(parent).mul(matrix(pose(json)));
        Vector3f from = at.getTranslation(new Vector3f());
        JsonObject last = json;
        for (JsonObject next = next(json, base); next != null; next = next(next, base)) {
            at.mul(matrix(pose(next)));
            last = next;
        }
        Vector3f tip = new Vector3f(0, 1, 0);
        if (last.has("boxes")) {
            JsonObject box = last.getAsJsonArray("boxes").get(0).getAsJsonObject();
            JsonArray o = box.getAsJsonArray("from");
            JsonArray d = box.getAsJsonArray("size");
            tip = last == json ? new Vector3f(o.get(0).getAsFloat() + d.get(0).getAsFloat() / 2, o.get(1).getAsFloat() + d.get(1).getAsFloat() / 2, o.get(2).getAsFloat() + d.get(2).getAsFloat() / 2)
                    : new Vector3f(0, o.get(1).getAsFloat() + d.get(1).getAsFloat(), 0);
        }
        Vector3f way = at.transformPosition(tip).sub(from);
        return way.lengthSquared() < 1.0E-3 ? new Vector3f(0, 1, 0) : way;
    }

    static PartPose pose(JsonObject json) {
        float[] pos = ParasiteLook.floats(json, "pos", 0);
        float[] rot = ParasiteLook.floats(json, "rot", 0);
        float[] scale = ParasiteLook.floats(json, "scale", 1);
        return new PartPose(pos[0], pos[1], pos[2], rot[0], rot[1], rot[2], scale[0], scale[1], scale[2]);
    }

    static Matrix4f matrix(PartPose pose) {
        return new Matrix4f().translation(pose.x(), pose.y(), pose.z()).rotateZYX(pose.zRot(), pose.yRot(), pose.xRot()).scale(pose.xScale(), pose.yScale(), pose.zScale());
    }

    // ------------------------------------------------------------ moving

    /** Steps that a file gives to a leg are done here instead. */
    boolean walks() {
        return this.chain.role == Role.LEG && !this.chain.onLeg;
    }

    /** Whether this is a part of a limb with joints. */
    boolean bends() {
        return this.chain.length > 1;
    }

    /** Whether it winds around other things, so that what is near its middle has nothing to do with it. */
    boolean winds() {
        return this.chain.role == Role.TENDRIL;
    }

    void apply(ModelPart part, ParasiteRenderState s) {
        float back = 0;
        float up = 0;
        float in = 0;
        float bend = 0;
        float x = 0;
        float y = 0;
        float z = 0;
        float ph = this.chain.phase;
        float f = s.flow;
        float k = this.out;
        float eat = s.eat * this.chain.forward;
        float bite = s.bites * Mth.TWO_PI;
        float turn = this.chain.side >= 0 ? 0 : Mth.PI; // the hands take turns
        float swing = s.huge ? 0 : s.stride;
        switch (this.chain.role) {
            case LEG -> {
                float g = s.gait + this.chain.step + s.gallop * this.chain.leap;
                float raise = Math.max(0, Mth.sin(g)) * Math.min(1, 2 * s.step);
                if (this.index == 0 && !this.chain.onLeg) { // forward in the air and back on the ground
                    back = Mth.cos(g) * s.step + 0.05F * Mth.sin(f * 0.045F + ph) - 0.25F * s.fold;
                    up = (0.4F + 0.2F * s.run) * raise + 0.05F * Math.max(0, Mth.sin(f * 0.037F + ph * 2)) + 0.3F * s.fold + 0.25F * s.lift;
                    x = -s.pitch;
                    y = -s.yaw;
                    z = -s.roll;
                } else if (this.index > 1) {
                    bend = (this.index == 2 ? 0.6F : 0.4F) * (1 + 0.5F * s.run) * raise + 0.45F * s.fold + 0.05F * Mth.sin(f * 0.05F + ph - this.index);
                }
            }
            case ARM -> {
                if (this.index == 0) {
                    back = -0.95F * s.fore + 0.35F * s.trail + 0.5F * Mth.cos(s.gait + turn) * swing + 0.2F * Mth.sin(f * 0.061F + ph) - 0.22F * s.rage
                            + s.run * (0.35F * s.ease * Mth.cos(s.gait + turn) - 0.25F) - eat * (0.45F + 0.4F * Mth.cos(bite * 0.5F + turn));
                    up = 0.95F * s.lift + 0.16F * s.rage + 0.16F * Mth.sin(f * 0.047F + ph * 1.7F) - 0.35F * s.heave - eat * (0.1F + 0.3F * Mth.sin(bite * 0.5F + turn));
                    in = 0.9F * Math.max(0, s.fore) * Math.max(0, s.fold) + 0.12F * Mth.sin(f * 0.053F + ph * 0.6F) + 0.25F * eat;
                    y = -0.4F * s.swing + 0.8F * s.sweep;
                } else if (this.index > 1) {
                    float lag = f * 0.071F + ph - this.index * 0.9F;
                    bend = 0.24F * Mth.sin(lag) + 0.8F * s.fold - 0.5F * s.foreLate + 0.12F * s.rage + 0.34F * Mth.sin(s.gait + turn - 0.9F) * swing
                            + eat * (0.3F + 0.45F * Mth.sin(bite * 0.5F + turn + 1.3F));
                    bend = Math.clamp(bend, -0.85F * this.rest, 2.4F - this.rest);
                }
            }
            case BLADE -> {
                if (this.index == 0) {
                    back = -0.7F * s.fore + 0.28F * s.trail + 0.12F * Mth.sin(f * 0.049F + ph) + 0.14F * Mth.cos(s.gait + turn) * s.stride;
                    up = 1.05F * s.lift + 0.22F * s.rage + 0.13F * Mth.sin(f * 0.055F + ph) - 0.3F * s.heave + eat * 0.42F * Mth.sin(bite * 0.5F + turn);
                    y = -0.35F * s.swing + 0.9F * s.sweep;
                } else if (this.index > 1) {
                    bend = 0.13F * Mth.sin(f * 0.055F + ph - this.index) + 0.45F * s.fold - 0.4F * s.foreLate - 0.3F * eat * Mth.sin(bite * 0.5F + turn - 0.6F);
                    bend = Math.clamp(bend, -0.85F * this.rest, 2.4F - this.rest);
                }
            }
            case TENDRIL -> {
                float fore = Mth.lerp(k, s.fore, s.foreLate);
                float wave = f * 0.077F + ph - k * 3.6F;
                back = this.share * (s.trail - 1.2F * fore + 0.35F * s.stride * Mth.sin(s.gait + ph - k * 2.6F) - eat * (0.55F + 0.4F * Mth.sin(bite + ph - k * 1.8F)));
                up = this.share * (1.1F * Mth.lerp(k, s.lift, s.liftLate) - 0.95F * s.heave + 0.42F * Mth.sin(wave) - eat * (0.6F + 0.35F * Mth.cos(bite - k * 1.4F)));
                y = this.share * (-0.95F * s.swing + 1.4F * Mth.lerp(k, s.sweep, s.sweepLate) + 0.4F * s.stride * Mth.sin(s.gait * 0.5F + ph - k * 2.6F) + 0.5F * Mth.sin(wave * 0.83F + 1.3F));
                bend = this.share * 1.3F * s.fold;
            }
            case TAIL -> {
                float wave = f * 0.063F + ph - k * 2.3F;
                back = this.share * 0.3F * s.trail;
                up = this.share * (0.7F * Mth.lerp(k, s.lift, s.liftLate) - 0.9F * s.heave + 0.5F * s.rage + 0.4F * s.eat + 0.22F * Mth.sin(wave * 0.7F + 2));
                y = this.share * (-1.1F * s.swing - 1.5F * Mth.lerp(k, s.sweep, s.sweepLate) + 0.8F * s.stride * Mth.sin(s.gait - k * 2.6F) + 0.55F * Mth.sin(wave) + 0.4F * s.eat * Mth.sin(bite * 0.5F - k * 2));
                bend = this.share * 0.6F * s.fold;
            }
            case NECK -> {
                float nod = ParasiteRenderState.nod(s.bites + (ph - Mth.PI) * 0.05F);
                float wave = f * 0.055F + ph - k * 1.7F;
                back = this.share * (0.55F * s.trail - 0.95F * Mth.lerp(k, s.fore, s.foreLate) - eat * (0.65F + 0.25F * nod));
                up = this.share * (0.4F * Mth.sin(wave * 1.2F) + 0.75F * s.crane + 0.3F * s.rage + 0.35F * s.stride * Mth.sin(2 * s.gait + ph - k * 1.5F) - 0.5F * s.heave
                        + 0.35F * Mth.lerp(k, s.lift, s.liftLate) - eat * (0.75F + 0.5F * nod));
                y = this.share * (0.55F * Mth.sin(wave) - 0.7F * s.swing + 1.1F * Mth.lerp(k, s.sweep, s.sweepLate) + 0.3F * s.stride * Mth.sin(s.gait + ph - k * 1.5F) + 0.5F * eat * Mth.sin(bite * 0.5F + 0.7F - k));
                bend = this.share * 0.7F * s.fold;
            }
            case DRAPE -> {
                float wave = f * 0.069F + ph - k * 2.4F;
                back = this.share * (0.75F * s.trail + 0.12F * s.stride * Mth.sin(s.gait * 2 + ph - k * 2));
                up = this.share * (-0.7F * s.heave + 0.14F * Mth.sin(wave) + 0.3F * Mth.lerp(k, s.lift, s.liftLate));
                y = this.share * (-0.6F * s.swing + 0.6F * Mth.lerp(k, s.sweep, s.sweepLate) + 0.12F * Mth.sin(wave * 0.8F + 1));
                z = this.share * 0.22F * s.stride * Mth.sin(s.gait + ph - k);
            }
            case FINGER -> bend = Math.clamp(0.14F * Mth.sin(f * 0.083F + ph - this.index * 0.6F) + 0.3F * s.fold - 0.2F * s.rage + 0.35F * eat * Mth.sin(bite * 0.5F + ph), -0.8F * this.rest - 0.12F, 1.2F);
            case HEAD -> { // lolls, nods with the steps and goes for the meat
                float nod = ParasiteRenderState.nod(s.bites + ph * 0.06F);
                x = 0.1F * Mth.sin(f * 0.055F + ph * 1.4F) + 0.09F * s.stride * Mth.sin(2 * s.gait + ph) - 0.5F * s.crane - 0.22F * (s.run - s.gallop) + eat * (0.22F + 0.26F * nod);
                y = 0.15F * Mth.sin(f * 0.033F + ph * 0.7F) - 0.25F * s.swing + 0.4F * s.sweepLate + 0.22F * eat * Mth.sin(bite * 0.5F + 0.8F);
                z = 0.16F * Mth.sin(f * 0.041F + ph) + 0.1F * s.stride * Mth.sin(s.gait + ph);
            }
            case WING -> {
                up = -0.45F * s.heave + 0.4F * s.lift + 0.1F * Mth.sin(f * 0.07F + (this.chain.side >= 0 ? 0 : 0.4F)) + 0.12F * s.stride * Mth.sin(s.gait);
                back = 0.25F * s.trail + 0.2F * s.fold;
            }
            case HOST_LEG -> {
                if (this.index == 0) {
                    x = gallop(s, this.chain.step, this.chain.leap) - s.pitch;
                    y = -s.yaw;
                    z = -s.roll;
                }
            }
            case HOST_ARM -> {
                x = armX(s, this.chain.side >= 0, ph);
                z = armZ(s, this.chain.side >= 0);
            }
        }
        turn(part, back * this.back.x + up * this.up.x + in * this.in.x + bend * this.bend.x + x * this.x.x + y * this.y.x + z * this.z.x,
                back * this.back.y + up * this.up.y + in * this.in.y + bend * this.bend.y + x * this.x.y + y * this.y.y + z * this.z.y,
                back * this.back.z + up * this.up.z + in * this.in.z + bend * this.bend.z + x * this.x.z + y * this.y.z + z * this.z.z);
    }

    /** Turns a part round an axis that its parent sees. */
    private void turn(ModelPart part, float ax, float ay, float az) {
        if (this.steep) {
            float angle = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            if (angle < 1.0E-4F) {
                return;
            }
            Vector3f to = new Matrix3f().rotation(angle, ax / angle, ay / angle, az / angle).rotateZYX(part.zRot, part.yRot, part.xRot).getEulerAnglesZYX(new Vector3f());
            part.setRotation(to.x, to.y, to.z);
            return;
        }
        float dx = (this.cz * ax + this.sz * ay) / this.cy;
        part.xRot += dx;
        part.yRot += this.cz * ay - this.sz * ax;
        part.zRot += az + this.sy * dx;
    }

    static float armX(ParasiteRenderState s, boolean left, float phase) {
        float turn = left ? 0 : Mth.PI;
        return 0.1F * Mth.sin(s.flow * 0.053F + phase) - 0.75F * s.pitch + 0.35F * s.trail - 1.05F * s.fore - 0.5F * Math.max(0, s.lift) - s.eat * (0.55F + 0.4F * Mth.cos(s.bites * Mth.PI + turn))
                + 0.42F * s.stride * Mth.cos(s.gait + turn) + 0.12F * s.stride * Mth.sin(s.gait * 2 + turn) + s.run * (0.6F * s.ease * Mth.cos(s.gait + turn) - 0.3F);
    }

    static float armZ(ParasiteRenderState s, boolean left) {
        float side = left ? -1 : 1; // out to the side
        return side * (0.09F * Mth.sin(s.flow * 0.041F + (left ? 1 : 0)) + 0.06F + 0.75F * Math.max(0, s.lift) - 0.3F * Math.max(0, s.fore) * Math.max(0, s.fold)) + 0.4F * s.sweep - 0.5F * s.roll;
    }

    // ------------------------------------------------------------ parts that open and close

    /** Whether the movements for an attack are those of a mouth or a hand, which have more to do than that. */
    static int grip(String name) {
        String base = base(name);
        return MOUTHS.contains(base) ? 1 : HANDS.contains(base) ? 2 : 0;
    }

    /** How far a mouth is open or a hand is closed. */
    static float gripped(int kind, ParasiteRenderState s, float strike, float phase) {
        if (kind == 1) {
            float idle = 0.14F * Math.max(0, Mth.sin(s.flow * 0.063F + phase * 5));
            return Math.max(strike, Math.max(idle, Math.max(s.bite, s.eat * ParasiteRenderState.gape(s.bites + phase * 0.05F))));
        }
        return Math.max(strike, Math.max(0.16F + 0.16F * Mth.sin(s.flow * 0.079F + phase * 5), s.eat * (0.5F + 0.5F * Mth.sin(s.bites * Mth.PI + phase))));
    }

    /** A bone of the mob itself. The same head that is moved here carries what grew on it. */
    record Host(ModelPart part, String name, int order, float phase) {
        static @Nullable Host of(ModelPart part, String name, int order) {
            boolean known = name.equals("head") || name.equals("head_parts") || name.equals("neck") || name.endsWith("_head") || name.equals("right_arm") || name.equals("left_arm")
                    || isHostLeg(name) || name.startsWith("tail") || name.matches("tentacle\\d");
            return known ? new Host(part, name, order, (name.hashCode() * 0x9E3779B9 >>> 20) / 4096F * Mth.TWO_PI) : null;
        }

        void apply(ParasiteRenderState s) {
            float own = s.seed * 0.7F + this.phase;
            float f = s.flow;
            if (this.name.contains("leg")) {
                this.part.xRot += gallop(s, step(this.name), leap(this.name)) - s.pitch;
                this.part.yRot -= s.yaw;
                this.part.zRot -= s.roll;
            } else if (this.name.endsWith("_arm")) {
                this.part.xRot += armX(s, this.name.startsWith("left"), own);
                this.part.zRot += armZ(s, this.name.startsWith("left"));
            } else if (this.name.startsWith("tail")) {
                float share = this.order == 0 ? 0.5F : 0.35F;
                this.part.yRot += share * (0.45F * Mth.sin(f * 0.067F + own - this.order * 0.9F) + 0.7F * s.stride * Mth.sin(s.gait - this.order * 0.9F) - s.swing - 1.2F * s.sweepLate);
                this.part.xRot += share * (0.6F * s.heave + 0.3F * s.rage);
            } else if (this.name.startsWith("tentacle")) {
                this.part.xRot += 0.7F * s.trail + 0.14F * Mth.sin(f * 0.061F + own) - 0.5F * s.fore - 0.4F * s.eat;
                this.part.zRot += 0.12F * Mth.sin(f * 0.049F + own * 1.7F) + 0.4F * s.sweepLate;
            } else { // a head too heavy for its neck
                float nod = ParasiteRenderState.nod(s.bites);
                float loose = 0.35F + 0.65F * s.loose;
                this.part.xRot += loose * (0.07F * Mth.sin(f * 0.057F + own) + 0.09F * s.stride * Mth.sin(2 * s.gait + 0.6F)) - 0.5F * s.crane - 0.22F * (s.run - s.gallop) + s.eat * (0.24F + 0.24F * nod);
                this.part.yRot += loose * 0.09F * Mth.sin(f * 0.031F + own) - 0.2F * s.swing + 0.35F * s.sweepLate + 0.24F * s.eat * Mth.sin(s.bites * Mth.PI + 0.8F);
                this.part.zRot += loose * (0.13F * Mth.sin(f * 0.043F + own) + 0.09F * s.stride * Mth.sin(s.gait + 1)) - 0.4F * s.roll;
            }
        }
    }
}
