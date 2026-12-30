package net.anas.hollowstar.test;

import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.client.HollowStarSky;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.outbreak.Shower;
import net.anas.hollowstar.outbreak.Siege;
import net.anas.hollowstar.outbreak.Watch;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;

/** The ten phases of the world: their clock, their rules, the packs, the sieges, the showers and the sky. */
public class PhaseTest implements FabricClientGameTest {
    private static final int VIEW = 12;
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("phase")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || !only.equals("phase-looks") && !only.equals("phase-film")) {
            rules(context, only);
        }
        if (only == null || only.equals("phase-looks") || only.equals("phase-film")) {
            sky(context, "phase-film".equals(only));
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static boolean runs(String only, String part) {
        return only == null || only.equals("phase-rules") || only.equals(part);
    }

    private static void rules(ClientGameTestContext context, String only) {
        TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.setGenerateStructures("phase-siege".equals(only) || "phase-watch".equals(only) || "phase-scenes".equals(only))).create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false",
                    "gamerule random_tick_speed 0", "difficulty hard", "time set 6000", "kill @e[type=!player]")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
            if (runs(only, "phase-clock")) {
                clock(context, world);
                stages(context, world);
            }
            if (runs(only, "phase-world")) {
                born(context, world);
                sun(context, world);
                bosses(world);
                doors(context, world);
                commands(world);
            }
            if (runs(only, "phase-packs")) {
                packs(context, world);
                shower(context, world);
            }
            if (runs(only, "phase-siege")) {
                siege(context, world);
            }
            if ("phase-watch".equals(only)) {
                watch(context, world);
            }
            if ("phase-scenes".equals(only)) {
                scenes(context, world);
            }
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(777, 55, 1));
            });
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            onLevel(world, level -> {
                check(Outbreak.phase(level) == Phase.CATACLYSM, "after loading the phase is " + Outbreak.phase(level));
                check(Outbreak.clock(level.getServer()).spent() >= 777, "after loading the clock is " + Outbreak.clock(level.getServer()));
            });
            context.waitTicks(10);
            context.runOnClient(mc -> check(Outbreak.phase(mc.level) == Phase.CATACLYSM, "the client sees " + Outbreak.phase(mc.level) + " after loading"));
        }
    }

    // ------------------------------------------------------------ the clock

    private static void clock(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> check(Outbreak.phase(level) == Phase.QUIET, "a new world starts in " + Outbreak.phase(level)));
        context.waitTicks(60);
        onLevel(world, level -> {
            check(Outbreak.phase(level) == Phase.QUIET && Outbreak.clock(level.getServer()).spent() == 0, "the clock runs before the first star: " + Outbreak.clock(level.getServer()));
            Outbreak.arrived(level);
        });
        context.waitTicks(100);
        onLevel(world, level -> check(Outbreak.phase(level) == Phase.QUIET, "the first phase began in the middle of the impact"));
        check(until(context, world, 200, level -> Outbreak.phase(level) == Phase.VISITOR), "the first phase did not begin after the first star");
        context.waitTicks(30);
        context.runOnClient(mc -> check(Outbreak.phase(mc.level) == Phase.VISITOR, "the client does not know the phase"));
        shot(context, "phase_title");

        check(ran(context, world, 0, 0, 0) == 100, "100 ticks counted as " + spent(world));
        check(ran(context, world, Outbreak.DAY, 0, 0) == 200, "with full pressure 100 ticks counted as " + spent(world));
        check(ran(context, world, -Outbreak.DAY / 2, 0, 0) == 50, "with players fighting back 100 ticks counted as " + spent(world));
        check(ran(context, world, 0, 12000, 0) >= 12080, "a night slept through counted as " + spent(world));
        world.getServer().runCommand("gamerule hollowstar:outbreak_speed 0");
        check(ran(context, world, Outbreak.DAY, 0, 0) == 0, "a stopped clock counted " + spent(world));
        world.getServer().runCommand("gamerule hollowstar:outbreak_speed 100");
        world.getServer().runCommand("difficulty peaceful");
        check(ran(context, world, 0, 0, 0) == 0, "in peaceful the clock counted " + spent(world));
        world.getServer().runCommand("difficulty hard");

        for (Phase phase : Phase.values()) {
            if (phase != Phase.QUIET && phase.number() < Phase.LAST) {
                onLevel(world, level -> {
                    Outbreak.set(level.getServer(), phase);
                    level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock((long) (phase.days * Outbreak.DAY) - 10, 0, level.getOverworldClockTime()));
                });
                context.waitTicks(25);
                onLevel(world, level -> check(Outbreak.phase(level).number() == phase.number() + 1 && Outbreak.clock(level.getServer()).spent() < 60, "after " + phase + " came " + Outbreak.phase(level)));
            }
        }
        onLevel(world, level -> level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(Outbreak.DAY * 50L, 0, level.getOverworldClockTime())));
        context.waitTicks(25);
        onLevel(world, level -> {
            check(Outbreak.phase(level) == Phase.DOOMSDAY, "the last day ended");
            double days = 0;
            for (Phase phase : Phase.values()) {
                days += phase == Phase.QUIET ? 0 : phase.days;
            }
            System.out.println("[phase] " + days + " days from the first star to the last day");
            // what everybody does
            Outbreak.set(level.getServer(), Phase.OUTBREAK);
            Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, at(level, 6, 0)), 1);
            Mob pig = spawn(level, EntityTypes.PIG, at(level, 8, 0));
            pig.hurtServer(level, level.damageSources().mobAttack(zombie), 100);
            check(pressure(level) == Outbreak.ANIMAL_KILLED, "a killed pig weighs " + pressure(level));
            zombie.hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
            check(pressure(level) == Outbreak.ANIMAL_KILLED + Outbreak.PARASITE_KILLED, "then a killed parasite makes it " + pressure(level));
            for (int i = 0; i < 100; i++) {
                Outbreak.press(level, Outbreak.PERSON_KILLED);
            }
            check(pressure(level) == Outbreak.DAY, "pressure has no limit: " + pressure(level));
            clear(level);
        });
    }

    private static final long[] SPENT = new long[1];

    /** How far the clock gets in 100 ticks. */
    private static long ran(ClientGameTestContext context, TestSingleplayerContext world, long pressure, int skipped, int unused) {
        // starts right after a look, so that five of them fall into the time
        until(context, world, 40, level -> level.getGameTime() % 20 == 2 || level.getGameTime() % 20 == 3);
        onLevel(world, level -> {
            Outbreak.set(level.getServer(), Phase.VISITOR);
            level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(0, pressure, level.getOverworldClockTime()));
        });
        if (skipped > 0) {
            world.getServer().runCommand("time add " + skipped);
        }
        context.waitTicks(100);
        onLevel(world, level -> SPENT[0] = Outbreak.clock(level.getServer()).spent());
        world.getServer().runCommand("time set 6000");
        return SPENT[0];
    }

    private static long spent(TestSingleplayerContext world) {
        return SPENT[0];
    }

    private static long pressure(ServerLevel level) {
        return Outbreak.clock(level.getServer()).pressure();
    }

    // ------------------------------------------------------------ what a phase allows

    private static void stages(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] cow = new Mob[1];
        int[][] steps = {{2, 2}, {3, 3}, {5, 4}}; // phase, highest stage
        onLevel(world, level -> {
            Outbreak.set(level.getServer(), Phase.of(1));
            cow[0] = Infection.turn(spawn(level, EntityTypes.COW, at(level, 10, 0)), 1);
            Infection.feed(cow[0], 1000);
            check(Infection.isCocoon(cow[0]), "a full stage 1 does not grow in phase 1");
        });
        for (int[] step : steps) {
            onLevel(world, level -> Outbreak.set(level.getServer(), Phase.of(step[0])));
            context.waitTicks(Infection.COCOON_TICKS + 230);
            onLevel(world, level -> check(Infection.stage(cow[0]) == step[1] && !Infection.isCocoon(cow[0]), "in phase " + step[0] + " a full parasite is at stage " + Infection.stage(cow[0]) + (Infection.isCocoon(cow[0]) ? " in a cocoon" : "")));
        }
        for (Phase phase : Phase.values()) {
            Mob[] pig = new Mob[1];
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), phase);
                pig[0] = spawn(level, EntityTypes.SHEEP, at(level, 5, 3));
                pig[0].setAttached(ModAttachments.TURNS_AT, level.getGameTime() + 1);
            });
            context.waitTicks(4);
            onLevel(world, level -> {
                List<Mob> taken = parasites(level);
                check(taken.size() == 1 && Infection.stage(taken.getFirst()) == phase.firstStage(), phase + ": a new one starts at " + taken.stream().map(Infection::stage).toList());
                check(phase.maxStage() <= Infection.MAX_STAGE && phase.firstStage() <= phase.maxStage(), phase + " has impossible stages");
            });
        }
        onLevel(world, PhaseTest::clear);
    }

    private static void born(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            StringBuilder shares = new StringBuilder();
            for (Phase phase : Phase.values()) {
                Outbreak.set(level.getServer(), phase);
                int ill = 0;
                for (int i = 0; i < 1000; i++) {
                    Mob mob = (Mob) (i % 2 == 0 ? EntityTypes.COW : EntityTypes.ZOMBIE).create(level, EntitySpawnReason.NATURAL);
                    mob.snapTo(8, FLAT, 8, 0, 0);
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), i % 3 == 0 ? EntitySpawnReason.CHUNK_GENERATION : EntitySpawnReason.NATURAL, null);
                    ill += Infection.isTurning(mob) ? 1 : 0;
                }
                check(Math.abs(ill / 1000.0 - phase.born) < 0.06, phase + ": born ill " + ill + " of 1000 instead of " + phase.born);
                shares.append(' ').append(ill / 10);
            }
            System.out.println("[phase] born ill, percent for each phase:" + shares);
            Mob egg = (Mob) EntityTypes.COW.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
            egg.finalizeSpawn(level, level.getCurrentDifficultyAt(egg.blockPosition()), EntitySpawnReason.SPAWN_ITEM_USE, null);
            check(!Infection.isTurning(egg), "a cow from a spawn egg is ill");
            clear(level);
            for (EntityType<?> type : List.of(EntityTypes.COW, EntityTypes.SKELETON, EntityTypes.CHICKEN)) {
                Mob mob = (Mob) type.create(level, EntitySpawnReason.NATURAL);
                BlockPos pos = at(level, 9, 4);
                mob.snapTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
                Infection.born(mob);
                level.addFreshEntity(mob);
            }
        });
        context.waitTicks(3);
        onLevel(world, level -> {
            List<Mob> taken = parasites(level);
            check(taken.size() == 3 && taken.stream().allMatch(mob -> Infection.stage(mob) == Phase.DOOMSDAY.firstStage()), "born ill, they became " + taken);
            check(taken.stream().noneMatch(Mob::isPersistenceRequired), "those that are born ill never leave the world");
            clear(level);
        });
    }

    /** Skeletons in the sun. */
    private static void sun(ClientGameTestContext context, TestSingleplayerContext world) {
        Map<String, Boolean> burnt = new TreeMap<>();
        for (int number : new int[]{3, 4, 8, 9}) {
            for (boolean taken : new boolean[]{false, true}) {
                Mob[] one = new Mob[1];
                onLevel(world, level -> {
                    clear(level);
                    Outbreak.set(level.getServer(), Phase.of(number));
                    one[0] = spawn(level, EntityTypes.SKELETON, at(level, 7, -4));
                    one[0].addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1000, 9));
                    if (taken) {
                        one[0] = Infection.turn(one[0], 1);
                    }
                });
                burnt.put(number + (taken ? " taken" : " healthy"), until(context, world, 160, level -> one[0].isOnFire()));
            }
        }
        check(burnt.toString().equals("{3 healthy=true, 3 taken=true, 4 healthy=true, 4 taken=false, 8 healthy=true, 8 taken=false, 9 healthy=false, 9 taken=false}"), "in the sun: " + burnt);
        onLevel(world, level -> Outbreak.set(level.getServer(), Phase.HIVE_LORDS));
        context.waitTicks(3);
        onLevel(world, level -> {
            check(level.isBrightOutside(), "noon is dark in phase 8");
            Outbreak.set(level.getServer(), Phase.DOOMSDAY);
        });
        context.waitTicks(3);
        onLevel(world, level -> {
            check(level.isDarkOutside(), "noon is bright on the last day");
            clear(level);
        });
    }

    private static void bosses(TestSingleplayerContext world) {
        onLevel(world, level -> {
            Mob wither = EntityTypes.WITHER.create(level, EntitySpawnReason.COMMAND);
            Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
            check(!Infection.canTake(wither), "a wither can be taken in phase 8");
            Outbreak.set(level.getServer(), Phase.CATACLYSM);
            check(Infection.canTake(wither), "a wither cannot be taken in phase 9");
        });
    }

    /** A cow in a hut of stone with a wooden door, and a parasite of the first stage outside. */
    private static void doors(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int number : new int[]{4, 5}) {
            BlockPos[] door = new BlockPos[1];
            Mob[] host = new Mob[1];
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), Phase.of(number));
                BlockPos hut = at(level, 12, 0);
                for (BlockPos pos : BlockPos.betweenClosed(hut.offset(-2, 0, -2), hut.offset(2, 3, 2))) {
                    boolean wall = Math.abs(pos.getX() - hut.getX()) == 2 || Math.abs(pos.getZ() - hut.getZ()) == 2 || pos.getY() == hut.getY() + 3;
                    level.setBlock(pos, (wall ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState(), Block.UPDATE_ALL);
                }
                door[0] = hut.offset(0, 0, 2);
                level.setBlock(door[0], Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
                level.setBlock(door[0].above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
                host[0] = spawn(level, EntityTypes.VILLAGER, hut);
                host[0].setNoAi(true); // nobody opens from inside
                Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, hut.offset(0, 0, -12)), 1); // it comes from the back of the house
                zombie.setAttached(ModAttachments.MARCH, March.at(hut));
            });
            boolean broken = until(context, world, number == 4 ? 200 : 700, level -> !level.getBlockState(door[0]).is(Blocks.OAK_DOOR));
            check(broken == (number == 5), "in phase " + number + " the door " + (broken ? "broke" : "held"));
            if (broken) {
                check(until(context, world, 300, level -> !host[0].isAlive() || Infection.isTurning(host[0]) || host[0].getHealth() < host[0].getMaxHealth()), "it broke the door and stayed outside");
            }
        }
        onLevel(world, level -> {
            clear(level);
            BlockPos hut = at(level, 12, 0);
            BlockPos.betweenClosed(hut.offset(-2, 0, -2), hut.offset(2, 3, 2)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        });
    }

    // ------------------------------------------------------------ packs and stars

    private static void packs(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            player(level).setGameMode(GameType.SURVIVAL);
            Map<Integer, String> seen = new TreeMap<>();
            for (Phase phase : Phase.values()) {
                if (phase.pack == 0) {
                    continue;
                }
                Outbreak.set(level.getServer(), phase);
                StringBuilder text = new StringBuilder();
                for (int round = 0; round < 6; round++) {
                    clear(level);
                    List<Mob> pack = Hunts.send(level, player(level), phase);
                    check(pack.size() >= 2 && pack.size() <= phase.pack * 1.4, phase + ": a pack of " + pack.size());
                    check(pack.stream().filter(one -> one instanceof Apex).count() <= 1, phase + ": more than one giant leads a pack");
                    for (Mob one : pack) {
                        check(Infection.isParasite(one) && one.hasAttached(ModAttachments.MARCH), phase + ": " + one + " does not belong to a pack");
                        if (one instanceof Apex) { // it belongs to nobody, and there is only room for a few
                            continue;
                        }
                        check(Infection.stage(one) >= (Infection.isLarva(one) ? 1 : phase.firstStage()) && Infection.stage(one) <= phase.maxStage(), phase + ": " + one + " at stage " + Infection.stage(one));
                        check(one.distanceTo(player(level)) > 22 && one.distanceTo(player(level)) < 75, phase + ": " + one + " came at " + one.distanceTo(player(level)));
                        check(phase != Phase.INCUBATION || Infection.isLarva(one) || one instanceof net.anas.hollowstar.brood.Brood small && small.kind() == net.anas.hollowstar.brood.BroodKind.HUGGER, "phase 2 sent " + one);
                        check(!one.isPersistenceRequired(), one + " would stay forever");
                    }
                    if (round == 0) {
                        pack.forEach(one -> text.append(one.getType().toShortString().replace("infected_", "")).append(Infection.isLarva(one) ? "" : " " + Infection.stage(one)).append(", "));
                    }
                }
                seen.put(phase.number(), text.toString());
            }
            seen.forEach((phase, pack) -> System.out.println("[phase] pack " + phase + ": " + pack));
            clear(level);
        });
        // they find somebody who stands still
        List<Mob> pack = new ArrayList<>();
        onLevel(world, level -> {
            Outbreak.set(level.getServer(), Phase.PACKS);
            level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "effect give @p resistance infinite 4 true");
            for (int i = 0; i < 5 && pack.size() < 4; i++) {
                pack.addAll(Hunts.send(level, player(level), Phase.PACKS));
            }
        });
        double[] start = new double[1];
        onLevel(world, level -> start[0] = pack.stream().mapToDouble(one -> one.distanceTo(player(level))).average().orElse(0));
        boolean came = until(context, world, 900, level -> {
            net.anas.hollowstar.infection.PlayerInfection.set(player(level), 0); // who stands still among them would soon be one of them
            // archers and spitters stay where they can shoot
            return pack.stream().filter(one -> one.distanceTo(player(level)) < (one.getTarget() == player(level) ? 20 : 6)).count() >= pack.size() / 2 && pack.stream().anyMatch(one -> one.distanceTo(player(level)) < 6);
        });
        onLevel(world, level -> System.out.println("[phase] a pack from " + Math.round(start[0]) + " blocks away: " + pack.stream().map(one -> one.getType().toShortString() + " " + Math.round(one.distanceTo(player(level)))).toList()));
        check(came, "the pack never arrived");
        onLevel(world, level -> {
            clear(level);
            net.anas.hollowstar.infection.PlayerInfection.set(player(level), 0);
        });
        // far away the world only moves with a larger view
        context.runOnClient(mc -> mc.options.renderDistance().set(VIEW));
        check(until(context, world, 600, level -> level.isPositionEntityTicking(at(level, 150, 0))), "the far end of the world stands still");
        onLevel(world, level -> {
            clear(level);
            // one that is alone in the world
            Mob lost = Infection.take(spawn(level, EntityTypes.HUSK, at(level, 150, 0)), 3);
            pack.clear();
            pack.add(lost);
            lost.setAttached(ModAttachments.MARCH, March.AT_PLAYERS);
        });
        check(until(context, world, 260, level -> pack.getFirst().isRemoved()), "a pack that nobody is near to stays: " + pack.getFirst());
        context.runOnClient(mc -> mc.options.renderDistance().set(5));
        // on its own, at night and in survival
        world.getServer().runCommand("gamerule spawn_mobs true");
        world.getServer().runCommand("gamerule spawn_monsters true");
        onLevel(world, level -> {
            clear(level);
            check(Hunts.reaches(level, Phase.INCUBATION) && !Hunts.reaches(level.getServer().getLevel(Level.NETHER), Phase.BLOOD_SKY) && Hunts.reaches(level.getServer().getLevel(Level.NETHER), Phase.HIVE_LORDS)
                    && !Hunts.reaches(level.getServer().getLevel(Level.END), Phase.HIVE_LORDS) && Hunts.reaches(level.getServer().getLevel(Level.END), Phase.CATACLYSM), "the packs reach the wrong worlds");
        });
        world.getServer().runCommand("gamerule spawn_mobs false");
        world.getServer().runCommand("effect clear @p");
        onLevel(world, level -> {
            clear(level);
            player(level).setGameMode(GameType.CREATIVE);
        });
        nether(context, world);
    }

    private static void nether(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("execute in minecraft:the_nether run tp @p 0 70 0");
        context.waitTicks(100);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.getLevel(Level.NETHER);
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            BlockPos feet = null;
            for (int x = 0; x < 48 && feet == null; x++) {
                for (int y = 100; y > 32; y--) {
                    BlockPos pos = new BlockPos(x, y, x / 2);
                    if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                        feet = pos;
                        break;
                    }
                }
            }
            check(feet != null, "no ground in the nether");
            if (feet != null) {
                player.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            }
            Outbreak.set(server, Phase.HIVE_LORDS);
        });
        context.waitTicks(40);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.getLevel(Level.NETHER);
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            List<Mob> pack = List.of();
            for (int i = 0; i < 6 && pack.isEmpty(); i++) {
                pack = Hunts.send(level, player, Phase.HIVE_LORDS);
            }
            System.out.println("[phase] nether pack: " + pack.stream().map(one -> one.getType().toShortString() + " " + Infection.stage(one) + " at " + one.blockPosition().toShortString()).toList());
            check(!pack.isEmpty(), "no pack in the nether around " + player.blockPosition());
            pack.forEach(Entity::discard);
        });
        world.getServer().runCommand("execute in minecraft:overworld run tp @p 0 " + FLAT + " 0");
        context.waitTicks(60);
    }

    private static void shower(ClientGameTestContext context, TestSingleplayerContext world) {
        int[] most = new int[2];
        onLevel(world, level -> {
            clear(level);
            Outbreak.set(level.getServer(), Phase.BLOOD_SKY);
            Shower.begin(level, Phase.BLOOD_SKY);
        });
        java.util.Set<java.util.UUID> stars = new java.util.HashSet<>();
        boolean done = until(context, world, 1700, level -> {
            level.getEntities(ModEntities.METEOR, entity -> true).forEach(meteor -> stars.add(meteor.getUUID()));
            return !Shower.isFalling();
        });
        System.out.println("[phase] a shower of " + stars.size());
        check(done && stars.size() >= 5, "a shower of " + stars.size() + (done ? "" : " that does not end"));
        context.waitTicks(120);
        onLevel(world, PhaseTest::clear);
    }

    private static void commands(TestSingleplayerContext world) {
        world.getServer().runCommand("hollowstar phase set 4");
        onLevel(world, level -> check(Outbreak.phase(level) == Phase.PACKS, "/hollowstar phase set 4 made it " + Outbreak.phase(level)));
        for (String command : List.of("phase", "pack", "shower")) {
            world.getServer().runCommand("execute as @p at @s run hollowstar " + command);
        }
        onLevel(world, level -> {
            check(!parasites(level).isEmpty(), "/hollowstar pack sent nobody");
            check(Shower.isFalling(), "/hollowstar shower did nothing");
            clear(level);
        });
    }

    // ------------------------------------------------------------ a village

    private static void siege(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos[] village = new BlockPos[1];
        onLevel(world, level -> village[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false));
        check(village[0] != null, "no village in this world");
        if (village[0] == null) {
            return;
        }
        for (boolean defended : new boolean[]{true, false}) {
            world.getServer().runCommand("tp @p " + village[0].getX() + " " + (FLAT + 14) + " " + (village[0].getZ() + 24) + " 180 30");
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(Outbreak.DAY, 0, level.getOverworldClockTime()));
            });
            context.waitTicks(200);
            boolean[] begun = new boolean[1];
            onLevel(world, level -> {
                for (int i = 0; people(level, village[0]) < 5; i++) {
                    spawn(level, EntityTypes.VILLAGER, village[0].atY(FLAT).offset(2 * i, 0, 3));
                }
                begun[0] = Siege.begin(level, village[0].atY(FLAT), Phase.FALLEN_VILLAGES);
            });
            check(begun[0], "no siege although there is a village");
            if (!begun[0]) {
                return;
            }
            int[] waves = new int[1];
            if (defended) {
                boolean over = until(context, world, 3000, level -> {
                    Siege siege = Siege.current();
                    if (siege != null && siege.wave() > waves[0]) {
                        waves[0] = siege.wave();
                        System.out.println("[phase] wave " + siege.wave() + "/" + siege.waves() + " of " + siege.attackers().size() + ", villagers " + people(level, village[0]));
                    }
                    if (siege != null && level.getGameTime() % 100 < 2) {
                        List.copyOf(siege.attackers()).forEach(mob -> mob.kill(level));
                    }
                    return siege == null;
                });
                onLevel(world, level -> {
                    long spent = Outbreak.clock(level.getServer()).spent();
                    check(over && waves[0] == 3, "the siege " + (over ? "ended after " : "goes on after ") + waves[0] + " waves");
                    check(player(level).hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "nobody thanked the player");
                    check(spent < Outbreak.DAY * 0.7, "the clock was not pushed back: " + spent);
                    clearParasites(level);
                });
            } else {
                check(until(context, world, 1400, level -> Siege.current() != null && Siege.current().wave() == 1 && Siege.current().attackers().stream()
                        .anyMatch(mob -> mob.blockPosition().closerThan(Siege.current().center(), 26))), "the first wave does not reach the village");
                shot(context, "siege");
                context.waitTicks(200);
                shot(context, "siege_later");
                int[] before = new int[1];
                onLevel(world, level -> before[0] = people(level, village[0]));
                boolean blood = until(context, world, 1200, level -> people(level, village[0]) < before[0]);
                onLevel(world, level -> System.out.println("[phase] villagers " + before[0] + " -> " + people(level, village[0])));
                check(blood, "the parasites do not harm anybody in the village");
                shot(context, "siege_blood");
                onLevel(world, level -> level.getEntitiesOfClass(AbstractVillager.class, new AABB(village[0]).inflate(150)).forEach(Entity::discard));
                context.waitTicks(30);
                onLevel(world, level -> {
                    check(Siege.current() == null, "the siege of an empty village goes on");
                    check(Outbreak.clock(level.getServer()).spent() > Outbreak.DAY * 1.4, "the fall of a village did not hurry the clock: " + Outbreak.clock(level.getServer()));
                    clear(level);
                });
            }
        }
    }

    /** Whoever sees them rings the bell, the others hide, some burn what came and the ground below it, and a cleric heals. */
    private static void watch(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos[] at = new BlockPos[2];
        onLevel(world, level -> at[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT));
        world.getServer().runCommand("tp @p " + at[0].getX() + " " + (FLAT + 20) + " " + (at[0].getZ() + 20) + " 180 40");
        world.getServer().runCommand("gamerule hollowstar:outbreak_speed 0");
        onLevel(world, level -> {
            player(level).setGameMode(GameType.SPECTATOR);
            Outbreak.set(level.getServer(), Phase.OUTBREAK);
        });
        context.waitTicks(200);
        List<Villager> people = new ArrayList<>();
        onLevel(world, level -> {
            at[1] = level.getPoiManager().findClosest(type -> type.is(PoiTypes.MEETING), at[0], 80, PoiManager.Occupancy.ANY).orElseThrow();
            level.getEntitiesOfClass(Mob.class, new AABB(at[1]).inflate(100)).forEach(Entity::discard);
            for (int i = 0; i < 12; i++) {
                people.add((Villager) spawn(level, EntityTypes.VILLAGER, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at[1].offset(i % 4 * 3 - 5, 0, i / 4 * 4 + 3))));
            }
            Villager cleric = people.getFirst();
            cleric.setVillagerData(cleric.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.CLERIC));
            cleric.setVillagerXp(10);
        });
        context.waitTicks(60);
        onLevel(world, level -> {
            check(people.stream().noneMatch(Watch::isGuard), "somebody stands guard for nothing");
            for (int i = 0; i < 3; i++) {
                Infection.turn(spawn(level, EntityTypes.COW, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at[1].offset(28, 0, 3 * i))), 2);
            }
        });
        boolean rung = until(context, world, 400, level -> people.stream().filter(one -> one.getBrain().hasMemoryValue(MemoryModuleType.HEARD_BELL_TIME)).count() >= 8);
        onLevel(world, level -> System.out.println("[watch] rung " + rung + " with the first one " + parasites(level, at[1]).stream().mapToDouble(one -> Math.sqrt(one.blockPosition().distSqr(at[1]))).min() + " blocks from the bell"));
        check(rung, "nobody rings the bell");
        check(until(context, world, 60, level -> people.stream().filter(Watch::isGuard).count() == 3), "of twelve people " + people.stream().filter(Watch::isGuard).count() + " stand guard");
        boolean fire = until(context, world, 300, level -> people.stream().anyMatch(one -> Watch.isGuard(one) && one.isUsingItem()));
        check(fire, "no guard burns anything");
        people.stream().filter(Villager::isUsingItem).findFirst().ifPresent(guard -> look(world, guard, 3, 4));
        for (int i = 0; i < 6; i++) {
            context.waitTicks(3);
            shot(context, "watch_fire_" + i);
        }
        int[] inside = new int[2];
        for (int i = 0; i < 40; i++) {
            context.waitTicks(5);
            onLevel(world, level -> {
                inside[0] = Math.max(inside[0], (int) people.stream().filter(one -> !Watch.isGuard(one) && one.isAlive() && !level.canSeeSky(one.blockPosition())).count());
                inside[1] = Math.max(inside[1], (int) people.stream().filter(one -> !Watch.isGuard(one) && one.isAlive() && one.getBrain().hasMemoryValue(MemoryModuleType.HIDING_PLACE)).count());
            });
        }
        onLevel(world, level -> System.out.println("[watch] " + inside[1] + " on their way to a house, " + inside[0] + " under a roof, " + parasites(level, at[1]).size() + " parasites left, " + people.stream().filter(one -> healthy(one)).count() + " people healthy"));
        check(inside[1] >= 7 && inside[0] >= 3, "only " + inside[1] + " run to a house and " + inside[0] + " get there"); // the guards are often faster
        check(until(context, world, 1200, level -> parasites(level, at[1]).isEmpty()), "the guards do not get rid of three cows");
        onLevel(world, level -> System.out.println("[watch] the end: " + people.stream().filter(one -> healthy(one)).count() + " people healthy, serum " + Watch.serum(people.getFirst())));

        onLevel(world, level -> { // one of them falls ill
            people.removeIf(one -> !healthy(one));
            people.getFirst().removeAttached(ModAttachments.SERUM);
            people.get(1).snapTo(people.getFirst().position().add(9, 0, 0));
            Infection.infect(people.get(1));
        });
        Villager cleric = people.getFirst();
        check(Watch.isHealer(cleric), "the cleric is gone");
        look(world, cleric, 2, 3);
        context.waitTicks(25);
        shot(context, "watch_cleric");
        check(until(context, world, 340, level -> !Infection.isTurning(people.get(1)) && people.get(1).isAlive() && Watch.serum(cleric) == Watch.SERUM - 1), "the cleric does not heal: " + people.get(1) + ", serum " + Watch.serum(cleric));
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CURATIVE_SERUM, 2));
            UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, cleric, null);
            check(Watch.serum(cleric) == Watch.SERUM && player.getMainHandItem().getCount() == 1, "the cleric took no serum: " + Watch.serum(cleric) + " and " + player.getMainHandItem());
            player.setGameMode(GameType.SPECTATOR);
            at[0] = BlockPos.betweenClosedStream(at[1].atY(FLAT - 1).offset(-24, 0, -24), at[1].atY(FLAT - 1).offset(24, 0, 24)).map(BlockPos::immutable).filter(ground -> BlockPos.betweenClosedStream(ground.offset(-3, 0, -3), ground.offset(3, 0, 3))
                    .allMatch(pos -> level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) == FLAT)).findFirst().orElseThrow();
            BlockPos.betweenClosed(at[0].offset(-2, 0, -2), at[0].offset(2, 0, 2)).forEach(pos -> Taint.set(level, pos, 1));
            people.subList(1, 4).forEach(one -> one.snapTo(at[0].getX() + 6, FLAT, at[0].getZ() + 0.5));
        });
        check(until(context, world, 200, level -> people.stream().anyMatch(one -> Watch.isGuard(one) && one.isUsingItem())), "nobody burns the ground");
        people.stream().filter(Watch::isGuard).findFirst().ifPresent(guard -> look(world, guard, 3, 3));
        for (int i = 0; i < 4; i++) {
            context.waitTicks(4);
            shot(context, "watch_burns_" + i);
        }
        boolean clean = until(context, world, 1600, level -> BlockPos.betweenClosedStream(at[0].offset(-2, 0, -2), at[0].offset(2, 0, 2)).noneMatch(pos -> Taint.stage(level, pos) > 0));
        onLevel(world, level -> System.out.println("[watch] infected ground left: " + BlockPos.betweenClosedStream(at[0].offset(-9, -3, -9), at[0].offset(9, 3, 9)).filter(pos -> Taint.stage(level, pos) > 0)
                .map(pos -> pos.toShortString() + " " + Taint.stage(level, pos)).toList() + ", guards " + people.stream().filter(Watch::isGuard).map(Entity::blockPosition).toList()));
        check(clean, "infected ground stays in the village");
        people.stream().filter(Watch::isGuard).findFirst().ifPresent(guard -> look(world, guard, 2, 4));
        context.waitTicks(20);
        shot(context, "watch_clean");
        check(until(context, world, 2400, level -> people.stream().noneMatch(Watch::isGuard)), "they never put the flamethrowers away");
        onLevel(world, PhaseTest::clear);
    }

    private static boolean healthy(Villager one) {
        return one.isAlive() && !Infection.isParasite(one) && !Infection.isTurning(one);
    }

    private static List<Mob> parasites(ServerLevel level, BlockPos around) {
        return level.getEntitiesOfClass(Mob.class, new AABB(around).inflate(90), one -> one.isAlive() && Infection.isParasite(one));
    }

    private static void look(TestSingleplayerContext world, Entity at, int side, int before) {
        world.getServer().runCommand("execute at " + at.getUUID() + " run tp @p ^" + side + " ^1.5 ^" + before + " facing entity " + at.getUUID() + " eyes");
    }

    /** A village under the star, seen by somebody who stands in its street. */
    private static void scenes(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(mc -> mc.options.renderDistance().set(VIEW));
        BlockPos[] village = new BlockPos[1];
        onLevel(world, level -> village[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT));
        world.getServer().runCommand("tp @p " + village[0].getX() + " " + (FLAT + 3) + " " + (village[0].getZ() + 30) + " 180 -14");
        onLevel(world, level -> {
            player(level).getAbilities().flying = true;
            player(level).onUpdateAbilities();
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        context.waitTicks(260);
        List<EntityType<? extends Mob>> cast = List.of(EntityTypes.ZOMBIE, EntityTypes.COW, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.PIG, EntityTypes.CREEPER, EntityTypes.SHEEP, EntityTypes.HUSK, EntityTypes.ENDERMAN);
        for (String[] scene : new String[][]{{"5", "6000"}, {"7", "12600"}, {"8", "12900"}, {"9", "6000"}, {"10", "12900"}}) {
            int number = Integer.parseInt(scene[0]);
            world.getServer().runCommand("time set " + scene[1]);
            onLevel(world, level -> {
                clearParasites(level);
                Outbreak.set(level.getServer(), Phase.of(number));
                for (int i = 0; i < cast.size(); i++) {
                    double across = (i - 4) * 3.4 + (i % 2) * 1.3;
                    BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(village[0].getX() + across, 0, village[0].getZ() + 12 - (i * 5) % 11));
                    Mob one = Infection.take(spawn(level, cast.get(i), pos), Math.min(Phase.of(number).maxStage(), 2 + i % 3));
                    one.setAttached(ModAttachments.MARCH, March.at(village[0].south(40)));
                }
            });
            context.waitTicks(3);
            context.runOnClient(mc -> HollowStarSky.show(number));
            for (int shot = 0; shot < 3; shot++) {
                context.waitTicks(shot == 0 ? 30 : 22);
                shot(context, "scene_%02d_%d".formatted(number, shot));
            }
        }
    }

    private static int people(ServerLevel level, BlockPos village) {
        return level.getEntitiesOfClass(AbstractVillager.class, new AABB(village.atY(FLAT)).inflate(80), villager -> villager.isAlive() && !Infection.isParasite(villager) && !Infection.isTurning(villager)).size();
    }

    // ------------------------------------------------------------ the sky

    private static void sky(ClientGameTestContext context, boolean film) {
        context.runOnClient(mc -> {
            mc.options.renderDistance().set(VIEW);
            mc.options.simulationDistance().set(8);
        });
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> {
            ui.setSeed("hollow star");
            ui.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
        }).create()) {
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                    "difficulty hard", "time set 6000", "weather clear", "kill @e[type=!player]")) {
                world.getServer().runCommand(command);
            }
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
            Vec3[] spot = new Vec3[1];
            onLevel(world, level -> spot[0] = lookout(level));
            world.getServer().runCommand("tp @p " + spot[0].x + " " + spot[0].y + " " + spot[0].z + " 180 -17");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(40);
            world.getConnection().waitForChunksRender(false, 1200);
            if (film) {
                film(context, world);
                return;
            }
            for (Phase phase : Phase.values()) {
                onLevel(world, level -> Outbreak.set(level.getServer(), phase));
                context.waitTicks(3);
                context.runOnClient(mc -> HollowStarSky.show(phase.number()));
                context.waitTicks(phase.number() >= 5 ? 70 : 12); // the flakes need a moment
                shot(context, "sky_day_%02d".formatted(phase.number()));
                System.out.println("[phase] sky " + phase.number() + ": " + context.computeOnClient(mc -> mc.getFps()) + " fps");
            }
            for (String[] time : new String[][]{{"dusk", "12700"}, {"night", "18000"}}) {
                world.getServer().runCommand("time set " + time[1]);
                for (int number : new int[]{0, 1, 3, 5, 7, 8, 10}) {
                    onLevel(world, level -> Outbreak.set(level.getServer(), Phase.of(number)));
                    context.waitTicks(3);
                    context.runOnClient(mc -> HollowStarSky.show(number));
                    context.waitTicks(20);
                    shot(context, "sky_" + time[0] + "_%02d".formatted(number));
                }
            }
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("weather rain");
            context.waitTicks(130);
            for (int number : new int[]{2, 8}) {
                onLevel(world, level -> Outbreak.set(level.getServer(), Phase.of(number)));
                context.waitTicks(3);
                context.runOnClient(mc -> HollowStarSky.show(number));
                context.waitTicks(20);
                shot(context, "sky_rain_%02d".formatted(number));
            }
            // the words, as a player sees them
            world.getServer().runCommand("weather clear");
            context.getInput().pressKey(options -> options.keyToggleGui);
            onLevel(world, level -> Outbreak.set(level.getServer(), Phase.BLOOD_SKY));
            context.waitTicks(130);
            context.runOnClient(mc -> HollowStarSky.show(7));
            onLevel(world, level -> Outbreak.enter(level.getServer(), Phase.HIVE_LORDS));
            context.waitTicks(50);
            shot(context, "sky_title");
        }
    }

    /** A month in half a minute. */
    private static void film(ClientGameTestContext context, TestSingleplayerContext world) {
        int frames = 620;
        onLevel(world, level -> Outbreak.set(level.getServer(), Phase.DOOMSDAY));
        context.waitTicks(2);
        for (int i = 0; i < frames; i++) {
            double mood = Mth.clamp((i - 20) * 10.0 / (frames - 120), 0, 10);
            context.runOnClient(mc -> HollowStarSky.show(mood));
            context.waitTicks(1);
            context.takeScreenshot(TestScreenshotOptions.of("film_%04d".formatted(i)).disableCounterPrefix().withSize(1280, 720));
        }
    }

    /** Open ground with a free view to the north. */
    private static Vec3 lookout(ServerLevel level) {
        BlockPos home = player(level).blockPosition();
        Vec3 best = null;
        double least = Double.MAX_VALUE;
        for (int x = -96; x <= 96; x += 6) {
            for (int z = -96; z <= 96; z += 6) {
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, home.offset(x, 0, z));
                double blocked = level.getFluidState(pos.below()).isEmpty() ? 0 : 50;
                for (int d = 2; d < 80; d += 3) {
                    for (int side = -d / 2; side <= d / 2; side += Math.max(2, d / 6)) {
                        int high = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX() + side, pos.getZ() - d);
                        blocked += Math.max(0, high - pos.getY() - 2) / (double) d;
                    }
                }
                blocked -= pos.getY() * 0.02;
                if (blocked < least) {
                    least = blocked;
                    best = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                }
            }
        }
        System.out.println("[phase] lookout " + best + " blocked " + least);
        return best;
    }

    // ------------------------------------------------------------ helpers

    /** The ground of a superflat world. */
    private static final int FLAT = -60;

    private static BlockPos at(ServerLevel level, int x, int z) {
        BlockPos pos = player(level).blockPosition();
        return new BlockPos(pos.getX() + x, FLAT, pos.getZ() + z);
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(mob);
        return mob;
    }

    private static List<Mob> parasites(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, new AABB(player(level).blockPosition()).inflate(200), mob -> mob.isAlive() && Infection.isParasite(mob));
    }

    private static void clearParasites(ServerLevel level) {
        parasites(level).forEach(Entity::discard);
    }

    private static void clear(ServerLevel level) {
        level.getEntitiesOfClass(Entity.class, new AABB(player(level).blockPosition()).inflate(250), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
    }

    private static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(((MinecraftServer) server).overworld()));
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
            System.out.println("[phase] PROBLEM: " + problem);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
