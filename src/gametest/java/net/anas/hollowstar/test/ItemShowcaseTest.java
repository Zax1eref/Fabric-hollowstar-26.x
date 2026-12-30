package net.anas.hollowstar.test;

import net.anas.hollowstar.ModItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.List;

/** Opens a test world and photographs every item: in the creative tab, in the hand and worn. */
public class ItemShowcaseTest implements FabricClientGameTest {
    private static final List<Item> HELD_THIRD_PERSON = List.of(
            ModItems.DISSECTION_KNIFE, ModItems.MUTATED_BONE_SWORD, ModItems.ALIEN_METAL_AXE, ModItems.FLAMETHROWER,
            ModItems.CURATIVE_SERUM, ModItems.INFECTION_SCANNER, ModItems.HIVE_MIND_HEART, ModItems.MUTATED_BONE);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getenv("SHOWCASE") != null && !"items".equals(System.getenv("SHOWCASE"))) {
            return; // only the other test was asked for
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 6000");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
            context.waitTicks(5);

            context.setScreen(() -> {
                var mc = net.minecraft.client.Minecraft.getInstance();
                return new CreativeModeInventoryScreen(mc.player, mc.player.level().enabledFeatures(), false);
            });
            context.waitTicks(3);
            context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen())
                    .setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(ModItems.TAB)));
            context.waitTicks(3);
            shot(context, "creative_tab");
            context.setScreen(() -> null);

            for (Item item : ModItems.ALL) {
                hold(context, world, item);
                shot(context, "first_" + name(item));
            }

            context.getInput().pressKey(options -> options.keyToggleGui); // hide the HUD (this also hides the first-person hand)
            context.runOnClient(mc -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.player.setYBodyRot(mc.player.getYRot() + 50); // turn sideways so held items are visible
            });
            for (Item item : HELD_THIRD_PERSON) {
                hold(context, world, item);
                shot(context, "third_" + name(item));
            }

            hold(context, world, ModItems.MUTATED_BONE_SWORD);
            wear(world, ModItems.CHITIN_HELMET, ModItems.CHITIN_CHESTPLATE, ModItems.CHITIN_LEGGINGS, ModItems.CHITIN_BOOTS);
            context.waitTicks(4);
            shot(context, "worn_chitin_front");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(2);
            shot(context, "worn_chitin_back");
            wear(world, ModItems.INFECTION_MASK, null, null, null);
            context.waitTicks(4);
            shot(context, "worn_mask_back");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(2);
            shot(context, "worn_mask_front");
        }
    }

    private static void hold(ClientGameTestContext context, TestSingleplayerContext world, Item item) {
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                .setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item)));
        context.waitTicks(item == ModItems.ALIEN_METAL_AXE || item == ModItems.MUTATED_BONE_SWORD ? 24 : 9); // equip animation
    }

    private static void wear(TestSingleplayerContext world, Item head, Item chest, Item legs, Item feet) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setItemSlot(EquipmentSlot.HEAD, stack(head));
            player.setItemSlot(EquipmentSlot.CHEST, stack(chest));
            player.setItemSlot(EquipmentSlot.LEGS, stack(legs));
            player.setItemSlot(EquipmentSlot.FEET, stack(feet));
        });
    }

    private static ItemStack stack(Item item) {
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
