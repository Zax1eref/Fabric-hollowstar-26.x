package net.anas.hollowstar.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** Everything that grew out of a mob. It hangs on a copy of the mob's bones, which follows the real ones. */
final class TakenGrowth<S extends EntityRenderState> extends EntityModel<S> {
    enum Detail {
        NEAR(box -> true),
        /** Without teeth and other things that are only a few pixels wide at a distance. */
        FAR(ParasiteLook::seenFromAfar),
        /** Only what shines in the dark. */
        GLOW(box -> box.has("glow"));

        private final Predicate<JsonObject> filter;

        Detail(Predicate<JsonObject> filter) {
            this.filter = filter;
        }
    }

    private static final Map<EntityModel<?>, Map<Sculpt, Map<Detail, TakenGrowth<?>>>> CACHE = new WeakHashMap<>();

    private record Link(ModelPart host, ModelPart copy) {
    }

    /** One thing that grew on a bone. `late` says when it breaks out of a host that turns: 0 for the first, 1 for the last. */
    private record Sprout(ModelPart part, float late) {
        private static final float TIME = 0.36F;

        /** It pushes out too far and settles. */
        void grow(float grown) {
            float left = 1 - Math.clamp((grown - this.late * (1 - TIME)) / TIME, 0, 1);
            float size = 1 - 2.3F * left * left * left + 1.3F * left * left;
            this.part.visible = size > 0.02F;
            this.part.xScale *= size;
            this.part.yScale *= size;
            this.part.zScale *= size;
        }
    }

    private final EntityModel<? super S> host;
    private final List<Link> links;
    private final List<Sprout> sprouts;
    private final List<RigModel.Bone> bones;
    private final List<Joint.Carried> carried;
    private final GrowthCube.View view;

    private TakenGrowth(EntityModel<? super S> host, ModelPart root, Builder builder) {
        super(root);
        this.host = host;
        this.links = builder.links;
        this.sprouts = builder.sprouts;
        this.bones = builder.bones;
        this.carried = builder.carried;
        this.view = builder.view;
    }

    static void clear() {
        CACHE.clear();
    }

    @SuppressWarnings("unchecked")
    static <S extends EntityRenderState> TakenGrowth<S> of(EntityModel<? super S> host, Sculpt sculpt, Detail detail) {
        return (TakenGrowth<S>) CACHE.computeIfAbsent(host, h -> new HashMap<>()).computeIfAbsent(sculpt, s -> new EnumMap<>(Detail.class)).computeIfAbsent(detail, d -> {
            Builder builder = new Builder(sculpt, d.filter);
            return new TakenGrowth<S>(host, builder.copy(host.root(), "", Limb.Place.ROOT), builder);
        });
    }

    @Override
    public void setupAnim(S state) {
        super.setupAnim(state);
        this.host.setupAnim(state);
        Sculpt.pose(this.host, state);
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
        this.sprouts.forEach(sprout -> sprout.grow(look == null ? 1 : look.grown()));
        ParasiteRenderState motion = state.getData(InfectedLook.MOTION);
        if (motion != null) {
            this.view.fromCamera = motion.fromCamera;
            RigModel.move(this.bones, motion);
            this.carried.forEach(Joint.Carried::follow);
        }
    }

    private static final class Builder {
        final List<Link> links = new ArrayList<>();
        final List<Sprout> sprouts = new ArrayList<>();
        final List<RigModel.Bone> bones = new ArrayList<>();
        final List<Joint.Carried> carried = new ArrayList<>();
        final GrowthCube.View view = new GrowthCube.View();
        private final Sculpt sculpt;
        private final Predicate<JsonObject> filter;

        Builder(Sculpt sculpt, Predicate<JsonObject> filter) {
            this.sculpt = sculpt;
            this.filter = filter;
        }

        /** The bones without the boxes of the mob, but with what grows on them. */
        ModelPart copy(ModelPart host, String path, Limb.Place parent) {
            String bone = path.substring(path.lastIndexOf('/') + 1);
            Limb.Place place = parent.in(this.sculpt.rest(host, path), bone);
            Joint joint = this.sculpt.joint(host, bone, path);
            Map<String, ModelPart> children = new LinkedHashMap<>();
            JsonObject grown = this.sculpt.growth.get(path);
            if (grown != null) {
                JsonArray parts = new JsonArray();
                parts.add(grown);
                Map<String, ModelPart> built = ParasiteLook.parts(parts, this.sculpt.textureSize, this.filter, this.view, this.bones, place);
                children.putAll(built);
                if (joint != null) {
                    built.values().forEach(all -> joint.carry(((ModelPartAccessor) (Object) all).hollowstar$children().values(), all, this.bones, this.carried));
                }
                built.values().forEach(all -> ((ModelPartAccessor) (Object) all).hollowstar$children().forEach((name, part) ->
                        this.sprouts.add(new Sprout(part, (Mth.murmurHash3Mixer((path + name).hashCode()) >>> 16) / 65535F))));
            }
            ((ModelPartAccessor) (Object) host).hollowstar$children().forEach((name, child) -> {
                ModelPart copy = this.copy(child, path.isEmpty() ? name : path + "/" + name, place);
                if (!((ModelPartAccessor) (Object) copy).hollowstar$children().isEmpty()) {
                    children.put(name, copy);
                    this.links.add(new Link(child, copy));
                }
            });
            ModelPart copy = new ModelPart(List.of(), children);
            copy.setInitialPose(host.getInitialPose());
            if (path.isEmpty()) {
                this.links.add(new Link(host, copy));
            }
            return copy;
        }
    }
}
