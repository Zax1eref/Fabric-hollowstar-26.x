package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Whatever sits on a limb and is not a part of it in the file: the head on a neck, the foot under a leg, the axe at the end of an arm.
 * {@link Limb} bends the limb, and this takes along what sits there, so that nothing is left hanging in the air. It is found by where it is.
 */
final class Held {
    /** In pixels: how near to the end of a limb, or to one of its joints, something has to be to sit on it. */
    private static final float AT_END = 4.5F;
    private static final float AT_JOINT = 2;
    private static final float SHORTEST = 6;
    /** These grow anywhere on a limb, not only where it ends or bends, and at most this far from its skin. */
    private static final Set<String> GROWING = Set.of("spike", "claw", "twig", "eye", "plate", "harpoon", "barb", "hook", "feather");
    private static final float AT_SKIN = 1.2F;
    /** These only lie next to the end of something that winds around them, or are carried by more than one. */
    private static final Set<String> FREE = Set.of("teeth", "belly", "mass", "wall");
    /** These hang from where they are, so they turn only a little with it. */
    private static final Set<String> HANGING = Set.of("string", "bell", "lantern", "cage", "caught", "chain", "ware", "drip", "weed", "rag", "lure");
    private static final float HANGS = 0.35F;

    private final ModelPart part;
    private final List<ModelPart> limb;
    private final Matrix4f from;
    private final Quaternionf rest;
    private final float turns;

    private Held(ModelPart part, List<ModelPart> limb, boolean hangs) {
        this.part = part;
        this.limb = limb;
        Matrix4f at = new Matrix4f();
        limb.forEach(piece -> at.mul(Limb.matrix(piece.getInitialPose())));
        this.rest = at.getNormalizedRotation(new Quaternionf()).conjugate();
        this.from = at.invert(new Matrix4f());
        this.turns = hangs ? HANGS : 1;
    }

    /** What it sits on. */
    ModelPart holder() {
        return this.limb.getFirst();
    }

    /** After the limb has moved. */
    void follow() {
        Matrix4f now = new Matrix4f();
        for (ModelPart piece : this.limb) {
            now.translate(piece.x, piece.y, piece.z).rotateZYX(piece.zRot, piece.yRot, piece.xRot).scale(piece.xScale, piece.yScale, piece.zScale);
        }
        Quaternionf turn = now.getNormalizedRotation(new Quaternionf()).mul(this.rest);
        if (this.turns < 1) {
            turn = new Quaternionf().slerp(turn, this.turns);
        }
        Vector3f at = now.mul(this.from).transformPosition(new Vector3f(this.part.x, this.part.y, this.part.z));
        Vector3f way = turn.mul(new Quaternionf().rotationZYX(this.part.zRot, this.part.yRot, this.part.xRot)).getEulerAnglesZYX(new Vector3f());
        this.part.setPos(at.x, at.y, at.z);
        this.part.setRotation(way.x, way.y, way.z);
    }

    /** From one end to the other. Where both are the same it is an end or a joint, otherwise it is all that lies between two of them. */
    private record Place(List<ModelPart> limb, Vector3f at, Vector3f to, float near) {
        /** Below 1 if something at this place sits on it. */
        float far(PartPose pose) {
            Vector3f from = new Vector3f(pose.x(), pose.y(), pose.z()).sub(this.at);
            Vector3f along = new Vector3f(this.to).sub(this.at);
            float length = along.lengthSquared();
            return from.sub(along.mul(length == 0 ? 0 : Math.clamp(from.dot(along) / length, 0, 1))).length() / this.near;
        }
    }

    /** Everything among `parts` that sits on one of the `limbs`, those first that others sit on. */
    static List<RigModel.Bone> find(JsonArray parts, Map<String, ModelPart> built, Map<String, Limb> limbs) {
        Map<String, List<Place>> places = new HashMap<>();
        for (JsonElement e : parts) {
            JsonObject json = e.getAsJsonObject();
            String name = json.get("name").getAsString();
            Limb limb = limbs.get(name);
            if (limb != null && built.containsKey(name) && limb.bends()) {
                places.put(name, places(json, built.get(name), limb));
            }
        }
        List<Place> bodies = new ArrayList<>();
        for (JsonElement e : places.isEmpty() ? new JsonArray() : parts) {
            JsonObject json = e.getAsJsonObject();
            if (!GROWING.contains(Limb.base(json.get("name").getAsString())) && !limbs.containsKey(json.get("name").getAsString())) {
                bodies(json, new Matrix4f(), bodies);
            }
        }
        Map<String, String> holders = new HashMap<>();
        Map<String, Held> held = new HashMap<>();
        for (JsonElement e : places.isEmpty() ? new JsonArray() : parts) {
            JsonObject json = e.getAsJsonObject();
            String name = json.get("name").getAsString();
            ModelPart part = built.get(name);
            String base = Limb.base(name);
            if (part == null || FREE.contains(base)) {
                continue;
            }
            PartPose pose = part.getInitialPose();
            Place best = null;
            float least = 1;
            boolean grows = GROWING.contains(base) && bodies.stream().noneMatch(body -> body.far(pose) < 1);
            for (Map.Entry<String, List<Place>> entry : places.entrySet()) {
                if (entry.getKey().equals(name) || holds(holders, name, entry.getKey())) {
                    continue;
                }
                for (Place place : entry.getValue()) {
                    float far = place.at == place.to || grows && !base.equals(Limb.base(entry.getKey())) ? place.far(pose) : 1;
                    if (far < least) {
                        least = far;
                        best = place;
                        holders.put(name, entry.getKey());
                    }
                }
            }
            if (best != null) {
                held.put(name, new Held(part, best.limb, HANGING.contains(base)));
            }
        }
        List<RigModel.Bone> out = new ArrayList<>();
        while (!held.isEmpty()) {
            for (String name : List.copyOf(held.keySet())) {
                if (!held.containsKey(holders.get(name))) {
                    Held one = held.remove(name);
                    out.add(new RigModel.Bone(one.part, List.of(), null, 0, 0, one));
                }
            }
        }
        return out;
    }

    /** Whether `one` already sits on `other`, or on something that does. */
    private static boolean holds(Map<String, String> holders, String one, String other) {
        for (String at = holders.get(other); at != null; at = holders.get(at)) {
            if (at.equals(one)) {
                return true;
            }
        }
        return false;
    }

    private static List<Place> places(JsonObject json, ModelPart root, Limb limb) {
        List<Place> out = new ArrayList<>();
        List<ModelPart> limbs = new ArrayList<>(List.of(root));
        Matrix4f at = Limb.matrix(root.getInitialPose());
        Vector3f from = at.getTranslation(new Vector3f());
        String base = Limb.base(json.get("name").getAsString());
        JsonObject last = json;
        ModelPart part = root;
        Matrix4f before = new Matrix4f(at);
        for (JsonObject next = Limb.next(json, base); next != null; next = Limb.next(next, base)) {
            String name = next.get("name").getAsString();
            if (!part.hasChild(name)) {
                return out;
            }
            part = part.getChild(name);
            at.mul(Limb.matrix(part.getInitialPose()));
            Vector3f joint = at.getTranslation(new Vector3f());
            if (joint.distance(from) > SHORTEST && !limb.winds()) {
                out.add(new Place(List.copyOf(limbs), joint, joint, AT_JOINT));
            }
            skin(last, before, limbs, from, out);
            before = new Matrix4f(at);
            limbs.add(part);
            last = next;
        }
        if (last.has("boxes")) {
            JsonObject box = last.getAsJsonArray("boxes").get(0).getAsJsonObject();
            Vector3f tip = at.transformPosition(new Vector3f(0, box.getAsJsonArray("from").get(1).getAsFloat() + box.getAsJsonArray("size").get(1).getAsFloat(), 0));
            if (tip.distance(from) > SHORTEST) {
                out.add(new Place(List.copyOf(limbs), tip, tip, AT_END));
            }
            skin(last, at, limbs, from, out);
        }
        return out;
    }

    /** Everywhere on one part of a limb, unless it is where the limb begins. */
    private static void skin(JsonObject json, Matrix4f at, List<ModelPart> limbs, Vector3f from, List<Place> out) {
        if (json.has("boxes")) {
            JsonObject box = json.getAsJsonArray("boxes").get(0).getAsJsonObject();
            JsonArray size = box.getAsJsonArray("size");
            float low = box.getAsJsonArray("from").get(1).getAsFloat();
            Vector3f end = at.transformPosition(new Vector3f(0, low + size.get(1).getAsFloat(), 0));
            if (end.distance(from) > SHORTEST) {
                float wide = Math.max(size.get(0).getAsFloat(), size.get(2).getAsFloat()) / 2 * at.getScale(new Vector3f()).x;
                out.add(new Place(List.copyOf(limbs), at.transformPosition(new Vector3f(0, low, 0)), end, wide + AT_SKIN));
            }
        }
    }

    /** What does not bend. Things that grow on this stay there, however near a limb is. */
    private static void bodies(JsonObject json, Matrix4f above, List<Place> out) {
        Matrix4f at = new Matrix4f(above).mul(Limb.matrix(Limb.pose(json)));
        float scale = at.getScale(new Vector3f()).x;
        for (JsonElement e : json.has("boxes") ? json.getAsJsonArray("boxes") : new JsonArray()) {
            JsonArray low = e.getAsJsonObject().getAsJsonArray("from");
            JsonArray size = e.getAsJsonObject().getAsJsonArray("size");
            Vector3f middle = new Vector3f();
            int longest = 0;
            for (int k = 0; k < 3; k++) {
                middle.setComponent(k, low.get(k).getAsFloat() + size.get(k).getAsFloat() / 2);
                longest = size.get(k).getAsFloat() > size.get(longest).getAsFloat() ? k : longest;
            }
            float wide = Math.max(size.get((longest + 1) % 3).getAsFloat(), size.get((longest + 2) % 3).getAsFloat()) / 2;
            float reach = Math.max(0, size.get(longest).getAsFloat() / 2 - wide);
            Vector3f from = new Vector3f(middle).setComponent(longest, middle.get(longest) - reach);
            Vector3f to = new Vector3f(middle).setComponent(longest, middle.get(longest) + reach);
            out.add(new Place(List.of(), at.transformPosition(from), at.transformPosition(to), wide * scale + AT_SKIN));
        }
        for (JsonElement e : json.has("children") ? json.getAsJsonArray("children") : new JsonArray()) {
            bodies(e.getAsJsonObject(), at, out);
        }
    }
}
