package net.anas.hollowstar.test;

import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.client.HollowStarSky;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.BlightKind;
import net.anas.hollowstar.moves.BroodBook;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static net.anas.hollowstar.test.InfectionTest.all;
import static net.anas.hollowstar.test.InfectionTest.clear;
import static net.anas.hollowstar.test.InfectionTest.onLevel;
import static net.anas.hollowstar.test.InfectionTest.player;
import static net.anas.hollowstar.test.InfectionTest.shot;
import static net.anas.hollowstar.test.InfectionTest.sturdy;

/** The small Hollow: where they come from, what each of them does, and how they look. */
public class BroodTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final String SOME = System.getenv("SHOWCASE_MOBS");
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("brood")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("brood-rules")) {
            rules(context);
        }
        if (only == null || only.equals("brood-face")) {
            face(context);
        }
        if (only == null || only.equals("brood-moves")) {
            moves(context);
        }
        if (only == null || only.equals("brood-plants")) {
            plants(context);
        }
        if (only == null || only.equals("brood-looks")) {
            looks(context);
        }
        if ("brood-film".equals(only)) {
            film(context);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static boolean wanted(BroodKind kind) {
        return SOME == null || List.of(SOME.split(",")).contains(kind.id);
    }

    // ------------------------------------------------------------ where they come from, and what is true for all of them

    private static void rules(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ() - 16));

            // the later it is, the more kinds there are and the stronger they arrive
            onLevel(world, level -> {
                for (Phase phase : Phase.values()) {
                    Outbreak.set(level.getServer(), phase);
                    Map<BroodKind, Integer> came = new EnumMap<>(BroodKind.class);
                    for (int i = 0; i < 600; i++) {
                        BroodKind kind = BroodKind.any(phase, level.getRandom(), k -> true);
                        if (kind != null) {
                            came.merge(kind, 1, Integer::sum);
                        }
                    }
                    check(came.keySet().stream().allMatch(kind -> phase.reached(kind.first)), "too early in " + phase + ": " + came);
                    check(came.keySet().stream().noneMatch(kind -> kind == BroodKind.QUEEN || kind.body == BroodKind.Body.STANDS), "a queen, an arm or a plant comes just like that");
                    say(phase + ": " + came);
                }
                StringBuilder all = new StringBuilder();
                for (BroodKind kind : BroodKind.values()) {
                    double[] health = new double[3];
                    int i = 0;
                    for (Phase phase : List.of(Phase.OUTBREAK, Phase.FALLEN_VILLAGES, Phase.DOOMSDAY)) {
                        Outbreak.set(level.getServer(), phase);
                        clear(level);
                        Brood one = Hunts.brood(level, kind, home[0]);
                        check(one != null, "there is no room for a " + kind);
                        if (one == null) {
                            continue;
                        }
                        check(one.strength() == i + 2 && one.getHealth() == one.getMaxHealth() && Infection.stage(one) == i + 2 && Infection.isParasite(one), kind + " arrives with strength " + one.strength() + " in " + phase + " and " + one.getHealth() + " health");
                        // more than a taken spider or cow of that stage, and hits harder than a taken zombie unless it is made for something else
                        double power = ParasiteKind.power(i + 2);
                        boolean fights = kind == BroodKind.BURROWER || kind == BroodKind.STALKER || kind == BroodKind.BULWARK || kind == BroodKind.QUEEN || kind == BroodKind.TENDRIL || kind == BroodKind.FLYER;
                        check(one.getMaxHealth() >= 16 * power && one.getMaxHealth() >= (fights && kind != BroodKind.FLYER ? 20 : 0) * power && Infection.strength(one) >= (fights ? 3 : 1.5) * power,
                                kind + " of strength " + (i + 2) + " is weaker than what was taken: " + one.getMaxHealth() + " health, " + Infection.strength(one));
                        health[i++] = one.getMaxHealth();
                        Infection.feed(one, 1000);
                        check(!Infection.isCocoon(one) && ApexKind.of((Mob) one) == null && !Infection.canTake(one), kind + " grows, melts or can be taken");
                    }
                    check(health[0] < health[1] && health[1] < health[2], kind + " does not get stronger: " + java.util.Arrays.toString(health));
                    all.append(' ').append(kind.id).append(' ').append((int) health[0]).append('/').append((int) health[1]).append('/').append((int) health[2]);
                }
                say("health" + all);
                clear(level);
            });

            // packs and wombs bring them along
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                int packs = 0, broods = 0, bodies = 0, queens = 0, most = 0;
                for (int i = 0; i < 40; i++) {
                    clear(level);
                    List<Mob> pack = Hunts.send(level, player(level), Phase.CATACLYSM);
                    packs += pack.isEmpty() ? 0 : 1;
                    bodies += pack.size();
                    broods += (int) pack.stream().filter(mob -> mob instanceof Brood).count();
                    queens += (int) pack.stream().filter(mob -> mob instanceof Brood b && b.kind() == BroodKind.QUEEN).count();
                    for (BroodKind alone : List.of(BroodKind.SCREAMER, BroodKind.HEALER, BroodKind.BULWARK, BroodKind.QUEEN)) {
                        most = Math.max(most, (int) pack.stream().filter(mob -> mob instanceof Brood b && b.kind() == alone).count());
                    }
                    check(pack.stream().allMatch(mob -> mob.hasAttached(ModAttachments.MARCH)), "somebody in the pack does not march");
                }
                clear(level);
                say(packs + " packs with " + bodies + " bodies, of which " + broods + " never had a host, and " + queens + " queens");
                check(broods > bodies / 12 && broods < bodies / 2 && queens > 0 && queens < 20 && most == 1, "wrong mixture, and up to " + most + " of those that come alone");
                int pure = 0;
                for (int i = 0; i < 200; i++) {
                    Mob born = Hunts.birth(level, home[0].below(), Phase.CATACLYSM);
                    pure += born instanceof Brood ? 1 : 0;
                    clear(level);
                }
                say("out of 200 wombs came " + pure + " without a host");
                check(pure > 40 && pure < 100, "wombs bear " + pure + " of 200");
            });

            // a meteor brings them too
            onLevel(world, level -> Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES));
            boolean[] fell = new boolean[1];
            for (int i = 0; i < 12 && !fell[0]; i++) { // only one larva in four is something else
                onLevel(world, level -> clear(level));
                world.getServer().runCommand("execute as @p at @p run hollowstar meteor");
                fell[0] = until(context, world, 260, level -> !all(level, Brood.class).isEmpty());
            }
            check(fell[0], "no meteor brings any");
            onLevel(world, level -> {
                say("a meteor brought " + all(level, Brood.class).stream().map(b -> b.kind().id).toList());
                clear(level);
                flatten(level, home[0], 40);
            });

            // arrows do not go through the wall of a bulwark, and they do go into its back
            Brood[] one = new Brood[1];
            onLevel(world, level -> {
                one[0] = put(level, BroodKind.BULWARK, home[0], 0);
                one[0].setNoAi(true);
            });
            context.waitTicks(5);
            onLevel(world, level -> {
                Brood wall = one[0];
                float full = wall.getHealth();
                check(!wall.hurtServer(level, level.damageSources().arrow(arrow(level, wall.position().add(0, 1, 4)), null), 10) && wall.getHealth() == full, "an arrow goes through the wall");
                check(wall.hurtServer(level, level.damageSources().arrow(arrow(level, wall.position().add(0, 1, -4)), null), 10) && wall.getHealth() < full - 3, "an arrow does nothing to its back: " + wall.getHealth());
                clear(level);
            });

            // a bag that bursts leaves fog, one that burns does not
            for (boolean fire : new boolean[]{false, true}) {
                onLevel(world, level -> {
                    clear(level);
                    one[0] = put(level, BroodKind.BLOATER, home[0], 0);
                    one[0].setNoAi(true);
                    one[0].hurtServer(level, fire ? level.damageSources().onFire() : level.damageSources().generic(), 1000);
                });
                context.waitTicks(4);
                onLevel(world, level -> {
                    long fog = all(level, Blight.class).stream().filter(b -> b.kind() == BlightKind.FOG).count();
                    check(fog == (fire ? 0 : 1), (fire ? "a burned" : "a burst") + " bag leaves " + fog + " clouds");
                });
            }
            float[] ill = new float[2];
            for (boolean mask : new boolean[]{false, true}) {
                onLevel(world, level -> {
                    clear(level);
                    ServerPlayer player = survivor(level, home[0], 1);
                    player.setItemSlot(EquipmentSlot.HEAD, mask ? new ItemStack(ModItems.INFECTION_MASK) : ItemStack.EMPTY);
                    Brood bag = put(level, BroodKind.BLOATER, home[0].offset(0, 0, -2), 0);
                    bag.setNoAi(true);
                    bag.hurtServer(level, level.damageSources().generic(), 1000);
                });
                context.waitTicks(100);
                onLevel(world, level -> ill[mask ? 1 : 0] = PlayerInfection.get(player(level)));
            }
            say("five seconds in the fog: " + ill[0] + " %, with a mask " + ill[1] + " %");
            check(ill[0] > 5 && ill[0] < 25 && ill[1] < ill[0] * 0.65F, "the fog is wrong: " + ill[0] + " and with a mask " + ill[1]);
            onLevel(world, level -> {
                player(level).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player(level).setGameMode(GameType.CREATIVE);
                PlayerInfection.set(player(level), 0);
            });

            // the nurse finds the one that bleeds most and gives it blood
            Mob[] kin = new Mob[2];
            onLevel(world, level -> {
                clear(level);
                one[0] = put(level, BroodKind.HEALER, home[0], 0);
                for (int i = 0; i < 2; i++) {
                    Mob host = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                    host.snapTo(home[0].getX() + 4.5 - 8 * i, FLAT, home[0].getZ() + 2.5, 0, 0);
                    level.addFreshEntity(host);
                    kin[i] = Infection.turn(host, 3);
                    kin[i].setNoAi(true);
                }
                kin[0].setHealth(kin[0].getMaxHealth() * 0.6F);
                kin[1].setHealth(kin[1].getMaxHealth() * 0.2F);
            });
            check(until(context, world, 120, level -> one[0].getAttached(ModAttachments.PERFORMANCE) != null && one[0].getAttached(ModAttachments.PERFORMANCE).victim() == kin[1].getId()), "the nurse does not look after the one that bleeds most");
            check(until(context, world, 400, level -> kin[1].getHealth() > kin[1].getMaxHealth() * 0.5F), "the nurse heals nobody");
            onLevel(world, level -> say("the nurse brought it to " + kin[1].getHealth() + " of " + kin[1].getMaxHealth()));

            // the scream is heard far away
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                one[0] = put(level, BroodKind.SCREAMER, home[0], 0);
                for (int i = 0; i < 2; i++) {
                    kin[i] = put(level, BroodKind.BURROWER, home[0].offset(0, 0, i == 0 ? -50 : 38), 0);
                }
                Mob prey = villager(level, home[0].offset(6, 0, 0));
                one[0].setTarget(prey);
                Moves.begin(level, one[0], BroodBook.of(BroodKind.SCREAMER).getFirst(), prey);
            });
            check(until(context, world, 60, level -> kin[0].getTarget() != null && kin[1].getTarget() != null), "nobody hears the scream");

            // what it throws up eats planks and spares stone bricks and chests
            onLevel(world, level -> {
                clear(level);
                flatten(level, home[0], 40);
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                for (int x = -2; x <= 2; x++) {
                    for (int y = 0; y < 4; y++) {
                        for (int z = 0; z < 5; z++) {
                            if (Math.abs(x) == 2 || y == 3 || z == 0 || z == 4) {
                                level.setBlock(home[0].offset(x, y, z), (x == 2 ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS).defaultBlockState(), Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                }
                level.setBlock(home[0].offset(0, 0, 0), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
                Mob prey = villager(level, home[0].offset(0, 0, 2));
                one[0] = put(level, BroodKind.SPITTER, home[0].offset(0, 0, -7), 0);
                one[0].setTarget(prey);
                Moves.begin(level, one[0], BroodBook.of(BroodKind.SPITTER).getFirst(), prey);
            });
            until(context, world, 90, level -> !Moves.isBusy(one[0]));
            onLevel(world, level -> {
                int planks = 0, bricks = 0;
                for (BlockPos pos : BlockPos.betweenClosed(home[0].offset(-2, 0, 0), home[0].offset(2, 3, 4))) {
                    planks += level.getBlockState(pos).is(Blocks.OAK_PLANKS) ? 1 : 0;
                    bricks += level.getBlockState(pos).is(Blocks.STONE_BRICKS) ? 1 : 0;
                }
                say("the acid left " + planks + " planks and " + bricks + " bricks");
                check(planks < 52 && bricks == 20 && level.getBlockState(home[0]).is(Blocks.CHEST), "the acid leaves " + planks + " of 52 planks, " + bricks + " of 20 bricks and the chest is " + level.getBlockState(home[0]));
                clear(level);
                flatten(level, home[0], 40);
            });

            // arms grow out of old hives, wait in the ground, come up for steps and die with the heart
            HiveHeart[] heart = new HiveHeart[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                heart[0] = Hives.found(level, home[0], 4);
            });
            context.waitTicks(30);
            onLevel(world, level -> {
                List<Brood> arms = all(level, Brood.class).stream().filter(b -> b.kind() == BroodKind.TENDRIL).toList();
                say("a hive of age 4 has " + arms.size() + " arms");
                check(!arms.isEmpty() && arms.size() <= 4 && arms.stream().allMatch(Brood::isBuried), "it has " + arms.size() + " arms: " + arms.stream().map(Brood::isBuried).toList());
                if (!arms.isEmpty()) {
                    one[0] = arms.getFirst();
                    Mob prey = villager(level, one[0].blockPosition().offset(2, 0, 0));
                    sturdy(prey);
                }
            });
            check(until(context, world, 100, level -> !one[0].isBuried() && one[0].getBbHeight() > 4), "it does not feel the steps above it");
            onLevel(world, level -> heart[0].hurtServer(level, level.damageSources().genericKill(), 100_000));
            check(until(context, world, 60, level -> all(level, Brood.class).stream().noneMatch(b -> b.kind() == BroodKind.TENDRIL && b.isAlive())), "the arms outlive the heart");
            onLevel(world, level -> {
                clear(level);
                // most of them leave a body to eat, those that burst do not
                for (BroodKind kind : List.of(BroodKind.SPITTER, BroodKind.BLOATER)) {
                    clear(level);
                    put(level, kind, home[0].offset(0, 2, 0), 0).hurtServer(level, level.damageSources().generic(), 1000);
                    check(all(level, Carcass.class).size() == (kind.leavesBody() ? 1 : 0), kind + " leaves " + all(level, Carcass.class).size() + " bodies");
                }
                clear(level);
                put(level, BroodKind.STALKER, home[0], 0).setStrength(4);
            });
            String[] saved = new String[1];
            onLevel(world, level -> saved[0] = all(level, Brood.class).getFirst().getHealth() + "/" + all(level, Brood.class).getFirst().strength());
            check(saved[0].equals("156.0/4"), "a strong stalker has " + saved[0]); // its strength goes along with its health
        }
    }

    // ------------------------------------------------------------ what grows round a hive

    private static List<Brood> guards(ServerLevel level) {
        return all(level, Brood.class).stream().filter(b -> b.kind().isPlant() && b.isAlive()).toList();
    }

    private static void plants(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            HiveHeart[] heart = new HiveHeart[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ() - 24);
            });
            for (int age = 1; age <= HiveHeart.OLDEST; age++) {
                int a = age;
                onLevel(world, level -> {
                    clear(level);
                    flatten(level, home[0], 34); // it does not eat what another one has left
                    heart[0] = Hives.found(level, home[0], a);
                });
                context.waitTicks(4);
                onLevel(world, level -> {
                    List<Brood> plants = guards(level);
                    int most = new int[]{3, 5, 8, 12}[a - 1];
                    say("a hive of age " + a + " has " + plants.stream().map(b -> b.kind().id + " at " + Math.round(Math.sqrt(b.distanceToSqr(heart[0])))).toList());
                    check(plants.size() > most / 2 && plants.size() <= most, "it has " + plants.size() + " plants");
                    check(plants.stream().map(Brood::kind).distinct().count() == 3, "one of the three kinds is missing");
                    check(a > 1 || plants.stream().allMatch(Brood::isBuried), "they do not grow, they are there at once");
                    for (Brood plant : plants) {
                        check(plants.stream().allMatch(other -> other == plant || other.distanceToSqr(plant) > 12), plant.kind() + " grows in another");
                        check(plant.isPersistenceRequired(), plant.kind() + " goes away by itself");
                        check(level.noCollision(plant, plant.getBoundingBox().deflate(0.35, 0.1, 0.35)), plant.kind() + " stands in a wall");
                    }
                });
            }
            context.waitTicks(10);
            shot(context, "plants_rising");
            context.waitTicks(80);
            world.getServer().runCommand("time set 12000");
            context.getInput().pressKey(options -> options.keyToggleGui);
            onLevel(world, level -> {
                check(guards(level).stream().noneMatch(Brood::isBuried), "some stay in the ground");
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            for (int side = 0; side < 4; side++) {
                view(world, home[0], 31, 10, 1, 90 * side + 20);
                context.waitTicks(20);
                world.getConnection().waitForChunksRender(false, 1200);
                shot(context, "plants_hive_" + side);
            }

            // a parasite walks between them, nothing happens to it; a player does not get far
            Mob[] kin = new Mob[1];
            for (BroodKind kind : List.of(BroodKind.SUNFACE, BroodKind.RIBTRAP, BroodKind.LUNGBLOOM)) {
                Brood[] one = new Brood[1];
                float[] was = new float[1];
                onLevel(world, level -> {
                    one[0] = put(level, kind, home[0].offset(70, 0, 0), 0); // so far away that the heart does not strike too
                    kin[0] = Infection.take(villager(level, one[0].blockPosition()), 2);
                    kin[0].setNoAi(true);
                });
                context.waitTicks(60);
                onLevel(world, level -> {
                    check(kin[0].isAlive() && kin[0].getHealth() == kin[0].getMaxHealth() && !Moves.isBusy(one[0]), kind + " attacks its own: " + kin[0].getHealth() + " of " + kin[0].getMaxHealth() + ", target " + one[0].getTarget() + ", last hurt by " + kin[0].getLastDamageSource());
                    kin[0].discard();
                    Vec3 at = one[0].position().add(0, 0, kind == BroodKind.RIBTRAP ? 0 : kind == BroodKind.SUNFACE ? 9 : 5);
                    ServerPlayer player = survivor(level, home[0], 0);
                    player.connection.teleport(at.x, FLAT, at.z, kind == BroodKind.RIBTRAP ? 0 : 180, -4);
                    player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100); // to see all of it
                    player.setHealth(100);
                    was[0] = player.getHealth();
                });
                for (int i = 0; i < 6 && kind != BroodKind.RIBTRAP; i++) {
                    context.waitTicks(9);
                    shot(context, "plants_" + kind.id + "_" + i);
                }
                boolean hit = until(context, world, 200, level -> player(level).getHealth() < was[0] || PlayerInfection.get(player(level)) > 0);
                onLevel(world, level -> say(kind.id + " takes " + (was[0] - player(level).getHealth()) + " health and gives " + PlayerInfection.get(player(level)) + " % infection"));
                check(hit, kind + " does nothing to a player");
                if (kind == BroodKind.RIBTRAP) {
                    check(until(context, world, 100, level -> player(level).getVehicle() == one[0]), "it does not shut on a player");
                    context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                    context.waitTicks(12);
                    shot(context, "plants_ribtrap_shut");
                    context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
                    for (int i = 0; i < 8; i++) {
                        context.getInput().holdKeyFor(options -> options.keyShift, 2);
                        context.waitTicks(2);
                    }
                    onLevel(world, level -> check(player(level).getVehicle() == null && player(level).isAlive(), "sneaking does not help against it"));
                }
                onLevel(world, level -> {
                    PlayerInfection.set(player(level), 0);
                    player(level).setGameMode(GameType.CREATIVE);
                    one[0].discard();
                });
            }

            // fire is what they fear, and they do not outlive the heart
            onLevel(world, level -> {
                Brood one = guards(level).getFirst();
                float full = one.getHealth();
                one.hurtServer(level, level.damageSources().onFire(), 4);
                check(full - one.getHealth() > 8, "fire takes only " + (full - one.getHealth()));
                heart[0].hurtServer(level, level.damageSources().genericKill(), 100_000);
            });
            check(until(context, world, 60, level -> guards(level).isEmpty()), "the plants outlive the heart");

            // and in a hive that lives they come back
            onLevel(world, level -> {
                clear(level);
                heart[0] = Hives.found(level, home[0].offset(0, 0, 60), 2);
                guards(level).forEach(Brood::discard);
            });
            check(until(context, world, 2400, level -> !guards(level).isEmpty()), "nothing grows back in two minutes");
        }
    }

    // ------------------------------------------------------------ the second face

    private static void face(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            Brood[] one = new Brood[1];
            world.getServer().runCommand("time set 12300"); // the last light of the day
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.PACKS);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                ServerPlayer player = survivor(level, home[0], 2);
                for (int i = 0; i < 3; i++) {
                    Mob cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
                    cow.snapTo(home[0].getX() + 3 * i - 3, FLAT, home[0].getZ() - 9, 0, 0);
                    cow.removeFreeWill();
                    level.addFreshEntity(cow);
                }
                one[0] = put(level, BroodKind.HUGGER, home[0].offset(0, 0, -4), 0);
                one[0].setTarget(player);
                Moves.begin(level, one[0], BroodBook.of(BroodKind.HUGGER).getFirst(), player);
            });
            check(until(context, world, 40, level -> one[0].wearer() == player(level)), "it does not get onto the face");
            context.waitTicks(3);
            shot(context, "face_slides");
            context.waitTicks(20);
            shot(context, "face_worn");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(4);
            shot(context, "face_from_front");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(4);
            shot(context, "face_from_behind");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            float[] was = new float[2];
            onLevel(world, level -> {
                was[0] = PlayerInfection.get(player(level));
                was[1] = player(level).getHealth();
                check(one[0].wearer() == player(level), "it lets go by itself after " + one[0].tickCount + " ticks");
            });
            for (int i = 0; i < Brood.PULLS; i++) {
                context.getInput().holdKeyFor(options -> options.keyShift, 2);
                context.waitTicks(2);
            }
            onLevel(world, level -> {
                say("about 2 seconds with a second face: " + was[0] + " % infection, " + was[1] + " health left");
                check(one[0].wearer() == null && one[0].isAlive() && !one[0].isReady(), "pulling does not help");
                check(was[0] > 1.5F && was[0] < 15 && was[1] > 10, "it takes too much or too little");
                clear(level);
            });

            // nobody pulls: it has had enough after a while
            onLevel(world, level -> {
                ServerPlayer player = survivor(level, home[0], 2);
                one[0] = put(level, BroodKind.HUGGER, home[0], 0);
                check(one[0].putOn(player), "it cannot be put on");
                Brood second = put(level, BroodKind.HUGGER, home[0], 0);
                check(!second.putOn(player), "two of them on one face");
                second.discard();
            });
            check(until(context, world, Brood.CLINGS + 40, level -> one[0].wearer() == null), "it never lets go");
            onLevel(world, level -> {
                say("nobody pulled: " + PlayerInfection.get(player(level)) + " % infection, " + player(level).getHealth() + " health left");
                check(player(level).isAlive() && PlayerInfection.get(player(level)) < 40, "ten seconds with it are the end");
                player(level).setGameMode(GameType.CREATIVE);
                clear(level);
            });

            // an animal does not pull it off
            Mob[] prey = new Mob[1];
            onLevel(world, level -> {
                prey[0] = villager(level, home[0].offset(0, 0, -5));
                one[0] = put(level, BroodKind.HUGGER, home[0].offset(3, 0, -5), 90);
                one[0].setTarget(prey[0]);
                Moves.begin(level, one[0], BroodBook.of(BroodKind.HUGGER).getFirst(), prey[0]);
            });
            check(until(context, world, 50, level -> one[0].wearer() == prey[0]), "it does not jump at a villager: " + one[0] + " and " + prey[0]);
            context.waitTicks(10);
            shot(context, "face_villager");
            check(until(context, world, 120, level -> Infection.isTurning(prey[0])), "a villager with a second face stays a villager");

            // somebody else can take it off
            onLevel(world, level -> {
                clear(level);
                prey[0] = villager(level, home[0].offset(0, 0, -5));
                one[0] = put(level, BroodKind.HUGGER, home[0].offset(3, 0, -5), 90);
                one[0].putOn(prey[0]);
                one[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 1);
                check(one[0].wearer() == null, "a blow does not take it off");
                clear(level);
            });

            // whoever looks straight at the one made of nerves does not see it
            onLevel(world, level -> {
                one[0] = put(level, BroodKind.STALKER, home[0].offset(0, 0, -8), 0);
                one[0].setNoAi(true);
                player(level).connection.teleport(home[0].getX() + 0.5, FLAT, home[0].getZ() + 2.5, 180, 2);
            });
            context.waitTicks(20);
            shot(context, "stalker_looked_at");
            onLevel(world, level -> player(level).connection.teleport(home[0].getX() + 0.5, FLAT, home[0].getZ() + 2.5, 215, 2));
            context.waitTicks(8);
            shot(context, "stalker_corner_of_the_eye");
        }
    }

    // ------------------------------------------------------------ what they can do

    private static final class Trial {
        BroodKind kind;
        Move move;
        Brood brood;
        Mob prey;
        long start;
        long end = -1;
        float dealt;
        boolean worn;
        int born;
    }


    private static void moves(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            for (int strength = Brood.WEAKEST; strength <= Brood.STRONGEST; strength++) {
                int s = strength;
                List<Trial> todo = new ArrayList<>();
                for (BroodKind kind : BroodKind.values()) {
                    for (Move move : BroodBook.of(kind)) {
                        if (wanted(kind)) {
                            Trial t = new Trial();
                            t.kind = kind;
                            t.move = move;
                            todo.add(t);
                        }
                    }
                }
                StringBuilder line = new StringBuilder("strength " + s + ":");
                for (int round = 0; round < 3 && !todo.isEmpty(); round++) {
                    List<Trial> missed = new ArrayList<>();
                    for (int first = 0; first < todo.size(); first += 4) {
                        List<Trial> trials = todo.subList(first, Math.min(todo.size(), first + 4));
                        onLevel(world, level -> {
                            Outbreak.set(level.getServer(), s == 2 ? Phase.PACKS : s == 3 ? Phase.BLOOD_SKY : Phase.CATACLYSM);
                            clear(level);
                            flatten(level, home[0], 46);
                            for (int i = 0; i < trials.size(); i++) {
                                Trial t = trials.get(i);
                                BlockPos at = home[0].offset(24 * i - 36, t.kind.body == BroodKind.Body.FLIES ? 3 : 0, -8);
                                t.brood = put(level, t.kind, at, 0);
                                double gap = t.kind == BroodKind.RIBTRAP ? -t.brood.getBbWidth() / 2 : Math.clamp(4, t.move.near() + 0.6, Math.max(0.8, t.move.far() * 0.6)); // one has to step into a trap
                                t.prey = villager(level, new BlockPos(at.getX(), FLAT, at.getZ()));
                                t.prey.snapTo(at.getX() + 0.5, FLAT, at.getZ() + 0.5 + t.brood.getBbWidth() / 2 + gap + 0.3, 180, 0);
                                sturdy(t.prey);
                                t.start = level.getGameTime();
                                t.end = -1;
                                t.brood.setTarget(t.prey);
                                Moves.begin(level, t.brood, t.move, t.prey);
                            }
                            player(level).connection.teleport(home[0].getX() + 0.5, FLAT + 9, home[0].getZ() + 22.5, 180, 18);
                        });
                        int longest = trials.stream().mapToInt(t -> t.move.length()).max().orElse(0) + 70;
                        until(context, world, longest, level -> {
                            boolean over = true;
                            for (Trial t : trials) {
                                Infection.cure(t.prey);
                                t.dealt = Math.max(t.dealt, 1024 - t.prey.getHealth());
                                t.worn |= t.brood.wearer() == t.prey;
                                t.born = Math.max(t.born, (int) level.getEntitiesOfClass(Brood.class, t.brood.getBoundingBox().inflate(10)).stream().filter(b -> b != t.brood && trials.stream().noneMatch(o -> o.brood == b)).count());
                                if (t.end < 0 && !Moves.isBusy(t.brood)) {
                                    t.end = level.getGameTime();
                                    t.brood.setNoAi(true); // nothing but the move counts
                                }
                                over &= t.end >= 0;
                            }
                            return over && all(level, Shot.class).isEmpty() && all(level, Blight.class).stream().allMatch(b -> b.age(0) > 5);
                        });
                        onLevel(world, level -> {
                            for (Trial t : trials) {
                                String who = t.kind.id + " " + s + " " + t.move.name();
                                check(t.end >= 0, who + " never ends");
                                check(!t.brood.isAlive() || Moves.performance(t.brood) == null, who + " keeps its pose");
                                check(t.brood.isAlive() != t.move.name().equals("let_go"), who + (t.brood.isAlive() ? " survives" : " does not survive") + " its own move");
                                check(t.brood.getPassengers().isEmpty() && t.prey.getVehicle() != t.brood, who + " does not let go");
                                check(t.brood.getY() > FLAT - 1.5, who + " ends up at " + t.brood.position());
                                check(t.prey.getY() > FLAT - 1.5, who + " pushes its prey through the ground");
                                check(all(level, Mob.class).size() < 40, who + " leaves " + all(level, Mob.class).size() + " mobs");
                                boolean works = t.move.name().equals("labour") ? t.born > 0 : t.move.name().equals("second_face") ? t.worn : t.dealt > 0;
                                if (!works) {
                                    missed.add(t);
                                } else {
                                    line.append(String.format(Locale.ROOT, " %s/%s %s in %d,", t.kind.id, t.move.name(), t.move.name().equals("labour") ? "bears " + t.born : t.worn ? "worn" : "" + Math.round(t.dealt), t.end - t.start));
                                }
                            }
                        });
                    }
                    if (!missed.isEmpty()) {
                        say("strength " + s + " missed: " + missed.stream().map(t -> t.kind.id + "/" + t.move.name()).toList());
                    }
                    todo = missed;
                }
                for (int i = 0; i < line.length(); i += 330) {
                    say(s + "." + (char) ('a' + i / 330) + " " + line.substring(i, Math.min(line.length(), i + 330)));
                }
                todo.forEach(t -> check(false, t.kind.id + " does nothing to anybody with " + t.move.name() + " with strength " + s));
            }

            // left alone with somebody, each of them does what it does by itself
            for (BroodKind kind : BroodKind.values()) {
                if (!wanted(kind) || kind == BroodKind.SCREAMER || kind == BroodKind.HEALER) {
                    continue;
                }
                Trial t = new Trial();
                onLevel(world, level -> {
                    Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                    clear(level);
                    flatten(level, home[0], 46);
                    t.brood = put(level, kind, home[0].offset(0, kind.body == BroodKind.Body.FLIES ? 6 : 0, -12), 0);
                    t.prey = villager(level, home[0].offset(0, 0, kind == BroodKind.RIBTRAP ? -12 : kind.body == BroodKind.Body.STANDS ? -9 : 0));
                    sturdy(t.prey);
                });
                int[] took = {-1};
                boolean met = until(context, world, 420, level -> {
                    took[0] += 2;
                    Infection.cure(t.prey);
                    return t.prey.getHealth() < 1024;
                });
                say(kind.id + " by itself: " + (met ? "the first wound after " + took[0] + " ticks" : "nothing"));
                check(met, kind.id + " does nothing by itself, it is at " + t.brood.position().subtract(Vec3.atBottomCenterOf(home[0])) + " with target " + t.brood.getTarget());
            }
        }
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.setGenerateStructures(true)).create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] place = new BlockPos[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.BLOOD_SKY);
                place[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT).south(6);
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            world.getServer().runCommand("tp @p " + place[0].getX() + " " + (FLAT + 3) + " " + (place[0].getZ() + 26) + " 180 0");
            world.getServer().runCommand("time set 11500");
            context.waitTicks(200);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (BroodKind kind : BroodKind.values()) {
                if (!wanted(kind)) {
                    continue;
                }
                double up = kind.body == BroodKind.Body.FLIES ? 1.4 : 0;
                onLevel(world, level -> {
                    clear(level);
                    BlockPos at = place[0].offset(0, 0, 14);
                    double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                    Brood brood = put(level, kind, at.atY((int) ground), 0);
                    brood.setPos(brood.getX(), ground + up, brood.getZ());
                    brood.setNoAi(true);
                });
                double tall = kind.height * kind.size;
                view(world, place[0].offset(0, 0, 14), Math.max(2.6, 1.6 + tall * 0.95 + kind.width * 0.6), 1.62, tall * 0.5 + up, kind == BroodKind.STALKER ? 0 : 24);
                context.waitTicks(20);
                world.getConnection().waitForChunksRender(false, 1200);
                if (kind == BroodKind.STALKER) { // it is only there when nobody looks at it
                    world.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ ~38 ~");
                }
                context.waitTicks(20);
                shot(context, "brood_" + kind.id);
            }
        }
    }

    // ------------------------------------------------------------ the film

    private static void film(ClientGameTestContext context) {
        String[] scenes = System.getenv().getOrDefault("SHOWCASE_SCENES", "walk_hugger").split(",");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            world.getServer().runCommand("time set 11800");
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            context.waitTicks(10); // the client has to know the phase first, or it goes back to the old one
            context.runOnClient(mc -> HollowStarSky.show(Phase.HIVE_LORDS.number()));
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (String scene : scenes) { // such as walk_queen or from_below_burrower
                if (scene.equals("face")) {
                    faceFilm(context, world, home[0]);
                    continue;
                }
                int cut = scene.lastIndexOf('_');
                String what = scene.substring(0, cut);
                BroodKind kind = BroodKind.valueOf(scene.substring(cut + 1).toUpperCase(Locale.ROOT));
                boolean walks = what.equals("walk");
                boolean flies = kind.body == BroodKind.Body.FLIES;
                Brood[] brood = new Brood[1];
                Mob[] prey = new Mob[1];
                Move move = walks ? null : what.equals("transfusion") ? BroodBook.TRANSFUSION : BroodBook.of(kind).stream().filter(m -> m.name().equals(what)).findFirst().orElseThrow();
                double gap = walks ? 0 : Math.clamp(3.5, move.near() + 0.8, Math.max(0.8, move.far() * 0.6));
                onLevel(world, level -> {
                    clear(level);
                    flatten(level, home[0], 46);
                    BlockPos at = home[0].offset(walks ? -5 : -2, flies ? 2 : 0, 0);
                    brood[0] = put(level, kind, at, walks ? -80 : -70);
                    if (walks) {
                        brood[0].setAttached(ModAttachments.NEXT_MOVE, Long.MAX_VALUE);
                        Mob far = villager(level, home[0].offset(18, 0, 3));
                        brood[0].setTarget(far);
                    }
                    brood[0].setNoAi(true); // until the camera runs
                });
                double tall = Math.max(kind.height, kind.width) * kind.size;
                view(world, home[0], 3 + 1.2 * tall + gap * 0.6, 1.8, tall * 0.4 + (flies ? 1.4 : 0), 0);
                if (kind == BroodKind.STALKER) { // nobody sees it who looks at it
                    world.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ ~26 ~");
                }
                context.waitTicks(12);
                int length = walks ? 90 : Math.min(110, move.length() + 24);
                for (int tick = 0; tick < length; tick++) {
                    int now = tick;
                    onLevel(world, level -> {
                        if (now == 2 && walks) {
                            brood[0].setNoAi(false);
                        }
                        if (now == 6 && !walks) {
                            Vec3 way = Vec3.directionFromRotation(0, -70).scale(brood[0].getBbWidth() / 2 + gap + 0.3);
                            Vec3 at = new Vec3(brood[0].getX() + way.x, FLAT, brood[0].getZ() + way.z);
                            if (what.equals("transfusion")) {
                                Mob host = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                                host.snapTo(at.x, at.y, at.z, 110, 0);
                                level.addFreshEntity(host);
                                prey[0] = Infection.take(host, 3);
                                prey[0].setHealth(prey[0].getMaxHealth() * 0.2F);
                                prey[0].setNoAi(true);
                            } else {
                                prey[0] = villager(level, BlockPos.containing(at));
                                prey[0].snapTo(at.x, at.y, at.z, 110, 0);
                                sturdy(prey[0]);
                                brood[0].setTarget(prey[0]);
                            }
                            brood[0].setNoAi(false);
                            Moves.begin(level, brood[0], move, prey[0]);
                        }
                        if (prey[0] != null && !what.equals("transfusion")) {
                            Infection.cure(prey[0]);
                        }
                    });
                    shot(context, String.format("film_%s_%03d", scene, tick));
                    context.waitTicks(1);
                }
                say(scene + " filmed");
            }
        }
    }

    /** Seen by the one whose face it is. */
    private static void faceFilm(ClientGameTestContext context, TestSingleplayerContext world, BlockPos home) {
        Brood[] one = new Brood[1];
        context.getInput().pressKey(options -> options.keyToggleGui); // it lies over the eyes like a helmet, and is gone without the rest of the screen
        onLevel(world, level -> {
            clear(level);
            flatten(level, home, 46);
            survivor(level, home, 2);
            for (int i = 0; i < 3; i++) {
                Mob cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
                cow.snapTo(home.getX() + 3 * i - 3, FLAT, home.getZ() - 9, 0, 0);
                level.addFreshEntity(cow);
                cow.removeFreeWill();
            }
            one[0] = put(level, BroodKind.HUGGER, home.offset(0, 0, -5), 0);
            one[0].setStrength(1); // a young one, so that somebody without armor lives through it
            one[0].setAttached(ModAttachments.NEXT_MOVE, Long.MAX_VALUE);
        });
        context.waitTicks(12);
        for (int tick = 0; tick < 130; tick++) {
            int now = tick;
            if (tick == 10) {
                onLevel(world, level -> {
                    one[0].setTarget(player(level));
                    Moves.begin(level, one[0], BroodBook.of(BroodKind.HUGGER).getFirst(), player(level));
                });
            }
            if (now >= 88 && now < 112) {
                if (now % 4 == 0) {
                    context.getInput().holdKey(options -> options.keyShift);
                } else if (now % 4 == 2) {
                    context.getInput().releaseKey(options -> options.keyShift);
                }
            }
            shot(context, String.format("film_face_%03d", tick));
            context.waitTicks(1);
        }
        context.getInput().releaseKey(options -> options.keyShift);
        onLevel(world, level -> {
            say("the face came off: " + (one[0].wearer() == null));
            player(level).setGameMode(GameType.CREATIVE);
            player(level).removeAllEffects();
            PlayerInfection.set(player(level), 0);
            player(level).getAbilities().flying = true;
            player(level).onUpdateAbilities();
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
    }

    // ------------------------------------------------------------ helpers

    private static void view(TestSingleplayerContext world, BlockPos at, double far, double up, double look, double angle) {
        onLevel(world, level -> {
            double x = at.getX() + 0.5 + Math.sin(Math.toRadians(angle)) * far;
            double z = at.getZ() + 0.5 + Math.cos(Math.toRadians(angle)) * far;
            double y = at.getY() + up - 1.62;
            Vec3 way = new Vec3(at.getX() + 0.5, at.getY() + look, at.getZ() + 0.5).subtract(x, y + 1.62, z);
            player(level).connection.teleport(x, y, z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
        });
    }

    private static void calm(TestSingleplayerContext world) {
        for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                "gamerule random_tick_speed 0", "difficulty hard", "time set 18000", "kill @e[type=!player]")) {
            world.getServer().runCommand(command);
        }
        onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
    }

    private static Brood put(ServerLevel level, BroodKind kind, BlockPos at, float turn) {
        EntityType<Brood> type = ModEntities.BROODS.get(kind);
        Brood brood = type.create(level, EntitySpawnReason.COMMAND);
        brood.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, turn, 0);
        brood.setYBodyRot(turn);
        brood.setYHeadRot(turn);
        brood.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.COMMAND, null);
        brood.setPersistenceRequired();
        level.addFreshEntity(brood);
        return brood;
    }

    private static Mob villager(ServerLevel level, BlockPos at) {
        Mob mob = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        mob.removeFreeWill();
        return mob;
    }

    private static Arrow arrow(ServerLevel level, Vec3 at) {
        return new Arrow(level, at.x, at.y, at.z, new ItemStack(Items.ARROW), null);
    }

    private static ServerPlayer survivor(ServerLevel level, BlockPos home, double z) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();
        PlayerInfection.set(player, 0);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 9999, 1, false, false, false));
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.teleportTo(level, home.getX() + 0.5, FLAT, home.getZ() + 0.5 + z, Set.of(), 180, 0, true);
        return player;
    }

    private static boolean until(ClientGameTestContext context, TestSingleplayerContext world, int ticks, java.util.function.Function<ServerLevel, Boolean> done) {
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

    private static void flatten(ServerLevel level, BlockPos home, int reach) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-reach, -3, -reach), home.offset(reach, 9, reach))) {
            int y = pos.getY() - FLAT;
            Block block = y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos.immutable(), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void say(String text) {
        System.out.println("[moves] brood: " + text);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            System.out.println("[moves] PROBLEM: " + problem);
        }
    }
}
