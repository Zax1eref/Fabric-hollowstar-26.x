package net.anas.hollowstar.test;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.infection.Infection;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static net.anas.hollowstar.test.InfectionTest.*;

/** What parasites leave behind and everything that can be made of it. */
public class LootTest implements FabricClientGameTest {
    /** Everything that works so far, and how much of it one crafting gives. */
    private static final Map<Item, Integer> CRAFTED = Map.ofEntries(Map.entry(ModItems.EMPTY_SYRINGE, 2), Map.entry(ModItems.SUPPRESSANT, 1),
            Map.entry(ModItems.CURATIVE_SERUM, 1), Map.entry(ModItems.VACCINE, 1), Map.entry(ModItems.INFECTION_SCANNER, 1), Map.entry(ModItems.INFECTION_MASK, 1),
            Map.entry(ModItems.DISSECTION_KNIFE, 1), Map.entry(ModItems.MUTATED_BONE_SWORD, 1), Map.entry(ModItems.ALIEN_METAL_INGOT, 1), Map.entry(ModItems.ALIEN_METAL_AXE, 1),
            Map.entry(ModItems.CHITIN_HELMET, 1), Map.entry(ModItems.CHITIN_CHESTPLATE, 1), Map.entry(ModItems.CHITIN_LEGGINGS, 1), Map.entry(ModItems.CHITIN_BOOTS, 1),
            Map.entry(ModItems.FLAMETHROWER, 1), Map.entry(ModItems.FUEL_TANK, 2), Map.entry(ModItems.PURGE_GRENADE, 2), Map.entry(ModItems.PARASITE_JOURNAL, 1), Map.entry(ModItems.HIVE_LURE, 1),
            Map.entry(ModItems.GNAWER, 1), Map.entry(ModItems.NERVE_LASH, 1), Map.entry(ModItems.SPINE_BLADE, 1), Map.entry(ModItems.WATCHING_EYE, 1), Map.entry(ModItems.BREATHING_LUNG, 1),
            Map.entry(ModItems.SPEAKING_TONGUE, 1), Map.entry(ModItems.SECOND_HEART, 1), Map.entry(ModItems.SURROGATE, 1), Map.entry(ModItems.BITTER_GALL, 2));

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("loot")) {
            return;
        }
        NormalView.apply(context);
        FAILURES.clear();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule hollowstar:meteors false", "difficulty normal", "time set 5000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                    level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                }
            });
            recipes(world);
            learning(context, world); // before anything else gives these items to the player
            stages(world);
            everyMob(world);
            larvae(world);
            carcasses(context, world);
            sampling(context, world);
            crafting(context, world);
            field(context, world);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    // ------------------------------------------------------------ helpers

    private static ServerPlayer hunter(ServerLevel level, Item weapon) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 99999, 4, false, false, false));
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        player.teleportTo(level, 0.5, FLOOR + 1, 0.5, java.util.Set.of(), 180, 30, true);
        clear(level);
        return player;
    }

    private static void kill(ServerLevel level, ServerPlayer killer, Mob mob) {
        mob.setInvulnerableTime(0);
        mob.damageCooldownTime = 0;
        mob.hurtServer(level, level.damageSources().playerAttack(killer), 1_000_000);
    }

    /** Everything on the ground, by item. Clears it away. */
    private static Map<Item, Integer> collect(ServerLevel level) {
        Map<Item, Integer> found = new TreeMap<>(java.util.Comparator.comparing(i -> BuiltInRegistries.ITEM.getKey(i).getPath()));
        for (ItemEntity item : all(level, ItemEntity.class)) {
            found.merge(item.getItem().getItem(), item.getItem().getCount(), Integer::sum);
            item.discard();
        }
        return found;
    }

    /** No messages about advancements in the picture. */
    private static void quiet(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(false);
        });
    }

    private static boolean between(double value, double min, double max) {
        return value >= min && value <= max;
    }

    // ------------------------------------------------------------ recipes

    private static CraftingInput grid(CraftingRecipe recipe, int choice) {
        List<ItemStack> items = new ArrayList<>();
        if (recipe instanceof ShapedRecipe shaped) {
            shaped.getIngredients().forEach(i -> items.add(i.map(ingredient -> pick(ingredient, choice)).orElse(ItemStack.EMPTY)));
            return CraftingInput.of(shaped.getWidth(), shaped.getHeight(), items);
        }
        recipe.placementInfo().ingredients().forEach(i -> items.add(pick(i, choice)));
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, items);
    }

    private static ItemStack pick(Ingredient ingredient, int choice) {
        List<Item> items = ingredient.items().map(holder -> holder.value()).toList();
        return new ItemStack(items.get(choice % items.size()));
    }

    private static void recipes(TestSingleplayerContext world) {
        onLevel(world, level -> {
            List<RecipeHolder<?>> all = List.copyOf(level.getServer().getRecipeManager().getRecipes());
            List<RecipeHolder<?>> own = all.stream().filter(r -> r.id().identifier().getNamespace().equals(HollowStar.MOD_ID) && r.value() instanceof CraftingRecipe).toList(); // the furnace is in the test of the ores
            check(own.size() == CRAFTED.size(), own.size() + " of " + CRAFTED.size() + " recipes were loaded: " + own.stream().map(r -> r.id().identifier().getPath()).toList());
            for (RecipeHolder<?> holder : own) {
                CraftingRecipe recipe = (CraftingRecipe) holder.value();
                for (int choice = 0; choice < 4; choice++) {
                    CraftingInput input = grid(recipe, choice);
                    List<String> matches = all.stream().filter(r -> r.value() instanceof CraftingRecipe other && other.matches(input, level)).map(r -> r.id().identifier().toString()).toList();
                    check(matches.equals(List.of(holder.id().identifier().toString())), holder.id().identifier() + " with " + input.items() + " makes " + matches);
                    ItemStack made = recipe.assemble(input);
                    check(made.getCount() == CRAFTED.getOrDefault(made.getItem(), 0), holder.id().identifier() + " gives " + made);
                }
            }
        });
    }

    // ------------------------------------------------------------ drops

    private static void stages(TestSingleplayerContext world) {
        int kills = 150;
        for (int stage = 1; stage <= 4; stage++) {
            int s = stage;
            onLevel(world, level -> {
                ServerPlayer player = hunter(level, Items.STONE_SWORD);
                for (int i = 0; i < kills; i++) {
                    Mob sheep = Infection.turn(spawn(level, EntityTypes.SHEEP, 8, 8, 0), s);
                    check(sheep.getExperienceReward(level, player) >= 3 + 4 * s, "a stage " + s + " sheep gives " + sheep.getExperienceReward(level, player) + " experience");
                    kill(level, player, sheep);
                }
                Map<Item, Integer> found = collect(level);
                System.out.println("[loot] " + kills + " sheep of stage " + s + ": " + found);
                double[] each = new double[5];
                Item[] items = {ModItems.INFECTED_TISSUE, ModItems.VENOM_SAC, ModItems.MUTATED_BONE, ModItems.CHITIN_PLATE, ModItems.APEX_CORE};
                for (int i = 0; i < 5; i++) {
                    each[i] = found.getOrDefault(items[i], 0) / (double) kills;
                }
                // 1.5 mutton per sheep spoils and counts as tissue, but at stage 1 it is still mutton, with something in it
                double[][] expected = {{1.5, 3.5, 4.5, 6}, {0.12, 0.25, 0.45, 1.2}, {0.15, 0.35, 0.9, 2}, {0.05, 0.25, 0.75, 3}, {0, 0, 0, 0.25}};
                for (int i = 0; i < 5; i++) {
                    double wanted = expected[i][s - 1];
                    check(Math.abs(each[i] - wanted) < 0.12 + wanted * 0.2, items[i] + " at stage " + s + ": " + each[i] + " for each kill instead of " + wanted);
                }
                check(found.containsKey(Items.MUTTON) == (s == 1) && !found.containsKey(Items.COOKED_MUTTON), "mutton of a stage " + s + " sheep: " + found);
                clear(level);
            });
        }
    }

    private static void everyMob(TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = hunter(level, Items.STONE_SWORD);
            StringBuilder empty = new StringBuilder();
            for (EntityType<? extends Mob> type : hosts(level)) {
                Map<Item, Integer> found = new TreeMap<>(java.util.Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).getPath()));
                for (int i = 0; i < 8; i++) {
                    Mob mob = Infection.turn(spawn(level, type, 8, 8, 0), 4);
                    if (mob instanceof AbstractCubeMob cube) {
                        cube.setSize(i % 2 == 0 ? 1 : 4, true);
                    }
                    if (!(mob instanceof EnderDragon)) {
                        kill(level, player, mob);
                    }
                    Map<Item, Integer> now = collect(level);
                    found.putAll(now);
                    if (mob instanceof AbstractCubeMob && i % 2 == 1) {
                        check(now.keySet().stream().noneMatch(item -> item == ModItems.APEX_CORE || item == ModItems.CHITIN_PLATE), "a big " + type + " gives as much as all its pieces");
                    }
                    all(level, Mob.class).forEach(Entity::discard);
                }
                if (!found.containsKey(ModItems.INFECTED_TISSUE)) {
                    empty.append(' ').append(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
                }
                check(found.keySet().stream().noneMatch(item -> new ItemStack(item).has(DataComponents.FOOD)), "a taken " + type + " still gives food: " + found);
                clear(level);
            }
            System.out.println("[loot] without tissue after 8 kills:" + empty);
            for (String name : empty.toString().trim().split(" ")) {
                check(List.of("", "slime", "magma_cube", "sulfur_cube", "ender_dragon", "wither").contains(name), name + " drops nothing");
            }
        });
    }

    private static void larvae(TestSingleplayerContext world) {
        onLevel(world, level -> {
            int[] samples = new int[2];
            for (int k = 0; k < 2; k++) {
                ServerPlayer player = hunter(level, k == 0 ? Items.STONE_SWORD : ModItems.DISSECTION_KNIFE);
                for (int i = 0; i < 200; i++) {
                    kill(level, player, spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), 8, 8, 0));
                }
                samples[k] = collect(level).getOrDefault(ModItems.LARVA_SAMPLE, 0);
            }
            System.out.println("[loot] samples of 200 larvae: sword " + samples[0] + ", knife " + samples[1]);
            check(between(samples[0], 14, 48) && between(samples[1], 108, 156), "larvae give " + samples[0] + " and " + samples[1] + " samples");
            clear(level);
        });
    }

    // ------------------------------------------------------------ carcasses and samples

    /** Points the player at whatever lies two blocks to the north and presses the use key once. */
    private static void click(ClientGameTestContext context) {
        context.waitTicks(12);
        for (int i = 0; i < 200 && !context.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult); i++) {
            context.waitTick(); // a busy computer shows it later
        }
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(4);
    }

    private static void carcasses(ClientGameTestContext context, TestSingleplayerContext world) {
        for (boolean infected : new boolean[]{true, false}) {
            onLevel(world, level -> {
                ServerPlayer player = hunter(level, ModItems.DISSECTION_KNIFE);
                Mob witness = Infection.turn(spawn(level, EntityTypes.SHEEP, 14, 14, 0), 1);
                witness.setNoAi(true);
                Mob mob = spawn(level, EntityTypes.COW, 0, -2, 0);
                kill(level, player, infected ? Infection.turn(mob, 4) : mob);
                collect(level);
                Carcass before = first(level, Carcass.class);
                check(before.isInfected() == infected, "the carcass does not know whether it was infected");
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                before.saveWithoutId(output);
                before.discard();
                Carcass after = ModEntities.CARCASS.create(level, EntitySpawnReason.LOAD);
                after.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
                level.addFreshEntity(after);
            });
            aim(world, 40);
            click(context);
            onLevel(world, level -> {
                Map<Item, Integer> found = collect(level);
                for (ItemStack item : player(level).getInventory().getNonEquipmentItems()) {
                    found.merge(item.getItem(), item.getCount(), Integer::sum); // it was close enough to pick up
                }
                check(count(level, Carcass.class) == 0, "the knife does not cut up a carcass");
                check(infected ? found.getOrDefault(ModItems.INFECTED_TISSUE, 0) >= 3 && found.containsKey(ModItems.CHITIN_PLATE) : !found.containsKey(ModItems.INFECTED_TISSUE),
                        "an " + (infected ? "infected" : "healthy") + " carcass had this inside: " + found);
                check(!found.containsKey(ModItems.APEX_CORE), "there was an apex core in a carcass");
                check(player(level).getMainHandItem().getDamageValue() == 1, "cutting does not wear down the knife");
            });
        }
    }

    private static void aim(TestSingleplayerContext world, float down) {
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            player.connection.teleport(0.5, FLOOR + 1, 0.5, 180, down);
        });
    }

    private static void sampling(ClientGameTestContext context, TestSingleplayerContext world) {
        for (String from : List.of("parasite", "turning", "carcass", "healthy")) {
            onLevel(world, level -> {
                ServerPlayer player = hunter(level, ModItems.EMPTY_SYRINGE);
                player.getMainHandItem().setCount(3);
                Mob sheep = spawn(level, EntityTypes.SHEEP, 0, -2, 0);
                switch (from) {
                    case "parasite" -> Infection.turn(sheep, 2);
                    case "turning" -> Infection.infect(sheep);
                    case "carcass" -> {
                        kill(level, player, Infection.turn(sheep, 2));
                        collect(level);
                    }
                    default -> {
                    }
                }
                sheep.setNoAi(true);
            });
            aim(world, from.equals("carcass") ? 40 : 25);
            context.waitTicks(from.equals("carcass") ? 25 : 0); // the dead sheep is still in the way
            click(context);
            onLevel(world, level -> {
                var inventory = player(level).getInventory();
                int full = inventory.countItem(ModItems.SAMPLING_SYRINGE);
                int empty = inventory.countItem(ModItems.EMPTY_SYRINGE);
                check(from.equals("healthy") ? full == 0 && empty == 3 : full == 1 && empty == 2, from + ": " + full + " full and " + empty + " empty syringes");
                if (from.equals("parasite")) {
                    Mob sheep = first(level, Mob.class);
                    check(sheep.getHealth() < sheep.getMaxHealth(), "a parasite does not feel the needle");
                }
            });
        }
    }

    // ------------------------------------------------------------ making things

    private static void learning(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = hunter(level, ModItems.INFECTED_TISSUE);
            player.resetRecipes(level.getServer().getRecipeManager().getRecipes());
            for (Item item : List.of(ModItems.SAMPLING_SYRINGE, ModItems.LARVA_SAMPLE, ModItems.VENOM_SAC, ModItems.METEORITE_SHARD, ModItems.MUTATED_BONE, ModItems.CHITIN_PLATE, ModItems.ALIEN_METAL_INGOT, ModItems.APEX_CORE,
                    ModItems.BLACK_LUNG, ModItems.IRON_MOLAR, ModItems.COPPER_NERVE, ModItems.GOLDEN_EYE, ModItems.LIVING_CLOT, ModItems.BLUE_TONGUE, ModItems.UNBORN_DIAMOND, ModItems.EMERALD_GALL, ModItems.MILK_TEETH, ModItems.GILDED_GRUB, ModItems.OLD_VERTEBRA)) {
                player.getInventory().add(new ItemStack(item));
            }
        });
        context.waitTicks(10);
        onLevel(world, level -> level.getServer().getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(HollowStar.MOD_ID))
                .forEach(r -> check(player(level).getRecipeBook().contains(r.id()), "nobody learns " + r.id().identifier())));
    }

    /** At a real table, with a real click on the result. */
    private static void crafting(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = hunter(level, Items.AIR);
            level.setBlock(new BlockPos(0, FLOOR + 1, -2), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
            int slot = 9;
            for (Map.Entry<Item, Integer> item : Map.of(ModItems.INFECTED_TISSUE, 9, ModItems.VENOM_SAC, 5, ModItems.MUTATED_BONE, 6, ModItems.CHITIN_PLATE, 24, ModItems.METEORITE_SHARD, 12,
                    ModItems.LARVA_SAMPLE, 3, ModItems.SAMPLING_SYRINGE, 4, Items.GOLDEN_CARROT, 4, Items.IRON_INGOT, 20, Items.GLASS_BOTTLE, 6).entrySet()) {
                player.getInventory().setItem(slot++, new ItemStack(item.getKey(), item.getValue()));
            }
        });
        aim(world, 30);
        click(context);
        context.waitTicks(4);
        onLevel(world, level -> {
            check(player(level).containerMenu instanceof CraftingMenu, "the crafting table did not open");
            if (player(level).containerMenu instanceof CraftingMenu menu) {
                List<Item> serum = List.of(ModItems.SAMPLING_SYRINGE, ModItems.VENOM_SAC, Items.GOLDEN_CARROT);
                for (int i = 0; i < 3; i++) {
                    menu.getSlot(4 + i).set(new ItemStack(serum.get(i)));
                }
            }
        });
        context.waitTicks(6);
        context.getInput().setCursorPos(400, 800);
        quiet(context);
        context.waitTicks(3);
        shot(context, "loot_1_crafting");
        onLevel(world, level -> {
            if (player(level).containerMenu instanceof CraftingMenu menu) {
                check(menu.getSlot(0).getItem().is(ModItems.CURATIVE_SERUM), "the table shows " + menu.getSlot(0).getItem());
                menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player(level));
                check(player(level).getInventory().countItem(ModItems.CURATIVE_SERUM) == 1 && menu.getSlot(4).getItem().isEmpty(), "taking the serum does not work");
            }
            player(level).closeContainer();
            level.setBlock(new BlockPos(0, FLOOR + 1, -2), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        context.waitTicks(4);
    }

    /** What the ground looks like after a won fight. */
    private static void field(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = hunter(level, ModItems.DISSECTION_KNIFE);
            player.teleportTo(level, 0.5, FLOOR + 1, 5.5, java.util.Set.of(), 180, 22, true);
            List<EntityType<? extends Mob>> dead = List.of(EntityTypes.SHEEP, EntityTypes.ARMADILLO, EntityTypes.SKELETON, EntityTypes.COW, EntityTypes.BEE);
            for (int i = 0; i < dead.size(); i++) {
                kill(level, player, Infection.turn(spawn(level, dead.get(i), i * 1.8 - 3.6, i % 2 * 1.6 - 1, 40 * i), 3));
            }
            for (int i = 0; i < 6; i++) {
                kill(level, player, spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), i - 2.5, 1.4, 0));
            }
            Infection.turn(spawn(level, EntityTypes.COW, 2.5, -7, 10), 4).setNoAi(true);
            Infection.turn(spawn(level, EntityTypes.SHEEP, -4, -7, -10), 3).setNoAi(true);
        });
        context.waitTicks(70); // until the smoke is gone
        quiet(context);
        context.waitTicks(3);
        shot(context, "loot_2_field");
        onLevel(world, level -> {
            System.out.println("[loot] on the field: " + collect(level));
            check(all(level, Parasite.class).size() == 1, "something on the field did not die");
            clear(level);
        });
    }
}
