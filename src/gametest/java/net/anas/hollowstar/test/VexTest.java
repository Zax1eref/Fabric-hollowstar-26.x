package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import static net.anas.hollowstar.test.InfectionTest.FAILURES;
import static net.anas.hollowstar.test.InfectionTest.FLOOR;
import static net.anas.hollowstar.test.InfectionTest.check;
import static net.anas.hollowstar.test.InfectionTest.onLevel;
import static net.anas.hollowstar.test.InfectionTest.sturdy;

/** A vex has no body that a wall or the ground could stop, so everything a parasite does has to work without them. */
public class VexTest implements FabricClientGameTest {
    private static final int WIDE = 40;
    /** Ticks at which each one has touched or shot somebody. */
    private static final Map<Entity, List<Long>> BLOWS = new HashMap<>();
    private static final Map<Entity, List<Long>> SWORDS = new HashMap<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.equals("vex")) {
            return;
        }
        NormalView.apply(context);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((hurt, source, base, taken, blocked) -> {
            if (source.getEntity() instanceof Vex vex) {
                (source.getDirectEntity() == vex ? BLOWS : SWORDS).computeIfAbsent(vex, v -> new ArrayList<>()).add(hurt.level().getGameTime());
                hurt.removeAttached(ModAttachments.TURNS_AT); // nobody goes on hitting somebody who has fallen ill
            }
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("time set 5000", "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "difficulty hard", "gamerule hollowstar:outbreak_speed 0")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-WIDE, FLOOR - 7, -WIDE, WIDE, FLOOR, WIDE)) {
                    level.setBlock(pos, InfectionTest.GROUND, Block.UPDATE_CLIENTS);
                }
                InfectionTest.player(level).setGameMode(GameType.SPECTATOR);
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
            });
            for (int round = 0; round < Integer.parseInt(System.getenv().getOrDefault("SHOWCASE_ROUNDS", "1")); round++) {
                for (int stage = 1; stage <= 4; stage++) {
                    hunts(context, world, stage);
                }
            }
            walls(context, world);
            people(context, world);
            cocoons(context, world);
            falls(context, world);
            eats(context, world);
            marches(context, world);
            idles(context, world);
            outlives(context, world);
            melts(context, world);
            onLevel(world, InfectionTest::clear);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static void say(String text, Object... values) {
        System.out.println("[infection] vex " + String.format(Locale.ROOT, text, values));
    }

    private static <T extends Mob> T put(ServerLevel level, EntityType<T> type, double x, double y, double z) {
        T mob = InfectionTest.spawn(level, type, x, z, 0);
        mob.snapTo(mob.getX(), FLOOR + 1 + y, mob.getZ(), 0, 0);
        return mob;
    }

    /** Vexes that have been taken, in a row. */
    private static List<Vex> row(ServerLevel level, int stage, int amount, double y, double z) {
        InfectionTest.clear(level);
        BLOWS.clear();
        SWORDS.clear();
        List<Vex> row = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            Vex vex = put(level, EntityTypes.VEX, (i - (amount - 1) / 2.0) * 6, y, z);
            vex.finalizeSpawn(level, level.getCurrentDifficultyAt(vex.blockPosition()), EntitySpawnReason.COMMAND, null);
            if (stage > 0) {
                Infection.turn(vex, stage);
            }
            row.add(vex);
        }
        return row;
    }

    private static Mob victim(ServerLevel level, double x, double z) {
        Mob prey = put(level, EntityTypes.VILLAGER, x, 0, z);
        prey.setNoAi(true);
        sturdy(prey);
        return prey;
    }

    private static void ticks(ClientGameTestContext context, TestSingleplayerContext world, int ticks, int step, Consumer<ServerLevel> look) {
        for (int t = 0; t < ticks; t += step) {
            context.waitTicks(step);
            onLevel(world, look);
        }
    }

    private static int blows(Entity vex) {
        return BLOWS.getOrDefault(vex, List.of()).size();
    }

    /** Everyone has a victim in front of it. */
    private static void hunts(ClientGameTestContext context, TestSingleplayerContext world, int stage) {
        List<Vex> row = new ArrayList<>();
        long[] begin = new long[1];
        double[] high = new double[1];
        onLevel(world, level -> {
            row.addAll(row(level, stage, 10, 1, 6));
            for (int i = 0; i < 10; i++) {
                victim(level, (i - 4.5) * 6, -1);
            }
            begin[0] = level.getGameTime();
        });
        Map<Vex, StringBuilder> way = new HashMap<>();
        ticks(context, world, 400, 20, level -> row.forEach(vex -> {
            high[0] = Math.max(high[0], vex.getY() - FLOOR);
            way.computeIfAbsent(vex, v -> new StringBuilder()).append(String.format(Locale.ROOT, " %.1f/%.1f/%.1f%s%s%s", vex.getX(), vex.getY() - FLOOR, vex.getZ(),
                    vex.getTarget() == null ? "" : "t" + vex.getTarget().getBlockX(), Moves.isBusy(vex) ? "m" : "", vex.isAlive() ? "" : "dead"));
        }));
        onLevel(world, level -> {
            List<Integer> all = row.stream().map(VexTest::blows).toList();
            List<Integer> swords = row.stream().map(vex -> SWORDS.getOrDefault(vex, List.of()).size()).toList();
            List<Long> first = row.stream().map(vex -> BLOWS.getOrDefault(vex, List.of(begin[0] - 1)).getFirst() - begin[0]).toList();
            say("stage %d, blows in 20 s: %s, swords: %s, first blow after: %s, highest %.1f", stage, all, swords, first, high[0]);
            List<Vex> idle = row.stream().filter(vex -> blows(vex) < 5 && (vex.getTarget() == null || !vex.closerThan(vex.getTarget(), 3))).toList(); // where two strike at one, only one counts
            idle.forEach(vex -> say("%d was at%s", row.indexOf(vex), way.get(vex)));
            check(idle.isEmpty(), "vexes of stage " + stage + " struck only " + all + " times in 20 seconds");
            check(stage == 1 || swords.stream().mapToInt(n -> n).sum() > 0, "vexes of stage " + stage + " threw their swords only " + swords);
        });
        InfectionTest.camera(world, 20, 7);
        context.waitTicks(3);
        InfectionTest.shot(context, "vex_hunt_" + stage);
    }

    /** Somebody shuts the door behind himself, which is of no use against these. Nor do they need to break anything. */
    private static void walls(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Vex> row = new ArrayList<>();
        onLevel(world, level -> {
            row.addAll(row(level, 4, 1, 1, 9));
            victim(level, 0, 0);
        });
        InfectionTest.until(context, world, 60, level -> row.getFirst().getTarget() != null);
        long[] begin = new long[1];
        int[] built = new int[1];
        onLevel(world, level -> {
            InfectionTest.box(level, 0, 0, 3, 4, Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState());
            built[0] = stones(level);
            row.getFirst().snapTo(0.5, FLOOR + 2, 9.5);
            begin[0] = level.getGameTime();
        });
        ticks(context, world, 400, 100, level -> {
        });
        onLevel(world, level -> {
            int stone = stones(level);
            for (BlockPos pos : BlockPos.betweenClosed(-4, FLOOR + 1, -4, 4, FLOOR + 6, 4)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            long hits = BLOWS.getOrDefault(row.getFirst(), List.of()).stream().filter(t -> t > begin[0]).count();
            say("behind walls: %d blows, %d of %d stones left", hits, stone, built[0]);
            check(stone == built[0], "a vex broke " + (built[0] - stone) + " blocks although it goes right through them");
            check(hits >= 4, "a vex struck somebody behind a wall only " + hits + " times");
        });
    }

    private static int stones(ServerLevel level) {
        int stone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-4, FLOOR + 1, -4, 4, FLOOR + 6, 4)) {
            stone += level.getBlockState(pos).is(Blocks.STONE) ? 1 : 0;
        }
        return stone;
    }

    private static void people(ClientGameTestContext context, TestSingleplayerContext world) {
        for (int stage : new int[]{1, 4}) {
            List<Vex> row = new ArrayList<>();
            onLevel(world, level -> {
                row.addAll(row(level, stage, 4, 1, 8));
                ServerPlayer player = InfectionTest.player(level);
                player.teleportTo(0.5, FLOOR + 1, 0.5);
                player.setGameMode(GameType.SURVIVAL);
                sturdy(player);
            });
            ticks(context, world, 400, 20, level -> {
                ServerPlayer player = InfectionTest.player(level);
                player.setHealth(1024);
                player.removeAttached(ModAttachments.PLAYER_INFECTION);
            });
            onLevel(world, level -> {
                List<Integer> all = row.stream().map(VexTest::blows).toList();
                say("stage %d against a player, blows in 20 s: %s, swords: %s", stage, all, SWORDS.values().stream().mapToInt(List::size).sum());
                check(all.stream().mapToInt(n -> n).sum() >= 15, "vexes of stage " + stage + " struck a player only " + all + " times"); // only one blow in half a second counts
                InfectionTest.player(level).setGameMode(GameType.SPECTATOR);
                int holes = 0;
                for (BlockPos pos : BlockPos.betweenClosed(-WIDE, FLOOR, -WIDE, WIDE, FLOOR, WIDE)) {
                    holes += level.getBlockState(pos).isAir() ? 1 : 0;
                }
                check(holes == 0, "vexes have dug " + holes + " holes on their way through the air");
            });
        }
    }

    private static void cocoons(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Vex> row = new ArrayList<>();
        double[] low = {99};
        onLevel(world, level -> {
            row.addAll(row(level, 1, 5, 5, 0));
            row.forEach(Infection::spin);
        });
        InfectionTest.camera(world, 12, 4);
        ticks(context, world, Infection.COCOON_TICKS + 10, 10, level -> row.forEach(vex -> low[0] = Math.min(low[0], vex.getY() - FLOOR - 1)));
        onLevel(world, level -> {
            say("cocoon: lowest %.1f above the ground, stages %s", low[0], row.stream().map(Infection::stage).toList());
            check(low[0] > -0.6, String.format(Locale.ROOT, "a vex in its cocoon sinks to %.1f", low[0]));
            check(row.stream().allMatch(vex -> vex.isAlive() && Infection.stage(vex) == 2), "not every vex came out of its cocoon");
        });
    }

    /** While a larva takes them over. The other three fly as well, but not through walls. */
    private static void falls(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Mob> row = new ArrayList<>();
        onLevel(world, level -> {
            row.addAll(row(level, 0, 2, 4, 0));
            row.add(put(level, EntityTypes.BEE, 8, 4, 0));
            row.add(put(level, EntityTypes.ALLAY, -8, 4, 0));
            row.add(put(level, EntityTypes.PHANTOM, 13, 4, 0));
            row.forEach(Infection::infect);
        });
        InfectionTest.camera(world, 14, 4);
        context.waitTicks(Infection.FALLS + 100);
        InfectionTest.shot(context, "vex_falls");
        onLevel(world, level -> {
            say("taken over: lies %s above the ground (vex, vex, bee, allay, phantom)", row.stream().map(mob -> String.format(Locale.ROOT, "%.1f", mob.getY() - FLOOR - 1)).toList());
            row.forEach(mob -> say("%s lies on %s", mob.getType().toShortString(), level.getBlockState(BlockPos.containing(mob.position().add(0, -0.1, 0)))));
            check(row.stream().allMatch(mob -> level.noCollision(mob) && !level.noCollision(mob, mob.getBoundingBox().move(0, -0.1, 0))), "what flies does not fall to the ground when it is taken over");
        });
        context.waitTicks(Infection.TURNING_TICKS - Infection.FALLS - 90);
        onLevel(world, level -> check(row.stream().limit(2).allMatch(vex -> vex.isAlive() && Infection.stage(vex) > 0), "a vex did not turn"));
    }

    private static void eats(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Vex> row = new ArrayList<>();
        onLevel(world, level -> {
            row.addAll(row(level, 1, 5, 3, 7));
            for (int i = 0; i < 5; i++) {
                Carcass carcass = ModEntities.CARCASS.create(level, EntitySpawnReason.COMMAND);
                carcass.snapTo(0.5 + (i - 2) * 6, FLOOR + 1, 0.5);
                level.addFreshEntity(carcass);
            }
        });
        ticks(context, world, 500, 100, level -> {
        });
        onLevel(world, level -> {
            List<Integer> eaten = row.stream().map(vex -> vex.getAttachedOrElse(ModAttachments.BIOMASS, 0)).toList();
            say("ate in 25 s: %s", eaten);
            check(eaten.stream().mapToInt(n -> n).sum() > 0 && InfectionTest.count(level, Carcass.class) == 0, "vexes leave carcasses lying about, they ate " + eaten);
        });
    }

    private static void marches(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Vex> row = new ArrayList<>();
        BlockPos goal = new BlockPos(0, FLOOR + 1, -30);
        onLevel(world, level -> {
            row.addAll(row(level, 1, 5, 1, 30));
            row.forEach(vex -> {
                vex.setBoundOrigin(vex.blockPosition()); // as if an evoker had called it
                vex.setAttached(ModAttachments.MARCH, March.at(goal));
            });
        });
        ticks(context, world, 500, 100, level -> {
        });
        onLevel(world, level -> {
            List<Long> left = row.stream().map(vex -> Math.round(vex.position().distanceTo(Vec3.atBottomCenterOf(goal)))).toList();
            say("marched for 25 s, still to go of 60: %s", left);
            check(left.stream().allMatch(n -> n < 16), "vexes do not march, still to go: " + left);
        });
    }

    private static void idles(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Vex> row = new ArrayList<>();
        int far = 300; // beside the platform, where there is ground everywhere, and under it nothing for a long way
        onLevel(world, level -> InfectionTest.player(level).teleportTo(far, ground(level, far, 0) + 12, 0));
        context.waitTicks(60);
        onLevel(world, level -> {
            row.addAll(row(level, 1, 8, 1, 0));
            row.forEach(vex -> vex.snapTo(far + vex.getX(), ground(level, far, 0) + 1, vex.getZ()));
        });
        for (int minute = 1; minute <= 3; minute++) {
            ticks(context, world, 1200, 400, level -> {
            });
            int now = minute;
            onLevel(world, level -> {
                List<Long> heights = row.stream().map(vex -> Math.round(vex.getY() - ground(level, vex.getX(), vex.getZ()))).toList();
                say("idle for %d min, heights %s, away %s", now, heights, row.stream().map(vex -> Math.round(Math.hypot(vex.getX() - far, vex.getZ()))).toList());
                check(heights.stream().allMatch(n -> n > -6 && n < 14), "idle vexes drift away to " + heights);
            });
        }
    }

    private static int ground(ServerLevel level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    /** What an evoker calls has only a minute or two to live, a parasite has not. */
    private static void outlives(ClientGameTestContext context, TestSingleplayerContext world) {
        InfectionTest.camera(world, 14, 4); // back again, nothing lives where nobody is
        context.waitTicks(60);
        List<Vex> row = new ArrayList<>();
        onLevel(world, level -> {
            row.addAll(row(level, 0, 3, 1, 0));
            row.forEach(vex -> {
                vex.setLimitedLife(60);
                Infection.turn(vex, 1);
            });
        });
        ticks(context, world, 700, 100, level -> {
        });
        onLevel(world, level -> {
            say("called by an evoker, health after 35 s: %s", row.stream().map(vex -> vex.isAlive() ? vex.getHealth() : 0).toList());
            check(row.stream().allMatch(vex -> vex.getHealth() == vex.getMaxHealth()), "a taken vex still starves after its time is up");
        });
    }

    private static void melts(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            Outbreak.set(level.getServer(), Phase.MASS_MUTATION);
            for (Vex vex : row(level, 4, 3, 1, 0)) {
                vex.snapTo(vex.getX() * 2, vex.getY(), vex.getZ());
                vex.setAttached(ModAttachments.BIOMASS, Ascent.MELTS);
            }
        });
        boolean melted = InfectionTest.until(context, world, 700, level -> InfectionTest.count(level, Chrysalis.class) + InfectionTest.count(level, Apex.class) > 0);
        say("three grown ones melted together: %s", melted);
        check(melted, "three grown vexes do not melt together");
    }
}
