package net.anas.hollowstar.test;

import com.mojang.serialization.JsonOps;
import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.block.MeteoriteBlock;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.anas.hollowstar.entity.Meteor;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.meteor.Crater;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Lets stars fall on ordinary terrain, seen the way a player sees it: from the ground and with the normal field of view. */
public class MeteorTest implements FabricClientGameTest {
    private static final int VIEW = 12;
    private static final List<String> FAILURES = new ArrayList<>();
    private static final List<BlockPos> USED = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("meteor")) {
            return;
        }
        boolean rules = only == null || !only.equals("meteor-looks");
        boolean looks = only == null || !only.equals("meteor-rules");
        String seed = System.getenv("SHOWCASE_SEED");
        context.runOnClient(mc -> {
            mc.options.renderDistance().set(VIEW);
            mc.options.simulationDistance().set(10);
        });
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> {
            ui.setSeed(seed == null ? "hollow star" : seed);
            ui.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
        }).create()) {
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0", "difficulty hard", "time set 6000", "kill @e[type=!player]")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> Outbreak.set(level.getServer(), Phase.VISITOR));
            arrive(context);
            world.getConnection().waitForChunksRender(false, 1200);
            context.waitTicks(20);
            if ("meteor-larvae".equals(only)) {
                larvae(context, world);
                rules = looks = false;
            }
            if ("meteor-impact".equals(only)) { // three places a game; the full round plays it twice, at the same time
                for (int i = 0; i < 3; i++) {
                    if (i > 0) { // the ground here is used up
                        world.getServer().runCommand("execute as @p at @s run tp @s ~400 160 ~");
                        context.waitTicks(20);
                        arrive(context);
                        USED.clear();
                    }
                    impact(context, world);
                }
                rules = looks = false;
            }
            if (rules) {
                larvae(context, world);
                schedule(context, world);
                places(world);
                impact(context, world);
                eggs(context, world);
                rock(context, world);
                peacefulGround(world);
                saving(world);
            }
            if (looks) {
                looks(context, world);
            }
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static void arrive(ClientGameTestContext context) {
        // waitForChunksRender() waits for the corners of the view as well, which the server never sends from this distance
        context.waitFor(mc -> {
            int reach = VIEW - 2;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (x * x + z * z <= reach * reach && mc.level.getChunk(mc.player.chunkPosition().x() + x, mc.player.chunkPosition().z() + z, ChunkStatus.FULL, false) == null) {
                        return false;
                    }
                }
            }
            return true;
        }, 3600);
    }

    // ------------------------------------------------------------ when and where

    private static void schedule(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            level.removeAttached(ModAttachments.METEOR_CLOCK);
            Meteors.Clock clock = Meteors.clock(level);
            check(clock.fallen() == 0 && clock.left() >= 12000 && clock.left() <= 36000, "first meteor at the wrong time: " + clock);
            for (int fallen : new int[]{0, 5, 30}) {
                double average = Math.max(8000, 36000 * Math.pow(0.85, fallen));
                double sum = 0;
                for (int i = 0; i < 2000; i++) {
                    long pause = Meteors.pause(fallen, level.getRandom());
                    sum += pause;
                    check(pause >= average * 0.69 && pause <= average * 1.31, "pause after " + fallen + ": " + pause);
                }
                check(Math.abs(sum / 2000 / average - 1) < 0.05, "average pause after " + fallen + ": " + sum / 2000);
            }
            set(level, 30, 0);
        });
        context.waitTicks(80);
        onLevel(world, level -> {
            check(meteors(level).isEmpty() && level.getAttached(ModAttachments.METEOR_CLOCK).left() == 30, "a meteor came although the game rule is off");
        });
        world.getServer().runCommand("gamerule hollowstar:meteors true");
        world.getServer().runCommand("difficulty peaceful");
        context.waitTicks(80);
        onLevel(world, level -> check(meteors(level).isEmpty() && level.getAttached(ModAttachments.METEOR_CLOCK).left() == 30, "a meteor came in peaceful"));
        world.getServer().runCommand("difficulty hard");
        onLevel(world, level -> set(level, 20000, 0));
        context.waitTicks(100);
        onLevel(world, level -> {
            long left = level.getAttached(ModAttachments.METEOR_CLOCK).left();
            check(left <= 19920 && left >= 19880, "100 ticks with a stopped sun took " + (20000 - left));
        });
        world.getServer().runCommand("time add 12000");
        context.waitTicks(40);
        onLevel(world, level -> {
            long left = level.getAttached(ModAttachments.METEOR_CLOCK).left();
            check(left <= 7920 && left >= 7820, "sleeping through 12000 ticks left " + left);
            set(level, 5, 0);
        });
        world.getServer().runCommand("time set 6000");
        check(until(context, world, 60, level -> !meteors(level).isEmpty()), "no meteor when it was due");
        world.getServer().runCommand("gamerule hollowstar:meteors false");
        onLevel(world, level -> {
            Meteors.Clock clock = level.getAttached(ModAttachments.METEOR_CLOCK);
            check(clock.fallen() == 1 && clock.left() > 36000 * 0.85 * 0.69, "clock after the first meteor: " + clock);
        });
        check(until(context, world, 200, level -> meteors(level).isEmpty()), "the meteor never arrived");
        context.waitTicks(5);
        onLevel(world, level -> check(!all(level, Parasite.class).isEmpty(), "the first meteor brought no larvae"));
        onLevel(world, MeteorTest::clear);
    }

    private static void places(TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            BlockPos bed = player.blockPosition().offset(60, 0, 0);
            player.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(level.dimension(), bed), 0, 0), true), false);
            BlockPos chest = new BlockPos(player.getBlockX() - 70, 0, player.getBlockZ());
            chest = chest.atY(Crater.ground(level, chest.getX(), chest.getZ()) + 1);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
            int found = 0;
            long time = System.nanoTime();
            for (int i = 0; i < 200; i++) {
                BlockPos site = Meteors.site(level, player);
                if (site == null) {
                    continue;
                }
                found++;
                check(flat(site, player.blockPosition()) >= Meteors.NEAREST - 1, "too close to the player: " + site);
                check(flat(site, bed) >= Meteors.BED_DISTANCE - 1, "too close to a bed: " + site);
                check(flat(site, chest) >= 19, "too close to a chest: " + site);
                check(Meteor.isGround(level, site) && level.getFluidState(site.above()).isEmpty(), "not on dry ground: " + level.getBlockState(site) + " at " + site);
            }
            System.out.println("[meteor] " + found + " of 200 places found, " + (System.nanoTime() - time) / 200000 + " microseconds each");
            check(found > 150, "only " + found + " of 200 places found");
            level.removeBlock(chest, false);
            player.setRespawnPosition(null, false);
        });
    }

    // ------------------------------------------------------------ the crater

    /** Many big craters at once, to see what happens to the larvae in them. */
    private static void larvae(ClientGameTestContext context, TestSingleplayerContext world) {
        Map<UUID, String> hurt = new ConcurrentHashMap<>();
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, dealt, taken, blocked) -> {
            if (victim instanceof Parasite) {
                hurt.putIfAbsent(victim.getUUID(), source.getMsgId() + (source.getEntity() == null ? "" : " by " + source.getEntity().getType().toShortString()));
            }
        });
        int[] count = new int[2];
        onLevel(world, level -> {
            clear(level);
            List<BlockPos> sites = new ArrayList<>();
            for (int i = 0; i < 400 && sites.size() < 25; i++) {
                BlockPos site = site(level);
                if (site != null && sites.stream().allMatch(other -> flat(other, site) > 24)) {
                    sites.add(site);
                    Meteor meteor = Meteors.launch(level, site, 3, 6, 4);
                    meteor.setPos(Vec3.atCenterOf(site).add(0, 1, 0));
                    meteor.setDeltaMovement(0, -Meteor.SPEED, 0);
                    meteor.tick();
                }
            }
            count[0] = sites.size();
            count[1] = all(level, Parasite.class).size();
        });
        context.waitTicks(120);
        onLevel(world, level -> {
            Map<String, Integer> causes = new TreeMap<>();
            hurt.values().forEach(cause -> causes.merge(cause, 1, Integer::sum));
            System.out.println("[meteor] of " + count[1] + " larvae in " + count[0] + " craters " + hurt.size() + " were hurt: " + causes);
            check(count[1] > 60 && hurt.size() <= count[1] * 0.02, "larvae are hurt by their own craters: " + causes);
            find(level, player(level).blockPosition(), state -> state.is(ModBlocks.PARASITE_EGG), 120).forEach(pos -> level.removeBlock(pos, false));
            clear(level);
        });
    }

    private static void impact(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int size = 1; size <= 3; size++) {
            int s = size;
            BlockPos[] site = new BlockPos[1];
            int[] eggs = new int[1];
            Cow[] under = new Cow[1];
            onLevel(world, level -> {
                clear(level);
                site[0] = site(level);
                Cow cow = under[0] = spawn(level, EntityTypes.COW, site[0].above());
                cow.setNoAi(true);
                Meteors.launch(level, site[0], s, 3 + s, 1 + s);
            });
            check(until(context, world, 200, level -> meteors(level).isEmpty()), "meteor of size " + s + " never arrived");
            onLevel(world, level -> {
                BlockPos core = find(level, site[0], state -> state.is(ModBlocks.METEORITE_CORE)).stream().findFirst().orElse(null);
                check(core != null && flat(core, site[0]) < 5, "size " + s + ": core at " + core + ", aimed at " + site[0]);
                List<BlockPos> placed = find(level, site[0], state -> state.is(ModBlocks.PARASITE_EGG));
                eggs[0] = placed.size();
                check(placed.size() == 3 + s, "size " + s + ": " + placed.size() + " eggs instead of " + (3 + s));
                List<Parasite> larvae = around(level, site[0]);
                check(larvae.size() == 1 + s, "size " + s + ": " + larvae.size() + " larvae at " + larvae.stream().map(p -> p.blockPosition().toShortString() + " age " + p.tickCount).toList() + ", hit at " + site[0]);
                check(!under[0].isAlive(), "size " + s + ": the cow under the meteor lived with " + under[0].getHealth() + " health at " + under[0].position() + ", hit at " + core);
                System.out.println("[meteor] size " + s + ": other cows alive around here: " + all(level, Cow.class).stream().filter(Entity::isAlive).map(cow -> (int) flat(cow.blockPosition(), site[0]) + " blocks away").toList());
                check(find(level, site[0], state -> state.is(ModBlocks.METEORITE_ROCK)).size() > 8 * s, "size " + s + ": hardly any rock");
                check(find(level, site[0], state -> state.is(ModBlocks.SCORCHED_EARTH)).size() > 40, "size " + s + ": hardly any burnt soil");
                // the cow leaves up to three and the plants of the place some more, up to a dozen propagules in a mangrove swamp
                List<ItemEntity> items = all(level, ItemEntity.class).stream().filter(item -> flat(item.blockPosition(), site[0]) < 20 && item.getY() > site[0].getY() - 10).toList();
                System.out.println("[meteor] size " + s + ": " + items.size() + " items in the crater, " + (all(level, ItemEntity.class).size() - items.size()) + " elsewhere (old mines lose theirs when they are generated)");
                check(items.size() < 25, "size " + s + ": " + items.size() + " items lie around: " + items.stream().map(i -> i.getItem().toString()).distinct().toList());
            });
            context.waitTicks(120);
            onLevel(world, level -> {
                int left = find(level, site[0], state -> state.is(ModBlocks.PARASITE_EGG)).size();
                check(left >= eggs[0] - 1, "size " + s + ": the fires took " + (eggs[0] - left) + " eggs");
                find(level, site[0], state -> state.is(ModBlocks.PARASITE_EGG)).forEach(pos -> level.removeBlock(pos, false));
            });
        }
        // it hits the side of a hill, so that the middle of the explosion is inside a block
        onLevel(world, level -> {
            clear(level);
            BlockPos site = site(level);
            for (int up = 1; up <= 3; up++) {
                level.setBlockAndUpdate(site.above(up), Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(site.east(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(site.east().above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(site.east().above(2), Blocks.AIR.defaultBlockState());
            Cow cow = spawn(level, EntityTypes.COW, site.east().above());
            cow.setNoAi(true);
            Meteor meteor = Meteors.launch(level, site, 1, 4, 2);
            meteor.discard();
            Crater.strike(level, meteor, site, 1, 4, 2);
            check(!cow.isAlive(), "a cow beside a meteor that hit a slope lived with " + cow.getHealth() + " health");
        });
        onLevel(world, level -> {
            clear(level);
            long most = 0;
            for (int i = 0; i < 6; i++) {
                BlockPos site = site(level);
                Meteor meteor = Meteors.launch(level, site, 3, 8, 6);
                meteor.setPos(Vec3.atCenterOf(site).add(0, 1, 0));
                meteor.setDeltaMovement(0, -Meteor.SPEED, 0);
                long time = System.nanoTime();
                meteor.tick();
                most = Math.max(most, System.nanoTime() - time);
                check(meteor.isRemoved(), "meteor went through the ground at " + site);
            }
            System.out.println("[meteor] the slowest of six big impacts took " + most / 1000000 + " ms");
            find(level, player(level).blockPosition(), state -> state.is(ModBlocks.PARASITE_EGG), 120).forEach(pos -> level.removeBlock(pos, false));
            clear(level);
        });
    }

    /** With mob griefing off the ground stays as it is. */
    private static void peacefulGround(TestSingleplayerContext world) {
        world.getServer().runCommand("gamerule mob_griefing false");
        onLevel(world, level -> {
            BlockPos site = site(level);
            BlockState before = level.getBlockState(site.offset(4, -1, 0));
            Predicate<BlockState> burnt = state -> state.is(ModBlocks.SCORCHED_EARTH) || state.is(Blocks.FIRE);
            int old = find(level, site, burnt).size(); // from the craters before
            Meteor meteor = Meteors.launch(level, site, 2, 4, 2);
            Crater.strike(level, meteor, site, 2, 4, 2);
            meteor.discard();
            check(level.getBlockState(site.offset(4, -1, 0)).equals(before), "the ground changed with mob griefing off");
            check(find(level, site, burnt).size() <= old, "burnt ground with mob griefing off");
            check(!find(level, site, state -> state.is(ModBlocks.METEORITE_CORE)).isEmpty(), "no core with mob griefing off");
            check(!find(level, site, state -> state.is(ModBlocks.PARASITE_EGG)).isEmpty(), "no eggs with mob griefing off");
            find(level, site, state -> state.is(ModBlocks.PARASITE_EGG)).forEach(pos -> level.removeBlock(pos, false));
            clear(level);
        });
        world.getServer().runCommand("gamerule mob_griefing true");
    }

    // ------------------------------------------------------------ eggs and rock

    private static void eggs(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos[] at = new BlockPos[1];
        onLevel(world, level -> {
            clear(level);
            at[0] = platform(level);
            egg(level, at[0], 0);
            egg(level, at[0].east(12), 2);
            spawn(level, EntityTypes.COW, at[0].east(14)).setNoAi(true);
        });
        check(until(context, world, 60, level -> !level.getBlockState(at[0].east(12)).is(ModBlocks.PARASITE_EGG)), "a ripe egg ignored the cow beside it");
        onLevel(world, level -> {
            check(!around(level, at[0]).isEmpty() && around(level, at[0]).stream().allMatch(p -> Infection.isLarva(p) && p.isPersistenceRequired()), "nothing useful came out of the egg");
            clear(level);
        });
        // ripening takes 50 checks a second apart for each step, so run many of them at once
        onLevel(world, level -> {
            int[] ripe = new int[1];
            for (int i = 0; i < 100; i++) {
                int checks = 0;
                egg(level, at[0], 0);
                while (level.getBlockState(at[0]).is(ModBlocks.PARASITE_EGG) && checks++ < 2000) {
                    level.getBlockState(at[0]).tick(level, at[0], level.getRandom());
                }
                check(checks < 2000, "an egg never hatched");
                ripe[0] += checks;
                clear(level);
            }
            System.out.println("[meteor] an egg nobody visits hatches after " + ripe[0] / 100 + " seconds on average");
            check(ripe[0] / 100 > 110 && ripe[0] / 100 < 190, "eggs take " + ripe[0] / 100 + " seconds to hatch");

            ServerPlayer player = player(level);
            player.setGameMode(GameType.SURVIVAL);
            for (int hatch = 0; hatch <= 2; hatch++) {
                egg(level, at[0], hatch);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DISSECTION_KNIFE));
                player.gameMode.destroyBlock(at[0]);
                check(level.getBlockState(at[0]).isAir(), "egg was not broken");
                check(around(level, at[0]).size() == (hatch == 2 ? 1 : 0), "breaking an egg at step " + hatch + " let out " + around(level, at[0]).size());
                check(all(level, ItemEntity.class).stream().anyMatch(item -> item.getItem().is(ModItems.LARVA_SAMPLE)), "the dissection knife took no sample");
                clear(level);
            }
            egg(level, at[0], 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at[0]), Direction.UP, at[0], false));
            check(level.getBlockState(at[0]).isAir() && around(level, at[0]).isEmpty(), "flint and steel did not burn the egg");
            check(player.getMainHandItem().getDamageValue() == 1, "flint and steel was not used up");

            level.setBlock(at[0], ModBlocks.METEORITE_CORE.defaultBlockState(), Block.UPDATE_ALL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            player.gameMode.destroyBlock(at[0]);
            int shards = all(level, ItemEntity.class).stream().filter(item -> item.getItem().is(ModItems.METEORITE_SHARD)).mapToInt(item -> item.getItem().getCount()).sum();
            check(shards >= 4 && shards <= 7, "the core gave " + shards + " shards");
            clear(level);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setGameMode(GameType.CREATIVE);

            egg(level, at[0], 0); // fire beside it
            level.setBlock(at[0].east(), Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(at[0].east().below(), Blocks.NETHERRACK.defaultBlockState(), Block.UPDATE_ALL);
        });
        check(until(context, world, 600, level -> !level.getBlockState(at[0]).is(ModBlocks.PARASITE_EGG)), "fire beside an egg does not burn it");
        onLevel(world, level -> {
            check(around(level, at[0]).isEmpty(), "a burnt egg let something out");
            level.removeBlock(at[0].east(), false);
            level.setBlock(at[0].west(3), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            egg(level, at[0].west(3).above(), 0);
            level.removeBlock(at[0].west(3), false);
            check(level.getBlockState(at[0].west(3).above()).isAir(), "an egg floats in the air");
        });
    }

    private static void rock(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos[] at = new BlockPos[1];
        onLevel(world, level -> {
            clear(level);
            BlockPos pos = at[0] = platform(level);
            BlockState hot = ModBlocks.METEORITE_ROCK.defaultBlockState().setValue(MeteoriteBlock.HEAT, 3);
            int ticks = 0;
            for (int i = 0; i < 200; i++) {
                level.setBlock(pos, hot, Block.UPDATE_ALL);
                while (level.getBlockState(pos).isRandomlyTicking()) {
                    level.getBlockState(pos).randomTick(level, pos, level.getRandom());
                    ticks++;
                }
            }
            check(ticks / 200 >= 9 && ticks / 200 <= 15, "rock cools in " + ticks / 200 + " random ticks");
            level.setBlock(pos, hot, Block.UPDATE_ALL);
            level.setBlock(pos.above(), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int i = 0; i < 3; i++) {
                level.getBlockState(pos).randomTick(level, pos, level.getRandom());
            }
            check(level.getBlockState(pos).getValue(MeteoriteBlock.HEAT) == 0, "water does not cool the rock");
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-6, -1, -6), pos.offset(6, -1, 6))) {
                level.setBlock(floor, hot, Block.UPDATE_ALL);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            ParasiteEggBlock.release(level, pos, 1);
            spawn(level, EntityTypes.PIG, pos.east(3));
        });
        context.waitTicks(50);
        onLevel(world, level -> {
            check(all(level, Parasite.class).stream().allMatch(p -> p.getHealth() == p.getMaxHealth()), "hot rock hurts larvae");
            check(all(level, Mob.class).stream().filter(m -> m.is(EntityTypes.PIG)).allMatch(m -> m.getHealth() < m.getMaxHealth()), "hot rock does not hurt a pig");
            clear(level);
        });
    }

    private static void saving(TestSingleplayerContext world) {
        onLevel(world, level -> {
            Meteor meteor = Meteors.launch(level, site(level), 3, 7, 5);
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            meteor.saveWithoutId(output);
            Meteor copy = ModEntities.METEOR.create(level, EntitySpawnReason.LOAD);
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
            check(copy.size() == 3 && copy.getDeltaMovement().distanceTo(meteor.getDeltaMovement()) < 1.0E-6 && copy.position().equals(meteor.position()), "a saved meteor comes back different");
            meteor.discard();
            Meteors.Clock clock = new Meteors.Clock(1234, 5, 678);
            check(clock.equals(Meteors.Clock.CODEC.parse(JsonOps.INSTANCE, Meteors.Clock.CODEC.encodeStart(JsonOps.INSTANCE, clock).getOrThrow()).getOrThrow()), "the clock is not saved");
        });
        world.getServer().runCommand("execute as @p at @s run hollowstar meteor next");
        boolean[] came = new boolean[1];
        for (int i = 0; i < 3 && !came[0]; i++) { // once in 200 times it finds no open ground and says so
            world.getServer().runCommand("execute as @p at @s run hollowstar meteor");
            onLevel(world, level -> came[0] = !meteors(level).isEmpty());
        }
        onLevel(world, level -> {
            check(meteors(level).size() == 1, "/hollowstar meteor made " + meteors(level).size());
            clear(level);
        });
    }

    // ------------------------------------------------------------ what it looks like

    private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyToggleGui);
        String[] times = {"13400", "6000"};
        for (int round = 0; round < times.length; round++) {
            String name = round == 0 ? "dusk" : "day";
            world.getServer().runCommand("time set " + times[round]);
            Vec3[] spot = new Vec3[1];
            BlockPos[] site = new BlockPos[1];
            onLevel(world, level -> {
                clear(level);
                ServerPlayer player = player(level);
                BlockPos best = null;
                for (int i = 0; i < 40; i++) { // somewhere that can be seen from where the player stands
                    BlockPos place = Meteors.site(level, player);
                    if (place != null && (best == null || flat(place, player.blockPosition()) < flat(best, player.blockPosition()))) {
                        best = place;
                    }
                }
                site[0] = best;
                spot[0] = standing(level, best, 46);
                Meteors.launch(level, best, 2 + 0, 5, 3);
            });
            look(world, spot[0], Vec3.atCenterOf(site[0]).add(0, 42, 0));
            for (int shot = 0; shot < 5; shot++) {
                context.waitTicks(shot == 0 ? 25 : 14);
                shot(context, "meteor_" + name + "_fall_" + shot);
            }
            look(world, spot[0], Vec3.atCenterOf(site[0]).add(0, 6, 0));
            until(context, world, 100, level -> meteors(level).isEmpty());
            context.waitTicks(3);
            shot(context, "meteor_" + name + "_impact_1");
            context.waitTicks(14);
            shot(context, "meteor_" + name + "_impact_2");
            onLevel(world, level -> {
                spot[0] = standing(level, site[0], 15).add(0, 9, 0); // a creative player who flies over it
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            look(world, spot[0], Vec3.atCenterOf(site[0]).add(0, -1, 0));
            context.waitTicks(60);
            shot(context, "meteor_" + name + "_crater");
            context.waitTicks(200);
            onLevel(world, level -> {
                player(level).getAbilities().flying = false;
                player(level).onUpdateAbilities();
                spot[0] = standing(level, site[0], 9);
                find(level, site[0], state -> state.is(ModBlocks.PARASITE_EGG)).stream().limit(2).forEach(pos ->
                        level.setBlock(pos, level.getBlockState(pos).setValue(ParasiteEggBlock.HATCH, 2), Block.UPDATE_ALL));
            });
            look(world, spot[0], Vec3.atCenterOf(site[0]).add(0, -1.5, 0));
            context.waitTicks(12);
            shot(context, "meteor_" + name + "_eggs");
            onLevel(world, level -> spot[0] = standing(level, site[0], 90));
            look(world, spot[0], Vec3.atCenterOf(site[0]).add(0, 14, 0));
            context.waitTicks(80);
            shot(context, "meteor_" + name + "_smoke");
            System.out.println("[meteor] " + name + ": " + context.computeOnClient(mc -> mc.getFps()) + " fps with the crater in view");
        }
        onLevel(world, MeteorTest::clear);
    }

    /** Eye height above the ground or the treetops, a given distance away from the crater. */
    private static Vec3 standing(ServerLevel level, BlockPos site, double distance) {
        Vec3 best = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            int x = site.getX() + (int) (Math.cos(angle) * distance);
            int z = site.getZ() + (int) (Math.sin(angle) * distance);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
            double blocked = 0;
            for (double t = 0.05; t < 0.95; t += 0.02) {
                BlockPos between = BlockPos.containing(Vec3.atCenterOf(site.above(3)).lerp(new Vec3(x + 0.5, y + 1.6, z + 0.5), t));
                blocked += level.getBlockState(between).isAir() ? 0 : 1;
            }
            blocked += Math.abs(y - site.getY()) * 0.3;
            for (BlockPos near : BlockPos.betweenClosed(x - 4, y + 1, z - 4, x + 4, y + 4, z + 4)) {
                blocked += level.getBlockState(near).isAir() ? 0 : 0.5; // not below a tree
            }
            if (blocked < least) {
                least = blocked;
                best = new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return best;
    }

    private static void look(TestSingleplayerContext world, Vec3 from, Vec3 at) {
        Vec3 way = at.subtract(from.add(0, 1.62, 0));
        world.getServer().runCommand("tp @p " + from.x + " " + from.y + " " + from.z + " " + Math.toDegrees(Math.atan2(-way.x, way.z)) + " "
                + -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
    }

    // ------------------------------------------------------------ helpers

    private static void set(ServerLevel level, long left, int fallen) {
        level.setAttached(ModAttachments.METEOR_CLOCK, new Meteors.Clock(left, fallen, level.getOverworldClockTime()));
    }

    /** A stone floor in the air above the player, out of reach of everything else. */
    private static BlockPos platform(ServerLevel level) {
        BlockPos center = player(level).blockPosition().above(70); // fire only spreads within 128 blocks of a player
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -1, -8), center.offset(16, 3, 8))) {
            level.setBlock(pos, (pos.getY() < center.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return center.immutable();
    }

    private static void egg(ServerLevel level, BlockPos pos, int hatch) {
        level.setBlock(pos, ModBlocks.PARASITE_EGG.defaultBlockState().setValue(ParasiteEggBlock.HATCH, hatch), Block.UPDATE_ALL);
    }

    private static <T extends Mob> T spawn(ServerLevel level, net.minecraft.world.entity.EntityType<T> type, BlockPos pos) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.setPersistenceRequired();
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(mob);
        return mob;
    }

    /** The game skips a meteor when it finds no open ground in a few tries. A test must have one. */
    private static BlockPos site(ServerLevel level) {
        for (int i = 0; i < 100; i++) {
            BlockPos site = Meteors.site(level, player(level));
            int apart = 34 - i / 4; // away from the craters before
            if (site != null && USED.stream().noneMatch(old -> flat(old, site) < apart)) {
                USED.add(site);
                return site;
            }
        }
        throw new AssertionError("no open ground anywhere near " + player(level).blockPosition());
    }

    /** The parasites of this place. Those of the places before wake up again whenever their chunks do. */
    private static List<Parasite> around(ServerLevel level, BlockPos pos) {
        return all(level, Parasite.class).stream().filter(p -> flat(p.blockPosition(), pos) < 32).toList();
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos around, Predicate<BlockState> what) {
        return find(level, around, what, 14);
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos around, Predicate<BlockState> what, int reach) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-reach, -12, -reach), around.offset(reach, 12, reach))) {
            if (what.test(level.getBlockState(pos))) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private static List<? extends Meteor> meteors(ServerLevel level) {
        return level.getEntities(ModEntities.METEOR, entity -> !entity.isRemoved());
    }

    private static <T extends Entity> List<T> all(ServerLevel level, Class<T> type) {
        return level.getEntitiesOfClass(type, new AABB(player(level).blockPosition()).inflate(250), entity -> !(entity instanceof ServerPlayer) && !entity.isRemoved());
    }

    private static void clear(ServerLevel level) {
        all(level, Entity.class).forEach(Entity::discard);
    }

    private static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(server.overworld()));
    }

    private static boolean until(ClientGameTestContext context, TestSingleplayerContext world, int ticks, Function<ServerLevel, Boolean> done) {
        for (int i = 0; i < ticks; i += 2) {
            boolean[] ok = new boolean[1];
            onLevel(world, level -> ok[0] = done.apply(level));
            if (ok[0]) {
                return true;
            }
            context.waitTicks(2);
        }
        return false;
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            System.out.println("[meteor] PROBLEM: " + problem);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
