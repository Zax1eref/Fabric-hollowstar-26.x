package net.anas.hollowstar.client.taint;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** Any block of the game. Where it is taken, its own shape is drawn with other textures, and plants take on another shape. */
final class InfectedBlockModel extends WrapperBlockStateModel {
    InfectedBlockModel(BlockStateModel healthy) {
        super(healthy);
    }

    private static int stage(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (level == BlockAndTintGetter.EMPTY || level instanceof MovingBlockRenderState) {
            return 0;
        }
        int stage = TaintView.stage(pos);
        Plants.Rule rule = Plants.of(state.getBlock());
        if (rule != null && rule.tall()) { // both halves of a plant are always equally far
            return Math.max(stage, TaintView.stage(PlantShapes.isUpper(state) ? pos.below() : pos.above()));
        }
        return stage;
    }

    @Override
    public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cull) {
        int stage = stage(level, pos, state);
        if (stage == 0) {
            super.emitQuads(out, level, pos, state, random, cull);
            return;
        }
        Plants.Rule plant = Plants.of(state.getBlock());
        if (plant != null && plant.kind() != Plants.Kind.SIDE) {
            if (stage > 1) {
                PlantShapes.emit(out, level, pos, state, plant, stage);
                return;
            }
            if (plant.kind() == Plants.Kind.GROUND) {
                out.pushTransform(PlantShapes.droop(plant, pos, state));
                dressed(out, level, pos, state, random, cull, stage);
                out.popTransform();
                return;
            }
        }
        Plants.Rule potted = stage > 1 && state.getBlock() instanceof FlowerPotBlock pot ? Plants.of(pot.getPotted()) : null;
        if (potted != null) {
            SpriteFinder sprites = sprites();
            out.pushTransform(quad -> {
                String name = sprites.find(quad).contents().name().getPath();
                return name.contains("flower_pot") || name.endsWith("/dirt");
            });
            dressed(out, level, pos, state, random, cull, stage);
            out.popTransform();
            PlantShapes.potted(out, pos, potted, stage);
            return;
        }
        dressed(out, level, pos, state, random, cull, stage);
        if (plant != null && stage > 1) {
            PlantShapes.grow(out, level, pos, state, plant, stage);
        }
    }

    private static SpriteFinder sprites() {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).spriteFinder();
    }

    /** The healthy shape with infected textures. */
    private void dressed(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cull, int stage) {
        SpriteFinder sprites = sprites();
        boolean[] above = new boolean[1];
        out.pushTransform(quad -> {
            TextureAtlasSprite healthy = sprites.find(quad);
            Infectable.Taken taken = ((Infectable) healthy).hollowstar$taken();
            if (taken != Infectable.NONE) {
                if (taken.look().above()) {
                    above[0] = true;
                } else {
                    dress(quad, healthy, taken.at(stage, pos));
                    if (taken.look().whole()) {
                        quad.tintIndex(-1);
                    }
                }
            }
            return true;
        });
        super.emitQuads(out, level, pos, state, random, cull);
        out.popTransform();
        if (above[0]) { // once more, only for what lies on textures with the colour of the biome
            random.setSeed(state.getSeed(pos));
            out.pushTransform(quad -> {
                TextureAtlasSprite healthy = sprites.find(quad);
                Infectable.Taken taken = ((Infectable) healthy).hollowstar$taken();
                if (taken == Infectable.NONE || !taken.look().above()) {
                    return false;
                }
                dress(quad, healthy, taken.at(stage, pos));
                quad.tintIndex(-1);
                quad.chunkLayer(ChunkSectionLayer.CUTOUT);
                return true;
            });
            super.emitQuads(out, level, pos, state, random, cull);
            out.popTransform();
        }
    }

    private static void dress(MutableQuadView quad, TextureAtlasSprite from, TextureAtlasSprite to) {
        float w = from.getU1() - from.getU0();
        float h = from.getV1() - from.getV0();
        for (int i = 0; i < 4; i++) {
            quad.uv(i, to.getU((quad.u(i) - from.getU0()) / w), to.getV((quad.v(i) - from.getV0()) / h));
        }
        if (!to.transparency().equals(from.transparency())) {
            quad.chunkLayer(ChunkSectionLayer.byTransparency(to.transparency()));
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return stage(level, pos, state) == 0 ? super.createGeometryKey(level, pos, state, random) : null;
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        Material.Baked healthy = super.particleMaterial(level, pos, state);
        int stage = stage(level, pos, state);
        return stage == 0 || !healthy.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS) ? healthy
                : new Material.Baked(Infectable.swap(healthy.sprite(), stage, pos), healthy.forceTranslucent());
    }
}
