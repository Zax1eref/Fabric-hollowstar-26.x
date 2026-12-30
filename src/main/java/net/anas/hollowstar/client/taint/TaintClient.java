package net.anas.hollowstar.client.taint;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.client.InfectedSkins;
import net.anas.hollowstar.mixin.client.SpriteSourcesAccessor;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;

/** Shows which blocks are taken. */
public final class TaintClient {
    /** The chest, bell or pot that is being drawn at the moment, and its stage. Only used by the thread that draws. */
    private static BlockPos drawn = BlockPos.ZERO;
    private static int stage;
    /** So many blocks around the player are looked at in one tick. */
    private static final int LOOKS = 40;

    private TaintClient() {
    }

    public static void register() {
        SpriteSourcesAccessor.hollowstar$types().put(HollowStar.id("infected"), InfectedSprites.CODEC);
        TaintView.register();
        ClientTickEvents.END_LEVEL_TICK.register(TaintClient::stir);
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, context) ->
                BuiltInRegistries.BLOCK.getKey(context.state().getBlock()).getNamespace().equals("minecraft") ? new InfectedBlockModel(model) : model));
    }

    /** Flies over what is rotten, drops from ceilings, and now and then a sound as if something turned over in the ground. */
    private static void stir(ClientLevel level) {
        Player player = Minecraft.getInstance().player;
        if (player == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < LOOKS; i++) {
            pos.setWithOffset(player.blockPosition(), random.nextInt(33) - 16, random.nextInt(17) - 8, random.nextInt(33) - 16);
            if (TaintView.stage(pos) < Taint.WHOLE) {
                continue;
            }
            if (random.nextInt(8) == 0 && level.getBlockState(pos.above()).isAir()) {
                level.addParticle(random.nextInt(4) == 0 ? ModParticles.SHADE : ModParticles.FLIES, pos.getX() + random.nextDouble(), pos.getY() + 1.15, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
            } else if (random.nextInt(6) == 0 && level.getBlockState(pos.below()).isAir()) {
                level.addParticle(ModParticles.BLOOD, pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, -0.1, 0);
            } else if (random.nextInt(260) == 0) {
                level.playLocalSound(pos.immutable(), ModSounds.STRUGGLE, SoundSource.BLOCKS, 0.3F, 0.5F + random.nextFloat() * 0.3F, false);
            }
        }
    }

    public static void draw(BlockEntityRenderState state, Runnable renderer) {
        drawn = state.blockPos;
        stage = drawn == null ? 0 : TaintView.stage(drawn);
        try {
            renderer.run();
        } finally {
            stage = 0;
        }
    }

    /** The texture for a part of the block entity that is being drawn. */
    public static UvMapping dress(UvMapping texture) {
        return stage > 0 && texture instanceof TextureAtlasSprite sprite ? Infectable.swap(sprite, stage, drawn) : texture;
    }

    /** The texture for the statue that is being drawn. */
    public static Identifier statue(Identifier texture) {
        return stage > 0 ? InfectedSkins.dead(texture, EntityTypes.COPPER_GOLEM, stage) : texture;
    }

    /** Water that is taken is blood. */
    public static FluidModel fluid(FluidModel healthy, BlockPos pos) {
        int stage = TaintView.stage(pos);
        if (stage == 0) {
            return healthy;
        }
        Material.Baked still = swap(healthy.stillMaterial(), stage, pos);
        if (still == healthy.stillMaterial()) {
            return healthy;
        }
        return new FluidModel(healthy.layer(), still, swap(healthy.flowingMaterial(), stage, pos), null, null);
    }

    private static Material.Baked swap(Material.Baked healthy, int stage, BlockPos pos) {
        TextureAtlasSprite sprite = Infectable.swap(healthy.sprite(), stage, pos);
        return sprite == healthy.sprite() ? healthy : new Material.Baked(sprite, healthy.forceTranslucent());
    }
}
