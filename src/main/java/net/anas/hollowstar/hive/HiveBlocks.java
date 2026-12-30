package net.anas.hollowstar.hive;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** What a hive is made of. All of it lives only as long as there is a heart near it. */
public final class HiveBlocks {
    /** Ground, wood and stone that a hive can turn into flesh. */
    public static final TagKey<Block> EDIBLE = TagKey.create(Registries.BLOCK, HollowStar.id("hive_eats"));

    private static final SoundType WET = new SoundType(1, 1, ModSounds.TEAR, ModSounds.STEP_FLESH, ModSounds.SPLAT, ModSounds.STRUGGLE, ModSounds.STEP_FLESH);
    private static final SoundType BONE = new SoundType(1, 1, ModSounds.BONE_HIT, ModSounds.STEP_BONE, ModSounds.BONE_HIT, ModSounds.STEP_BONE, ModSounds.STEP_BONE);
    private static final SoundType DRY = new SoundType(1, 1, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP);

    public static final Block HIVE_FLESH = ModBlocks.block("hive_flesh", HiveFleshBlock::new, flesh(1.1F).randomTicks());
    public static final Block DEAD_FLESH = ModBlocks.block("dead_flesh", Dead::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).strength(0.6F).sound(DRY).randomTicks());
    public static final Block HIVE_BONE = ModBlocks.block("hive_bone", HiveBoneBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(2.5F, 8).sound(BONE).noOcclusion());
    public static final Block HIVE_SKIN = ModBlocks.block("hive_skin", Skin::new, flesh(0.3F).randomTicks().noCollision().noOcclusion().replaceable().pushReaction(PushReaction.POPPED));
    public static final Block HIVE_TENDRIL = ModBlocks.block("hive_tendril", HiveTendrilBlock::new, flesh(0.3F).randomTicks().noCollision().noOcclusion().pushReaction(PushReaction.POPPED));
    /** Somebody is in there. */
    public static final Block HIVE_SAC = ModBlocks.block("hive_sac", HiveSacBlock::new, flesh(1.5F).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final Block HIVE_KNOT = ModBlocks.block("hive_knot", HiveKnotBlock::new, flesh(4).explosionResistance(6).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
            .lightLevel(state -> state.getValue(HiveKnotBlock.AWAKE) ? 4 : 0));

    private HiveBlocks() {
    }

    static void init() {
        FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
        fire.add(HIVE_FLESH, 8, 14);
        fire.add(HIVE_SKIN, 40, 60);
        fire.add(HIVE_TENDRIL, 40, 60);
        fire.add(HIVE_SAC, 15, 20);
    }

    private static BlockBehaviour.Properties flesh(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_STEM).strength(hardness, 1.5F).sound(WET);
    }

    public static boolean isHive(BlockState state) {
        return state.is(HIVE_FLESH) || state.is(HIVE_SKIN) || state.is(HIVE_TENDRIL) || state.is(HIVE_SAC) || state.is(HIVE_KNOT);
    }

    // ------------------------------------------------------------ fire

    /**
     * Fire that somebody aims at it. What burns out never becomes flesh again, because there is nothing left to eat.
     *
     * @return whether it was something that burns
     */
    public static boolean burn(ServerLevel level, BlockPos pos, boolean strong) {
        BlockState state = level.getBlockState(pos);
        RandomSource random = level.getRandom();
        if (state.is(ModBlocks.PARASITE_EGG)) {
            ParasiteEggBlock.burn(level, pos);
            return true;
        }
        if (!isHive(state) && !state.is(DEAD_FLESH)) {
            return false;
        }
        smoke(level, pos, 3);
        int resists = state.is(HIVE_KNOT) ? 14 : state.is(HIVE_SAC) ? 4 : state.is(HIVE_FLESH) || state.is(DEAD_FLESH) ? 3 : 1;
        if (!strong && random.nextInt(resists) != 0) {
            return true;
        }
        smoke(level, pos, 14);
        level.playSound(null, pos, ModSounds.BURN, SoundSource.BLOCKS, 0.7F, 0.8F + random.nextFloat() * 0.4F);
        if (state.is(HIVE_FLESH) || state.is(DEAD_FLESH)) {
            level.setBlockAndUpdate(pos, ModBlocks.SCORCHED_EARTH.defaultBlockState());
        } else {
            level.removeBlock(pos, false);
        }
        return true;
    }

    private static void smoke(ServerLevel level, BlockPos pos, int amount) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, amount, 0.35, 0.4, 0.35, 0.02);
        level.sendParticles(ModParticles.SHADE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 1 + amount / 4, 0.3, 0.3, 0.3, 0.02);
    }

    /** What a block of the hive becomes without a heart. */
    static void dry(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(HIVE_FLESH)) {
            level.setBlock(pos, DEAD_FLESH.defaultBlockState(), Block.UPDATE_ALL);
        } else {
            level.destroyBlock(pos, false);
        }
    }

    // ------------------------------------------------------------ the simple ones

    /** Falls to dust in the light of day, and the ground below it comes back. */
    private static class Dead extends Block {
        private Dead(Properties properties) {
            super(properties);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(8) == 0 && level.canSeeSky(pos.above()) && !Hives.isFed(level, pos)) {
                level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
            }
        }
    }

    /** Thin as a film. It covers what the hive has not eaten yet. */
    private static class Skin extends MultifaceBlock {
        private Skin(Properties properties) {
            super(properties);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!Hives.isFed(level, pos)) {
                level.removeBlock(pos, false);
            }
        }
    }
}
