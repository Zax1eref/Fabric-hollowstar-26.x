package net.anas.hollowstar.test;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.MoveBook;
import net.anas.hollowstar.moves.Moves;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static net.anas.hollowstar.test.InfectionTest.*;

/**
 * SHOWCASE=motion: films how taken bodies stand, walk, eat and fight, one picture per tick, from where a player would stand.
 * SHOWCASE_SCENES picks scenes by name. SHOWCASE_FILM adds one of its own: "walk 3 cow pig wolf". SHOWCASE_ARMOR=1 dresses them in iron.
 */
public class MotionTest implements FabricClientGameTest {
    private enum What {
        STAND, WALK, RUN, EAT, FIGHT, TURN
    }

    private record Scene(String name, What what, int stage, int ticks, double distance, boolean water, String... mobs) {
    }

    private static final Scene[] SCENES = {
            new Scene("walk_two_legs", What.WALK, 4, 130, 7.5, false, "piglin", "zombie", "villager"),
            new Scene("walk_four_legs", What.WALK, 4, 130, 7.5, false, "wolf", "cow", "spider"),
            new Scene("walk_heavy", What.WALK, 4, 90, 9, false, "ravager", "iron_golem"),
            new Scene("walk_hop", What.WALK, 4, 130, 6, false, "chicken", "rabbit", "frog"),
            new Scene("run_two_legs", What.RUN, 4, 70, 9, false, "piglin", "zombie", "villager"),
            new Scene("run_four_legs", What.RUN, 4, 70, 9, false, "wolf", "cow", "spider"),
            new Scene("eat_two_legs", What.EAT, 3, 110, 6, false, "zombie", "villager", "piglin"),
            new Scene("eat_four_legs", What.EAT, 3, 110, 6, false, "wolf", "cow", "spider"),
            new Scene("fight_arms", What.FIGHT, 4, 90, 7, false, "zombie", "vindicator"),
            new Scene("fight_beasts", What.FIGHT, 4, 90, 7, false, "cow", "wolf"),
            new Scene("fight_horrors", What.FIGHT, 4, 90, 7, false, "spider", "creeper"),
            new Scene("stand", What.STAND, 4, 120, 7.5, false, "cow", "zombie", "fox", "villager"),
            new Scene("fly", What.WALK, 4, 120, 8, false, "bee", "blaze", "phantom"),
            new Scene("swim", What.WALK, 4, 110, 8, true, "dolphin", "squid", "guardian"),
    };

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"motion".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule hollowstar:meteors false", "difficulty normal", "time set 11800")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.SPECTATOR));
            context.getInput().pressKey(options -> options.keyToggleGui);
            String own = System.getenv("SHOWCASE_FILM");
            String some = System.getenv("SHOWCASE_SCENES");
            for (Scene scene : SCENES) {
                if (own == null && (some == null || List.of(some.split(",")).contains(scene.name))) {
                    film(context, world, scene);
                }
            }
            if (own != null) {
                int n = 0;
                for (String one : own.split(";")) {
                    String[] words = one.trim().split(" ");
                    film(context, world, new Scene("own" + ++n, What.valueOf(words[0].toUpperCase(Locale.ROOT)), Integer.parseInt(words[1]), 60, words[1].equals("4") ? 13 : 7.5, words[0].equals("swim"),
                            List.of(words).subList(2, words.length).toArray(String[]::new)));
                }
            }
            onLevel(world, InfectionTest::clear);
        }
    }

    @SuppressWarnings("unchecked")
    static EntityType<? extends Mob> type(String mob) {
        EntityType<?> type = mob.equals("risen_player") ? ModEntities.RISEN_PLAYER : mob.startsWith("infected_") || mob.equals("larva")
                ? ModEntities.PARASITES.values().stream().filter(t -> MoveTest.name(t).contains(mob)).findFirst().orElseThrow()
                : BuiltInRegistries.ENTITY_TYPE.getValue(mob.startsWith("apex_") ? HollowStar.id(mob) : Identifier.withDefaultNamespace(mob));
        return (EntityType<? extends Mob>) type;
    }

    private static void film(ClientGameTestContext context, TestSingleplayerContext world, Scene scene) {
        int n = scene.mobs.length;
        boolean walks = scene.what == What.WALK || scene.what == What.RUN;
        Mob[] mobs = new Mob[n];
        Entity[] goals = new Entity[n];
        onLevel(world, level -> {
            MoveTest.field(level, scene.water ? 20 : 28, scene.water);
            for (int i = 0; i < n; i++) {
                double x = switch (scene.what) {
                    case WALK, RUN -> -6 - i * 4.6; // one after the other, on a slant
                    case STAND, TURN -> (i - (n - 1) / 2.0) * (15.0 / n);
                    default -> (i - (n - 1) / 2.0) * (17.0 / n) - 1.6;
                };
                double z = walks ? scene.water ? -4 : -4 - i * 2.6 : scene.what == What.STAND ? -1.5 * (i % 2) : -1.2 * (i % 2);
                mobs[i] = scene.what == What.TURN ? MoveTest.dummy(level, type(scene.mobs[i]), x, z) : MoveTest.parasite(level, type(scene.mobs[i]), scene.stage, x, z, scene.what == What.STAND ? 25 : walks ? -55 : -90);
                if (scene.water || scene.what != What.EAT && Locomotion.flies(mobs[i])) {
                    mobs[i].snapTo(mobs[i].getX(), FLOOR + 2.5, mobs[i].getZ(), mobs[i].getYRot(), 0);
                }
                if (System.getenv("SHOWCASE_ARMOR") != null) {
                    mobs[i].setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    mobs[i].setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    mobs[i].setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    mobs[i].setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                }
                switch (scene.what) {
                    case STAND, TURN -> mobs[i].setNoAi(true);
                    case WALK, RUN -> {
                        mobs[i].removeFreeWill();
                        mobs[i].setAggressive(scene.what == What.RUN);
                        goals[i] = EntityTypes.MARKER.create(level, EntitySpawnReason.COMMAND);
                        goals[i].setPos(16, mobs[i].getY(), scene.water ? -2 : 3.5);
                        if (mobs[i].getAttribute(Attributes.MOVEMENT_SPEED) != null) { // so that they stay in line
                            mobs[i].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25);
                        }
                    }
                    case EAT -> {
                        mobs[i].setHealth(mobs[i].getMaxHealth() * 0.3F);
                        for (int k = 0; k < 3; k++) {
                            Carcass meal = ModEntities.CARCASS.create(level, EntitySpawnReason.COMMAND);
                            meal.setPos(mobs[i].getX() + mobs[i].getBbWidth() * 0.5 + 0.9, FLOOR + 1, mobs[i].getZ() + (k - 1) * 0.15);
                            level.addFreshEntity(meal);
                        }
                    }
                    case FIGHT -> {
                        goals[i] = MoveTest.dummy(level, EntityTypes.VILLAGER, x + 3.4, z);
                        mobs[i].setNoAi(true);
                    }
                }
            }
        });
        world.getServer().runCommand(scene.water ? "effect give @p minecraft:night_vision infinite 0 true" : "effect clear @p");
        double height = 2.4;
        world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 1 + height - 1.62) + " " + (0.5 + scene.distance) + " 180 " + Math.toDegrees(Math.atan2(height - 1.4, scene.distance)));
        context.waitTicks(scene.what == What.EAT ? 5 : 12);
        if (scene.what == What.TURN) {
            onLevel(world, level -> List.of(mobs).forEach(Infection::infect));
        }
        Set<String> ate = new HashSet<>();
        for (int tick = 0; tick < scene.ticks; tick++) {
            int now = tick;
            onLevel(world, level -> {
                for (int i = 0; i < n; i++) {
                    if (walks) {
                        Locomotion.approach(mobs[i], goals[i], 0.8);
                    } else if (scene.what == What.FIGHT && goals[i] instanceof Mob prey) {
                        Infection.cure(prey);
                        if (now == 8) {
                            Move move = MoveBook.of(mobs[i].getType());
                            mobs[i].setNoAi(false);
                            Moves.begin(level, mobs[i], move, prey);
                        }
                    } else if (scene.what == What.EAT && mobs[i].hasAttached(ModAttachments.EATING)) {
                        ate.add(scene.mobs[i]);
                    }
                }
            });
            shot(context, String.format("film_%s_%03d", scene.name, tick));
            context.waitTicks(1);
        }
        List<String> hungry = new ArrayList<>(List.of(scene.mobs));
        hungry.removeAll(ate);
        System.out.println("[motion] " + scene.name + " filmed" + (scene.what == What.EAT ? ", did not eat: " + hungry : ""));
    }
}
