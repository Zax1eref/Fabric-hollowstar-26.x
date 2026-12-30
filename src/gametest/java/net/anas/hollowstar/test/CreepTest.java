package net.anas.hollowstar.test;

import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.fire.FlamethrowerItem;
import net.anas.hollowstar.fire.Inferno;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.taint.Creep;
import net.anas.hollowstar.taint.Taint;
import net.anas.hollowstar.taint.TaintMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/** How the infection creeps from block to block, what it comes from, what stops it and what it costs. */
public class CreepTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("creep")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("creep-rules")) {
            rules(context);
        }
        if (only == null || only.equals("creep-fire")) {
            fire(context);
        }
        if (only == null || only.equals("creep-life")) {
            life(context);
        }
        if (only == null || only.equals("creep-over")) {
            over(context);
        }
        if (only == null || only.equals("creep-load")) {
            load(context);
        }
        if ("creep-film".equals(only)) {
            film(context);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static void calm(TestSingleplayerContext world) {
        for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                "gamerule random_tick_speed 0", "difficulty hard", "time set 6000", "kill @e[type=!player]")) {
            world.getServer().runCommand(command);
        }
        onLevel(world, level -> {
            player(level).setGameMode(GameType.CREATIVE);
            player(level).getAbilities().flying = true;
            player(level).onUpdateAbilities();
        });
    }

    // ------------------------------------------------------------ how it creeps, and fire

    private static void rules(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] at = new BlockPos[1];
            onLevel(world, level -> {
                at[0] = player(level).blockPosition().atY(FLAT);
                Outbreak.set(level.getServer(), Phase.DOOMSDAY);
                check(Creep.soak(level, List.of(at[0]), 60) == 60, "it does not take hold in grass");
                check(taken(level, at[0], 20) == 60, "60 blocks were taken, and there are " + taken(level, at[0], 20));
            });
            BlockPos home = at[0];

            // nothing moves without speed, in peace, or before the first phase
            for (String still : List.of("gamerule hollowstar:block_infection_speed 0", "difficulty peaceful", "gamerule mob_griefing false", "hollowstar phase set 0")) {
                world.getServer().runCommand("gamerule hollowstar:block_infection_speed 1000");
                world.getServer().runCommand(still);
                int[] before = new int[1];
                onLevel(world, level -> before[0] = taken(level, home, 30));
                context.waitTicks(150);
                onLevel(world, level -> check(taken(level, home, 30) == before[0], "after /" + still + " it went from " + before[0] + " to " + taken(level, home, 30)));
                world.getServer().runCommand("difficulty hard");
                world.getServer().runCommand("gamerule mob_griefing true");
                onLevel(world, level -> Outbreak.set(level.getServer(), Phase.DOOMSDAY));
            }

            // how fast it is
            for (int number : new int[]{10, 5}) {
                double[] was = new double[2];
                world.getServer().runCommand("gamerule hollowstar:block_infection_speed " + (number == 10 ? 1000 : 4000));
                onLevel(world, level -> {
                    Creep.clean(level, home, 60);
                    Outbreak.set(level.getServer(), Phase.of(number));
                    Creep.soak(level, List.of(home), 250);
                });
                context.waitTicks(200);
                onLevel(world, level -> {
                    was[0] = radius(level, home);
                    was[1] = level.getGameTime();
                });
                context.waitTicks(400);
                onLevel(world, level -> {
                    double days = (level.getGameTime() - was[1]) / 24000 * (number == 10 ? 10 : 40);
                    double pace = (radius(level, home) - was[0]) / days;
                    double wanted = number == 10 ? 100 : 22;
                    say(String.format(Locale.ROOT, "phase %d: from %.1f to %.1f in %.0f ticks, which is %.1f blocks a day (wanted %.0f)", number, was[0], radius(level, home), level.getGameTime() - was[1], pace, wanted));
                    check(pace > wanted * 0.6 && pace < wanted * 1.6, "in phase " + number + " it goes " + pace + " blocks a day instead of " + wanted);
                    int[] stages = stages(level, home, 60);
                    say("stages " + stages[1] + ", " + stages[2] + ", " + stages[3] + ", awake " + Creep.awake(level));
                    check(stages[3] > stages[1] && stages[1] > 10, "the stages are " + stages[1] + ", " + stages[2] + ", " + stages[3]);
                    check(Creep.awake(level) < (stages[1] + stages[2] + stages[3]) * 0.75, Creep.awake(level) + " blocks are still awake");
                });
            }
            onLevel(world, level -> {
                stand(level, Vec3.atBottomCenterOf(home).add(0, 12, 34), Vec3.atBottomCenterOf(home));
            });
            settle(context, world);
            shot(context, "creep_flat");

            // a block that is broken is gone, a new one is healthy, and then it is taken as well
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 0");
            onLevel(world, level -> {
                BlockPos ground = home.below();
                check(Taint.stage(level, ground) == 3, "the middle is only at stage " + Taint.stage(level, ground));
                level.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState());
                check(Taint.stage(level, ground) == 0, "air is taken");
                level.setBlockAndUpdate(ground, Blocks.OAK_PLANKS.defaultBlockState());
                check(Taint.stage(level, ground) == 0, "a new block is taken at once");
                level.setBlockAndUpdate(home, Blocks.OAK_PLANKS.defaultBlockState());
                level.setBlockAndUpdate(home.above(), Blocks.GLASS.defaultBlockState());
                BlockPos dirt = home.offset(3, -1, 0);
                check(Taint.stage(level, dirt) > 0, "the ground beside it is healthy");
                level.setBlockAndUpdate(dirt, Blocks.DIRT.defaultBlockState());
                check(Taint.stage(level, dirt) > 0, "grass that turns to dirt gets well");
            });
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 4000");
            check(until(context, world, 600, level -> Taint.stage(level, home.below()) > 0 && Taint.stage(level, home) > 0 && Taint.stage(level, home.above()) > 0), "it does not climb on what is built on it");

        }
    }

    // ------------------------------------------------------------ fire, and those who walk on it

    private static void fire(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] at = new BlockPos[1];
            onLevel(world, level -> at[0] = player(level).blockPosition().atY(FLAT));
            BlockPos home = at[0];

            // it stays away from fire
            BlockPos hut = home.offset(-70, 0, 0);
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                player(level).connection.teleport(hut.getX(), hut.getY() + 14, hut.getZ() + 20, 180, 35);
            });
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 6000");
            context.waitTicks(60);
            onLevel(world, level -> {
                for (int x = -6; x <= 6; x += 4) {
                    for (int z = -6; z <= 6; z += 4) {
                        if (Math.abs(x) == 6 || Math.abs(z) == 6) {
                            level.setBlockAndUpdate(hut.offset(x, 0, z), Blocks.CAMPFIRE.defaultBlockState());
                        }
                    }
                }
                Creep.soak(level, List.of(hut.offset(13, 0, 0)), 100);
            });
            context.waitTicks(700);
            onLevel(world, level -> {
                int inside = 0;
                int near = 0;
                int outside = 0;
                for (BlockPos pos : BlockPos.betweenClosed(hut.offset(-16, -2, -16), hut.offset(16, 1, 16))) {
                    if (Taint.stage(level, pos) > 0) {
                        int far = Math.max(Math.abs(pos.getX() - hut.getX()), Math.abs(pos.getZ() - hut.getZ()));
                        inside += far <= 5 ? 1 : 0;
                        near += far > 5 && far <= 8 ? 1 : 0;
                        outside += far > 10 ? 1 : 0;
                    }
                }
                say("campfires: " + inside + " taken inside, " + near + " beside them, " + outside + " outside");
                check(outside > 700, "it did not get around the campfires, only " + outside);
                check(inside == 0, inside + " blocks are taken inside a ring of campfires");
                stand(level, Vec3.atBottomCenterOf(hut).add(0, 13, 22), Vec3.atBottomCenterOf(hut));
            });
            settle(context, world);
            shot(context, "creep_campfires");
            onLevel(world, level -> BlockPos.betweenClosed(hut.offset(-6, 0, -6), hut.offset(6, 0, 6)).forEach(pos -> {
                if (level.getBlockState(pos).is(Blocks.CAMPFIRE)) {
                    level.setBlockAndUpdate(pos.immutable(), level.getBlockState(pos).setValue(CampfireBlock.LIT, false));
                }
            }));
            check(until(context, world, 1200, level -> Taint.stage(level, hut.below()) > 0), "it stays away from campfires that are out");

            // fire cleans
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 0");
            onLevel(world, level -> {
                BlockPos spot = home.offset(20, 0, 0);
                Creep.soak(level, List.of(spot), 300);
                int before = taken(level, spot, 3);
                level.setBlockAndUpdate(spot, Blocks.FIRE.defaultBlockState());
                int left = 0;
                for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-1, -1, -1), spot.offset(1, 1, 1))) {
                    left += Taint.stage(level, pos);
                }
                check(left == 0, "beside a fire there is still " + left);
                check(taken(level, spot, 3) > 0 && taken(level, spot, 3) < before, "a fire cleans too much or nothing");
                level.removeBlock(spot, false);
                Creep.clean(level, spot, 20);
                Creep.soak(level, List.of(spot), 500);
                ServerPlayer player = player(level);
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().clearContent();
                player.getInventory().setSelectedSlot(0);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLAMETHROWER));
                stand(level, Vec3.atBottomCenterOf(spot), Vec3.atBottomCenterOf(spot).add(0, 0, 4));
            });
            context.waitTicks(20);
            int[] before = new int[1];
            BlockPos aim = home.offset(20, 0, 3);
            onLevel(world, level -> before[0] = taken(level, aim, 3));
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(20);
            shot(context, "creep_flames");
            context.waitTicks(40);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            onLevel(world, level -> {
                int after = taken(level, aim, 3);
                int fires = 0;
                for (BlockPos pos : BlockPos.betweenClosed(aim.offset(-6, 0, -6), aim.offset(6, 1, 6))) {
                    fires += level.getBlockState(pos).is(Blocks.FIRE) ? 1 : 0;
                }
                say("flamethrower: from " + before[0] + " to " + after + " in 3 seconds, " + fires + " fires, " + FlamethrowerItem.fuel(player(level).getMainHandItem()) + " fuel left");
                check(after < before[0] * 0.6, "the flamethrower cleaned from " + before[0] + " to " + after);
                check(fires == 0, fires + " fires burn where only the infection should");
                player(level).setGameMode(GameType.CREATIVE);
                BlockPos spot = home.offset(-20, 0, 0);
                Creep.soak(level, List.of(spot), 500);
                before[0] = taken(level, spot, 4);
                Inferno inferno = ModEntities.INFERNO.create(level, EntitySpawnReason.TRIGGERED);
                inferno.setPos(Vec3.atBottomCenterOf(spot));
                level.addFreshEntity(inferno);
            });
            context.waitTicks(130);
            onLevel(world, level -> {
                int after = taken(level, home.offset(-20, 0, 0), 4);
                say("purge grenade: from " + before[0] + " to " + after);
                check(before[0] > 50 && after == 0, "a purge grenade leaves " + after + " of " + before[0]);
            });

            // those who walk on it
            Mob[] cows = new Mob[60];
            onLevel(world, level -> {
                BlockPos spot = home.offset(0, 0, 60);
                Creep.soak(level, List.of(spot), 1500);
                for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-20, -2, -20), spot.offset(20, 1, 20))) {
                    if (Taint.stage(level, pos) > 0) {
                        Taint.set(level, pos, 3);
                    }
                }
                ServerPlayer player = player(level);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                PlayerInfection.set(player, 0);
                stand(level, Vec3.atBottomCenterOf(spot), Vec3.atBottomCenterOf(spot).add(0, 1, -5));
                for (int i = 0; i < cows.length; i++) {
                    cows[i] = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
                    cows[i].snapTo(spot.getX() + 0.5 + i % 8 - 4, FLAT, spot.getZ() + 0.5 - 3 - i / 8, 0, 0);
                    cows[i].setNoAi(false);
                    level.addFreshEntity(cows[i]);
                }
            });
            context.waitTicks(200);
            float[] sick = new float[1];
            onLevel(world, level -> {
                sick[0] = PlayerInfection.get(player(level));
                say("10 seconds on rotten ground: " + sick[0] + "%");
                check(sick[0] >= PlayerInfection.TAKES_HOLD && sick[0] < 16, "10 seconds on rotten ground bring " + sick[0]);
                PlayerInfection.set(player(level), 0);
                player(level).setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CHITIN_BOOTS));
            });
            context.waitTicks(60);
            onLevel(world, level -> check(PlayerInfection.get(player(level)) == 0, "it gets through chitin: " + PlayerInfection.get(player(level))));
            onLevel(world, level -> {
                long healthy = List.of(cows).stream().filter(Infection::canTake).count();
                say(healthy + " of 60 cows are healthy after 13 seconds on rotten ground");
                check(healthy < 15, healthy + " of 60 cows stand on rotten ground and nothing happens");
            });
        }
    }

    // ------------------------------------------------------------ where it comes from, and how it ends

    private static void life(ClientGameTestContext context) {
        TestWorldSave save;
        BlockPos[] at = new BlockPos[1];
        int[] kept = new int[2];
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            onLevel(world, level -> {
                at[0] = player(level).blockPosition().atY(FLAT);
                Outbreak.set(level.getServer(), Phase.INCUBATION);
                Meteors.launch(level, at[0].offset(40, -1, 0), 2, 3, 0);
                stand(level, Vec3.atBottomCenterOf(at[0]).add(12, 10, 14), Vec3.atBottomCenterOf(at[0]).add(40, 0, 0));
            });
            BlockPos home = at[0];
            check(until(context, world, 600, level -> taken(level, home.offset(40, 0, 0), 30) > 0), "a meteor brings nothing into the ground");
            context.waitTicks(40);
            onLevel(world, level -> {
                int taken = taken(level, home.offset(40, 0, 0), 30);
                say("around a crater of size 2: " + taken + " blocks");
                check(taken > 120, "only " + taken + " blocks are taken around a crater");
                clear(level);
            });
            settle(context, world);
            shot(context, "creep_crater");

            // a hive
            BlockPos nest = home.offset(-34, 0, 0);
            HiveHeart[] heart = new HiveHeart[1];
            onLevel(world, level -> {
                heart[0] = Hives.found(level, nest, 2);
                kept[0] = taken(level, nest, 40);
                say("around a hive of age 2: " + kept[0] + " blocks");
                check(kept[0] > 200, "only " + kept[0] + " blocks are taken around a hive");
                stand(level, Vec3.atBottomCenterOf(nest).add(16, 10, 20), Vec3.atBottomCenterOf(nest));
            });
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 4000");
            context.waitTicks(500);
            onLevel(world, level -> {
                int now = taken(level, nest, 40);
                say("and 500 ticks at forty times the speed later: " + now);
                check(now > kept[0] * 1.3, "around a hive it went from " + kept[0] + " to " + now);
                clear(level);
            });
            settle(context, world);
            shot(context, "creep_hive");
            onLevel(world, level -> {
                heart[0].setHealth(1);
                for (BlockPos pos : BlockPos.betweenClosed(nest.offset(-26, -6, -26), nest.offset(26, 10, 26))) {
                    if (level.getBlockState(pos).is(HiveBlocks.HIVE_KNOT)) {
                        level.destroyBlock(pos.immutable(), false);
                    }
                }
                kept[1] = (int) heart[0].reach() + 12;
                heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                check(heart[0].isDeadOrDying(), "the heart does not die");
            });
            context.waitTicks(900);
            settle(context, world);
            shot(context, "creep_healing");
            context.waitTicks(1100);
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 0");
            onLevel(world, level -> {
                int left = taken(level, nest, kept[1] - 6);
                say("100 seconds after its death " + left + " blocks are left within " + (kept[1] - 6));
                check(left < 60, "around a dead heart " + left + " blocks are still taken");
            });

            // saved
            onLevel(world, level -> {
                clear(level);
                kept[0] = taken(level, home.offset(40, 0, 0), 30);
                kept[1] = Taint.stage(level, home.offset(40, 0, 0).offset(0, -1, 14));
            });
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            BlockPos home = at[0];
            world.getConnection().waitForChunksRender();
            context.waitTicks(40);
            onLevel(world, level -> {
                int now = taken(level, home.offset(40, 0, 0), 30);
                say("before saving " + kept[0] + ", after loading " + now + ", awake " + Creep.awake(level));
                check(now == kept[0], "after loading it went from " + kept[0] + " to " + now);
                check(Creep.awake(level) > 0, "after loading nothing is awake");
            });
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 4000");
            check(until(context, world, 600, level -> taken(level, home.offset(40, 0, 0), 40) > kept[0] * 1.1), "after loading it does not go on");

        }
    }

    /** The star is dead. */
    private static void over(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] at = new BlockPos[1];
            int[] before = new int[1];
            onLevel(world, level -> {
                at[0] = player(level).blockPosition().atY(FLAT);
                Creep.soak(level, List.of(at[0]), 3000);
                before[0] = taken(level, at[0], 80);
                Outbreak.set(level.getServer(), Phase.QUIET);
                level.getServer().globalAttachments().setAttached(ModAttachments.STAR, 2);
            });
            BlockPos home = at[0];
            context.waitTicks(800);
            onLevel(world, level -> {
                int now = taken(level, home, 80);
                say("40 seconds after the end of the star: from " + before[0] + " to " + now);
                check(now < before[0] * 0.6, "without the star it only went from " + before[0] + " to " + now);
            });
            check(until(context, world, 2600, level -> taken(level, home, 80) < 10), "the world does not get well");
        }
    }

    // ------------------------------------------------------------ what it costs

    private static void load(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            context.runOnClient(mc -> {
                mc.options.renderDistance().set(12);
                mc.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED); // after a minute without a key the game would go down to 30
            });
            BlockPos[] at = new BlockPos[1];
            onLevel(world, level -> {
                at[0] = player(level).blockPosition().atY(FLAT);
                stand(level, Vec3.atBottomCenterOf(at[0]).add(0, 24, 0), Vec3.atBottomCenterOf(at[0]).add(0, 0, -60));
                Outbreak.set(level.getServer(), Phase.DOOMSDAY);
            });
            BlockPos home = at[0];
            context.waitTicks(300);
            double[] healthy = measure(context, world, "healthy");
            onLevel(world, level -> {
                int reach = 110;
                for (BlockPos pos : BlockPos.betweenClosed(home.offset(-reach, -2, -reach), home.offset(reach, -1, reach))) {
                    double far = Math.sqrt(pos.distSqr(home)) + 6 * Mth.sin((float) (Math.atan2(pos.getZ() - home.getZ(), pos.getX() - home.getX()) * 7));
                    if (far < reach) {
                        Taint.set(level, pos, far < reach - 4 ? 3 : 1);
                    }
                }
                say("taken: " + taken(level, home, 120));
            });
            context.waitTicks(400);
            settle(context, world);
            shot(context, "creep_load");
            double[] still = measure(context, world, "38,000 m2 taken, last phase");
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 1000");
            context.waitTicks(100);
            double[] fast = measure(context, world, "the same at ten times the speed");
            check(still[0] < healthy[0] + 5, "a tick takes " + still[0] + " ms instead of " + healthy[0]);
            check(fast[0] < healthy[0] + 12, "at ten times the speed a tick takes " + fast[0] + " ms instead of " + healthy[0]);
        }
    }

    private static double[] measure(ClientGameTestContext context, TestSingleplayerContext world, String what) {
        context.waitTicks(200);
        double[] out = new double[3];
        onLevel(world, level -> {
            out[0] = level.getServer().getAverageTickTimeNanos() / 1.0E6;
            out[2] = Creep.awake(level);
        });
        context.runOnClient(mc -> out[1] = mc.getFps());
        say(String.format(Locale.ROOT, "%s: %.2f ms a tick, %.0f fps, %.0f awake", what, out[0], out[1], out[2]));
        return out;
    }

    // ------------------------------------------------------------ a village, from the first day to the last

    private static void film(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.setGenerateStructures(true)).create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            context.runOnClient(mc -> mc.options.renderDistance().set(12));
            BlockPos[] at = new BlockPos[1];
            onLevel(world, level -> {
                at[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT).south(6);
                stand(level, Vec3.atBottomCenterOf(at[0]).add(-14, 9, 22), Vec3.atBottomCenterOf(at[0]).add(2, 0, -8));
            });
            BlockPos home = at[0];
            context.waitTicks(200);
            context.getInput().pressKey(options -> options.keyToggleGui);
            settle(context, world);
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), Phase.PACKS);
                BlockPos start = home.offset(24, 0, -26);
                Creep.soak(level, List.of(start), 40);
            });
            world.getServer().runCommand("gamerule hollowstar:block_infection_speed 10000");
            for (int i = 0; i < 60; i++) {
                shot(context, String.format(Locale.ROOT, "film_%02d", i));
                context.waitTicks(24);
            }
            onLevel(world, level -> say("after the film: " + taken(level, home, 70) + " taken, awake " + Creep.awake(level)));
        }
    }

    // ------------------------------------------------------------ helpers

    /** The picture has to wait until everything that has changed is drawn. */
    private static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int i = 0; i < 3; i++) {
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
            });
            world.getConnection().waitForChunksRender(false, 1200);
        }
    }

    private static void stand(ServerLevel level, Vec3 eye, Vec3 at) {
        Vec3 look = at.subtract(eye.add(0, 1.62, 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        ServerPlayer player = player(level);
        if (player.isCreative()) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        player.connection.teleport(eye.x, eye.y, eye.z, yaw, pitch);
    }

    private static int taken(ServerLevel level, BlockPos middle, int reach) {
        int[] stages = stages(level, middle, reach);
        return stages[1] + stages[2] + stages[3];
    }

    /** Within a circle, from top to bottom. */
    private static int[] stages(ServerLevel level, BlockPos middle, int reach) {
        int[] stages = new int[4];
        for (int cx = middle.getX() - reach >> 4; cx <= middle.getX() + reach >> 4; cx++) {
            for (int cz = middle.getZ() - reach >> 4; cz <= middle.getZ() + reach >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                TaintMap map = chunk == null ? null : chunk.getAttached(ModAttachments.TAINT);
                if (map == null) {
                    continue;
                }
                int x0 = cx << 4;
                int z0 = cz << 4;
                map.sections().forEach((y, bits) -> {
                    for (int i = 0; i < 4096; i++) {
                        int stage = TaintMap.read(bits, i);
                        if (stage > 0 && Math.hypot(x0 + (i & 15) - middle.getX(), z0 + (i >> 4 & 15) - middle.getZ()) <= reach) {
                            stages[stage]++;
                        }
                    }
                });
            }
        }
        return stages;
    }

    /** Of a circle that has as many blocks at the surface. */
    private static double radius(ServerLevel level, BlockPos middle) {
        int top = 0;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-90, -1, -90), middle.offset(90, -1, 90))) {
            top += Taint.stage(level, pos) > 0 ? 1 : 0;
        }
        return Math.sqrt(top / Math.PI);
    }

    private static void clear(ServerLevel level) {
        level.getEntitiesOfClass(Entity.class, new AABB(player(level).blockPosition()).inflate(250), entity -> !(entity instanceof ServerPlayer) && !(entity instanceof HiveHeart)).forEach(Entity::discard);
    }

    private static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(((MinecraftServer) server).overworld()));
    }

    private static boolean until(ClientGameTestContext context, TestSingleplayerContext world, int ticks, Function<ServerLevel, Boolean> done) {
        for (int i = 0; i < ticks; i += 10) {
            boolean[] ok = new boolean[1];
            onLevel(world, level -> ok[0] = done.apply(level));
            if (ok[0]) {
                return true;
            }
            context.waitTicks(10);
        }
        return false;
    }

    private static void say(String text) {
        System.out.println("[creep] " + text);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            say("PROBLEM: " + problem);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
