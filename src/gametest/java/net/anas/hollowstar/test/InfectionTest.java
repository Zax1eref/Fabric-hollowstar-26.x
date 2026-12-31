package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.client.Sculpt;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.taint.Creep;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** Plays through an infection and then lets a larva's work loose on every mob in the game. */
public class InfectionTest implements FabricClientGameTest {
    static final int FLOOR = 150;
    static final BlockState GROUND = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final int PEN = 9;
    private static final List<String> RUNNERS = List.of("infected_cow", "infected_pig", "infected_zombie", "infected_spider", "sheep", "villager", "wolf", "creeper", "husk", "piglin", "hoglin", "frog", "turtle", "camel", "sniffer", "iron_golem", "vindicator");
    static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("infection")) {
            return;
        }
        boolean rules = only == null || only.equals("infection") || only.equals("infection-rules");
        boolean hosts = only == null || only.equals("infection") || only.equals("infection-hosts");
        boolean looks = only == null || only.equals("infection") || only.equals("infection-looks");
        boolean groups = only == null || only.equals("infection") || only.equals("infection-groups");
        NormalView.apply(context);
        if (only == null || "infection-pace".equals(only)) {
            pace(context);
        }
        if ("infection-pace".equals(only)) {
            if (!FAILURES.isEmpty()) {
                throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
            }
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("time set 18000", "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "difficulty hard")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                    level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                }
                player(level).setGameMode(GameType.SPECTATOR);
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            world.getServer().runCommand("time set 5000");
            if (rules) { // in a world where the villages have fallen everything may grow
                world.getServer().runCommand("gamerule hollowstar:outbreak_speed 0");
                onLevel(world, level -> Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES));
                takeover(context, world);
                larvae(context, world);
                medicine(world);
                spreading(world);
                growing(context, world);
                carcasses(context, world);
                saving(world);
                commands(world);
                changing(context, world);
                walls(context, world);
            }
            if (rules || "infection-larva".equals(only)) {
                prey(context, world);
            }
            if (hosts) {
                everyMob(context, world);
            }
            if (looks) {
                looks(context, world);
            }
            if (groups) {
                groups(context, world);
            }
            if ("infection-turning".equals(only)) {
                turning(context, world);
            }
            if (only == null || "infection-swim".equals(only)) {
                swimming(context, world);
            }
            if (only == null || "infection-lava".equals(only)) {
                pools(context, world);
            }
            if (only == null || "infection-dragon".equals(only)) {
                hunting(context, world);
            }
            if (only == null || "infection-speed".equals(only)) {
                speed(context, world);
            }
            if (only == null || "infection-nearer".equals(only)) {
                nearer(context, world);
            }
            if (only == null || "infection-village".equals(only)) {
                village(context, world);
            }
            if (only == null || "infection-ground".equals(only)) {
                ground(context, world);
            }
            onLevel(world, InfectionTest::clear);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    // ------------------------------------------------------------ the story of one cow

    private static void takeover(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            clear(level);
            box(level, 0, 0, 3, 4, Blocks.BARRIER.defaultBlockState(), Blocks.AIR.defaultBlockState()); // or it runs out of the picture
            spawn(level, EntityTypes.COW, 0.8, 0, 40);
            spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), -2, 0.5, -90);
        });
        camera(world, 6.5, 2.6);
        boolean latched = until(context, world, 200, level -> all(level, Parasite.class).stream().anyMatch(Entity::isPassenger));
        onLevel(world, level -> check(latched, "larva never held on to the cow: " + all(level, Mob.class).stream().map(m -> m + (Infection.isTurning(m) ? " is turning" : "")).toList()));
        context.waitTicks(22);
        shot(context, "infection_1_larva");
        onLevel(world, level -> {
            Parasite larva = first(level, Parasite.class);
            Cow cow = first(level, Cow.class);
            check(!larva.hurtServer(level, level.damageSources().generic(), 100) && larva.isAlive(), "a larva can be killed while it digs in");
            check(cow.getHealth() == cow.getMaxHealth(), "a larva hurts its host while it digs in");
        });
        onLevel(world, level -> check(!Infection.isTurning(all(level, Cow.class).getFirst()), "larva dug in at once"));
        check(until(context, world, 100, level -> all(level, Cow.class).stream().anyMatch(Infection::isTurning)), "larva did not dig in");
        onLevel(world, level -> {
            check(level.getEntitiesOfClass(Parasite.class, first(level, Mob.class).getBoundingBox().inflate(30)).isEmpty(), "larva is still there after digging in");
            forward(first(level, Mob.class), ModAttachments.TURNS_AT, 60);
        });
        context.waitTicks(25);
        shot(context, "infection_2_turning");
        check(until(context, world, 100, level -> first(level, Mob.class) instanceof Parasite p && p.kind() == ParasiteKind.COW && p.stage() == 1), "the cow did not become an infected cow");
        context.waitTicks(10);
        shot(context, "infection_3_turned");
        onLevel(world, level -> box(level, 0, 0, 3, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState()));
    }

    /** They arrive on different ticks, and each has to hold on for the full three seconds. */
    private static void larvae(ClientGameTestContext context, TestSingleplayerContext world) {
        Map<Parasite, Integer> held = new LinkedHashMap<>();
        onLevel(world, level -> {
            clear(level);
            for (int i = 0; i < 8; i++) {
                spawn(level, EntityTypes.COW, (i % 4 - 1.5) * 9, i / 4 * 9 - 4, 0).setNoAi(true);
                held.put(spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), (i % 4 - 1.5) * 9 + 1.6 + i * 0.2, i / 4 * 9 - 4, 90), 0);
            }
        });
        for (int i = 0; i < 40; i++) {
            context.waitTicks(5);
            onLevel(world, level -> held.replaceAll((larva, n) -> larva.isPassenger() ? n + 1 : n));
        }
        onLevel(world, level -> {
            check(held.values().stream().allMatch(n -> n >= 11 && n <= 13), "larvae hold on for " + held.values().stream().map(n -> n * 5).toList() + " ticks instead of 60");
            check(all(level, Cow.class).stream().allMatch(Infection::isTurning), "some larvae did not infect their host");
        });
    }

    /** With somebody to hunt right next to them they still take the cows without a bite, and bite nobody while they dig. */
    private static void prey(ClientGameTestContext context, TestSingleplayerContext world) {
        Map<Parasite, Cow> dig = new LinkedHashMap<>();
        for (boolean holds : new boolean[]{true, false}) {
            dig.clear();
            onLevel(world, level -> {
                clear(level);
                ServerPlayer player = player(level);
                player.connection.teleport(0.5, FLOOR + 1, 0.5, 0, 20);
                player.setGameMode(GameType.SURVIVAL);
                player.setHealth(player.getMaxHealth());
                PlayerInfection.set(player, 0);
                for (int i = 0; i < 6; i++) {
                    double x = Math.cos(i * Math.PI / 3);
                    double z = Math.sin(i * Math.PI / 3);
                    double far = holds ? 1.6 : 6;
                    Cow cow = (Cow) spawn(level, EntityTypes.COW, 0.5 + x * far, 0.5 + z * far, 0);
                    cow.setNoAi(true);
                    Parasite larva = spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), 0.5 + x * (far + 3), 0.5 + z * (far + 3), 90);
                    larva.setTarget(player);
                    if (holds) {
                        larva.latchOnto(cow);
                    }
                    dig.put(larva, cow);
                }
            });
            if (!holds) {
                world.getServer().runCommand("effect give @p resistance 30 4 true"); // those that find no cow go for the player
            }
            float[] worst = {0, 0, 0};
            for (int i = 0; i < 50; i++) {
                context.waitTicks(holds ? 1 : 4);
                onLevel(world, level -> dig.forEach((larva, cow) -> {
                    worst[0] = Math.max(worst[0], cow.getMaxHealth() - cow.getHealth());
                    worst[1] = Math.max(worst[1], player(level).getMaxHealth() - player(level).getHealth());
                    worst[2] = Math.max(worst[2], larva.isPassenger() ? 1 : 0);
                }));
            }
            onLevel(world, level -> {
                System.out.printf(java.util.Locale.ROOT, "[infection] larvae %s: cows lost up to %.1f, the player %.1f%n", holds ? "that dig" : "that look for a host", worst[0], worst[1]);
                check(worst[2] > 0, "no larva held on");
                check(worst[0] == 0, "a larva bites the body it wants" + (holds ? " while it digs in" : ""));
                check(!holds || worst[1] == 0 && PlayerInfection.get(player(level)) == 0, "a larva bites the player while it digs into a cow");
                player(level).setGameMode(GameType.SPECTATOR);
                PlayerInfection.set(player(level), 0);
            });
        }
    }

    private static void medicine(TestSingleplayerContext world) {
        onLevel(world, level -> {
            clear(level);
            ServerPlayer player = player(level);
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CURATIVE_SERUM, 2));
            Mob pig = spawn(level, EntityTypes.PIG, 0, 0, 0);
            Infection.infect(pig);
            check(Infection.isTurning(pig), "infect does nothing");
            UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, pig, null);
            check(!Infection.isTurning(pig), "serum does not cure");
            check(player.getMainHandItem().getCount() == 1 && player.getInventory().contains(new ItemStack(ModItems.EMPTY_SYRINGE)), "serum is not used up into an empty syringe");
            Mob sheep = Infection.turn(spawn(level, EntityTypes.SHEEP, 2, 0, 0), 1);
            UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, sheep, null);
            check(Infection.isParasite(sheep) && player.getMainHandItem().getCount() == 1, "serum works on something that has turned");
            player.getInventory().clearContent();
            player.setGameMode(GameType.SPECTATOR);
        });
    }

    private static void spreading(TestSingleplayerContext world) {
        onLevel(world, level -> {
            clear(level);
            Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, 0, 0, 0), 1);
            Mob sheep = Infection.turn(spawn(level, EntityTypes.SHEEP, 2, 0, 0), 1);
            int[] caught = new int[2];
            for (int i = 0; i < 400; i++) {
                Mob victim = spawn(level, EntityTypes.COW, 5, 0, 0);
                victim.hurtServer(level, level.damageSources().mobAttack(i % 2 == 0 ? zombie : sheep), 1);
                caught[i % 2] += Infection.isTurning(victim) ? 1 : 0;
                victim.discard();
            }
            System.out.println("[infection] of 200 hits each, zombie infected " + caught[0] + ", sheep " + caught[1]);
            check(Math.abs(caught[0] - 100) < 32 && Math.abs(caught[1] - 50) < 28, "infection spreads at the wrong rate");
            check(!zombie.hurtServer(level, level.damageSources().mobAttack(sheep), 5), "parasites hurt each other");
        });
    }

    // ------------------------------------------------------------ growing

    private static void growing(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Mob> mobs = new ArrayList<>();
        onLevel(world, level -> {
            clear(level);
            mobs.add(Infection.turn(spawn(level, EntityTypes.ZOMBIE, -3, 0, 0), 1));
            mobs.add(Infection.turn(spawn(level, EntityTypes.SHEEP, 0, 0, 0), 1));
            mobs.add(Infection.turn(spawn(level, EntityTypes.BAT, 3, 0, 0), 1));
            for (Mob mob : mobs) {
                for (int i = 0; i < 3; i++) {
                    Mob prey = spawn(level, EntityTypes.CHICKEN, 12, 12, 0);
                    prey.hurtServer(level, level.damageSources().mobAttack(mob), 100);
                }
                check(Infection.isCocoon(mob), mob + " killed three mobs and does not evolve");
                float before = mob.getHealth();
                mob.hurtServer(level, level.damageSources().generic(), 2);
                check(Math.abs(before - mob.getHealth() - 3) < 0.6F, mob + " takes " + (before - mob.getHealth()) + " of 2 damage in its cocoon");
                forward(mob, ModAttachments.HATCHES_AT, 70);
            }
        });
        camera(world, 8, 3);
        context.waitTicks(30);
        shot(context, "infection_4_cocoon");
        onLevel(world, level -> mobs.forEach(m -> check(m.onGround(), m + " hangs in the air in its cocoon")));
        context.waitTicks(60);
        shot(context, "infection_5_stage2");
        onLevel(world, level -> {
            for (Mob mob : mobs) {
                check(Infection.stage(mob) == 2 && !Infection.isCocoon(mob) && mob.getHealth() == mob.getMaxHealth(), mob + " came out wrong: stage " + Infection.stage(mob));
                Infection.feed(mob, 200);
                forward(mob, ModAttachments.HATCHES_AT, 1);
            }
        });
        context.waitTicks(5);
        onLevel(world, level -> mobs.forEach(m -> {
            check(Infection.stage(m) == 3 && Infection.isCocoon(m), m + " does not go on to stage 4 after a big meal");
            forward(m, ModAttachments.HATCHES_AT, 1);
        }));
        context.waitTicks(5);
        onLevel(world, level -> mobs.forEach(m -> {
            Infection.feed(m, 500);
            check(Infection.stage(m) == 4 && !Infection.isCocoon(m), m + " should end at stage 4");
        }));
    }

    private static void carcasses(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Mob> eaters = new ArrayList<>();
        onLevel(world, level -> {
            clear(level);
            Mob calm = spawn(level, EntityTypes.COW, 9, 9, 0);
            calm.hurtServer(level, level.damageSources().generic(), 1000);
            check(level.getEntitiesOfClass(Carcass.class, calm.getBoundingBox().inflate(3)).isEmpty(), "carcass without parasites nearby");
            eaters.add(Infection.turn(spawn(level, EntityTypes.SHEEP, -4, 0, 0), 1));
            for (EntityType<? extends Mob> type : List.of(EntityTypes.COW, EntityTypes.CHICKEN, EntityTypes.HORSE)) {
                Mob dead = spawn(level, type, type == EntityTypes.CHICKEN ? 0 : type == EntityTypes.COW ? 1.6 : 4, 1, 30);
                dead.hurtServer(level, level.damageSources().generic(), 1000);
            }
            List<Carcass> left = level.getEntitiesOfClass(Carcass.class, eaters.getFirst().getBoundingBox().inflate(20));
            check(left.size() == 3, "3 deaths left " + left.size() + " carcasses");
            left.getLast().igniteForSeconds(8);
        });
        camera(world, 7, 3);
        context.waitTicks(25);
        shot(context, "infection_6_carcass");
        context.waitTicks(40);
        onLevel(world, level -> check(count(level, Carcass.class) <= 2, "burning a carcass does nothing"));
        check(until(context, world, 700, level -> count(level, Carcass.class) == 0), "carcasses are not eaten");
        onLevel(world, level -> check(eaters.getFirst().getAttachedOrElse(ModAttachments.BIOMASS, 0) == 10,
                "two carcasses gave " + eaters.getFirst().getAttached(ModAttachments.BIOMASS) + " biomass"));
    }

    private static void saving(TestSingleplayerContext world) {
        onLevel(world, level -> {
            Mob pig = Infection.turn(spawn(level, EntityTypes.PIG, 6, 6, 0), 1);
            Carcass.leave(level, pig, level.damageSources().generic(), List.of(ItemStack.EMPTY, new ItemStack(Items.BONE)));
            ProblemReporter.Collector problems = new ProblemReporter.Collector();
            level.getEntitiesOfClass(Carcass.class, pig.getBoundingBox().inflate(1)).getFirst().saveWithoutId(TagValueOutput.createWithContext(problems, level.registryAccess()));
            check(problems.isEmpty(), "a carcass cannot be saved: " + problems.getReport());
            clear(level);
            Mob before = Infection.turn(spawn(level, EntityTypes.GOAT, 0, 0, 0), 3);
            before.setHealth(17);
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            before.saveWithoutId(output);
            before.discard();
            Mob after = EntityTypes.GOAT.create(level, EntitySpawnReason.LOAD);
            after.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
            level.addFreshEntity(after);
            check(Infection.stage(after) == 3 && after.getHealth() == 17 && after.getMaxHealth() == before.getMaxHealth(),
                    "a saved goat came back as stage " + Infection.stage(after) + " with " + after.getHealth() + "/" + after.getMaxHealth());
            check(after.getGoalSelector().getAvailableGoals().size() == before.getGoalSelector().getAvailableGoals().size(), "a saved goat forgot how to hunt");
        });
    }

    private static void commands(TestSingleplayerContext world) {
        Mob[] sheep = new Mob[1];
        onLevel(world, level -> {
            clear(level);
            sheep[0] = spawn(level, EntityTypes.SHEEP, 0, 0, 0);
        });
        record Step(String command, java.util.function.Predicate<Mob> result) {
        }
        for (Step step : List.of(new Step("infect @e[type=sheep]", Infection::isTurning), new Step("cure @e[type=sheep]", m -> !Infection.isTurning(m)),
                new Step("turn @e[type=sheep] 3", m -> Infection.stage(m) == 3), new Step("evolve @e[type=sheep]", Infection::isCocoon))) {
            world.getServer().runCommand("hollowstar " + step.command);
            onLevel(world, level -> check(step.result.test(sheep[0]), "/hollowstar " + step.command + " does nothing"));
        }
    }

    /** Mobs that become another mob keep their infection. */
    private static void changing(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            clear(level);
            var slime = spawn(level, EntityTypes.SLIME, 0, 0, 0);
            slime.setSize(4, true);
            Infection.turn(slime, 2);
            slime.hurtServer(level, level.damageSources().generic(), 1000);
            Mob villager = Infection.turn(spawn(level, EntityTypes.VILLAGER, 6, 0, 0), 3);
            villager.thunderHit(level, EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.COMMAND));
            Mob pig = spawn(level, EntityTypes.PIG, -6, 0, 0);
            Infection.infect(pig);
            pig.thunderHit(level, EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.COMMAND));
        });
        context.waitTicks(30);
        onLevel(world, level -> {
            List<Mob> pieces = all(level, Mob.class).stream().filter(m -> m.getType() == EntityTypes.SLIME && m.isAlive()).toList();
            check(!pieces.isEmpty() && pieces.stream().allMatch(m -> Infection.stage(m) == 2), "the pieces of a taken slime are free: " + pieces);
            check(all(level, Mob.class).stream().anyMatch(m -> m.getType() == EntityTypes.WITCH && Infection.stage(m) == 3), "a taken villager became a free witch");
            check(all(level, Mob.class).stream().anyMatch(m -> m.getType() == EntityTypes.ZOMBIFIED_PIGLIN && (Infection.isTurning(m) || Infection.isParasite(m))), "a sick pig was cured by lightning");
        });
    }

    /** Stage 2 stays outside a wooden wall, stage 3 comes through it, and only stage 4 comes through stone. */
    private static void walls(ClientGameTestContext context, TestSingleplayerContext world) {
        record Case(EntityType<? extends Mob> type, int stage, Block wall, boolean through) {
        }
        for (Case c : List.of(new Case(EntityTypes.ZOMBIE, 2, Blocks.OAK_PLANKS, false), new Case(EntityTypes.ZOMBIE, 3, Blocks.OAK_PLANKS, true),
                new Case(EntityTypes.SHEEP, 3, Blocks.STONE_BRICKS, false), new Case(EntityTypes.SHEEP, 4, Blocks.STONE_BRICKS, true))) {
            Mob[] hunter = new Mob[1];
            onLevel(world, level -> {
                clear(level);
                box(level, 0, 0, 2, 4, c.wall.defaultBlockState(), Blocks.AIR.defaultBlockState());
                Mob prey = spawn(level, EntityTypes.VILLAGER, 0, 0, 0);
                sturdy(prey);
                hunter[0] = Infection.turn(spawn(level, c.type, -5, 0, -90), c.stage);
                hunter[0].setTarget(prey);
            });
            int[] whole = new int[1];
            onLevel(world, level -> whole[0] = blocks(level, c.wall));
            for (int i = 0; i < 12; i++) { // it cannot see the prey through the wall, so remind it
                context.waitTicks(20);
                onLevel(world, level -> {
                    if (hunter[0].getTarget() == null) {
                        hunter[0].setTarget(first(level, net.minecraft.world.entity.npc.villager.Villager.class));
                    }
                });
            }
            onLevel(world, level -> {
                int broken = whole[0] - blocks(level, c.wall);
                System.out.println("[infection] stage " + c.stage + " broke " + broken + " x " + c.wall);
                check(broken > 0 == c.through, "stage " + c.stage + " broke " + broken + " blocks of " + c.wall);
                box(level, 0, 0, 2, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState());
            });
        }
    }

    // ------------------------------------------------------------ everything else in the game

    static List<EntityType<? extends Mob>> hosts(ServerLevel level) {
        List<EntityType<? extends Mob>> out = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft") && type.create(level, EntitySpawnReason.COMMAND) instanceof Mob) {
                out.add(cast(type));
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    static EntityType<? extends Mob> cast(EntityType<?> type) {
        return (EntityType<? extends Mob>) type;
    }

    private record Trial(EntityType<? extends Mob> type, Mob mob, Mob prey, float healthy) {
    }

    /** One pen per mob with something to kill in it. */
    private static void everyMob(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("time set 18000"); // the undead burn by day
        List<Trial> trials = new ArrayList<>();
        onLevel(world, level -> {
            clear(level);
            List<EntityType<? extends Mob>> hosts = hosts(level);
            System.out.println("[infection] " + hosts.size() + " mobs in the game");
            String some = System.getenv("SHOWCASE_MOBS"); // such as vex,giant
            if (some != null) {
                List<EntityType<? extends Mob>> every = List.copyOf(hosts);
                hosts.clear();
                for (String name : some.split(",")) { // the same one several times to see how often it fails
                    every.stream().filter(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().equals(name)).forEach(hosts::add);
                }
            }
            int n = 0;
            for (EntityType<? extends Mob> type : hosts) {
                if (type == EntityTypes.ENDER_DRAGON || type == EntityTypes.WITHER) {
                    Mob boss = spawn(level, type, 0, 0, 0);
                    check(!Infection.canTake(boss), "larvae can take " + type);
                    float before = boss.getMaxHealth();
                    boss = Infection.turn(boss, 4);
                    check(Infection.stage(boss) == 4 && boss.getMaxHealth() == Math.min(1024, before * 6), type + " cannot be turned by command");
                    boss.discard();
                    continue;
                }
                int x = (n % 10 - 5) * (PEN + 1);
                int z = (n / 10 - 4) * (PEN + 1);
                n++;
                Mob mob = type.create(level, EntitySpawnReason.COMMAND);
                boolean wet = net.anas.hollowstar.infection.Locomotion.swims(mob) || mob.is(net.minecraft.tags.EntityTypeTags.AQUATIC);
                box(level, x, z, PEN / 2, height(mob), Blocks.BARRIER.defaultBlockState(), wet ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                EntityType<? extends Mob> food = wet ? EntityTypes.DROWNED : EntityTypes.VILLAGER;
                Mob prey = spawn(level, food, x + 2.6, z + 2.6, 0);
                prey.setNoAi(true);
                sturdy(prey);
                mob = spawn(level, type, x - 1.2, z - 1.2, 0);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
                check(Infection.canTake(mob), type + " cannot be infected");
                float healthy = mob.getMaxHealth();
                Infection.infect(mob);
                forward(mob, ModAttachments.TURNS_AT, 2);
                trials.add(new Trial(type, mob, prey, healthy));
            }
        });
        camera(world, 0, 30);
        // prey that is infected by a hit turns after a while and is healthy again, so what counts is the worst it ever looked
        Map<Trial, Float> worst = new java.util.IdentityHashMap<>();
        Consumer<ServerLevel> look = level -> trials.forEach(t -> worst.merge(t, Math.max(0, 1024 - t.prey.getHealth()), Math::max));
        until(context, world, 400, level -> {
            look.accept(level);
            return false;
        });
        // a vex only charges now and then, and flies about in between
        System.out.println("[infection] after 20 seconds without a hit: " + trials.stream().filter(t -> worst.get(t) <= 0).map(t -> t.type.toShortString()).toList());
        until(context, world, 1000, level -> {
            look.accept(level);
            return worst.values().stream().allMatch(d -> d > 0);
        });
        Map<String, Float> damage = new LinkedHashMap<>();
        onLevel(world, level -> {
            for (Trial t : trials) {
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(t.type).getPath();
                if (some(name)) {
                    System.out.println("[infection] one " + name + " dealt " + worst.get(t));
                }
                damage.put(name, worst.get(t));
                List<Mob> now = level.getEntitiesOfClass(Mob.class, t.prey.getBoundingBox().inflate(PEN, 8, PEN), m -> m != t.prey && Math.abs(m.getX() - t.prey.getX() + 2.6) < PEN / 2.0 + .5 && Math.abs(m.getZ() - t.prey.getZ() + 2.6) < PEN / 2.0 + .5);
                if (now.stream().noneMatch(Infection::isParasite) && !Infection.isParasite(t.mob) && t.type != EntityTypes.CREEPER) { // creepers are gone by now
                    FAILURES.add(name + " did not turn, its pen holds " + now);
                }
            }
            damage.forEach((name, d) -> System.out.println("[infection] " + name + " dealt " + d));
            damage.entrySet().stream().filter(e -> e.getValue() <= 0).forEach(e -> FAILURES.add(e.getKey() + " never hurt its prey"));
            for (Trial t : trials) {
                if (t.mob.isAlive() && !t.mob.isRemoved()) {
                    float base = t.mob.getMaxHealth() / 1.5F;
                    Infection.setStage(t.mob, 4);
                    check(Math.abs(t.mob.getMaxHealth() - Math.min(1024, base * 6)) < 1, t.type + " has " + t.mob.getMaxHealth() + " health at stage 4 instead of " + base * 6);
                }
            }
        });
        context.waitTicks(60);
        onLevel(world, level -> {
            for (int n = 0; n < trials.size(); n++) {
                box(level, (n % 10 - 5) * (PEN + 1), (n / 10 - 4) * (PEN + 1), PEN / 2, 15, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState());
            }
            for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
            }
        });
        world.getServer().runCommand("time set 5000");
    }

    private static boolean some(String name) {
        String some = System.getenv("SHOWCASE_MOBS");
        return some != null && some.startsWith(name + "," + name);
    }

    private static int height(Mob mob) {
        return Math.max(7, (int) (mob.getBbHeight() * 1.2) + 2);
    }

    /** A row of hosts from the bite until they have turned, one picture for every part of it. */
    private static void turning(ClientGameTestContext context, TestSingleplayerContext world) {
        String[] rows = System.getenv().getOrDefault("SHOWCASE_MOBS", "cow,sheep,zombie,villager,spider,creeper;chicken,wolf,skeleton,enderman,bee,slime,horse").split(";");
        boolean film = "film".equals(System.getenv("SHOWCASE_SCENES")); // a picture of every tick, for tools/motion/story.py
        int[] moments = film ? java.util.stream.IntStream.range(6, 436).toArray() : new int[]{12, 72, 130, 172, 204, 220, 236, 266, 299, 329, 352, 372, 380, 390, 397, 404};
        for (int r = 0; r < rows.length; r++) {
            String[] names = rows[r].split(",");
            List<Mob> row = new ArrayList<>();
            double[] width = new double[1];
            onLevel(world, level -> {
                clear(level);
                List<Double> at = new ArrayList<>();
                for (String word : names) {
                    String name = word.replace("baby_", "");
                    @SuppressWarnings("unchecked") EntityType<? extends Mob> type = (EntityType<? extends Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
                    double step = Math.max(type.getWidth() * 1.3, type.getHeight() * 0.8) + 0.7; // they lie down
                    at.add(width[0] + step / 2);
                    width[0] += step;
                    row.add(type.create(level, EntitySpawnReason.COMMAND));
                    row.getLast().setBaby(!name.equals(word));
                }
                for (int i = 0; i < row.size(); i++) {
                    Mob mob = row.get(i);
                    mob.setNoAi(true);
                    mob.setPersistenceRequired();
                    mob.setItemSlot(EquipmentSlot.HEAD, mob.is(net.minecraft.tags.EntityTypeTags.BURN_IN_DAYLIGHT) ? new ItemStack(Items.STONE_BUTTON) : ItemStack.EMPTY);
                    place(mob, 0.5 + at.get(i) - width[0] / 2, 0.5, 30);
                    level.addFreshEntity(mob);
                    Infection.infect(mob);
                }
            });
            if (row.getFirst().is(net.minecraft.tags.EntityTypeTags.AQUATIC)) {
                world.getServer().runCommand("fill -7 %d -2 7 %d 3 water".formatted(row.getFirst().getBlockY(), row.getFirst().getBlockY() + 2));
            }
            double distance = width[0] * 0.5 + 3;
            camera(world, distance, distance * 0.3);
            long[] begin = new long[1];
            onLevel(world, level -> begin[0] = level.getGameTime() - Infection.turned(row.getFirst()));
            for (int moment : moments) {
                boolean there = until(context, world, begin, moment);
                if (film && !there) {
                    continue; // a picture can take longer than a tick
                }
                check(there, "the row has gone past " + moment);
                onLevel(world, level -> row.forEach(mob -> check(moment >= Infection.TURNING_TICKS || Infection.isTurning(mob) && Infection.isHelpless(mob) == Infection.turned(mob) >= Infection.FALLS,
                        mob + " is " + (Infection.isHelpless(mob) ? "" : "not ") + "helpless after " + Infection.turned(mob) + " ticks")));
                shot(context, film ? String.format("film_turn%d_%03d", r, moment - moments[0]) : String.format("turn_%d_%03d", r, moment));
            }
            onLevel(world, level -> check(all(level, Mob.class).size() == names.length && all(level, Mob.class).stream().allMatch(Infection::isParasite), "not all have turned: " + all(level, Mob.class)));
        }
    }

    /** The choice when a world is created, and what it changes. */
    private static void pace(ClientGameTestContext context) {
        context.runOnClient(mc -> net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> {
        }));
        context.waitForScreen(net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.class);
        context.waitTicks(5);
        List<Pace> seen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            seen.add(context.computeOnClient(mc -> ((net.minecraft.client.gui.screens.worldselection.CreateWorldScreen) mc.gui.screen()).getUiState().getGameRules().get(Outbreak.PACE)));
            context.waitTicks(2);
            shot(context, "pace_" + i);
            context.clickScreenButton("gamerule.hollowstar.difficulty");
        }
        check(seen.equals(List.of(Pace.MEDIUM, Pace.HARD, Pace.EASY, Pace.MEDIUM)), "the button goes through " + seen);
        context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
        NormalView.hard = false;
        Map<Pace, Double> strong = new java.util.EnumMap<>(Pace.class);
        try {
            for (Pace pace : Pace.values()) {
                try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.getGameRules().set(Outbreak.PACE, pace, null)).create()) {
                    world.getServer().runCommand("gamerule spawn_mobs false");
                    double[] first = new double[1];
                    Mob[] pig = new Mob[1];
                    onLevel(world, level -> {
                        first[0] = Meteors.clock(level).left() / 24000.0;
                        pig[0] = spawn(level, EntityTypes.PIG, 3, 0, 0);
                        pig[0].setPersistenceRequired();
                        pig[0].setNoAi(true);
                        Infection.infect(pig[0]);
                    });
                    double days = pace == Pace.EASY ? 7 : pace == Pace.MEDIUM ? 3 : 0.5;
                    check(first[0] > days - 0.01 && first[0] <= days + (pace == Pace.HARD ? 1 : 0.5), pace + ": the first star comes after " + first[0] + " days");
                    int nights = pace == Pace.EASY ? 6 : pace == Pace.MEDIUM ? 2 : 0;
                    for (int i = 0; i < nights; i++) {
                        context.waitTicks(3);
                        onLevel(world, level -> check(Infection.isTurning(pig[0]) && Infection.turned(pig[0]) == 0 && !Infection.isHelpless(pig[0]), pace + ": it changes too early"));
                        check(context.computeOnClient(mc -> net.anas.hollowstar.client.InfectedLook.of((LivingEntity) mc.level.getEntity(pig[0].getId()), 0) == null), pace + ": it looks ill too early");
                        world.getServer().runCommand("time add 1d");
                    }
                    context.waitTicks(25);
                    int[] turned = new int[1];
                    onLevel(world, level -> turned[0] = Infection.turned(pig[0]));
                    check(turned[0] >= 15 && turned[0] <= 60, pace + ": after " + nights + " nights it has been turning for " + turned[0] + " ticks");
                    onLevel(world, level -> forward(pig[0], ModAttachments.TURNS_AT, 2));
                    context.waitTicks(5);
                    onLevel(world, level -> check(!all(level, Parasite.class).isEmpty(), pace + ": it never turns"));
                    onLevel(world, level -> strong.put(pace, growing(level, pace)));
                    System.out.println("[infection] " + pace + ": first star after " + first[0] + " days, turning after " + nights + " nights for " + turned[0] + " ticks");
                }
            }
        } finally {
            NormalView.hard = true;
        }
        System.out.println("[infection] strong ones for every 100 in a pack: " + strong);
        check(strong.get(Pace.EASY) * 1.5 < strong.get(Pace.MEDIUM) && strong.get(Pace.MEDIUM) * 1.1 < strong.get(Pace.HARD), "strong ones in packs: " + strong);
    }

    /** The easier the world, the more it takes to become something stronger. Returns how many strong ones come with 100 of a pack. */
    private static double growing(ServerLevel level, Pace pace) {
        double times = pace == Pace.EASY ? 3 : pace == Pace.MEDIUM ? 1.5 : 1;
        Outbreak.set(level.getServer(), Phase.CATACLYSM);
        clear(level);
        int[] meals = {30, 80, 180};
        for (int stage = 1; stage <= 3; stage++) {
            Mob goat = Infection.turn(spawn(level, EntityTypes.GOAT, 0, 0, 0), stage);
            goat.setAttached(ModAttachments.BIOMASS, (int) (meals[stage - 1] * times) - 2);
            Infection.feed(goat, 1);
            check(!Infection.isCocoon(goat), pace + ": stage " + stage + " grows too early");
            Infection.feed(goat, 1);
            check(Infection.isCocoon(goat), pace + ": stage " + stage + " does not grow after " + goat.getAttached(ModAttachments.BIOMASS));
        }
        Mob full = Infection.turn(spawn(level, EntityTypes.ZOMBIE, 0, 0, 0), 4);
        full.setAttached(ModAttachments.BIOMASS, (int) (300 * times) - 1);
        check(Ascent.isHungry(full), pace + ": it is ready to melt too early");
        full.setAttached(ModAttachments.BIOMASS, (int) (300 * times));
        check(!Ascent.isHungry(full), pace + ": it is never ready to melt");
        clear(level);
        int[] came = new int[3];
        for (int i = 0; i < 6000; i++) {
            came[Ascent.outcome(level, full.position()) - Apex.FIRST]++;
        }
        check(Math.abs(came[1] / 6000.0 - 4 / 12.0 / times) < 0.03 && Math.abs(came[2] / 6000.0 - 1 / 12.0 / times) < 0.02, pace + ": three melt into " + java.util.Arrays.toString(came));
        int all = 0;
        int strong = 0;
        for (int i = 0; i < 60; i++) {
            for (Mob one : Hunts.send(level, level.players().getFirst(), Phase.CATACLYSM)) {
                all++;
                strong += one instanceof Brood || one instanceof Apex || Infection.stage(one) > Phase.CATACLYSM.firstStage() ? 1 : 0;
                one.discard();
            }
        }
        check(all > 200, pace + ": only " + all + " in 60 packs");
        return 100.0 * strong / Math.max(1, all);
    }

    /** A larva at the bottom of a tank finds a fish at the top of it, and another one that has nothing to do stays below. */
    private static void swimming(ClientGameTestContext context, TestSingleplayerContext world) {
        int deep = 7;
        Parasite[] larva = new Parasite[2];
        onLevel(world, level -> {
            clear(level);
            for (BlockPos pos : BlockPos.betweenClosed(-9, FLOOR + 1, -5, 9, FLOOR + deep + 1, 3)) {
                boolean wall = pos.getX() == -9 || pos.getX() == 9 || pos.getZ() == -5 || pos.getZ() == 3 || pos.getX() == 3;
                level.setBlock(pos, (wall ? Blocks.BARRIER : pos.getY() > FLOOR + deep ? Blocks.AIR : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            Mob fish = spawn(level, EntityTypes.COD, 0, -1, 0);
            fish.setNoAi(true);
            fish.setPos(0.5, FLOOR + deep - 0.5, -0.5);
            larva[0] = spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), -7, -1, -90);
            larva[1] = spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), 6, -1, -90);
        });
        camera(world, 11, 4);
        double highest = 0;
        double way = 0;
        net.minecraft.world.phys.Vec3[] at = {larva[1].position()};
        boolean taken = false;
        for (int i = 0; i < 100 && !(taken && i > 60); i++) {
            context.waitTicks(4);
            if (i % 6 == 0 && i < 72) {
                shot(context, String.format("swim_%02d", i / 6));
            }
            boolean[] now = new boolean[1];
            double[] moved = new double[2];
            onLevel(world, level -> {
                now[0] = all(level, Mob.class).stream().anyMatch(mob -> mob.getType() == EntityTypes.COD && Infection.isTurning(mob));
                moved[0] = larva[1].position().distanceTo(at[0]);
                moved[1] = larva[1].getY() - FLOOR;
                at[0] = larva[1].position();
            });
            taken |= now[0];
            way += moved[0];
            highest = Math.max(highest, moved[1]);
        }
        check(taken, "a larva does not reach a fish");
        check(larva[1].isAlive() && larva[1].getAirSupply() == larva[1].getMaxAirSupply(), "a larva drowns");
        System.out.printf(java.util.Locale.ROOT, "[infection] the idle larva swam %.1f blocks and got %.1f high%n", way, highest);
        onLevel(world, level -> {
            for (BlockPos pos : BlockPos.betweenClosed(-9, FLOOR + 1, -5, 9, FLOOR + deep + 1, 3)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
    }

    /** A taken strider hunts and strolls on lava, and what cannot dive goes on hunting where the water is deep. */
    private static void pools(ClientGameTestContext context, TestSingleplayerContext world) {
        List<EntityType<? extends Mob>> types = List.of(EntityTypes.STRIDER, EntityTypes.STRIDER, EntityTypes.STRIDER, EntityTypes.STRIDER, EntityTypes.STRIDER, EntityTypes.SHEEP);
        int[] stages = {1, 4, 1, 4, 0, 1};
        boolean[] hunts = {true, true, false, false, false, true};
        int count = stages.length;
        Mob[] mobs = new Mob[count];
        Mob[] prey = new Mob[count];
        onLevel(world, level -> {
            clear(level);
            for (int i = 0; i < count; i++) {
                int z = i * 6 - 18;
                BlockState inside = (types.get(i) == EntityTypes.STRIDER ? Blocks.LAVA : Blocks.WATER).defaultBlockState();
                for (BlockPos pos : BlockPos.betweenClosed(-11, FLOOR + 1, z - 3, 11, FLOOR + 9, z + 3)) {
                    boolean wall = Math.abs(pos.getX()) == 11 || Math.abs(pos.getZ() - z) == 3;
                    level.setBlock(pos, wall ? Blocks.BARRIER.defaultBlockState() : pos.getY() > FLOOR + 3 ? Blocks.AIR.defaultBlockState() : inside, Block.UPDATE_CLIENTS);
                }
                if (hunts[i]) {
                    prey[i] = spawn(level, types.get(i), 8, z, 90);
                    prey[i].setNoAi(true);
                    prey[i].setPos(8.5, FLOOR + 3.5, z + 0.5);
                    sturdy(prey[i]);
                }
                Mob one = spawn(level, types.get(i), -6, z, -90);
                one.setPos(-5.5, FLOOR + 3.5, z + 0.5);
                mobs[i] = stages[i] == 0 ? one : Infection.turn(one, stages[i]);
            }
        });
        world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 17) + " 21 180 42");
        double[] way = new double[count];
        int[] reached = new int[count];
        net.minecraft.world.phys.Vec3[] at = new net.minecraft.world.phys.Vec3[count];
        for (int t = 0; t < 700; t += 2) {
            int now = t;
            context.waitTicks(2);
            onLevel(world, level -> {
                for (int i = 0; i < count; i++) {
                    way[i] += at[i] == null ? 0 : mobs[i].position().subtract(at[i]).horizontalDistance();
                    at[i] = mobs[i].position();
                    mobs[i].setNoActionTime(0); // as if a player was near: a spectator does not count, and without one nothing strolls
                    if (reached[i] == 0 && prey[i] != null && prey[i].getHealth() < prey[i].getMaxHealth()) {
                        reached[i] = now + 2;
                    }
                }
            });
            if (t == 40 || t == 120) {
                shot(context, "pools_" + t);
            }
        }
        for (int i = 0; i < count; i++) {
            String who = BuiltInRegistries.ENTITY_TYPE.getKey(types.get(i)).getPath() + " of stage " + stages[i];
            System.out.printf(java.util.Locale.ROOT, "[infection] pool: %s went %.1f blocks, %s, height %.2f%n", who, way[i], hunts[i] ? "struck its prey after " + reached[i] + " ticks" : "had no prey", at[i].y - FLOOR);
            check(!hunts[i] || reached[i] > 0, who + " does not get to its prey in a pool");
            check(stages[i] == 0 || way[i] > 4, who + " stands still in a pool");
            check(types.get(i) != EntityTypes.STRIDER || at[i].y - FLOOR < 3.7, who + " hangs above the lava");
        }
        onLevel(world, level -> {
            clear(level);
            for (BlockPos pos : BlockPos.betweenClosed(-11, FLOOR + 1, -21, 11, FLOOR + 9, 15)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
    }

    /** A taken ender dragon goes for its prey again and again, first for people, and leaves chests alone. */
    private static void hunting(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos chest = new BlockPos(3, FLOOR + 1, 0);
        for (int stage : new int[]{1, 4}) {
            EnderDragon[] dragon = new EnderDragon[1];
            Mob[] prey = new Mob[1];
            onLevel(world, level -> {
                clear(level);
                for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                    level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                }
                level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
                prey[0] = spawn(level, EntityTypes.IRON_GOLEM, 0, 0, 90);
                prey[0].setNoAi(true); // nothing throws it off the island
                sturdy(prey[0]);
                dragon[0] = (EnderDragon) spawn(level, EntityTypes.ENDER_DRAGON, 30, 0, 90);
                dragon[0].setPos(30, FLOOR + 25, 0);
                Infection.turn(dragon[0], stage);
            });
            world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 12) + " 46 180 5");
            int[] n = new int[5]; // dives that hit, moves, balls of fire, ticks near the prey, pictures
            double[] far = new double[3]; // farthest, lowest, way
            far[1] = 1000;
            float[] health = {prey[0].getHealth()};
            boolean[] busy = new boolean[1];
            java.util.Set<Integer> balls = new java.util.HashSet<>();
            StringBuilder way = new StringBuilder();
            for (int t = 0; t < 900; t += 2) {
                int now = t;
                context.waitTicks(2);
                onLevel(world, level -> {
                    EnderDragon one = dragon[0];
                    prey[0].removeAttached(net.anas.hollowstar.infection.ModAttachments.TURNS_AT); // it stays what it is
                    boolean moves = net.anas.hollowstar.moves.Moves.isBusy(one);
                    n[1] += moves && !busy[0] ? 1 : 0;
                    busy[0] = moves;
                    boolean close = one.head.getBoundingBox().inflate(3).intersects(prey[0].getBoundingBox());
                    n[0] += close && prey[0].getHealth() < health[0] ? 1 : 0;
                    health[0] = prey[0].getHealth();
                    all(level, net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball.class).forEach(ball -> balls.add(ball.getId()));
                    double gap = one.position().distanceTo(prey[0].position());
                    n[3] += gap < 60 ? 2 : 0;
                    n[4] = gap < 13 ? Math.abs(n[4]) + 1 : -Math.abs(n[4]);
                    far[0] = Math.max(far[0], gap);
                    far[1] = Math.min(far[1], one.getY() - FLOOR);
                    if (now % 20 == 0) {
                        way.append(String.format(java.util.Locale.ROOT, " %.0f/%.0f%s", gap, one.getY() - FLOOR, one.getPhaseManager().getCurrentPhase().getPhase().toString().charAt(0)));
                    }
                });
                if (n[4] > 0 && n[4] < 7) {
                    shot(context, "dragon_" + stage + "_" + n[4]);
                }
            }
            int[] gone = new int[1];
            check(n[3] > 700, "the taken dragon of stage " + stage + " flies away from its prey");
            onLevel(world, level -> {
                gone[0] = (int) BlockPos.betweenClosedStream(-20, FLOOR, -20, 20, FLOOR, 20).filter(pos -> level.getBlockState(pos).isAir()).count();
                check(level.getBlockState(chest).is(Blocks.CHEST), "the taken dragon breaks a chest");
                check(gone[0] == 0, "the taken dragon digs up the ground");
            });
            System.out.printf(java.util.Locale.ROOT, "[infection] dragon of stage %d: %d hits, %d moves, %d fireballs, damage %.0f, %d of 900 ticks near its prey, farthest %.0f, lowest %.1f, %d blocks gone%n[infection] way%s%n",
                    stage, n[0], n[1], balls.size(), prey[0].getMaxHealth() - prey[0].getHealth(), n[3], far[0], far[1], gone[0], way);
            check(n[0] >= 3, "the taken dragon of stage " + stage + " does not go for its prey");
            check(stage == 1 || n[1] > 0, "the taken dragon does not use its move");
            onLevel(world, level -> player(level).setGameMode(GameType.SURVIVAL));
            world.getServer().runCommand("effect give @p resistance 30 4 true");
            check(until(context, world, 300, level -> dragon[0].getTarget() == player(level)), "the taken dragon does not go for people first");
            onLevel(world, level -> {
                player(level).setGameMode(GameType.SPECTATOR);
                prey[0].discard();
            });
            context.waitTicks(100);
            onLevel(world, level -> check(dragon[0].isAlive() && dragon[0].getTarget() == null, "the taken dragon hunts nobody"));
        }
        onLevel(world, level -> {
            clear(level);
            level.setBlock(chest, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
            }
        });
    }

    /** Whatever hunts something far away turns to what shows up beside it. */
    private static void nearer(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES));
        List<EntityType<? extends Mob>> types = new ArrayList<>();
        onLevel(world, level -> types.addAll(hosts(level)));
        types.addAll(ModEntities.PARASITES.values());
        types.addAll(ModEntities.BROODS.values());
        types.addAll(ModEntities.APEXES.values());
        types.remove(EntityTypes.ENDER_DRAGON); // it chooses after every dive
        types.remove(ModEntities.PARASITES.get(ParasiteKind.LARVA)); // it wants a host, not prey
        String some = System.getenv("SHOWCASE_MOBS");
        types.removeIf(type -> some != null && !List.of(some.split(",")).contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()));
        List<String> idle = new ArrayList<>();
        int turned = 0;
        for (int from = 0; from < types.size(); from += 9) {
            List<EntityType<? extends Mob>> row = types.subList(from, Math.min(types.size(), from + 9));
            Mob[] hunters = new Mob[row.size()];
            List<Mob> near = new ArrayList<>();
            onLevel(world, level -> {
                clear(level);
                BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20).forEach(pos -> level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS)); // a creeper was here
                for (int i = 0; i < row.size(); i++) {
                    pig(level, 14, i * 4 - 16);
                    Mob one = spawn(level, row.get(i), -12, i * 4 - 16, -90);
                    hunters[i] = Infection.isParasite(one) ? one : Infection.turn(one, 1);
                    sturdy(hunters[i]);
                }
            });
            context.waitTicks(30);
            LivingEntity[] before = new LivingEntity[row.size()];
            onLevel(world, level -> {
                for (int i = 0; i < hunters.length; i++) {
                    before[i] = prey(hunters[i]);
                    near.add(pig(level, hunters[i].getX() - 3.5 - hunters[i].getBbWidth() / 2, hunters[i].getZ() - 0.5));
                }
            });
            boolean[] did = new boolean[row.size()];
            int[] changes = new int[row.size()];
            LivingEntity[] last = before.clone();
            for (int t = 0; t < 60; t++) {
                context.waitTick();
                onLevel(world, level -> {
                    for (int i = 0; i < hunters.length; i++) {
                        LivingEntity now = prey(hunters[i]);
                        did[i] |= near.contains(now);
                        changes[i] += now != null && now != last[i] ? 1 : 0;
                        last[i] = now == null ? last[i] : now;
                    }
                });
            }
            for (int i = 0; i < hunters.length; i++) {
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(row.get(i)).getPath();
                if (before[i] == null) {
                    idle.add(name + (did[i] ? "+" : "-"));
                    continue;
                }
                turned += did[i] ? 1 : 0;
                check(did[i], name + " does not care about what is closer");
                check(changes[i] <= 3, name + " changes its mind " + changes[i] + " times in 3 seconds");
            }
        }
        System.out.println("[infection] nearer: " + turned + " of " + types.size() + " turned, had no prey before (+ found the near one): " + idle);
        Mob[] apex = new Mob[1];
        onLevel(world, level -> {
            clear(level);
            player(level).setGameMode(GameType.SURVIVAL);
        });
        world.getServer().runCommand("effect give @p resistance 30 4 true");
        world.getServer().runCommand("tp @p 14.5 " + (FLOOR + 1) + " 0.5");
        onLevel(world, level -> apex[0] = spawn(level, ModEntities.APEXES.values().iterator().next(), -8, 0, -90));
        check(until(context, world, 100, level -> apex[0].getTarget() == player(level)), "a large one does not hunt a player");
        onLevel(world, level -> pig(level, apex[0].getX() - 4, 0));
        context.waitTicks(25);
        onLevel(world, level -> {
            check(apex[0].getTarget() == player(level), "a large one leaves a player for a pig");
            player(level).setGameMode(GameType.SPECTATOR);
        });
    }

    private static Mob pig(ServerLevel level, double x, double z) {
        Mob pig = spawn(level, EntityTypes.PIG, x, z, 90);
        pig.setNoAi(true);
        sturdy(pig);
        return pig;
    }

    /** Those that think with a brain do not show their target. */
    private static LivingEntity prey(Mob hunter) {
        return hunter.getTarget() != null ? hunter.getTarget() : hunter.getGoalSelector().getAvailableGoals().stream().map(goal -> goal.getGoal())
                .filter(net.anas.hollowstar.entity.ai.HuntGoal.class::isInstance).map(goal -> ((net.anas.hollowstar.entity.ai.HuntGoal) goal).prey()).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    /** Villagers run from anything taken, and iron golems go for it, whatever it once was. */
    private static void village(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("time set 5000");
        for (EntityType<? extends Mob> type : List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.VILLAGER, EntityTypes.CREEPER, EntityTypes.SPIDER)) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            Mob[] mobs = new Mob[4];
            onLevel(world, level -> {
                clear(level);
                mobs[0] = Infection.turn(spawn(level, type, 0, 0, 0), 1);
                mobs[0].setNoAi(true);
                sturdy(mobs[0]);
                mobs[1] = spawn(level, EntityTypes.VILLAGER, 4, 0, 0);
                mobs[2] = spawn(level, EntityTypes.WANDERING_TRADER, 0, 4, 0);
            });
            boolean ran = until(context, world, 200, level -> mobs[1].distanceTo(mobs[0]) > 7 && mobs[2].distanceTo(mobs[0]) > 7);
            check(ran, "a villager is " + mobs[1].distanceTo(mobs[0]) + " and a trader " + mobs[2].distanceTo(mobs[0]) + " blocks away from a taken " + name);
            onLevel(world, level -> mobs[3] = spawn(level, EntityTypes.IRON_GOLEM, -12, 0, -90));
            check(until(context, world, 300, level -> mobs[0].getHealth() < 1000), "an iron golem leaves a taken " + name + " alone");
        }
        Mob[] mobs = new Mob[3];
        onLevel(world, level -> { // one that is too far away to see anything
            clear(level);
            mobs[0] = Infection.turn(spawn(level, EntityTypes.SHEEP, 14, 0, 90), 1);
            sturdy(mobs[0]);
            mobs[1] = spawn(level, EntityTypes.VILLAGER, 18, 0, 90);
            mobs[1].setNoAi(true);
            sturdy(mobs[1]);
            mobs[2] = spawn(level, EntityTypes.IRON_GOLEM, -14, 0, -90);
        });
        check(until(context, world, 300, level -> mobs[1].getHealth() < 1024), "a taken sheep does not attack a villager");
        check(until(context, world, 400, level -> mobs[0].getHealth() < 1000), "an iron golem 28 blocks away does not come to help");
    }

    /** What lies and walks on the ground, and what is born on it. */
    private static void ground(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos below = new BlockPos(0, FLOOR, 0);
        onLevel(world, level -> {
            clear(level);
            Outbreak.set(level.getServer(), Phase.QUIET);
            for (int x : new int[]{0, 8}) {
                Mob dead = spawn(level, EntityTypes.COW, x, 0, 0);
                (x == 0 ? Infection.turn(dead, 1) : dead).hurtServer(level, level.damageSources().generic(), 1000);
            }
            check(count(level, Carcass.class) == 2, "there are " + count(level, Carcass.class) + " bodies");
        });
        context.waitTicks(300);
        onLevel(world, level -> {
            check(Taint.stage(level, below) == Taint.WHOLE, "the ground below a taken body is at stage " + Taint.stage(level, below));
            check(Taint.stage(level, below.offset(8, 0, 0)) == 0, "a healthy body spoils the ground");
            clear(level);
            for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                Taint.set(level, pos, pos.getX() < 0 ? 1 : 0);
            }
            for (int i = 0; i < 40; i++) {
                Mob cow = spawn(level, EntityTypes.COW, i < 20 ? -10 : 10, i % 20 - 10, 0);
                cow.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            }
        });
        context.waitTicks(400);
        onLevel(world, level -> {
            long left = all(level, Cow.class).stream().filter(cow -> cow.getX() < 0 && Infection.canTake(cow)).count();
            long right = all(level, Cow.class).stream().filter(cow -> cow.getX() > 0 && Infection.canTake(cow)).count();
            System.out.println("[infection] after 20 seconds on ground of stage 1 " + left + " of 20 cows are healthy, beside it " + right);
            check(left <= 8 && right == 20, "of 20 cows " + left + " are healthy on taken ground and " + right + " beside it");
            clear(level);
        });
        world.getServer().runCommand("gamemode creative @p"); // nothing is born for somebody who only watches
        world.getServer().runCommand("setblock 60 " + FLOOR + " 0 stone");
        world.getServer().runCommand("tp @p 60.5 " + (FLOOR + 1) + " 0.5");
        for (Phase phase : List.of(Phase.INCUBATION, Phase.OUTBREAK)) {
            for (MobCategory category : List.of(MobCategory.MONSTER, MobCategory.CREATURE)) {
                int[] born = new int[3];
                world.getServer().runCommand("time set " + (category == MobCategory.MONSTER ? 18000 : 6000));
                context.waitTicks(5); // until the light has followed
                onLevel(world, level -> {
                    clear(level);
                    Outbreak.set(level.getServer(), phase);
                    for (int i = 0; i < 4000 && count(level, Mob.class) < 60; i++) {
                        NaturalSpawner.spawnCategoryForPosition(category, level, new BlockPos(level.getRandom().nextInt(30) - 15, FLOOR + 1, level.getRandom().nextInt(30) - 15));
                    }
                });
                context.waitTicks(3);
                onLevel(world, level -> all(level, Mob.class).forEach(mob -> born[mob.getX() > 0 ? 2 : Infection.isParasite(mob) ? 0 : 1]++));
                System.out.println("[infection] in phase " + phase + ", " + category + ": " + born[0] + " taken and " + born[1] + " healthy ones born on taken ground, " + born[2] + " beside it");
                check(born[0] + born[1] > 5, "nothing is born");
                check(phase == Phase.OUTBREAK ? born[1] == 0 : born[1] > 0, "in phase " + phase + " " + born[1] + " healthy ones are born on taken ground");
            }
        }
        onLevel(world, level -> {
            clear(level);
            Creep.clean(level, below, 40);
            player(level).setGameMode(GameType.SPECTATOR);
        });
    }

    /** Nothing that hunts on its feet or wings may be so fast that the eye loses it, but on land it has to run. A player who walks makes 4.3 blocks per second and one who sprints 5.6. */
    private static void speed(ClientGameTestContext context, TestSingleplayerContext world) {
        double fastest = 10.5; // only the larva, and the wither flies as it always did
        onLevel(world, level -> Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES));
        List<EntityType<? extends Mob>> types = new ArrayList<>();
        onLevel(world, level -> types.addAll(hosts(level)));
        types.addAll(ModEntities.PARASITES.values());
        types.addAll(ModEntities.BROODS.values());
        types.addAll(ModEntities.APEXES.values());
        types.remove(EntityTypes.ENDER_DRAGON); // its wings throw everybody beside it
        String some = System.getenv("SHOWCASE_MOBS");
        types.removeIf(type -> some != null && !List.of(some.split(",")).contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()));
        List<String> report = new ArrayList<>();
        for (int from = 0; from < types.size(); from += 9) {
            List<EntityType<? extends Mob>> row = types.subList(from, Math.min(types.size(), from + 9));
            Mob[] hunters = new Mob[row.size()];
            onLevel(world, level -> {
                clear(level);
                for (int i = 0; i < row.size(); i++) {
                    Mob prey = spawn(level, EntityTypes.PIG, 9, i * 4 - 16, 90);
                    prey.setNoAi(true);
                    sturdy(prey);
                    Mob one = spawn(level, row.get(i), -9, i * 4 - 16, -90);
                    hunters[i] = Infection.isParasite(one) ? one : Infection.turn(one, 4);
                    Infection.setStage(hunters[i], 4);
                }
            });
            double[] best = new double[row.size()];
            double[] acting = new double[row.size()];
            double[][] last = new double[row.size()][];
            int[] acted = new int[row.size()];
            StringBuilder[] fast = new StringBuilder[row.size()];
            for (int t = 0; t < 90; t++) {
                context.waitTick();
                onLevel(world, level -> {
                    for (int i = 0; i < hunters.length; i++) {
                        Mob one = hunters[i];
                        double way = last[i] == null || !one.isAlive() ? 0 : 20 * Math.hypot(one.getX() - last[i][0], one.getZ() - last[i][1]) / Math.max(1, one.tickCount - last[i][2]);
                        double[] before = last[i] == null ? new double[]{0, 0, 0, 0, 0} : last[i];
                        double steady = Math.min(way, Math.min(before[3], before[4])); // a leap or a blink is not running
                        if (Moves.isBusy(one) || one.hurtTime > 0) {
                            acted[i] = one.tickCount;
                        }
                        if (acted[i] > 0 && one.tickCount - acted[i] < 10) { // a charge takes a moment to run out
                            acting[i] = Math.max(acting[i], steady);
                        } else {
                            best[i] = Math.max(best[i], steady);
                        }
                        if (way > fastest) {
                            fast[i] = (fast[i] == null ? new StringBuilder() : fast[i]).append(String.format(java.util.Locale.ROOT, " %d:%.0f%s%s%s(%.1f %.1f %.1f)", one.tickCount, way, Moves.isBusy(one) ? "m" : "", one.hurtTime > 0 ? "h" : "", one.onGround() ? "" : "a", one.getX(), one.getY(), one.getZ()));
                        }
                        last[i] = new double[]{one.getX(), one.getZ(), one.tickCount, way, before[3]};
                    }
                });
            }
            for (int i = 0; i < hunters.length; i++) {
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(row.get(i)).getPath();
                report.add(String.format(java.util.Locale.ROOT, "%05.1f %s (moves %.1f)", best[i], name, acting[i]));
                check(acting[i] <= 20, String.format(java.util.Locale.ROOT, "%s moves %.1f blocks per second", name, acting[i]));
                check(row.get(i) != ModEntities.PARASITES.get(ParasiteKind.LARVA) || best[i] > 8, "a larva is slow");
                check(!RUNNERS.contains(name) || best[i] > 4.6 && best[i] < 6, String.format(java.util.Locale.ROOT, "%s runs %.1f blocks per second", name, best[i]));
                check(best[i] <= fastest, String.format(java.util.Locale.ROOT, "%s runs %.1f blocks per second:%s", name, best[i], fast[i]));
            }
        }
        report.sort(java.util.Comparator.reverseOrder());
        System.out.println("[infection] speeds: " + String.join(", ", report));
    }

    /** Waits for this many ticks since the beginning. False if they have passed already. */
    private static boolean until(ClientGameTestContext context, TestSingleplayerContext world, long[] begin, int moment) {
        int[] left = new int[1];
        onLevel(world, level -> left[0] = (int) (begin[0] + moment - level.getGameTime()));
        if (left[0] > 0) {
            context.waitTicks(left[0]);
        }
        return left[0] >= 0;
    }

    /** Healthy, turning and stages 1 to 4 of every mob, side by side. */
    private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
        List<EntityType<? extends Mob>> hosts = new ArrayList<>();
        onLevel(world, level -> hosts.addAll(hosts(level)));
        hosts.add(ModEntities.RISEN_PLAYER);
        world.getServer().runCommand("time set 5000");
        String some = System.getenv("SHOWCASE_MOBS");
        for (EntityType<? extends Mob> type : hosts) {
            if (ParasiteKind.of(type) != null || some != null && !List.of(some.split(",")).contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath())) {
                continue;
            }
            if (type == EntityTypes.ENDER_DRAGON) {
                dragons(context, world);
                continue;
            }
            int first = type == ModEntities.RISEN_PLAYER ? 1 : -1;
            float[] size = new float[1];
            float[] reach = new float[5];
            context.runOnClient(mc -> {
                for (int stage = 1; stage <= 4; stage++) {
                    Sculpt sculpt = Sculpt.of(type, stage);
                    check(sculpt != null, type + " has no look of its own for stage " + stage);
                    reach[stage] = sculpt == null ? 0 : sculpt.reach;
                }
            });
            onLevel(world, level -> {
                clear(level);
                double x = 0;
                List<Mob> row = new ArrayList<>();
                List<Double> at = new ArrayList<>();
                for (int stage = first; stage <= 4; stage++) {
                    Mob mob = type.create(level, EntitySpawnReason.COMMAND);
                    double step = Math.max(reach[Math.max(0, stage)] * 1.15, Math.max(mob.getBbWidth() * 1.5, mob.getBbHeight() * 0.8)) + 0.3; // they get wide
                    x += step / 2;
                    row.add(mob);
                    at.add(x);
                    x += step / 2;
                }
                for (int i = 0; i < row.size(); i++) {
                    Mob mob = row.get(i);
                    mob.setNoAi(true);
                    mob.setPersistenceRequired();
                    ItemStack shade = mob.is(net.minecraft.tags.EntityTypeTags.BURN_IN_DAYLIGHT) ? new ItemStack(Items.STONE_BUTTON) : ItemStack.EMPTY;
                    mob.setItemSlot(EquipmentSlot.HEAD, shade);
                    mob.setItemSlot(EquipmentSlot.BODY, shade);
                    place(mob, 0.5 + at.get(i) - x / 2, 0.5, 25);
                    level.addFreshEntity(mob);
                    int stage = i + first;
                    if (stage == 0) {
                        Infection.infect(mob);
                        forward(mob, ModAttachments.TURNS_AT, 70);
                    } else if (mob instanceof RisenPlayer risen) {
                        Infection.setStage(risen, stage);
                        risen.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                    } else if (stage > 0) {
                        Infection.turn(mob, stage);
                    }
                }
                size[0] = (float) Math.max(x, reach[4] * 2.6);
            });
            double distance = size[0] * 0.52 + 2.5; // the normal view, with the surroundings in it
            camera(world, distance, distance * 0.28);
            context.waitTicks(9);
            shot(context, "look_" + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
        }
        onLevel(world, level -> {
            clear(level);
            for (int i = 0; i < 40; i++) {
                Mob mob = spawn(level, List.of(EntityTypes.SHEEP, EntityTypes.CREEPER, EntityTypes.WOLF, EntityTypes.SKELETON).get(i % 4), (i % 8 - 3.5) * 2.5, -i / 8 * 3.5 - 2, 0);
                mob.setNoAi(true);
                Infection.turn(mob, 4);
            }
        });
        context.runOnClient(mc -> {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
        });
        camera(world, 12, 4);
        context.waitTicks(60);
        context.runOnClient(mc -> System.out.println("[infection] 40 x taken mobs of stage 4: " + mc.getFps() + " fps"));
        shot(context, "infection_horde");
    }

    private static final String[][] GROUPS = {
            {"warden", "creeper", "villager", "iron_golem", "enderman"}, {"sheep", "chicken", "wolf", "horse", "goat"},
            {"skeleton", "stray", "bogged", "parched", "wither_skeleton"}, {"husk", "drowned", "zombie_villager", "zombified_piglin"},
            {"piglin", "piglin_brute", "hoglin", "zoglin", "strider"}, {"evoker", "vindicator", "pillager", "illusioner", "witch"},
            {"cat", "fox", "ocelot", "rabbit", "armadillo"}, {"bat", "bee", "parrot", "allay", "vex"},
            {"axolotl", "frog", "turtle", "squid", "glow_squid"}, {"cod", "salmon", "tropical_fish", "pufferfish", "tadpole"},
            {"dolphin", "guardian", "nautilus", "zombie_nautilus", "phantom"}, {"donkey", "mule", "skeleton_horse", "zombie_horse", "camel", "camel_husk"},
            {"llama", "trader_llama", "mooshroom", "panda", "polar_bear"}, {"ravager", "sniffer", "wandering_trader", "snow_golem", "copper_golem"},
            {"slime", "magma_cube", "sulfur_cube", "shulker", "blaze", "breeze"}, {"cave_spider", "silverfish", "endermite", "creaking"},
            {"elder_guardian", "wither"}, {"ghast", "happy_ghast"}, {"risen_player", "risen_player", "risen_player", "risen_player"}};

    /** Stage 4 of five mobs at a time, as a player would meet them; the last picture is a risen player on its way from stage 1 to 4. */
    private static void groups(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int n = 0; n < GROUPS.length; n++) {
            String[] names = GROUPS[n];
            boolean player = names[0].equals("risen_player");
            List<EntityType<? extends Mob>> types = new ArrayList<>();
            for (String name : names) {
                types.add(cast(player ? ModEntities.RISEN_PLAYER : BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(name))));
            }
            float[] reach = new float[names.length];
            context.runOnClient(mc -> {
                for (int i = 0; i < reach.length; i++) {
                    reach[i] = Sculpt.of(types.get(i), player ? i + 1 : 4).reach;
                }
            });
            float width = 0;
            float tallest = 0;
            for (float r : reach) {
                width += r * 1.2F;
                tallest = Math.max(tallest, r);
            }
            float all = width;
            onLevel(world, level -> {
                clear(level);
                for (BlockPos pos : BlockPos.betweenClosed(-36, FLOOR, -24, 36, FLOOR + 1, 36)) { // wide enough for the largest, and without the snow golem's tracks
                    level.setBlock(pos, pos.getY() == FLOOR ? GROUND : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                double x = -all / 2;
                for (int i = 0; i < reach.length; i++) {
                    Mob mob = types.get(i).create(level, EntitySpawnReason.COMMAND);
                    mob.setNoAi(true);
                    mob.setPersistenceRequired();
                    if (mob.is(net.minecraft.tags.EntityTypeTags.BURN_IN_DAYLIGHT)) {
                        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
                        mob.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.STONE_BUTTON));
                    }
                    x += reach[i] * 0.6;
                    place(mob, 0.5 + x, 0.5, (float) (x / all * 40) + 12);
                    x += reach[i] * 0.6;
                    level.addFreshEntity(mob);
                    if (player) {
                        Infection.setStage(mob, i + 1);
                        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                    } else {
                        Infection.turn(mob, 4);
                    }
                }
            });
            double distance = Math.max(all * 0.4, tallest * 0.95) + 2;
            world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 1 + tallest * 0.2) + " " + (0.5 + distance) + " 180 "
                    + Math.toDegrees(Math.atan2(1.62 - tallest * 0.2, distance)));
            context.waitTicks(12);
            shot(context, String.format(java.util.Locale.ROOT, "group_%02d_%s", n + 1, names[0]));
        }
    }

    /** They do not fit in one picture. */
    private static void dragons(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int[] stages : new int[][]{{0, 1, 2}, {3, 4}}) {
            onLevel(world, level -> {
                clear(level);
                for (int i = 0; i < stages.length; i++) {
                    Mob dragon = spawn(level, EntityTypes.ENDER_DRAGON, (i - (stages.length - 1) / 2.0) * 21, -4, 205);
                    dragon.setNoAi(true);
                    dragon.setPos(dragon.getX(), FLOOR + 6, dragon.getZ());
                    if (stages[i] > 0) {
                        Infection.turn(dragon, stages[i]);
                    }
                }
            });
            double distance = stages.length * 7 + 3;
            camera(world, distance, distance * 0.35);
            context.waitTicks(12);
            context.runOnClient(mc -> mc.level.entitiesForRendering().forEach(entity -> {
                for (int i = 0; i < 64 && entity instanceof EnderDragon dragon; i++) {
                    dragon.flightHistory.record(dragon.getY(), 205); // without a mind it does not note where it looks
                }
            }));
            context.waitTicks(2);
            shot(context, "look_ender_dragon_" + stages[stages.length - 1]);
        }
    }

    // ------------------------------------------------------------ helpers

    static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            System.out.println("[infection] PROBLEM: " + problem);
        }
    }

    static void forward(Entity entity, net.fabricmc.fabric.api.attachment.v1.AttachmentType<Long> what, int left) {
        entity.setAttached(what, entity.level().getGameTime() + left);
    }

    static boolean until(ClientGameTestContext context, TestSingleplayerContext world, int ticks, Function<ServerLevel, Boolean> done) {
        for (int i = 0; i < ticks; i += 5) {
            boolean[] ok = new boolean[1];
            onLevel(world, level -> ok[0] = done.apply(level));
            if (ok[0]) {
                return true;
            }
            context.waitTicks(5);
        }
        return false;
    }

    static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    static <T extends Entity> List<T> all(ServerLevel level, Class<T> type) {
        List<T> out = new ArrayList<>();
        level.getAllEntities().forEach(e -> {
            if (type.isInstance(e) && !(e instanceof ServerPlayer)) {
                out.add(type.cast(e));
            }
        });
        return out;
    }

    static <T extends Entity> T first(ServerLevel level, Class<T> type) {
        return all(level, type).getFirst();
    }

    static int count(ServerLevel level, Class<? extends Entity> type) {
        return all(level, type).size();
    }

    static void sturdy(LivingEntity mob) {
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        mob.setHealth(1024);
    }

    private static int blocks(ServerLevel level, Block block) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-6, FLOOR + 1, -6, 6, FLOOR + 8, 6)) {
            n += level.getBlockState(pos).is(block) ? 1 : 0;
        }
        return n;
    }

    /** Four walls and a lid around (x, z). */
    static void box(ServerLevel level, int x, int z, int r, int height, BlockState wall, BlockState inside) {
        for (BlockPos pos : BlockPos.betweenClosed(x - r, FLOOR, z - r, x + r, FLOOR + height, z + r)) {
            boolean edge = Math.abs(pos.getX() - x) == r || Math.abs(pos.getZ() - z) == r || pos.getY() == FLOOR + height;
            level.setBlock(pos, pos.getY() == FLOOR ? GROUND : edge ? wall : inside, Block.UPDATE_CLIENTS);
        }
    }

    static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, double x, double z, float turn) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.setPersistenceRequired();
        place(mob, 0.5 + x, 0.5 + z, turn);
        level.addFreshEntity(mob);
        return mob;
    }

    static void place(Mob mob, double x, double z, float turn) {
        mob.snapTo(x, FLOOR + 1, z, turn, 0);
        mob.setYBodyRot(turn);
        mob.setYHeadRot(turn);
    }

    static void camera(TestSingleplayerContext world, double distance, double height) {
        world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 1 + height - 1.62) + " " + (0.5 + distance) + " 180 "
                + Math.toDegrees(Math.atan2(height - Math.min(1, distance * 0.12), Math.max(distance, 0.01))));
    }

    static void clear(ServerLevel level) {
        all(level, Entity.class).forEach(Entity::discard);
    }

    static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(server.overworld()));
    }

    static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
