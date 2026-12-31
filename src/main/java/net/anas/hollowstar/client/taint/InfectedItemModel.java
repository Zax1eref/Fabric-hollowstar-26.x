package net.anas.hollowstar.client.taint;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.mixin.client.ItemLayerAccessor;
import net.anas.hollowstar.mixin.client.ItemLayersAccessor;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBakedItemModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static net.anas.hollowstar.taint.Taint.WHOLE;

/** The item of a block. If something grows in it, it looks like the block does where it is taken. */
final class InfectedItemModel extends WrapperBakedItemModel {
    /** What the parts of this item look like when they are taken. Only the thread that draws uses it. */
    private final Map<ItemQuads, ItemQuads> dressed = new IdentityHashMap<>();
    private final Block block;
    private @Nullable Body plant;

    /** The shape of a plant, and how it has to be moved to fill a block. */
    private record Body(ItemQuads quads, Vector3fc[] extents, Matrix4f fit) {
    }

    InfectedItemModel(ItemModel healthy, Block block) {
        super(healthy);
        this.block = block;
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext display, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        if (!Rot.is(stack)) {
            super.update(state, stack, resolver, display, level, owner, seed);
            return;
        }
        state.appendModelIdentityElement(InfectedItemModel.class); // or it would be drawn as the picture of the healthy one
        Plants.Rule rule = Plants.of(this.block);
        if (rule != null && rule.kind() != Plants.Kind.SIDE) {
            this.stand(state, rule, display);
            return;
        }
        ItemLayersAccessor layers = (ItemLayersAccessor) state;
        int first = layers.hollowstar$count();
        super.update(state, stack, resolver, display, level, owner, seed);
        for (int i = first; i < layers.hollowstar$count(); i++) {
            ItemStackRenderState.LayerRenderState layer = layers.hollowstar$layers()[i];
            ItemLayerAccessor inside = (ItemLayerAccessor) layer;
            layer.setQuads(this.dressed.computeIfAbsent(inside.hollowstar$quads(), InfectedItemModel::dress));
            if (inside.hollowstar$special() != null) {
                layer.setupSpecialModel(new Special(inside.hollowstar$special(), this.block), inside.hollowstar$argument());
            }
        }
    }

    /** A chest, a bed or a head: they are drawn by the same code as in the world. */
    private record Special(SpecialModelRenderer<Object> healthy, Block block) implements SpecialModelRenderer<Object> {
        @Override
        public void submit(@Nullable Object what, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            TaintClient.draw(BlockPos.ZERO, WHOLE, this.block instanceof AbstractSkullBlock skull ? TaintClient.skull(skull.getType(), what, WHOLE) : null,
                    () -> this.healthy.submit(what, pose, collector, light, overlay, foil, outline));
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            this.healthy.getExtents(output);
        }

        @Override
        public @Nullable Object extractArgument(ItemStack stack) {
            return this.healthy.extractArgument(stack);
        }
    }

    // ------------------------------------------------------------ the usual shape with other pictures

    private static ItemQuads dress(ItemQuads healthy) {
        List<BakedQuad> all = new ArrayList<>();
        for (BakedQuad quad : healthy.all()) {
            Infectable.Taken taken = ((Infectable) quad.materialInfo().sprite()).hollowstar$taken();
            boolean above = taken != Infectable.NONE && taken.look().above();
            if (taken == Infectable.NONE || above) {
                all.add(quad);
            }
            if (taken != Infectable.NONE) {
                all.add(dress(quad, taken.at(WHOLE, BlockPos.ZERO), above || taken.look().whole()));
            }
        }
        return ItemQuads.split(all);
    }

    private static BakedQuad dress(BakedQuad quad, TextureAtlasSprite to, boolean plain) {
        BakedQuad.MaterialInfo old = quad.materialInfo();
        TextureAtlasSprite from = old.sprite();
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            float u = (UVPair.unpackU(quad.packedUV(i)) - from.getU0()) / (from.getU1() - from.getU0());
            float v = (UVPair.unpackV(quad.packedUV(i)) - from.getV0()) / (from.getV1() - from.getV0());
            uv[i] = UVPair.pack(to.getU(u), to.getV(v));
        }
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), uv[0], uv[1], uv[2], uv[3], quad.direction(),
                BakedQuad.MaterialInfo.of(new Material.Baked(to, false), to.transparency(), plain ? -1 : old.tintIndex(), old.shadeDirectionOverride(), old.lightEmission()));
    }

    // ------------------------------------------------------------ plants

    private void stand(ItemStackRenderState state, Plants.Rule rule, ItemDisplayContext display) {
        if (this.plant == null) {
            this.plant = body(rule);
        }
        Body body = this.plant;
        state.appendModelIdentityElement(this);
        ItemStackRenderState.LayerRenderState layer = state.newLayer();
        layer.setQuads(body.quads);
        layer.setExtents(() -> body.extents);
        layer.setLocalTransform(body.fit);
        layer.setUsesBlockLight(true);
        layer.setItemTransform(pose(display));
        layer.setParticleMaterial(new Material.Baked(body.quads.all().getFirst().materialInfo().sprite(), false));
    }

    private Body body(Plants.Rule rule) {
        MutableMesh mesh = Renderer.get().mutableMesh();
        TextureAtlasSprite sprite = PlantShapes.item(mesh.emitter(), rule, this.block.defaultBlockState());
        List<BakedQuad> quads = new ArrayList<>();
        mesh.forEach(quad -> quads.add(quad.toBakedQuad(sprite)));
        Vector3fc[] corners = CuboidItemModelWrapper.computeExtents(quads);
        AABB.Builder box = new AABB.Builder();
        for (Vector3fc corner : corners) {
            box.include(corner);
        }
        AABB all = box.build();
        float size = (float) (1.15 / Math.max(all.getYsize(), Math.max(all.getXsize(), all.getZsize())));
        Matrix4f fit = new Matrix4f().translation(0.5F, 0.5F, 0.5F).scale(size).translate((float) -all.getCenter().x, (float) -all.getCenter().y, (float) -all.getCenter().z);
        return new Body(ItemQuads.split(quads), corners, fit);
    }

    /** The same as in block/block.json, a bit larger because plants are thin. */
    private static ItemTransform pose(ItemDisplayContext display) {
        return switch (display) {
            case GUI -> pose(20, 215, 0, 0, 0.72F);
            case GROUND -> pose(0, 0, 0, 3, 0.35F);
            case FIXED, ON_SHELF -> pose(0, 180, 0, 0, 0.7F);
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> pose(75, 45, 0, 2.5F, 0.375F);
            case FIRST_PERSON_RIGHT_HAND -> pose(0, 45, 0, 2, 0.5F);
            case FIRST_PERSON_LEFT_HAND -> pose(0, 225, 0, 2, 0.5F);
            default -> pose(0, 180, 0, 0, 1);
        };
    }

    private static ItemTransform pose(float x, float y, float z, float up, float size) {
        return new ItemTransform(new Vector3f(x, y, z), new Vector3f(0, up / 16, 0), new Vector3f(size));
    }
}
