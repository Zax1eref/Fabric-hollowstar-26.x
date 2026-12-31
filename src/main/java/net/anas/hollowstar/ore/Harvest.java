package net.anas.hollowstar.ore;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/** What comes out of a block that is taken. Food has something in it, and what used to be ore has become a part of a body. */
public final class Harvest {
    public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, HollowStar.id("turning_ores"));
    /** In a block where it has only begun, a part of everything is still healthy. */
    private static final float BEGUN = 0.5F;
    /** Nuggets come in larger numbers than anything else, and one grub is worth three of them. */
    private static final int NUGGETS = 3;

    private static final Map<Item, Item> TURNED = Map.ofEntries(
            Map.entry(Items.COAL, ModItems.BLACK_LUNG), Map.entry(Items.RAW_IRON, ModItems.IRON_MOLAR), Map.entry(Items.RAW_COPPER, ModItems.COPPER_NERVE), Map.entry(Items.RAW_GOLD, ModItems.GOLDEN_EYE),
            Map.entry(Items.REDSTONE, ModItems.LIVING_CLOT), Map.entry(Items.LAPIS_LAZULI, ModItems.BLUE_TONGUE), Map.entry(Items.DIAMOND, ModItems.UNBORN_DIAMOND), Map.entry(Items.EMERALD, ModItems.EMERALD_GALL),
            Map.entry(Items.QUARTZ, ModItems.MILK_TEETH), Map.entry(Items.GOLD_NUGGET, ModItems.GILDED_GRUB), Map.entry(Items.ANCIENT_DEBRIS, ModItems.OLD_VERTEBRA));

    private Harvest() {
    }

    /** Everything that a block drops, however it is broken, comes through here. */
    public static List<ItemStack> of(BlockState state, LootParams.Builder how, List<ItemStack> drops) {
        Vec3 origin = drops.isEmpty() ? null : how.getOptionalParameter(LootContextParams.ORIGIN);
        ServerLevel level = how.getLevel();
        int stage = origin == null ? 0 : Taint.stageOfDrops(level, BlockPos.containing(origin));
        if (stage == 0) {
            return drops;
        }
        boolean ore = state.is(ORES);
        return drops.stream().map(drop -> stage == 1 && level.getRandom().nextFloat() < BEGUN ? drop : ore ? turned(drop) : Rot.infected(drop)).toList();
    }

    /** Berries that are picked, and everything else that leaves a block which stays where it is. */
    public static ItemStack picked(ServerLevel level, BlockPos pos, ItemStack drop) {
        return drop.is(Rot.CAN_ROT) && Taint.stageOfDrops(level, pos) > 1 ? Rot.infected(drop) : drop;
    }

    static ItemStack turned(ItemStack drop) {
        Item part = TURNED.get(drop.getItem());
        return part == null ? Rot.infected(drop) : new ItemStack(part, drop.is(Items.GOLD_NUGGET) ? (drop.getCount() + NUGGETS - 1) / NUGGETS : drop.getCount());
    }
}
