package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.anas.hollowstar.test.InfectionTest.*;

/** SHOWCASE=harvest-ores, harvest-food, harvest-living, harvest-looks, harvest-blocks: what comes out of infected blocks, and what can be done with it. */
public class HarvestTest implements FabricClientGameTest {
    private static final Map<Block, Item[]> ORES = new LinkedHashMap<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only == null || !only.startsWith("harvest")) {
            return;
        }
        NormalView.apply(context);
        FAILURES.clear();
        ORES.put(Blocks.COAL_ORE, new Item[]{Items.COAL, ModItems.BLACK_LUNG, Items.COAL});
        ORES.put(Blocks.DEEPSLATE_IRON_ORE, new Item[]{Items.RAW_IRON, ModItems.IRON_MOLAR, Items.IRON_INGOT});
        ORES.put(Blocks.COPPER_ORE, new Item[]{Items.RAW_COPPER, ModItems.COPPER_NERVE, Items.COPPER_INGOT});
        ORES.put(Blocks.GOLD_ORE, new Item[]{Items.RAW_GOLD, ModItems.GOLDEN_EYE, Items.GOLD_INGOT});
        ORES.put(Blocks.REDSTONE_ORE, new Item[]{Items.REDSTONE, ModItems.LIVING_CLOT, Items.REDSTONE});
        ORES.put(Blocks.LAPIS_ORE, new Item[]{Items.LAPIS_LAZULI, ModItems.BLUE_TONGUE, Items.LAPIS_LAZULI});
        ORES.put(Blocks.DIAMOND_ORE, new Item[]{Items.DIAMOND, ModItems.UNBORN_DIAMOND, Items.DIAMOND});
        ORES.put(Blocks.DEEPSLATE_EMERALD_ORE, new Item[]{Items.EMERALD, ModItems.EMERALD_GALL, Items.EMERALD});
        ORES.put(Blocks.NETHER_QUARTZ_ORE, new Item[]{Items.QUARTZ, ModItems.MILK_TEETH, Items.QUARTZ});
        ORES.put(Blocks.NETHER_GOLD_ORE, new Item[]{Items.GOLD_NUGGET, ModItems.GILDED_GRUB, Items.GOLD_NUGGET});
        ORES.put(Blocks.ANCIENT_DEBRIS, new Item[]{Items.ANCIENT_DEBRIS, ModItems.OLD_VERTEBRA, Items.NETHERITE_SCRAP});
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule immediate_respawn true", "gamerule hollowstar:meteors false",
                    "gamerule hollowstar:outbreak_speed 0", "gamerule random_tick_speed 0", "difficulty normal", "time set 5000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                    level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                }
            });
            switch (only) {
                case "harvest-ores" -> ores(world);
                case "harvest-food" -> {
                    meals(context, world);
                    spreading(context, world);
                }
                case "harvest-living" -> living(context, world);
                case "harvest-blocks" -> {
                    blocks(world);
                    pictures(context);
                    hands(context, world);
                }
                default -> looks(context, world);
            }
        }
        System.out.println("[infection] " + only + ": " + FAILURES.size() + " problems");
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static ServerPlayer fresh(ServerLevel level) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();
        PlayerInfection.set(player, 0);
        player.getInventory().clearContent();
        player.setHealth(20);
        player.getFoodData().setFoodLevel(14);
        player.setInvulnerableTime(0);
        player.damageCooldownTime = 0;
        player.teleportTo(level, 0.5, FLOOR + 1, 0.5, java.util.Set.of(), 180, 5, true);
        clear(level);
        return player;
    }

    /** Breaks a block the way a player does, and returns what lies around then. */
    private static List<ItemStack> mine(ServerLevel level, BlockState state, int stage, ItemStack tool) {
        BlockPos pos = new BlockPos(3, FLOOR + 1, 0);
        ServerPlayer player = player(level);
        clear(level);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        Taint.set(level, pos, stage);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.destroyBlock(pos);
        return all(level, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
    }

    private static int number(List<ItemStack> drops, Item item) {
        return drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    // ------------------------------------------------------------ ores

    private static void ores(TestSingleplayerContext world) {
        onLevel(world, level -> {
            fresh(level);
            ItemStack silk = new ItemStack(Items.NETHERITE_PICKAXE);
            silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            ItemStack luck = new ItemStack(Items.NETHERITE_PICKAXE);
            luck.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
            ORES.forEach((ore, items) -> {
                BlockState state = ore.defaultBlockState();
                int[][] got = new int[4][2];
                for (int i = 0; i < 30; i++) {
                    for (int stage = 0; stage < 4; stage++) {
                        List<ItemStack> drops = mine(level, state, stage, luck.copy());
                        got[stage][0] += number(drops, items[0]);
                        got[stage][1] += number(drops, items[1]);
                    }
                }
                System.out.println("[infection] " + BuiltInRegistries.BLOCK.getKey(ore).getPath() + ": healthy/turned per stage " + java.util.Arrays.deepToString(got));
                check(got[0][1] == 0 && got[0][0] > 0, ore + " that is healthy gave something infected");
                check(got[1][0] > 0 && got[1][1] > 0, ore + " in stage 1 should give both");
                check(got[2][0] == 0 && got[2][1] > 0 && got[3][0] == 0 && got[3][1] > 0, ore + " in stage 2 and 3 should only give the turned one");
                List<ItemStack> whole = mine(level, state, 3, silk.copy());
                check(ore == Blocks.ANCIENT_DEBRIS || number(whole, ore.asItem()) == 1, ore + " with silk touch gave " + whole);
                for (RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> fire : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
                    check(burn(level, fire, new ItemStack(items[1])).is(items[2]), items[1] + " does not burn to " + items[2]);
                }
            });
            // an explosion is no different
            clear(level);
            BlockPos pos = new BlockPos(6, FLOOR + 1, 0);
            level.setBlock(pos, Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
            Taint.set(level, pos, 3);
            level.explode(null, 6.5, FLOOR + 2.6, 0.5, 3, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            List<ItemStack> blown = all(level, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
            check(number(blown, Items.RAW_IRON) == 0, "an explosion gave healthy iron: " + blown);
            System.out.println("[infection] blown up: " + blown);
        });
    }

    private static <T extends net.minecraft.world.item.crafting.AbstractCookingRecipe> ItemStack burn(ServerLevel level, RecipeType<T> how, ItemStack what) {
        SingleRecipeInput input = new SingleRecipeInput(what);
        return level.recipeAccess().getRecipeFor(how, input, level).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    // ------------------------------------------------------------ blocks

    private static List<ItemStack> infectedBlocks() {
        return BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(Rot::canHold).map(Rot::infected).toList();
    }

    private static int stage(ServerLevel level, BlockPos pos) {
        return Taint.stage(level, pos);
    }

    private static void blocks(TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            List<ItemStack> all = infectedBlocks();
            System.out.println("[infection] " + all.size() + " infected blocks");
            check(all.size() > 1000 && all.stream().allMatch(b -> Rot.is(b) && b.getHoverName().getString().startsWith("Infected ")), "names: " + all.stream().map(b -> b.getHoverName().getString()).filter(n -> !n.startsWith("Infected ")).toList());
            for (Item no : List.of(Items.STRING, Items.REDSTONE, Items.WHEAT_SEEDS, Items.LAVA_BUCKET, Items.COMMAND_BLOCK, Items.BARRIER, Items.DIAMOND, Items.CAKE, ModItems.CHITIN_PLATE)) {
                check(!Rot.canHold(new ItemStack(no)), no + " is no infected block");
            }
            // mined
            ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
            ItemStack silk = pick.copy();
            silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            for (int stage = 0; stage < 4; stage++) {
                int sick = 0;
                for (int i = 0; i < 30; i++) {
                    List<ItemStack> drops = mine(level, Blocks.STONE.defaultBlockState(), stage, pick.copy());
                    check(number(drops, Items.COBBLESTONE) == 1, "stone gave " + drops);
                    sick += Rot.is(drops.getFirst()) ? 1 : 0;
                }
                System.out.println("[infection] stone in stage " + stage + ": " + sick + " of 30 infected");
                check(stage == 0 ? sick == 0 : stage == 1 ? sick > 3 && sick < 27 : sick == 30, "stone in stage " + stage + ": " + sick);
            }
            for (Block block : List.of(Blocks.STONE, Blocks.DIAMOND_ORE, Blocks.GLASS, Blocks.POPPY, Blocks.CHEST, Blocks.OAK_LOG)) {
                List<ItemStack> drops = mine(level, block.defaultBlockState(), 3, silk.copy());
                check(drops.size() == 1 && drops.getFirst().is(block.asItem()) && Rot.is(drops.getFirst()), block + " with silk touch: " + drops);
            }
            // two of a kind, but never with a healthy one
            ItemStack one = Rot.infected(new ItemStack(Items.STONE));
            check(ItemStack.isSameItemSameComponents(one, Rot.infected(Rot.infected(new ItemStack(Items.STONE)))) && !ItemStack.isSameItemSameComponents(one, new ItemStack(Items.STONE)), "stacking");
            var saved = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), one).getOrThrow();
            check(ItemStack.isSameItemSameComponents(one, ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), saved).getOrThrow()), "saving: " + saved);
            // put somewhere
            clear(level);
            BlockPos at = new BlockPos(3, FLOOR + 1, 0);
            for (Item item : List.of(Items.STONE, Items.OAK_DOOR, Items.STRAW_BED, Items.SUNFLOWER, Items.CHEST, Items.POPPY)) {
                for (boolean sick : new boolean[]{true, false}) {
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 2, 2))) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    level.setBlock(at.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                    Taint.set(level, at.below(), 0);
                    player.setItemInHand(InteractionHand.MAIN_HAND, sick ? Rot.infected(new ItemStack(item)) : new ItemStack(item));
                    player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false));
                    List<Integer> stages = new ArrayList<>();
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 2, 2))) {
                        if (!level.getBlockState(p).isAir()) {
                            stages.add(stage(level, p));
                        }
                    }
                    int parts = item == Items.OAK_DOOR || item == Items.STRAW_BED || item == Items.SUNFLOWER ? 2 : 1;
                    check(stages.equals(java.util.Collections.nCopies(parts, sick ? 3 : 0)), item + (sick ? " infected" : " healthy") + " was put down as " + stages);
                }
            }
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            // worked on: what is made of it is infected as well, and fire cleans it
            CraftingMenu table = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(level, at));
            table.getSlot(1).set(Rot.infected(new ItemStack(Items.OAK_LOG)));
            table.slotsChanged(table.getSlot(1).container);
            check(table.getSlot(0).getItem().is(Items.OAK_PLANKS) && Rot.is(table.getSlot(0).getItem()), "planks of an infected log: " + table.getSlot(0).getItem());
            var saw = new net.minecraft.world.inventory.StonecutterMenu(2, player.getInventory(), ContainerLevelAccess.create(level, at));
            saw.getSlot(0).set(Rot.infected(new ItemStack(Items.STONE)));
            saw.clickMenuButton(player, 0);
            check(!saw.getSlot(1).getItem().isEmpty() && Rot.is(saw.getSlot(1).getItem()), "cut out of infected stone: " + saw.getSlot(1).getItem());
            saw.getSlot(0).set(new ItemStack(Items.STONE));
            saw.clickMenuButton(player, 1);
            check(!saw.getSlot(1).getItem().isEmpty() && !Rot.is(saw.getSlot(1).getItem()), "cut out of healthy stone: " + saw.getSlot(1).getItem());
            ItemStack burnt = burn(level, RecipeType.SMELTING, Rot.infected(new ItemStack(Items.COBBLESTONE)));
            check(burnt.is(Items.STONE) && !Rot.is(burnt), "burnt: " + burnt);
        });
    }

    /** Every infected block as it looks in the inventory. */
    private static void pictures(ClientGameTestContext context) {
        int columns = 40;
        int rows = 22;
        int pages = context.computeOnClient(mc -> (infectedBlocks().size() + columns * rows - 1) / (columns * rows));
        for (int page = 0; page < pages; page++) {
            int first = page * columns * rows;
            context.setScreen(() -> new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
                private final List<ItemStack> all = infectedBlocks();

                @Override
                public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
                    graphics.fill(0, 0, this.width, this.height, 0xFF8B8B8B);
                    for (int i = first; i < Math.min(this.all.size(), first + columns * rows); i++) {
                        graphics.item(this.all.get(i), 2 + (i - first) % columns * 20, 2 + (i - first) / columns * 20);
                    }
                }
            });
            context.waitTicks(5);
            shot(context, "blocks_" + page);
        }
        context.setScreen(() -> null);
    }

    /** In the hand, on the ground and in a frame. */
    private static void hands(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Item> some = List.of(Items.GRASS_BLOCK, Items.POPPY, Items.CHEST, Items.OAK_DOOR, Items.SUNFLOWER, Items.STRAW_BED, Items.CREEPER_HEAD, Items.STONE, Items.OAK_LEAVES);
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            player.setGameMode(GameType.CREATIVE);
            for (int i = 0; i < some.size(); i++) {
                player.getInventory().setItem(i, Rot.infected(new ItemStack(some.get(i), i + 1)));
                BlockPos wall = new BlockPos(i - 4, FLOOR + 2, -5);
                level.setBlock(wall, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, wall.south(), Direction.SOUTH);
                frame.setItem(Rot.infected(new ItemStack(some.get(i))), false);
                level.addFreshEntity(frame);
                ItemEntity lies = new ItemEntity(level, i - 3.5, FLOOR + 1, -2.5, Rot.infected(new ItemStack(some.get(i))), 0, 0, 0);
                lies.setNoPickUpDelay();
                lies.setNeverPickUp();
                level.addFreshEntity(lies);
            }
        });
        for (int i = 0; i < 3; i++) {
            int slot = i;
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(slot));
            context.waitTicks(15);
            shot(context, "blocks_hand_" + i);
        }
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(3);
        context.setScreen(() -> null);
        context.setScreen(() -> new CreativeModeInventoryScreen(net.minecraft.client.Minecraft.getInstance().player, net.minecraft.client.Minecraft.getInstance().player.level().enabledFeatures(), false));
        context.waitTicks(3);
        context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValue(net.anas.hollowstar.HollowStar.id("infected_blocks"))));
        context.waitTicks(3);
        context.runOnClient(mc -> check(((CreativeModeInventoryScreen) mc.gui.screen()).getMenu().items.size() > 1000, "the tab has only " + ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu().items.size()));
        shot(context, "blocks_tab");
        context.setScreen(() -> null);
    }

    // ------------------------------------------------------------ food

    private static List<Item> foods() {
        return BuiltInRegistries.ITEM.stream().filter(i -> new ItemStack(i).is(Rot.CAN_ROT)).toList();
    }

    private static void meals(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Item> foods = new ArrayList<>();
        onLevel(world, level -> foods.addAll(foods()));
        check(foods.size() == 40, "there are " + foods.size() + " kinds of food that can rot");
        for (Item food : foods) {
            onLevel(world, level -> {
                ServerPlayer player = fresh(level);
                ItemStack stack = Rot.infected(new ItemStack(food));
                String name = BuiltInRegistries.ITEM.getKey(food).getPath();
                check(Rot.is(stack) && stack.get(DataComponents.ITEM_MODEL).getPath().equals("rotten/" + name), name + " did not rot");
                if (!stack.has(DataComponents.CONSUMABLE)) {
                    System.out.println("[infection] meal " + name + ": cannot be eaten");
                    return;
                }
                int hunger = player.getFoodData().getFoodLevel();
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                stack.finishUsingItem(level, player);
                float got = PlayerInfection.get(player);
                check(got >= 4, name + " brought only " + got);
                check(player.isAlive(), name + " killed at once");
                System.out.printf("[infection] meal %s: infection %.0f, health %.0f, hunger %d -> %d, %s%n", name, got, player.getHealth(), hunger, player.getFoodData().getFoodLevel(),
                        player.getActiveEffects().stream().map(e -> e.getEffect().unwrapKey().orElseThrow().identifier().getPath() + " " + (e.getAmplifier() + 1) + " " + e.getDuration() / 20 + "s").sorted().toList());
                // somebody who is protected
                player = fresh(level);
                player.addEffect(new MobEffectInstance(ModEffects.VACCINATED, 200));
                Rot.infected(new ItemStack(food)).finishUsingItem(level, player);
                check(PlayerInfection.get(player) == 0, name + " infects in spite of the vaccine");
            });
        }
        // the healthy one does nothing
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            new ItemStack(Items.CARROT).finishUsingItem(level, player);
            check(PlayerInfection.get(player) == 0 && player.getActiveEffects().isEmpty(), "a healthy carrot is bad");
        });
        // a scream brings them
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            Mob far = Infection.turn(spawn(level, EntityTypes.ZOMBIE, 0, -18, 180), 2);
            far.setTarget(null);
            Rot.infected(new ItemStack(Items.BEEF)).finishUsingItem(level, player);
            check(far.getTarget() == player, "the scream of the beef was not heard");
        });
    }

    private static void spreading(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos at = new BlockPos(3, FLOOR + 1, 0);
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            level.setBlock(at.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (var crop : Map.of(Blocks.CARROTS, Items.CARROT, Blocks.POTATOES, Items.POTATO, Blocks.WHEAT, Items.WHEAT).entrySet()) {
                BlockState grown = ((net.minecraft.world.level.block.CropBlock) crop.getKey()).getStateForAge(7);
                List<ItemStack> healthy = mine(level, grown, 0, ItemStack.EMPTY);
                level.setBlock(at.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
                List<ItemStack> sick = mine(level, grown, 2, ItemStack.EMPTY);
                check(number(healthy, crop.getValue()) > 0 && healthy.stream().noneMatch(Rot::is), "healthy " + crop.getKey() + " gave " + healthy);
                check(number(sick, crop.getValue()) > 0 && sick.stream().filter(s -> s.is(crop.getValue())).allMatch(Rot::is), "infected " + crop.getKey() + " gave " + sick);
            }
            // berries
            clear(level);
            level.setBlock(at.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(at, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3), Block.UPDATE_CLIENTS);
            Taint.set(level, at, 3);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.WEST, at, false);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            List<ItemStack> picked = all(level, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
            check(!picked.isEmpty() && picked.stream().allMatch(Rot::is), "berries: " + picked);
            // bread
            CraftingMenu table = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(level, at));
            for (int slot = 1; slot <= 3; slot++) {
                table.getSlot(slot).set(slot == 2 ? Rot.infected(new ItemStack(Items.WHEAT)) : new ItemStack(Items.WHEAT));
            }
            table.slotsChanged(null);
            check(table.getSlot(0).getItem().is(Items.BREAD) && Rot.is(table.getSlot(0).getItem()), "bread of infected wheat: " + table.getSlot(0).getItem());
            table.getSlot(2).set(new ItemStack(Items.WHEAT));
            table.slotsChanged(null);
            check(table.getSlot(0).getItem().is(Items.BREAD) && !Rot.is(table.getSlot(0).getItem()), "bread of healthy wheat: " + table.getSlot(0).getItem());
            for (int slot = 1; slot <= 3; slot++) {
                table.getSlot(slot).set(ItemStack.EMPTY);
            }
            // fire cleans
            ItemStack baked = burn(level, RecipeType.SMELTING, Rot.infected(new ItemStack(Items.POTATO)));
            check(baked.is(Items.BAKED_POTATO) && !Rot.is(baked), "a baked potato is " + baked);
            // a chest: as soon as it is taken, and what is put in later when somebody opens it
            level.setBlock(at, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(at);
            chest.setItem(3, new ItemStack(Items.APPLE, 5));
            chest.setItem(4, new ItemStack(Items.DIAMOND));
            Taint.set(level, at, 2);
            check(!Rot.is(chest.getItem(3)), "food in a chest that is not whole yet");
            Taint.set(level, at, 3);
            check(Rot.is(chest.getItem(3)) && !Rot.is(chest.getItem(4)), "food in a chest that is taken: " + chest.getItem(3));
            // planting
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(at.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (boolean sick : new boolean[]{true, false}) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                ItemStack seed = sick ? Rot.infected(new ItemStack(Items.CARROT, 2)) : new ItemStack(Items.CARROT, 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, seed);
                player.gameMode.useItemOn(player, level, seed, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.4, 0), Direction.UP, at.below(), false));
                check(level.getBlockState(at).is(Blocks.CARROTS) && Taint.stage(level, at) == (sick ? 2 : 0), "planted " + (sick ? "infected" : "healthy") + ": " + level.getBlockState(at) + " stage " + Taint.stage(level, at));
            }
            // a cake
            level.setBlock(at.below(), GROUND, Block.UPDATE_CLIENTS);
            level.setBlock(at, Blocks.CAKE.defaultBlockState(), Block.UPDATE_CLIENTS);
            Taint.set(level, at, 2);
            PlayerInfection.set(player, 0);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            check(PlayerInfection.get(player) > 0, "a slice of an infected cake did nothing");
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            // a cow that trusts you
            Mob cow = spawn(level, EntityTypes.COW, 0, -3, 0);
            player.setItemInHand(InteractionHand.MAIN_HAND, Rot.infected(new ItemStack(Items.WHEAT)));
            net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, cow, null);
            check(Infection.isTurning(cow) && player.getMainHandItem().isEmpty(), "the cow ate it and is fine");
            // meat of somebody who is turning
            all(level, ItemEntity.class).forEach(net.minecraft.world.entity.Entity::discard);
            cow.hurtServer(level, level.damageSources().playerAttack(player), 100);
            List<ItemStack> meat = all(level, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
            check(meat.stream().filter(s -> s.is(Rot.CAN_ROT)).allMatch(Rot::is) && number(meat, Items.BEEF) > 0, "meat of a turning cow: " + meat);
            clear(level);
            // what lies on the ground
            for (int x : new int[]{4, 8}) {
                level.setBlock(new BlockPos(x, FLOOR, 5), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                Taint.set(level, new BlockPos(x, FLOOR, 5), x == 4 ? 3 : 0);
                ItemEntity lies = new ItemEntity(level, x + 0.5, FLOOR + 1, 5.5, new ItemStack(Items.BREAD), 0, 0, 0);
                level.addFreshEntity(lies);
            }
            // a pond
            for (BlockPos pos : BlockPos.betweenClosed(-8, FLOOR, 6, -5, FLOOR, 9)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                Taint.set(level, pos, 2);
            }
        });
        context.waitTicks(230);
        onLevel(world, level -> {
            List<ItemEntity> lie = all(level, ItemEntity.class);
            check(lie.size() == 2 && lie.stream().allMatch(e -> Rot.is(e.getItem()) == e.getX() < 6), "lying around: " + lie.stream().map(e -> e.getX() + " " + Rot.is(e.getItem())).toList());
            clear(level);
            ServerPlayer player = player(level);
            int fish = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
            for (int i = 0; i < 20; i++) {
                FishingHook hook = new FishingHook(player, level, 0, 0);
                hook.snapTo(-6.5, FLOOR + 0.5, 7.5, 0, 0);
                level.addFreshEntity(hook);
                try {
                    var nibble = FishingHook.class.getDeclaredField("nibble");
                    nibble.setAccessible(true);
                    nibble.setInt(hook, 20);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
                hook.retrieve(player.getMainHandItem());
            }
            for (ItemEntity caught : all(level, ItemEntity.class)) {
                if (caught.getItem().is(Rot.CAN_ROT)) {
                    fish++;
                    check(Rot.is(caught.getItem()), "healthy fish out of infected water");
                }
            }
            check(fish > 5, "only " + fish + " fish");
            System.out.println("[infection] " + fish + " fish of 20 throws, all infected");
            // an egg
            clear(level);
            var egg = new net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg(level, player, Rot.infected(new ItemStack(Items.EGG)));
            egg.snapTo(4.5, FLOOR + 2, -4.5, 0, 0);
            egg.setDeltaMovement(0, -0.6, 0);
            level.addFreshEntity(egg);
        });
        context.waitTicks(20);
        onLevel(world, level -> check(larvae(level) == 1 || PlayerInfection.get(player(level)) > 0, "nothing came out of the egg"));
    }

    // ------------------------------------------------------------ things that are still alive

    private static void living(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            // the pickaxe eats
            ItemStack gnawer = new ItemStack(ModItems.GNAWER);
            gnawer.setDamageValue(100);
            mine(level, Blocks.STONE.defaultBlockState(), 3, gnawer);
            int sick = gnawer.getDamageValue();
            mine(level, Blocks.STONE.defaultBlockState(), 0, gnawer);
            check(sick == 97 && gnawer.getDamageValue() == 98, "the gnawer went from 100 to " + sick + " and " + gnawer.getDamageValue());
            check(!mine(level, Blocks.OBSIDIAN.defaultBlockState(), 0, gnawer).isEmpty(), "the gnawer cannot mine obsidian");
            // the lash breaks off a move
            clear(level);
            Mob cow = Infection.turn(spawn(level, EntityTypes.COW, 0, -3, 0), 3);
            sturdy(cow);
            Moves.begin(level, cow, Moves.of(cow), player);
            check(Moves.isBusy(cow), "the cow has no move to break off");
            ItemStack lash = new ItemStack(ModItems.NERVE_LASH);
            player.setItemInHand(InteractionHand.MAIN_HAND, lash);
            player.attack(cow);
            check(!Moves.isBusy(cow) && cow.hasEffect(MobEffects.SLOWNESS), "the lash did not break off the move");
            check(lash.getDamageValue() == 1, "the lash has no wear");
            // the blade drinks
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPINE_BLADE));
            player.setHealth(10);
            cow.setInvulnerableTime(0);
            cow.damageCooldownTime = 0;
            player.attack(cow);
            check(player.getHealth() > 10 && cow.isOnFire(), "the blade: health " + player.getHealth() + ", burning " + cow.isOnFire());
            // the eye
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATCHING_EYE));
        });
        context.waitTicks(12);
        onLevel(world, level -> {
            var sees = player(level).getMainHandItem().get(DataComponents.LODESTONE_TRACKER);
            check(sees != null && sees.target().orElseThrow().pos().closerThan(first(level, Mob.class).blockPosition(), 3), "the eye sees " + sees);
            clear(level);
        });
        context.waitTicks(12);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(!player.getMainHandItem().has(DataComponents.LODESTONE_TRACKER), "the eye does not close");
            fresh(level);
            // the lung
            use(level, player, ModItems.BREATHING_LUNG, 100);
            check(player.getAirSupply() == player.getMaxAirSupply() && player.hasEffect(MobEffects.WATER_BREATHING), "the lung does not breathe");
            check(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "the lung does not rest");
            // the tongue
            Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, 0, -8, 0), 3);
            sturdy(zombie);
            zombie.setTarget(player);
            check(zombie.canAttack(player), "a stage 3 zombie cannot attack");
            use(level, player, ModItems.SPEAKING_TONGUE, 0);
            check(zombie.getTarget() == null && !zombie.canAttack(player) && !Infection.isPrey(zombie, player), "the tongue is not believed");
        });
        context.waitTicks(60);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            Mob zombie = first(level, Mob.class);
            check(zombie.getTarget() == null && player.getHealth() == 20, "the zombie came anyway: " + zombie.getTarget() + ", health " + player.getHealth());
            zombie.setInvulnerableTime(0);
            zombie.hurtServer(level, level.damageSources().playerAttack(player), 4);
            check(!player.hasEffect(ModEffects.KIN) && Infection.isPrey(zombie, player), "it still believes after a blow");
            // the gall
            fresh(level);
            PlayerInfection.set(player, 50);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BITTER_GALL, 2));
            player.getMainHandItem().finishUsingItem(level, player);
            check(Math.abs(PlayerInfection.get(player) - 30) < 0.1, "the gall left " + PlayerInfection.get(player));
            check(player.getFoodData().getFoodLevel() == 6 && player.getInventory().contains(new ItemStack(Items.GLASS_BOTTLE)), "the gall left hunger " + player.getFoodData().getFoodLevel());
            // the grub
            fresh(level);
            new ItemStack(ModItems.GILDED_GRUB).finishUsingItem(level, player);
            check(player.hasEffect(MobEffects.ABSORPTION) && PlayerInfection.get(player) == 4, "the grub: " + PlayerInfection.get(player));
            // the heart
            fresh(level);
            player.getInventory().setItem(5, new ItemStack(ModItems.SECOND_HEART));
            player.setHealth(5);
            // the surrogate
            PlayerInfection.set(player, 30);
            player.getInventory().setItem(6, new ItemStack(ModItems.SURROGATE));
            player.getInventory().setItem(7, new ItemStack(ModItems.SURROGATE));
        });
        context.waitTicks(100);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(player.hasEffect(MobEffects.REGENERATION) && player.getHealth() > 7 && player.getInventory().getItem(5).getDamageValue() == 1, "the second heart: health " + player.getHealth());
            float left = PlayerInfection.get(player);
            int used = player.getInventory().getItem(6).getDamageValue();
            check(used >= 4 && used <= 6 && player.getInventory().getItem(7).getDamageValue() == 0, "the surrogates are at " + used + " and " + player.getInventory().getItem(7).getDamageValue());
            check(left < 30, "infection with a surrogate: " + left);
            System.out.println("[infection] surrogate: from 30 to " + left + " in 5 seconds, used " + used);
            player.getInventory().getItem(6).setDamageValue(ModItems.SURROGATE.getDefaultInstance().getMaxDamage() - 1);
            player.getInventory().setItem(7, ItemStack.EMPTY);
        });
        context.waitTicks(30);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(!player.getInventory().contains(new ItemStack(ModItems.SURROGATE)) && player.getInventory().contains(new ItemStack(ModItems.UNBORN_DIAMOND)), "a full surrogate does not break");
            check(larvae(level) >= 1, "nothing hatched out of the surrogate");
            fresh(level);
        });
    }

    private static long larvae(ServerLevel level) {
        return all(level, Mob.class).stream().filter(mob -> mob.getType() == ModEntities.PARASITES.get(ParasiteKind.LARVA)).count();
    }

    private static void use(ServerLevel level, ServerPlayer player, Item item, int air) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setAirSupply(air);
        player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND);
        check(stack.getDamageValue() == 1, item + " has no wear");
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
        walls(context, world);
        if ("walls".equals(System.getenv("SHOWCASE_SCENES"))) {
            return;
        }
        // the bag of somebody who went to a farm that is taken
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            List<Item> foods = foods();
            for (int i = 0; i < 36; i++) {
                player.getInventory().setItem(i < 27 ? i + 9 : i - 27, Rot.infected(new ItemStack(foods.get(i))));
            }
        });
        context.waitTicks(10);
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(5);
        shot(context, "food_bag");
        context.setScreen(() -> null);
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            List<Item> foods = foods();
            for (int i = 0; i < 4; i++) {
                player.getInventory().setItem(i, Rot.infected(new ItemStack(foods.get(36 + i))));
            }
            for (int i = 0; i < ORES.size(); i++) {
                player.getInventory().setItem(9 + i, new ItemStack(ORES.values().stream().toList().get(i)[1], 3));
            }
            int slot = 20;
            for (Item item : List.of(ModItems.GNAWER, ModItems.NERVE_LASH, ModItems.SPINE_BLADE, ModItems.WATCHING_EYE, ModItems.BREATHING_LUNG, ModItems.SPEAKING_TONGUE, ModItems.SECOND_HEART, ModItems.SURROGATE, ModItems.BITTER_GALL)) {
                player.getInventory().setItem(slot++, new ItemStack(item));
            }
        });
        context.waitTicks(10);
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(5);
        shot(context, "ore_bag");
        context.setScreen(() -> null);
        // a wall of infected ores, and what lies in front of it
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            player.getInventory().setItem(0, new ItemStack(ModItems.GNAWER));
            player.getInventory().setSelectedSlot(0);
            for (BlockPos p : BlockPos.betweenClosed(-7, FLOOR, -9, 7, FLOOR + 6, 3)) {
                boolean wall = p.getZ() == -9 || Math.abs(p.getX()) == 7 || p.getY() == FLOOR || p.getY() == FLOOR + 6;
                BlockPos pos = p.immutable();
                level.setBlock(pos, wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (wall) {
                    Taint.set(level, pos, 3);
                }
            }
            for (int x = -5; x <= 5; x += 5) {
                level.setBlock(new BlockPos(x, FLOOR + 6, -3), Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_ALL);
            }
            int i = 0;
            for (Block ore : ORES.keySet()) {
                BlockPos pos = new BlockPos(-5 + i, FLOOR + 2 + i % 3, -9);
                level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
                Taint.set(level, pos, 3);
                ItemEntity lies = new ItemEntity(level, -4.5 + i, FLOOR + 1, -5 - i % 2 * 1.4, new ItemStack(ORES.get(ore)[1]), 0, 0, 0);
                lies.setPickUpDelay(32000);
                level.addFreshEntity(lies);
                i++;
            }
            player.teleportTo(level, 0.5, FLOOR + 1, -0.5, java.util.Set.of(), 180, 14, true);
        });
        context.waitTicks(40);
        world.getConnection().waitForChunksRender(false, 1200);
        shot(context, "mine");
        // in the hand
        for (Item item : List.of(ModItems.NERVE_LASH, ModItems.SPINE_BLADE, ModItems.BREATHING_LUNG, ModItems.SPEAKING_TONGUE, ModItems.SURROGATE, ModItems.SECOND_HEART)) {
            onLevel(world, level -> player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
            context.waitTicks(15);
            shot(context, "hand_" + BuiltInRegistries.ITEM.getKey(item).getPath());
        }
        // the eye looks at the only one that is there
        for (int side : new int[]{-4, 0, 4}) {
            onLevel(world, level -> {
                clear(level);
                Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, side, side == 0 ? -6 : -3, 0), 3);
                zombie.setNoAi(true);
                player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATCHING_EYE));
            });
            context.waitTicks(30);
            shot(context, "eye_" + (side + 4));
        }
        onLevel(world, level -> {
            clear(level);
            player(level).setItemInHand(InteractionHand.MAIN_HAND, Rot.infected(new ItemStack(Items.CARROT, 8)));
        });
        context.waitTicks(20);
        shot(context, "hand_carrot");
        context.getInput().holdKeyFor(options -> options.keyUse, 40);
        context.waitTicks(4);
        shot(context, "after_the_carrot");
        onLevel(world, level -> {
            fresh(level);
            player(level).setGameMode(GameType.CREATIVE);
        });
        context.waitTicks(5);
        context.setScreen(() -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            return new CreativeModeInventoryScreen(mc.player, mc.player.level().enabledFeatures(), false);
        });
        context.waitTicks(3);
        context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(ModItems.TAB)));
        context.waitTicks(3);
        shot(context, "tab");
        context.setScreen(() -> null);
    }

    /** A cellar with all the food on the wall, and one with everything that comes out of ores. */
    private static void walls(ClientGameTestContext context, TestSingleplayerContext world) {
        List<ItemStack> shown = new ArrayList<>();
        for (int wall = 0; wall < 2; wall++) {
            boolean food = wall == 0;
            onLevel(world, level -> {
                fresh(level).setGameMode(GameType.CREATIVE);
                shown.clear();
                if (food) {
                    foods().forEach(item -> shown.add(Rot.infected(new ItemStack(item))));
                } else {
                    ORES.values().forEach(items -> shown.add(new ItemStack(items[1])));
                    for (Item item : List.of(ModItems.GNAWER, ModItems.NERVE_LASH, ModItems.SPINE_BLADE, ModItems.WATCHING_EYE, ModItems.BREATHING_LUNG, ModItems.SPEAKING_TONGUE, ModItems.SECOND_HEART, ModItems.SURROGATE, ModItems.BITTER_GALL)) {
                        shown.add(new ItemStack(item));
                    }
                }
                int columns = food ? 10 : 7;
                for (BlockPos p : BlockPos.betweenClosed(-7, FLOOR, -8, 7, FLOOR + 6, 2)) {
                    BlockPos pos = p.immutable();
                    boolean edge = p.getZ() == -8 || Math.abs(p.getX()) == 7 || p.getY() == FLOOR || p.getY() == FLOOR + 6;
                    level.setBlock(pos, !edge ? Blocks.AIR.defaultBlockState() : p.getY() == FLOOR + 6 && p.getX() % 3 == 0 && p.getZ() % 3 == 0 ? Blocks.GLOWSTONE.defaultBlockState()
                            : (food ? Blocks.SPRUCE_PLANKS : Blocks.STONE).defaultBlockState(), Block.UPDATE_ALL);
                    Taint.set(level, pos, edge && p.getZ() != -8 ? 3 : 0);
                }
                for (int i = 0; i < shown.size(); i++) {
                    BlockPos pos = new BlockPos(i % columns - columns / 2, FLOOR + (food ? 4 : 3) - i / columns, -7);
                    var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, pos, Direction.SOUTH);
                    frame.setItem(shown.get(i), false);
                    level.addFreshEntity(frame);
                }
                player(level).teleportTo(level, food ? 0 : 0.5, FLOOR + 1, food ? -2.6 : -3.4, java.util.Set.of(), 180, food ? -2 : 4, true);
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(40);
            world.getConnection().waitForChunksRender(false, 1200);
            shot(context, food ? "wall_food" : "wall_ores");
            context.getInput().pressKey(options -> options.keyToggleGui);
        }
    }
}
