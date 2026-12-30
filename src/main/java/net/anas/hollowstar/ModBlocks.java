package net.anas.hollowstar;

import net.anas.hollowstar.block.MeteoriteBlock;
import net.anas.hollowstar.block.MeteoriteCoreBlock;
import net.anas.hollowstar.block.MeteoriteCoreBlockEntity;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Function;

/** What a fallen star leaves on the ground. */
public final class ModBlocks {
    private static final SoundType ROCK = new SoundType(1, 1, ModSounds.ROCK_BREAK, ModSounds.ROCK_STEP, ModSounds.ROCK_BREAK, ModSounds.ROCK_STEP, ModSounds.ROCK_STEP);
    public static final Block METEORITE_ROCK = block("meteorite_rock", p -> new MeteoriteBlock(4, p), rock(3).lightLevel(state -> state.getValue(MeteoriteBlock.HEAT) * 4));
    /** The heart of the meteor. It smokes for about a day, which is how the crater is found. */
    public static final Block METEORITE_CORE = block("meteorite_core", p -> new MeteoriteCoreBlock(8, p), rock(6).lightLevel(state -> 7 + state.getValue(MeteoriteBlock.HEAT) * 2));
    public static final Block SCORCHED_EARTH = block("scorched_earth", Block::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(new SoundType(1, 1, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP, ModSounds.ASH_STEP)));
    public static final Block PARASITE_EGG = block("parasite_egg", ParasiteEggBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.CRIMSON_STEM).strength(0.8F).sound(new SoundType(1, 1, ModSounds.SPLAT, ModSounds.STEP_FLESH, ModSounds.SPLAT, ModSounds.STRUGGLE, ModSounds.STEP_FLESH)).noOcclusion().ignitedByLava()
            .lightLevel(state -> state.getValue(ParasiteEggBlock.HATCH) * 3).pushReaction(PushReaction.POPPED));

    public static final BlockEntityType<MeteoriteCoreBlockEntity> CORE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            HollowStar.id("meteorite_core"), FabricBlockEntityTypeBuilder.create(MeteoriteCoreBlockEntity::new, METEORITE_CORE).build());

    private ModBlocks() {
    }

    static void register() {
        FlammableBlockRegistry.getDefaultInstance().add(PARASITE_EGG, 60, 80);
    }

    private static BlockBehaviour.Properties rock(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(hardness, 12).sound(ROCK);
    }

    public static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, HollowStar.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
        ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, HollowStar.id(name));
        ModItems.ALL.add(Registry.register(BuiltInRegistries.ITEM, item, new BlockItem(block, new Item.Properties().setId(item).useBlockDescriptionPrefix())));
        return block;
    }
}
