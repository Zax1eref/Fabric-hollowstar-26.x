package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.MoveBook;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.moves.Performance;
import net.anas.hollowstar.moves.Stance;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

import static net.anas.hollowstar.test.InfectionTest.*;

/** The special moves: every mob uses its own on stage 2, 3 and 4, and there is a way out of each kind of attack. */
public class MoveTest implements FabricClientGameTest {
    private static final int APART = 34;
    private static final int EDGE = APART + 21;
    private static final int DEPTH = 8;
    private static final String SOME = System.getenv("SHOWCASE_MOBS");

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("moves")) {
            return;
        }
        NormalView.apply(context);
        FAILURES.clear();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule hollowstar:meteors false", "difficulty normal", "time set 18000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.SPECTATOR));
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (int stage = 2; stage <= 4; stage++) {
                if (only == null || only.equals("moves") || only.equals("moves-" + stage)) {
                    everyMove(context, world, stage);
                }
            }
            if (only == null || only.equals("moves") || only.equals("moves-nature")) {
                nature(context, world);
            }
            if (only == null || only.equals("moves") || only.equals("moves-rules")) {
                rules(context, world);
            }
            if (only == null || only.equals("moves") || only.equals("moves-looks")) {
                looks(context, world);
            }
            onLevel(world, InfectionTest::clear);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    // ------------------------------------------------------------ helpers

    private static void say(String text) {
        System.out.println("[moves] " + text);
    }

    static String name(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    private static List<EntityType<? extends Mob>> everybody(ServerLevel level) {
        List<EntityType<? extends Mob>> all = new ArrayList<>(hosts(level));
        all.add(ModEntities.RISEN_PLAYER);
        if (SOME != null) {
            all.removeIf(type -> !List.of(SOME.split(",")).contains(name(type)));
        }
        return all;
    }

    private static boolean wet(Mob mob) {
        return !(mob instanceof net.minecraft.world.entity.monster.zombie.Drowned) && (Locomotion.swims(mob) || mob.is(net.minecraft.tags.EntityTypeTags.AQUATIC));
    }

    /** A flat field, or one that is under water. */
    static void field(ServerLevel level, int edge, boolean water) {
        clear(level);
        BlockState inside = (water ? Blocks.WATER : Blocks.AIR).defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(-edge, FLOOR, -edge, edge, FLOOR + DEPTH, edge)) {
            boolean wall = Math.abs(pos.getX()) == edge || Math.abs(pos.getZ()) == edge;
            BlockState state = pos.getY() == FLOOR ? GROUND : wall ? Blocks.BARRIER.defaultBlockState() : inside;
            if (level.getBlockState(pos) != state) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    static Mob parasite(ServerLevel level, EntityType<? extends Mob> type, int stage, double x, double z, float turn) {
        Mob mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.setPersistenceRequired();
        place(mob, 0.5 + x, 0.5 + z, turn);
        if (mob.is(net.minecraft.tags.EntityTypeTags.BURN_IN_DAYLIGHT)) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
        }
        if (type == ModEntities.RISEN_PLAYER) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }
        if (mob instanceof AbstractCubeMob cube) {
            cube.setSize(2, true);
        }
        level.addFreshEntity(mob);
        if (mob instanceof Parasite || type == ModEntities.RISEN_PLAYER) {
            Infection.setStage(mob, stage);
        } else {
            mob = Infection.turn(mob, stage);
        }
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    /** Stands there and lets everything happen. */
    static Mob dummy(ServerLevel level, EntityType<? extends Mob> type, double x, double z) {
        Mob prey = spawn(level, type, x, z, 90);
        prey.removeFreeWill();
        sturdy(prey);
        return prey;
    }

    // ------------------------------------------------------------ every mob

    private static final class Trial {
        EntityType<? extends Mob> type;
        Move move;
        Mob mob;
        Mob prey;
        Vec3 from;
        long start;
        long end = -1;
        float dealt;
        boolean stunned;
    }

    private static void everyMove(ClientGameTestContext context, TestSingleplayerContext world, int stage) {
        List<EntityType<? extends Mob>> dry = new ArrayList<>();
        List<EntityType<? extends Mob>> wet = new ArrayList<>();
        onLevel(world, level -> {
            Set<String> names = new HashSet<>();
            for (EntityType<? extends Mob> type : everybody(level)) {
                check(MoveBook.has(type), name(type) + " has no move of its own");
                check(names.add(MoveBook.of(type).name()), name(type) + " has the same move as another mob: " + MoveBook.of(type).name());
                (wet(type.create(level, EntitySpawnReason.COMMAND)) ? wet : dry).add(type);
            }
            say(names.size() + " different moves");
        });
        TreeMap<String, Float> dealt = new TreeMap<>();
        // whoever misses gets two more chances, because some shots are not aimed well on purpose
        List<EntityType<? extends Mob>> missed = List.copyOf(dry);
        List<EntityType<? extends Mob>> missedInWater = List.copyOf(wet);
        for (int round = 0; round < 3; round++) {
            missed = trials(context, world, stage, missed, false, dealt);
            missedInWater = trials(context, world, stage, missedInWater, true, dealt);
        }
        missed.forEach(type -> check(false, name(type) + " never hurts anybody with " + MoveBook.of(type).name() + " on stage " + stage));
        missedInWater.forEach(type -> check(false, name(type) + " never hurts anybody with " + MoveBook.of(type).name() + " on stage " + stage));
        StringBuilder line = new StringBuilder("damage on stage " + stage + ":");
        dealt.forEach((name, d) -> line.append(String.format(Locale.ROOT, " %s %.0f,", name, d)));
        for (int i = 0; i < line.length(); i += 330) {
            say(stage + "." + (char) ('a' + i / 330) + " " + line.substring(i, Math.min(line.length(), i + 330)));
        }
    }

    private static List<EntityType<? extends Mob>> trials(ClientGameTestContext context, TestSingleplayerContext world, int stage, List<EntityType<? extends Mob>> types, boolean water, TreeMap<String, Float> dealt) {
        List<EntityType<? extends Mob>> missed = new ArrayList<>();
        for (int first = 0; first < types.size(); first += 9) {
            List<EntityType<? extends Mob>> batch = types.subList(first, Math.min(types.size(), first + 9));
            List<Trial> trials = new ArrayList<>();
            onLevel(world, level -> {
                field(level, EDGE, water);
                for (int i = 0; i < batch.size(); i++) {
                    Trial t = new Trial();
                    t.type = batch.get(i);
                    t.move = MoveBook.of(t.type);
                    double x = (i % 3 - 1) * APART - 4;
                    double z = (i / 3 - 1) * APART;
                    t.mob = parasite(level, t.type, stage, x, z, -90);
                    double gap = Math.clamp(5, t.move.near() + 0.8, Math.max(1, t.move.far() * 0.6));
                    t.prey = dummy(level, water ? EntityTypes.DROWNED : EntityTypes.VILLAGER, x + t.mob.getBbWidth() / 2 + gap + 0.3, z);
                    if (water) {
                        t.mob.snapTo(t.mob.getX(), FLOOR + 2.5, t.mob.getZ(), -90, 0);
                    }
                    t.from = t.mob.position();
                    t.start = level.getGameTime();
                    Moves.begin(level, t.mob, t.move, t.prey);
                    trials.add(t);
                }
            });
            world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 30) + " 0.5 180 90");
            int longest = batch.stream().mapToInt(type -> MoveBook.of(type).length()).max().orElse(0) + 60;
            until(context, world, longest + 50, level -> {
                boolean over = true;
                for (Trial t : trials) {
                    Infection.cure(t.prey);
                    t.dealt = Math.max(t.dealt, 1024 - t.prey.getHealth());
                    Performance now = Moves.performance(t.mob);
                    t.stunned |= now != null && now.stance() == Stance.STUNNED;
                    if (t.end < 0 && !Moves.isBusy(t.mob)) {
                        t.end = level.getGameTime();
                        t.mob.setNoAi(true); // nothing but the move counts
                        t.mob.setTarget(null);
                    }
                    over &= t.end >= 0;
                }
                return over && count(level, Shot.class) == 0 && all(level, Blight.class).stream().allMatch(b -> b.age(0) > 5);
            });
            onLevel(world, level -> {
                for (Trial t : trials) {
                    String who = name(t.type) + " on stage " + stage;
                    check(t.end >= 0, who + " never finishes " + t.move.name());
                    check(t.end - t.start <= t.move.length() + 62, who + " needs " + (t.end - t.start) + " ticks for " + t.move.name());
                    check(Moves.performance(t.mob) == null, who + " keeps its pose after " + t.move.name());
                    check(t.mob.getPassengers().isEmpty() && !t.prey.isPassenger(), who + " does not let go after " + t.move.name());
                    check(t.mob.isAlive() && Infection.stage(t.mob) == stage, who + " did not survive its own move");
                    check(!t.mob.isNoGravity() || Locomotion.flies(t.mob) || t.mob.getType().create(level, EntitySpawnReason.COMMAND).isNoGravity(), who + " floats after " + t.move.name());
                    check(t.mob.getY() > FLOOR && t.mob.position().distanceTo(t.from) < 48, who + " ended up at " + t.mob.position());
                    check(!t.mob.isInWall() || t.mob.noPhysics, who + " is stuck in a wall after " + t.move.name());
                    check(t.prey.getY() > FLOOR - 1, who + " pushed its prey through the ground");
                    if (SOME != null) {
                        say(who + ": " + t.move.name() + " took " + (t.end - t.start) + " ticks and dealt " + t.dealt + (t.stunned ? ", stunned" : ""));
                    }
                    if (t.dealt <= 0) {
                        missed.add(t.type);
                    } else {
                        dealt.merge(name(t.type), t.dealt, Math::max);
                    }
                }
            });
        }
        if (!missed.isEmpty()) {
            say("stage " + stage + (water ? " in water" : "") + " missed: " + missed.stream().map(MoveTest::name).toList());
        }
        return missed;
    }

    /** Nobody tells them to: in a normal fight every mob uses its move sooner or later. */
    private static void nature(ClientGameTestContext context, TestSingleplayerContext world) {
        List<EntityType<? extends Mob>> dry = new ArrayList<>();
        List<EntityType<? extends Mob>> wet = new ArrayList<>();
        onLevel(world, level -> everybody(level).forEach(type -> (wet(type.create(level, EntitySpawnReason.COMMAND)) ? wet : dry).add(type)));
        for (boolean water : new boolean[]{false, true}) {
            List<EntityType<? extends Mob>> types = water ? wet : dry;
            for (int first = 0; first < types.size(); first += 16) {
                List<EntityType<? extends Mob>> batch = types.subList(first, Math.min(types.size(), first + 16));
                List<Trial> trials = new ArrayList<>();
                onLevel(world, level -> {
                    field(level, EDGE, water);
                    for (int i = 0; i < batch.size(); i++) {
                        Trial t = new Trial();
                        t.type = batch.get(i);
                        t.move = MoveBook.of(t.type);
                        double x = (i % 4 - 1.5) * 26 - 3;
                        double z = (i / 4 - 1.5) * 26;
                        t.mob = parasite(level, t.type, 2, x, z, -90);
                        t.prey = dummy(level, water ? EntityTypes.DROWNED : EntityTypes.VILLAGER, x + 7, z);
                        t.mob.setTarget(t.prey);
                        t.from = t.mob.position();
                        t.start = level.getGameTime();
                        trials.add(t);
                    }
                });
                until(context, world, 700, level -> {
                    for (Trial t : trials) {
                        Infection.cure(t.prey);
                        if (t.end < 0 && !t.mob.isAlive()) { // creepers sometimes blow up before they get to it
                            t.mob = parasite(level, t.type, 2, t.from.x - 0.5, t.from.z - 0.5, -90);
                            t.mob.setTarget(t.prey);
                        }
                        if (t.end < 0 && Moves.isBusy(t.mob)) {
                            t.end = level.getGameTime();
                        }
                    }
                    return trials.stream().allMatch(t -> t.end >= 0);
                });
                StringBuilder line = new StringBuilder("first use after ticks:");
                for (Trial t : trials) {
                    check(t.end >= 0, name(t.type) + " never uses " + t.move.name() + " on its own; it is " + t.mob.distanceTo(t.prey) + " away, target " + t.mob.getTarget());
                    line.append(' ').append(name(t.type)).append(' ').append(t.end - t.start);
                }
                say(line.toString());
            }
        }
    }

    // ------------------------------------------------------------ ways out

    private static void rules(ClientGameTestContext context, TestSingleplayerContext world) {
        walls(context, world);
        stagger(context, world);
        dodge(context, world);
        gone(context, world);
        struggle(context, world);
        rescue(context, world);
        world.getServer().runCommand("time set 18000");
        infects(context, world);
        first(context, world);
    }

    /** A charge ends at a wall that holds, and a wall of wood does not hold from stage 3 on. */
    private static void walls(ClientGameTestContext context, TestSingleplayerContext world) {
        record Case(int stage, Block wall, boolean through) {
        }
        for (Case c : List.of(new Case(2, Blocks.OAK_PLANKS, false), new Case(3, Blocks.OAK_PLANKS, true), new Case(3, Blocks.STONE_BRICKS, false))) {
            Mob[] mobs = new Mob[2];
            boolean[] stunned = new boolean[1];
            onLevel(world, level -> {
                field(level, 24, false);
                for (BlockPos pos : BlockPos.betweenClosed(1, FLOOR + 1, -7, 1, FLOOR + 5, 7)) {
                    level.setBlock(pos, c.wall.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                mobs[0] = parasite(level, ModEntities.PARASITES.get(ParasiteKind.COW), c.stage, -6, 0, -90);
                mobs[1] = dummy(level, EntityTypes.VILLAGER, 5, 0);
                Moves.begin(level, mobs[0], Moves.of(mobs[0]), mobs[1]);
            });
            until(context, world, 60, level -> {
                Performance now = Moves.performance(mobs[0]);
                stunned[0] |= now != null && now.stance() == Stance.STUNNED;
                return !Moves.isBusy(mobs[0]);
            });
            onLevel(world, level -> {
                boolean through = mobs[1].getHealth() < 1024;
                say("a cow of stage " + c.stage + " against " + c.wall + ": " + (through ? "came through" : "stopped") + (stunned[0] ? " and is stunned" : ""));
                check(through == c.through && stunned[0] == !c.through, "a cow of stage " + c.stage + " against " + c.wall + " went wrong");
            });
        }
    }

    /** Hitting it hard during the warning breaks the move off. */
    private static void stagger(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] mobs = new Mob[2];
        onLevel(world, level -> {
            field(level, 24, false);
            mobs[0] = parasite(level, EntityTypes.POLAR_BEAR, 2, -3, 0, -90);
            mobs[1] = dummy(level, EntityTypes.VILLAGER, 2, 0);
            Moves.begin(level, mobs[0], Moves.of(mobs[0]), mobs[1]);
        });
        context.waitTicks(8);
        onLevel(world, level -> mobs[0].hurtServer(level, level.damageSources().generic(), mobs[0].getMaxHealth() * 0.3F));
        context.waitTicks(3);
        onLevel(world, level -> {
            Performance now = Moves.performance(mobs[0]);
            check(now != null && now.stance() == Stance.STUNNED, "a hard hit does not break the move off");
        });
        context.waitTicks(20);
        onLevel(world, level -> check(mobs[1].getHealth() == 1024, "the move went on after it was broken off"));
    }

    /** Whoever steps aside in time is not hit. */
    private static void dodge(ClientGameTestContext context, TestSingleplayerContext world) {
        for (EntityType<? extends Mob> type : List.of(EntityTypes.FROG, EntityTypes.PILLAGER, EntityTypes.GOAT, EntityTypes.SNIFFER, EntityTypes.CAMEL_HUSK)) {
            Mob[] mobs = new Mob[2];
            onLevel(world, level -> {
                field(level, 24, false);
                mobs[0] = parasite(level, type, 2, -4, 0, -90);
                mobs[1] = dummy(level, EntityTypes.VILLAGER, 4, 0);
                Moves.begin(level, mobs[0], Moves.of(mobs[0]), mobs[1]);
            });
            context.waitTicks(MoveBook.of(type).warning() - 9);
            for (int i = 0; i < 60; i++) { // running to one side as fast as a player does
                onLevel(world, level -> mobs[1].teleportTo(mobs[1].getX(), mobs[1].getY(), mobs[1].getZ() + 0.27));
                context.waitTicks(1);
            }
            onLevel(world, level -> {
                say("running from " + name(type) + " costs " + (1024 - mobs[1].getHealth()));
                check(mobs[1].getHealth() == 1024, "nobody can get away from " + MoveBook.of(type).name() + " of " + name(type));
            });
        }
    }

    /** Under the ground nothing can hurt it, but fire and water in the way of the void still can. */
    private static void gone(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] mobs = new Mob[2];
        onLevel(world, level -> {
            field(level, 24, false);
            mobs[0] = parasite(level, EntityTypes.HUSK, 3, -3, 0, -90);
            mobs[1] = dummy(level, EntityTypes.VILLAGER, 4, 0);
            Moves.begin(level, mobs[0], Moves.of(mobs[0]), mobs[1]);
        });
        context.waitTicks(MoveBook.of(EntityTypes.HUSK).warning() + 6);
        onLevel(world, level -> {
            check(Moves.isGone(mobs[0]) && !mobs[0].hurtServer(level, level.damageSources().generic(), 5), "a swarm of sand can be hit");
        });
        context.waitTicks(60);
        onLevel(world, level -> check(!Moves.isGone(mobs[0]) && mobs[0].hurtServer(level, level.damageSources().generic(), 5), "the husk does not come back"));
    }

    /** A player in its jaws cannot just stand up, but gets free by pressing the sneak key again and again. */
    private static void struggle(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("time set 12450"); // the last light of the day
        for (boolean fights : new boolean[]{false, true}) {
            Mob[] mobs = new Mob[1];
            onLevel(world, level -> {
                field(level, 24, false);
                ServerPlayer player = survivor(level, 1.2, 0);
                mobs[0] = parasite(level, ModEntities.PARASITES.get(ParasiteKind.ZOMBIE), 4, -1.6, 0, -90);
                Moves.begin(level, mobs[0], Moves.of(mobs[0]), player);
            });
            check(until(context, world, 40, level -> player(level).getVehicle() == mobs[0]), "a zombie does not get hold of a player");
            context.waitTicks(3);
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                double off = player.position().subtract(mobs[0].position()).dot(Vec3.directionFromRotation(0, mobs[0].yBodyRot));
                check(off > 0.3 && Math.abs(player.getY() - mobs[0].getY()) < mobs[0].getBbHeight() * 0.8, "the player is not held in front of it but at " + player.position().subtract(mobs[0].position()));
            });
            if (fights) {
                shot(context, "moves_held");
            }
            long[] at = new long[2];
            onLevel(world, level -> at[0] = level.getGameTime());
            for (int i = 0; i < (fights ? 9 : 1); i++) {
                context.getInput().holdKeyFor(options -> options.keyShift, 2);
                context.waitTicks(2);
            }
            onLevel(world, level -> {
                boolean free = player(level).getVehicle() == null;
                Performance now = Moves.performance(mobs[0]);
                say("after " + (level.getGameTime() - at[0]) + " ticks with " + (fights ? 9 : 1) + " presses: " + (free ? "free" : "held"));
                check(free == fights, fights ? "struggling does not help" : "one press is enough to get out");
                check(!fights || now != null && now.stance() == Stance.STUNNED, "it is not stunned when its prey gets away");
            });
            until(context, world, 90, level -> !Moves.isBusy(mobs[0]));
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                say("a hug by a zombie of stage 4 costs " + (player.getMaxHealth() - player.getHealth()) + " health and " + PlayerInfection.get(player) + " % infection");
                check(player.getVehicle() == null && !player.isInWall(), "the player is not free after the move");
                player.setGameMode(GameType.SPECTATOR);
                PlayerInfection.set(player, 0);
            });
        }
    }

    /** Whoever kills it is free at once, and a parasite is nothing to ride on. */
    private static void rescue(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] mobs = new Mob[1];
        onLevel(world, level -> {
            field(level, 24, false);
            ServerPlayer player = survivor(level, 1.2, 0);
            mobs[0] = parasite(level, ModEntities.PARASITES.get(ParasiteKind.ZOMBIE), 4, -1.6, 0, -90);
            Moves.begin(level, mobs[0], Moves.of(mobs[0]), player);
        });
        check(until(context, world, 40, level -> player(level).getVehicle() == mobs[0]), "a zombie does not get hold of a player");
        onLevel(world, level -> {
            mobs[0].hurtServer(level, level.damageSources().generic(), 100_000);
            check(player(level).getVehicle() == null && !Moves.isBusy(mobs[0]), "a dead zombie still holds the player");
            Mob horse = parasite(level, EntityTypes.HORSE, 2, 5, 5, 0);
            player(level).startRiding(horse, true, false);
        });
        context.waitTicks(4);
        onLevel(world, level -> {
            check(player(level).getVehicle() == null, "a player rides a taken horse");
            player(level).setGameMode(GameType.SPECTATOR);
        });
    }

    private static ServerPlayer survivor(ServerLevel level, double x, double z) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();
        PlayerInfection.set(player, 0);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 9999, 2, false, false, false));
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.teleportTo(level, 0.5 + x, FLOOR + 1, 0.5 + z, Set.of(), 90, 0, true);
        return player;
    }

    /** What it throws infects like its teeth, and a villager's sermon turns a healthy flock. */
    private static void infects(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] mobs = new Mob[5];
        onLevel(world, level -> {
            field(level, 24, false);
            mobs[0] = parasite(level, EntityTypes.VILLAGER, 4, 0, 0, 0);
            for (int i = 1; i < 5; i++) {
                mobs[i] = spawn(level, EntityTypes.SHEEP, 3 * Math.cos(i * 1.5), 3 * Math.sin(i * 1.5), 0);
                mobs[i].removeFreeWill();
            }
            Moves.begin(level, mobs[0], Moves.of(mobs[0]), mobs[1]);
        });
        context.waitTicks(MoveBook.of(EntityTypes.VILLAGER).warning() + 3);
        onLevel(world, level -> {
            long turning = java.util.stream.IntStream.range(1, 5).filter(i -> Infection.isTurning(mobs[i])).count();
            say("the sermon converted " + turning + " of 4 sheep");
            check(turning >= 3, "the sermon converted " + turning + " of 4 sheep instead of 3"); // its breath may take the last one
        });
        int[] infected = new int[1];
        int pigs = 0;
        for (; pigs < 24 && infected[0] == 0; pigs++) { // each of them has a chance of one in three
            Mob[] pair = new Mob[2];
            onLevel(world, level -> {
                clear(level);
                pair[0] = parasite(level, EntityTypes.SNOW_GOLEM, 4, -5, 0, -90);
                pair[1] = dummy(level, EntityTypes.PIG, 4, 0);
                Moves.begin(level, pair[0], Moves.of(pair[0]), pair[1]);
            });
            context.waitTicks(80);
            onLevel(world, level -> infected[0] += Infection.isTurning(pair[1]) || Infection.isParasite(pair[1]) ? 1 : 0);
        }
        say("shots infected " + infected[0] + " of " + pigs + " pigs");
        check(infected[0] > 0, "shots do not infect");
    }

    /** Stage 1 has no move, and everybody rests between two of them. */
    private static void first(ClientGameTestContext context, TestSingleplayerContext world) {
        Mob[] mobs = new Mob[4];
        onLevel(world, level -> {
            field(level, 24, false);
            mobs[0] = parasite(level, EntityTypes.SHEEP, 1, -4, -12, -90);
            mobs[1] = dummy(level, EntityTypes.VILLAGER, 4, -12);
            mobs[2] = parasite(level, EntityTypes.SHEEP, 4, -4, 12, -90);
            mobs[3] = dummy(level, EntityTypes.VILLAGER, 2, 12);
            mobs[0].setTarget(mobs[1]);
            mobs[2].setTarget(mobs[3]);
        });
        int[] used = new int[2];
        boolean[] busy = new boolean[2];
        until(context, world, 600, level -> {
            for (int i = 0; i < 2; i++) {
                Infection.cure(mobs[i * 2 + 1]);
                boolean now = Moves.isBusy(mobs[i * 2]);
                used[i] += now && !busy[i] ? 1 : 0;
                busy[i] = now;
                if (i == 1 && mobs[3].distanceTo(mobs[2]) < 4) { // keep it at a distance
                    mobs[3].teleportTo(mobs[2].getX() > 0 ? -8 : 8, FLOOR + 1, 12.5);
                }
            }
            return false;
        });
        say("in 30 seconds stage 1 used " + used[0] + " moves and stage 4 " + used[1]);
        check(used[0] == 0, "stage 1 has a special move");
        check(used[1] >= 2 && used[1] <= 5, "a sheep of stage 4 used its move " + used[1] + " times in 30 seconds");
        check(mobs[2].hasAttached(ModAttachments.NEXT_MOVE), "nobody rests");
        until(context, world, 60, level -> !Moves.isBusy(mobs[2]));
        world.getServer().runCommand("hollowstar strike @e[type=sheep]");
        onLevel(world, level -> check(Moves.isBusy(mobs[2]) && !Moves.isBusy(mobs[0]), "/hollowstar strike does not work"));
    }

    // ------------------------------------------------------------ pictures

    /** `after` is how many ticks after the start of the action the picture is taken. */
    private record Actor(String mob, int stage, double x, double z, double px, double pz, int after) {
    }

    private record Scene(String name, boolean water, double distance, double height, Actor... actors) {
    }

    private static final List<Scene> SCENES = List.of(
            new Scene("stampede_and_skyfall", false, 11.7, 4.6, new Actor("infected_cow", 4, -12, 1, 2, 1, 8), new Actor("goat", 4, 10, -4, 3, -4, 9)),
            new Scene("spines_and_spores", false, 11.7, 4.6, new Actor("sheep", 4, -10, 1, -1, 2, 4), new Actor("mooshroom", 4, 10, -3, 3, -1, 36)),
            new Scene("tongue_and_anchor", false, 10.9, 4, new Actor("frog", 4, -11, 1, -2, 1, 3), new Actor("drowned", 4, 11, -1, 2.5, -1, 6)),
            new Scene("embrace_and_swallow", false, 9.4, 3.4, new Actor("infected_zombie", 4, -6, 0, -2.4, 0, 24), new Actor("panda", 4, 8, -1, 3, -1, 36)),
            new Scene("ice_and_sandworm", false, 11.7, 4.6, new Actor("polar_bear", 4, -11, 1, -3, 1, 15), new Actor("parched", 4, 10, -3, 3, -1, 38)),
            new Scene("roots_and_hands", false, 11.7, 5, new Actor("creaking", 4, -10, -3, -4, 1, 34), new Actor("evoker", 4, 10, -3, 4, 1, 36)),
            new Scene("litter_and_volcano", false, 11.7, 5, new Actor("fox", 4, -10, -3, -4, 1, 44), new Actor("turtle", 4, 12, -2, 3, 1, 34)),
            new Scene("arms_and_nova", false, 11.7, 4.6, new Actor("allay", 4, -9, -2, -4, 0, 36), new Actor("blaze", 4, 7, -1, 3, 1, 4)),
            new Scene("swords_and_shells", false, 10.9, 4.4, new Actor("vex", 4, -9, -1, -1, 0, 20), new Actor("shulker", 4, 10, -2, 3, -1, 22)),
            new Scene("soot_and_axes", false, 11.7, 4.4, new Actor("wither_skeleton", 4, -11, -1, -1, 1, 12), new Actor("piglin_brute", 4, 11, -1, 2, 0, 13)),
            new Scene("tears_and_meltdown", false, 13.3, 6, new Actor("ghast", 4, -8, -11, -5, 0, 40), new Actor("magma_cube", 4, 12, -2, 4, 1, 23)),
            new Scene("fire_and_ribs", false, 11.7, 4.6, new Actor("strider", 4, -9, -1, -4, 1, 14), new Actor("skeleton", 4, 11, -3, 3, 1, 26)),
            new Scene("wound_and_voice", false, 12.5, 5, new Actor("enderman", 4, -11, -5, -3, 1, 19), new Actor("warden", 4, 11, 0, 2, 1, 12)),
            new Scene("meteors_and_frost", false, 12.5, 5.4, new Actor("camel", 4, -12, -2, -3, 0, 38), new Actor("stray", 4, 11, -1, 4, 1, 24)),
            new Scene("spears_and_sermon", false, 11.7, 5, new Actor("skeleton_horse", 4, -10, -3, -4, 1, 30), new Actor("villager", 4, 9, -2, 3, 1, 28)),
            new Scene("closing_jaws", true, 12.5, 5, new Actor("elder_guardian", 4, 0, -5, 2, 3, 36)),
            new Scene("skulls", false, 13.3, 6, new Actor("wither", 4, 0, -5, 3, 3, 22)),
            new Scene("falling_stars", false, 18.7, 8, new Actor("ender_dragon", 4, 0, -16, 0, 1, 40)),
            new Scene("arms_and_spines", true, 10.4, 3, new Actor("squid", 4, -7, -1, -2, -1, 5), new Actor("pufferfish", 4, 7, -3, 3, -2, 5)),
            new Scene("mouths_and_vessel", true, 10.4, 3.4, new Actor("tropical_fish", 4, -7, -2, -2, 0, 13), new Actor("guardian", 4, 8, -3, 2, -2, 20)));

    private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("time set 12450"); // the last light of the day
        String some = System.getenv("SHOWCASE_SCENES");
        for (Scene scene : SCENES) {
            if (some != null && !List.of(some.split(",")).contains(scene.name)) {
                continue;
            }
            List<EntityType<? extends Mob>> types = new ArrayList<>();
            int before = 0;
            for (Actor actor : scene.actors) {
                EntityType<?> type = actor.mob.startsWith("infected_") ? ModEntities.PARASITES.values().stream().filter(t -> name(t).equals(actor.mob)).findFirst().orElseThrow()
                        : BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(actor.mob));
                types.add(cast(type));
                before = Math.max(before, MoveBook.of(type).warning() + actor.after);
            }
            Mob[] mobs = new Mob[types.size()];
            Mob[] preys = new Mob[types.size()];
            onLevel(world, level -> {
                field(level, scene.water ? 16 : 28, scene.water);
                for (int i = 0; i < mobs.length; i++) {
                    Actor a = scene.actors[i];
                    float turn = (float) Math.toDegrees(Math.atan2(a.pz - a.z, a.px - a.x)) - 90;
                    mobs[i] = parasite(level, types.get(i), a.stage, a.x, a.z, turn);
                    preys[i] = dummy(level, scene.water ? EntityTypes.DROWNED : EntityTypes.VILLAGER, a.px, a.pz);
                    mobs[i].setNoAi(true); // waits for its turn
                    if (scene.water) {
                        mobs[i].snapTo(mobs[i].getX(), FLOOR + 2, mobs[i].getZ(), turn, 0);
                    }
                }
            });
            world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 1 + scene.height - 1.62) + " " + (0.5 + scene.distance) + " 180 " + Math.toDegrees(Math.atan2(scene.height - 2.6, scene.distance)));
            context.waitTicks(15);
            for (int tick = 0; tick <= before; tick++) {
                int now = tick;
                int last = before;
                onLevel(world, level -> {
                    for (int i = 0; i < mobs.length; i++) {
                        Move move = MoveBook.of(types.get(i));
                        Infection.cure(preys[i]);
                        if (now == last - move.warning() - scene.actors[i].after) {
                            mobs[i].setNoAi(false);
                            Moves.begin(level, mobs[i], move, preys[i]);
                        }
                    }
                });
                if (tick == before - 12) {
                    shot(context, "moves_" + scene.name + "_a");
                }
                context.waitTicks(1);
            }
            shot(context, "moves_" + scene.name + "_b");
        }
        world.getServer().runCommand("time set 18000");
    }
}
