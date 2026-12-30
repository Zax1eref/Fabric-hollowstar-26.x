package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * What a larva makes of one kind of mob on one stage: which bones of the mob are gone, how the others are bent, what its
 * skin looks like and everything that grew out of it. Made by tools/mob_models and read when it is first seen.
 * The mob keeps its own renderer, model and texture; {@link #pose} changes the model after the mob has moved it.
 */
public final class Sculpt {
    private static final Map<EntityType<?>, @Nullable Sculpt[]> SCULPTS = new HashMap<>();
    private static final int STAGES = 4;
    /** Blocks: as far as a healthy zombie reaches. */
    private static final float EASY = 2;

    /** Moved, turned and scaled on top of what the mob does: three numbers each. */
    private record Pose(String path, float[] by) {
    }

    private record Moves(String path, List<RigModel.Motion> motions) {
    }

    /** The bones of one model that this look changes. */
    private record Fit(List<ModelPart> bones, List<float[]> poses, List<RigModel.Bone> moves, List<ModelPart> hidden, List<Limb.Host> limbs, Map<ModelPart, Joint> joints) {
        /** How everything that this look moves stands now. */
        Map<ModelPart, PartPose> now() {
            Map<ModelPart, PartPose> now = new IdentityHashMap<>();
            this.bones.forEach(bone -> now.put(bone, bone.storePose()));
            this.moves.forEach(bone -> now.put(bone.part(), bone.part().storePose()));
            this.limbs.forEach(limb -> now.put(limb.part(), limb.part().storePose()));
            return now;
        }
    }

    /** The folder its files are in. */
    final String mob;
    final int stage;
    final int tint;
    /** How large the whole body is, compared to the healthy mob. */
    final float size;
    /** Blocks from its feet to the end of its longest limb. */
    public final float reach;
    final Identifier growthTexture;
    final Identifier growthGlow;
    final JsonArray textureSize;
    /** What grows on each bone, by the path of the bone. */
    final Map<String, JsonObject> growth = new HashMap<>();
    private final List<String> hidden = new ArrayList<>();
    private final List<Pose> poses = new ArrayList<>();
    private final List<Moves> moves = new ArrayList<>();
    private final Map<String, Integer> skins = new HashMap<>();
    private final Map<Model<?>, Fit> fits = new WeakHashMap<>();
    /** How long the limbs of the mob are, by their path. Wool and clothes can be shorter, and have to bend in the same place. */
    private final Map<String, Float> lengths = new HashMap<>();

    private Sculpt(String mob, int stage, JsonObject json) {
        this.mob = mob;
        this.stage = stage;
        this.growthTexture = this.texture("growth");
        this.growthGlow = this.texture("growth_glow");
        this.textureSize = json.getAsJsonArray("texture_size");
        this.size = json.get("size").getAsFloat();
        this.reach = json.get("reach").getAsFloat();
        JsonArray tint = json.getAsJsonArray("tint");
        this.tint = ARGB.color(tint.get(0).getAsInt(), tint.get(1).getAsInt(), tint.get(2).getAsInt());
        json.getAsJsonObject("grow").entrySet().forEach(e -> this.growth.put(e.getKey(), e.getValue().getAsJsonObject()));
        if (json.has("hide")) {
            json.getAsJsonArray("hide").forEach(path -> this.hidden.add(path.getAsString()));
        }
        if (json.has("pose")) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("pose").entrySet()) {
                float[] by = new float[9];
                for (int i = 0; i < by.length; i++) {
                    by[i] = e.getValue().getAsJsonArray().get(i).getAsFloat();
                }
                this.poses.add(new Pose(e.getKey(), by));
            }
        }
        if (json.has("anim")) {
            json.getAsJsonObject("anim").entrySet().forEach(e -> this.moves.add(new Moves(e.getKey(), ParasiteLook.motions(e.getValue().getAsJsonArray()))));
        }
        if (json.has("skins")) {
            json.getAsJsonObject("skins").entrySet().forEach(e -> this.skins.put(e.getKey(), e.getValue().getAsInt()));
        }
    }

    /** Whether the mob has lost this bone, wherever in the skeleton it is. */
    boolean lost(String bone) {
        return this.hidden.stream().anyMatch(path -> path.equals(bone) || path.endsWith("/" + bone));
    }

    private Identifier texture(String name) {
        return HollowStar.id("textures/entity/" + this.mob + "/stage" + this.stage + "_" + name + ".png");
    }

    /** What to paint over a texture of the mob. Clothes and wool can have a layout of their own. */
    Identifier overlay(Identifier texture, boolean glow) {
        int layout = this.skins.getOrDefault(texture.getPath(), 0);
        return this.texture("overlay" + (layout == 0 ? "" : layout) + (glow ? "_glow" : ""));
    }

    static void clear() {
        SCULPTS.clear();
    }

    /** Null for healthy mobs and for mobs nobody has made a look for. */
    public static @Nullable Sculpt of(EntityRenderState state) {
        InfectedLook look = state.getData(InfectedLook.KEY);
        if (look == null) {
            return null;
        }
        if (look.stage() > 0) {
            return ParasiteKind.of(state.entityType) != null ? null : of(state.entityType, look.stage()); // a calf, until it has a body of its own
        }
        return look.grown() > 0 && !(state instanceof LivingEntityRenderState living && living.isBaby) ? of(state.entityType, look.next()) : null;
    }

    public static @Nullable Sculpt of(EntityType<?> type, int stage) {
        @Nullable Sculpt[] stages = SCULPTS.get(type);
        if (stages == null) {
            stages = new Sculpt[STAGES + 1];
            SCULPTS.put(type, stages);
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String mob = type == ModEntities.RISEN_PLAYER ? "player" : id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? id.getPath() : null;
            ParasiteKind kind = ParasiteKind.of(type);
            for (int i = 1; i <= STAGES && mob != null; i++) {
                stages[i] = load(kind == null ? "taken/" + mob : kind.id, i, kind);
            }
        }
        return stages[Math.min(stage, STAGES)];
    }

    /** Below 1 for bodies that reach far, whose ends would move too fast for the eye if they swayed and turned like small ones. */
    public static float ease(LivingEntity entity) {
        int stage = Infection.stage(entity);
        Sculpt sculpt = of(entity.getType(), stage);
        float reach = sculpt != null ? sculpt.reach
                : entity instanceof Parasite ? Math.max(entity.getBbWidth(), entity.getBbHeight()) * (0.75F + 0.25F * stage) : EASY; // what grows on it does not count for the hitbox
        return Math.min(1, EASY / reach);
    }

    private static @Nullable Sculpt load(String mob, int stage, @Nullable ParasiteKind kind) {
        Identifier file = HollowStar.id("mob_models/" + mob + "/stage" + stage + ".json");
        if (Minecraft.getInstance().getResourceManager().getResource(file).isEmpty()) {
            return null;
        }
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            JsonObject json = GsonHelper.parse(reader);
            return new Sculpt(mob, stage, kind == null ? json : unfold(json, kind.form(stage)));
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read " + file, e);
        }
    }

    /**
     * Cow, pig, zombie and spider get a body of their own once they have turned. This is its file, read as what grows out of the old one.
     * shortcut: bones that stand elsewhere in the new body only move there at the last moment. They are all in place on stage 1; give the file a "pose" if it shows on a later one.
     */
    private static JsonObject unfold(JsonObject body, ParasiteKind.Form form) {
        JsonObject host = body.getAsJsonObject("host");
        JsonObject grow = new JsonObject();
        for (JsonElement e : body.getAsJsonArray("parts")) {
            JsonObject part = e.getAsJsonObject();
            JsonObject grown = new JsonObject();
            grown.addProperty("name", "grown");
            for (String key : List.of("boxes", "children")) {
                if (part.has(key)) {
                    grown.add(key, part.get(key));
                }
            }
            grow.add(part.get("name").getAsString(), grown);
        }
        JsonObject out = new JsonObject();
        out.add("texture_size", body.get("texture_size"));
        out.add("tint", host.get("tint"));
        out.add("hide", host.get("hide"));
        out.add("grow", grow);
        out.addProperty("size", form.size());
        out.addProperty("reach", form.size() * Math.max(form.width(), form.height()));
        return out;
    }

    // ------------------------------------------------------------ on the model of the mob

    /** Bends a model that has just been posed for this state. */
    public static void pose(Model<?> model, Object state) {
        if (state instanceof EntityRenderState mob && !(model instanceof TakenGrowth<?>)) {
            Turning.bend(model, mob);
            Sculpt sculpt = of(mob);
            if (sculpt != null) {
                sculpt.apply(model, mob);
            }
        }
    }

    private void apply(Model<?> model, EntityRenderState state) {
        Fit fit = this.fit(model);
        float grown = Objects.requireNonNull(state.getData(InfectedLook.KEY)).grown();
        Map<ModelPart, PartPose> before = grown < 1 ? fit.now() : Map.of();
        for (int i = 0; i < fit.bones.size(); i++) {
            ModelPart bone = fit.bones.get(i);
            float[] by = fit.poses.get(i);
            bone.x += by[0];
            bone.y += by[1];
            bone.z += by[2];
            bone.xRot += by[3];
            bone.yRot += by[4];
            bone.zRot += by[5];
            bone.xScale *= by[6];
            bone.yScale *= by[7];
            bone.zScale *= by[8];
        }
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (motion != null) {
            RigModel.move(fit.moves, motion);
            fit.limbs.forEach(limb -> limb.apply(motion));
            fit.joints.values().forEach(joint -> joint.move(motion, grown));
        }
        before.forEach((bone, old) -> { // only as far as the new body has got
            bone.setPos(Mth.lerp(grown, old.x(), bone.x), Mth.lerp(grown, old.y(), bone.y), Mth.lerp(grown, old.z(), bone.z));
            bone.setRotation(Mth.lerp(grown, old.xRot(), bone.xRot), Mth.lerp(grown, old.yRot(), bone.yRot), Mth.lerp(grown, old.zRot(), bone.zRot));
            bone.xScale = Mth.lerp(grown, old.xScale(), bone.xScale);
            bone.yScale = Mth.lerp(grown, old.yScale(), bone.yScale);
            bone.zScale = Mth.lerp(grown, old.zScale(), bone.zScale);
        });
    }

    /** How a bone of the mob stands while nothing moves it. */
    PartPose rest(ModelPart bone, String path) {
        PartPose rest = bone.getInitialPose();
        for (Pose pose : this.poses) {
            if (pose.path.equals(path)) {
                float[] by = pose.by;
                rest = new PartPose(rest.x() + by[0], rest.y() + by[1], rest.z() + by[2], rest.xRot() + by[3], rest.yRot() + by[4], rest.zRot() + by[5],
                        rest.xScale() * by[6], rest.yScale() * by[7], rest.zScale() * by[8]);
            }
        }
        return rest;
    }

    /** How high the legs of a model are, in blocks above the ground, or 0 if it has none. */
    static float hips(ModelPart root) {
        float[] found = new float[2];
        hips(root, new Matrix4f(), found);
        return found[1] == 0 ? 0 : 1.501F - found[0] / found[1] / 16;
    }

    private static void hips(ModelPart part, Matrix4f at, float[] found) {
        PartPose rest = part.getInitialPose();
        Matrix4f here = new Matrix4f(at).translate(rest.x(), rest.y(), rest.z()).rotateZYX(rest.zRot(), rest.yRot(), rest.xRot()).scale(rest.xScale(), rest.yScale(), rest.zScale());
        ((ModelPartAccessor) (Object) part).hollowstar$children().forEach((name, child) -> {
            if (Limb.isHostLeg(name)) {
                PartPose leg = child.getInitialPose();
                found[0] += here.transformPosition(new Vector3f(leg.x(), leg.y(), leg.z())).y;
                found[1]++;
            } else {
                hips(child, here, found);
            }
        });
    }

    /** Hides the bones that are gone, until {@link #show}. Everything that hangs on them is still drawn. */
    public static List<ModelPart> hide(Model<?> model, Object state) {
        if (!(state instanceof EntityRenderState mob) || model instanceof TakenGrowth<?>) {
            return List.of();
        }
        Sculpt sculpt = of(mob);
        if (sculpt == null) {
            return List.of();
        }
        Fit fit = sculpt.fit(model);
        List<ModelPart> hidden = new ArrayList<>(Objects.requireNonNull(mob.getData(InfectedLook.KEY)).isTorn() ? fit.hidden : List.of());
        hidden.forEach(bone -> bone.skipDraw = true);
        fit.joints.forEach((limb, joint) -> {
            if (!limb.skipDraw && joint.isBent()) {
                Joint.show(limb, true);
                hidden.add(limb);
            }
        });
        return hidden;
    }

    public static void show(List<ModelPart> hidden) {
        hidden.forEach(bone -> {
            bone.skipDraw = false;
            Joint.show(bone, false);
        });
    }

    private Fit fit(Model<?> model) {
        Fit fit = this.fits.get(model);
        if (fit == null) {
            fit = new Fit(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new IdentityHashMap<>());
            limbs(model.root(), fit.limbs, 0, false);
            this.joints(model.root(), "", fit.joints);
            for (Pose pose : this.poses) {
                ModelPart bone = find(model.root(), pose.path);
                if (bone != null) {
                    fit.bones.add(bone);
                    fit.poses.add(pose.by);
                }
            }
            for (Moves moves : this.moves) {
                ModelPart bone = find(model.root(), moves.path);
                if (bone != null) {
                    fit.moves.add(new RigModel.Bone(bone, moves.motions));
                }
            }
            for (String path : this.hidden) {
                int colon = path.indexOf(':'); // "SheepFurModel:head" is only about the wool
                if (colon < 0 || model.getClass().getSimpleName().equals(path.substring(0, colon))) {
                    ModelPart bone = find(model.root(), path.substring(colon + 1));
                    if (bone != null && !bone.skipDraw) {
                        fit.hidden.add(bone);
                    }
                }
            }
            this.fits.put(model, fit);
        }
        return fit;
    }

    /** Heads, arms, legs and tails of the mob itself. Of a head with a head inside only the outer one moves. */
    private static void limbs(ModelPart part, List<Limb.Host> found, int order, boolean inside) {
        ((ModelPartAccessor) (Object) part).hollowstar$children().forEach((name, child) -> {
            Limb.Host limb = Limb.Host.of(child, name, name.equals("tail2") ? 1 : order);
            boolean tail = name.startsWith("tail");
            if (limb != null && (!inside || tail)) {
                found.add(limb);
            }
            limbs(child, found, limb != null && tail ? order + 1 : 0, inside || limb != null);
        });
    }

    private void joints(ModelPart part, String path, Map<ModelPart, Joint> found) {
        ((ModelPartAccessor) (Object) part).hollowstar$children().forEach((name, child) -> {
            String at = path.isEmpty() ? name : path + "/" + name;
            Joint joint = this.joint(child, name, at);
            if (joint == null) {
                this.joints(child, at, found);
                return;
            }
            found.put(child, joint);
            List<ModelPart> clothes = new ArrayList<>();
            joint.coverClothes(child, clothes);
            clothes.forEach(worn -> found.put(worn, joint));
        });
    }

    /** The knee or elbow of a bone of the mob, or null if it is no limb or something with joints of its own grew there. */
    @Nullable Joint joint(ModelPart bone, String name, String path) {
        if (!Joint.isLimb(name) || Joint.isJointed(this.growth.get(path))) {
            return null;
        }
        Joint joint = Joint.of(bone, name, this.lengths.getOrDefault(path, 0F));
        if (joint != null) {
            this.lengths.putIfAbsent(path, joint.length());
        }
        return joint;
    }

    private static @Nullable ModelPart find(ModelPart root, String path) {
        ModelPart part = root;
        if (!path.isEmpty()) {
            for (String name : path.split("/")) {
                part = ((ModelPartAccessor) (Object) part).hollowstar$children().get(name);
                if (part == null) {
                    return null;
                }
            }
        }
        return part;
    }
}
