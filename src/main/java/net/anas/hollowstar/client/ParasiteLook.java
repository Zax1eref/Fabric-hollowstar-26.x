package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * One look of one parasite, read from assets/hollowstar/mob_models. A look is a vanilla model with the
 * game's own texture (the host), a texture over it (the infection) and everything that grew out of it.
 * Larvae have no host.
 */
public record ParasiteLook(@Nullable Host host, RigModel growth, RigModel farGrowth, RigModel growthGlow, Identifier growthTexture, Identifier growthGlowTexture) {
    public record Host(RigModel model, Identifier texture, int tint, Identifier overlay, Identifier overlayGlow) {
    }

    public static ParasiteLook load(EntityRendererProvider.Context context, String mob, int stage) {
        Identifier file = HollowStar.id("mob_models/" + mob + "/stage" + stage + ".json");
        String textures = "textures/entity/" + mob + "/stage" + stage + "_";
        JsonObject json;
        try (Reader reader = context.getResourceManager().openAsReader(file)) {
            json = GsonHelper.parse(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Missing parasite model " + file, e);
        }

        JsonArray parts = json.getAsJsonArray("parts");
        Host host = null;
        if (json.has("host")) {
            JsonObject h = json.getAsJsonObject("host");
            JsonArray tint = h.getAsJsonArray("tint");
            host = new Host(host(context, h, parts),
                    Identifier.parse(h.get("texture").getAsString()),
                    ARGB.color(tint.get(0).getAsInt(), tint.get(1).getAsInt(), tint.get(2).getAsInt()),
                    HollowStar.id(textures + "overlay.png"), HollowStar.id(textures + "overlay_glow.png"));
        }
        JsonArray size = json.getAsJsonArray("texture_size");
        Map<String, Joint> joints = host == null ? Map.of() : joints(host.model, parts);
        return new ParasiteLook(host,
                growth(parts, size, box -> true, joints),
                growth(parts, size, ParasiteLook::seenFromAfar, joints),
                growth(parts, size, box -> box.has("glow"), joints),
                HollowStar.id(textures + "growth.png"), HollowStar.id(textures + "growth_glow.png"));
    }

    /** The vanilla model, standing and moving the way the file says. */
    private static RigModel host(EntityRendererProvider.Context context, JsonObject host, JsonArray parts) {
        ModelPart root = context.bakeLayer(new ModelLayerLocation(Identifier.parse(host.get("layer").getAsString()), "main"));
        List<RigModel.Bone> bones = new ArrayList<>();
        for (JsonElement e : parts) {
            JsonObject json = e.getAsJsonObject();
            String name = json.get("name").getAsString();
            if (root.hasChild(name)) {
                addBone(root.getChild(name), json, bones, Limb.of(json, Limb.Place.ROOT, null, null));
            }
        }
        for (JsonElement hidden : host.getAsJsonArray("hide")) {
            root.getChild(hidden.getAsString()).visible = false;
        }
        return new RigModel(root, bones, new GrowthCube.View());
    }

    /** Knees and elbows for the limbs of the vanilla model that have none in the file. */
    private static Map<String, Joint> joints(RigModel host, JsonArray parts) {
        Map<String, Joint> joints = new HashMap<>();
        for (JsonElement e : parts) {
            JsonObject json = e.getAsJsonObject();
            String name = json.get("name").getAsString();
            if (Joint.isLimb(name) && host.root().hasChild(name) && !Joint.isJointed(json)) {
                ModelPart limb = host.root().getChild(name);
                Joint joint = Joint.of(limb, name, 0);
                if (joint != null) {
                    Joint.show(limb, true);
                    joints.put(name, joint);
                }
            }
        }
        host.joints.addAll(joints.values());
        return joints;
    }

    private static RigModel growth(JsonArray parts, JsonArray textureSize, Predicate<JsonObject> filter, Map<String, Joint> joints) {
        List<RigModel.Bone> bones = new ArrayList<>();
        GrowthCube.View view = new GrowthCube.View();
        Map<String, ModelPart> built = parts(parts, textureSize, filter, view, bones, Limb.Place.ROOT);
        RigModel model = new RigModel(new ModelPart(List.of(), built), bones, view);
        joints.forEach((name, joint) -> {
            if (built.containsKey(name)) {
                model.joints.add(joint);
                Map<String, ModelPart> children = new HashMap<>(((ModelPartAccessor) (Object) built.get(name)).hollowstar$children());
                ModelPart all = children.remove(name + "_growth");
                joint.carry(children.values(), null, bones, model.carried);
                if (all != null) {
                    joint.carry(((ModelPartAccessor) (Object) all).hollowstar$children().values(), all, bones, model.carried);
                }
            }
        });
        return model;
    }

    /** Builds the parts of a file. Parts that move are added to `bones`. `place` is where they hang. */
    static Map<String, ModelPart> parts(JsonArray parts, JsonArray textureSize, Predicate<JsonObject> filter, GrowthCube.View view, List<RigModel.Bone> bones, Limb.Place place) {
        return new Builder(textureSize.get(0).getAsInt(), textureSize.get(1).getAsInt(), filter, view).children(parts, bones, place, null, null);
    }

    /** Teeth, ribs and thin spikes are only a few pixels wide at a distance. */
    static boolean seenFromAfar(JsonObject box) {
        float[] size = floats(box, "size", 0);
        Arrays.sort(size);
        return size[1] > 2 || size[0] * size[1] * size[2] >= 16;
    }

    private record Builder(int textureWidth, int textureHeight, Predicate<JsonObject> filter, GrowthCube.View view) {

        private Map<String, ModelPart> children(@Nullable JsonArray parts, List<RigModel.Bone> bones, Limb.Place place, @Nullable JsonObject above, @Nullable Limb parent) {
            Map<String, ModelPart> out = new LinkedHashMap<>();
            Map<String, Limb> limbs = new HashMap<>();
            if (parts == null) {
                return out;
            }
            for (JsonElement e : parts) {
                JsonObject json = e.getAsJsonObject();
                List<ModelPart.Cube> cubes = new ArrayList<>();
                if (json.has("boxes")) {
                    for (JsonElement box : json.getAsJsonArray("boxes")) {
                        if (this.filter.test(box.getAsJsonObject())) {
                            cubes.add(this.cube(box.getAsJsonObject()));
                        }
                    }
                }
                List<RigModel.Bone> below = new ArrayList<>();
                Limb limb = Limb.of(json, place, above, parent);
                Map<String, ModelPart> children = this.children(json.getAsJsonArray("children"), below, place.in(json), json, limb);
                if (cubes.isEmpty() && children.isEmpty()) {
                    continue; // nothing to draw here, so nothing to move either
                }
                ModelPart part = new ModelPart(cubes, children);
                addBone(part, json, bones, limb);
                bones.addAll(below);
                out.put(json.get("name").getAsString(), part);
                if (limb != null) {
                    limbs.put(json.get("name").getAsString(), limb);
                }
            }
            bones.addAll(Held.find(parts, out, limbs));
            return out;
        }

        private ModelPart.Cube cube(JsonObject json) {
            JsonArray uv = json.getAsJsonArray("uv");
            Set<Direction> faces = EnumSet.allOf(Direction.class);
            if (json.has("faces")) {
                faces.clear();
                json.getAsJsonArray("faces").forEach(f -> faces.add(Direction.byName(f.getAsString())));
            }
            return new GrowthCube(this.view, uv.get(0).getAsInt(), uv.get(1).getAsInt(),
                    floats(json, "from", 0), floats(json, "size", 0), floats(json, "grow", 0),
                    json.has("mirror"), this.textureWidth, this.textureHeight, faces);
        }
    }

    private static void addBone(ModelPart part, JsonObject json, List<RigModel.Bone> bones, @Nullable Limb limb) {
        float[] pos = floats(json, "pos", 0);
        float[] rot = floats(json, "rot", 0);
        float[] scale = floats(json, "scale", 1);
        part.setInitialPose(new PartPose(pos[0], pos[1], pos[2], rot[0], rot[1], rot[2], scale[0], scale[1], scale[2]));
        part.resetPose();
        List<RigModel.Motion> motions = json.has("anim") ? motions(json.getAsJsonArray("anim")) : List.of();
        if (limb != null && limb.walks()) {
            motions = motions.stream().filter(m -> m.kind() != RigModel.Kind.WALK && m.kind() != RigModel.Kind.STEP).toList();
        }
        if (!motions.isEmpty() || limb != null) {
            bones.add(new RigModel.Bone(part, motions, limb, motions.isEmpty() ? 0 : Limb.grip(json.get("name").getAsString()), (pos[0] * 1.7F + pos[1] * 0.9F + pos[2] * 1.3F) % Mth.TWO_PI, null));
        }
    }

    static List<RigModel.Motion> motions(JsonArray json) {
        List<RigModel.Motion> motions = new ArrayList<>();
        for (JsonElement e : json) {
            JsonArray a = e.getAsJsonArray();
            motions.add(new RigModel.Motion(
                    RigModel.Kind.valueOf(a.get(0).getAsString().toUpperCase(Locale.ROOT)),
                    RigModel.Axis.valueOf(a.get(1).getAsString().toUpperCase(Locale.ROOT)),
                    a.get(2).getAsFloat(), a.get(3).getAsFloat(), a.get(4).getAsFloat()));
        }
        return motions;
    }

    static float[] floats(JsonObject json, String key, float otherwise) {
        if (!json.has(key)) {
            return new float[]{otherwise, otherwise, otherwise};
        }
        JsonArray a = json.getAsJsonArray(key);
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }
}
