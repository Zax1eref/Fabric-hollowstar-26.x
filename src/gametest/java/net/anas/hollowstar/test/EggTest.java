package net.anas.hollowstar.test;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

import static net.anas.hollowstar.test.InfectionTest.FAILURES;
import static net.anas.hollowstar.test.InfectionTest.FLOOR;
import static net.anas.hollowstar.test.InfectionTest.check;
import static net.anas.hollowstar.test.InfectionTest.onLevel;
import static net.anas.hollowstar.test.InfectionTest.shot;

/** Everything that the star has made can be had from an egg and from /summon, at every stage. */
public class EggTest implements FabricClientGameTest {
    private static final int WIDE = 24;

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.equals("eggs")) {
            return;
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("time set 5000", "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule mob_griefing false", "difficulty hard")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-WIDE, FLOOR, -WIDE, WIDE, FLOOR, WIDE)) {
                    level.setBlock(pos, InfectionTest.GROUND, Block.UPDATE_CLIENTS);
                }
                InfectionTest.player(level).setGameMode(GameType.CREATIVE);
                InfectionTest.player(level).teleportTo(0.5, FLOOR + 1, 16.5);
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
            });
            complete(world);
            eggs(context, world);
            commands(context, world);
            pictures(context, world);
            onLevel(world, InfectionTest::clear);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    /** No mob of the game, and nothing of ours that lives, was forgotten. */
    private static void complete(TestSingleplayerContext world) {
        onLevel(world, level -> {
            List<EntityType<?>> laid = ModEntities.spawnEggs().stream().<EntityType<?>>map(SpawnEggItem::getType).distinct().toList();
            int mobs = 0;
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                if (!(type.create(level, EntitySpawnReason.LOAD) instanceof Mob)) {
                    continue;
                }
                mobs++;
                if (id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                    ParasiteKind kind = ParasiteKind.of(type);
                    check(kind != null ? laid.contains(ModEntities.PARASITES.get(kind)) : laid.contains(BuiltInRegistries.ENTITY_TYPE.getValue(HollowStar.id("infected_" + id.getPath()))), "no egg for an infected " + id);
                } else if (id.getNamespace().equals(HollowStar.MOD_ID)) {
                    check(laid.contains(type), "no egg for " + id);
                    check(type.canSummon(), id + " cannot be summoned");
                    check(Language.getInstance().has(type.getDescriptionId()), id + " has no name");
                }
            }
            for (ItemStack egg : ModEntities.spawnEggs()) {
                check(Language.getInstance().has(egg.getItem().getDescriptionId()), egg + " has no name");
            }
            System.out.println("[eggs] " + mobs + " mobs, " + laid.size() + " kinds, " + ModEntities.spawnEggs().size() + " eggs");
        });
    }

    /** What came of it after some ticks: a parasite of the right kind and stage, as healthy as one that was taken. */
    private static void judge(ServerLevel level, String what, EntityType<?> type, int stage, List<Mob> before) {
        List<Mob> born = new ArrayList<>(InfectionTest.all(level, Mob.class));
        born.removeAll(before);
        EntityType<?> body = ModEntities.TAKEN.getOrDefault(type, type);
        List<Mob> right = born.stream().filter(mob -> mob.getType() == body).toList();
        if (right.isEmpty()) {
            check(false, what + " made " + born);
            return;
        }
        Mob mob = right.getFirst();
        check(Infection.isParasite(mob), what + " is not a parasite");
        int is = mob instanceof HiveHeart heart ? heart.age() : Infection.stage(mob);
        check(stage == 0 || is == stage, what + " is of stage " + is + " instead of " + stage);
        check(mob.getHealth() > mob.getMaxHealth() * 0.8F, what + " has " + mob.getHealth() + " of " + mob.getMaxHealth());
    }

    private static int stage(ItemStack egg) {
        var data = egg.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.floats().isEmpty() ? 0 : data.floats().getFirst().intValue();
    }

    private static void eggs(ClientGameTestContext context, TestSingleplayerContext world) {
        for (ItemStack egg : ModEntities.spawnEggs()) {
            EntityType<?> type = SpawnEggItem.getType(egg);
            onLevel(world, level -> {
                InfectionTest.clear(level);
                check(type.spawn(level, egg.copy(), InfectionTest.player(level), new BlockPos(0, FLOOR + 1, 0), EntitySpawnReason.SPAWN_ITEM_USE, true, true) != null, egg + " is empty");
            });
            context.waitTicks(2);
            onLevel(world, level -> judge(level, egg.getHoverName().getString(), type, stage(egg), List.of()));
        }
    }

    private static void commands(ClientGameTestContext context, TestSingleplayerContext world) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(HollowStar.MOD_ID) || !ModEntities.TAKEN.containsKey(type) && type != ModEntities.RISEN_PLAYER && type != ModEntities.HIVE_HEART) {
                continue;
            }
            for (int stage : new int[]{0, 3}) {
                String command = "summon " + id + " 0 " + (FLOOR + 1) + " 0" + (stage > 0 ? " {Stage:" + stage + "}" : "");
                onLevel(world, InfectionTest::clear);
                world.getServer().runCommand(command);
                context.waitTicks(2);
                onLevel(world, level -> judge(level, command, type, stage, List.of()));
            }
        }
        // it stays what it is when the world is saved, under the name of the game
        onLevel(world, InfectionTest::clear);
        world.getServer().runCommand("summon hollowstar:infected_creeper 0 " + (FLOOR + 1) + " 0 {Stage:4}");
        context.waitTicks(2);
        onLevel(world, level -> {
            var saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
            InfectionTest.all(level, Mob.class).getFirst().save(saved);
            Mob creeper = (Mob) EntityType.loadEntityRecursive(saved.buildResult(), level, new EntitySpawnRequest(EntitySpawnReason.LOAD, false), entity -> entity);
            check(creeper.getType() == EntityTypes.CREEPER && Infection.stage(creeper) == 4, "loaded as " + creeper + " of stage " + Infection.stage(creeper));
        });
    }

    private static void pictures(ClientGameTestContext context, TestSingleplayerContext world) {
        context.setScreen(() -> {
            var mc = Minecraft.getInstance();
            return new CreativeModeInventoryScreen(mc.player, mc.player.level().enabledFeatures(), false);
        });
        context.waitTicks(3);
        context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValue(HollowStar.id("spawn_eggs"))));
        context.waitTicks(3);
        shot(context, "eggs_tab");
        for (int page = 1; page <= 3; page++) {
            context.runOnClient(mc -> mc.gui.screen().mouseScrolled(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0, 0, -12));
            context.waitTicks(3);
            shot(context, "eggs_tab_" + page);
        }
        context.setScreen(() -> null);
        onLevel(world, level -> {
            InfectionTest.clear(level);
            InfectionTest.player(level).setGameMode(GameType.SPECTATOR);
            InfectionTest.player(level).teleportTo(level, 0.5, FLOOR + 3, 12.5, java.util.Set.of(), 180, 12, true);
        });
        String[] mobs = {"infected_creeper", "infected_villager", "infected_wolf", "risen_player", "infected_enderman", "infected_iron_golem"};
        for (int i = 0; i < mobs.length; i++) {
            world.getServer().runCommand("summon hollowstar:" + mobs[i] + " " + (i * 4 - 10) + " " + (FLOOR + 1) + " 0 {Stage:4,NoAI:1b,Rotation:[0f,0f]}");
        }
        context.waitTicks(20);
        shot(context, "summoned");
        System.out.println("[eggs] shown: " + world.getServer().computeOnServer(server -> InfectionTest.all(server.overworld(), LivingEntity.class).size()));
    }
}
