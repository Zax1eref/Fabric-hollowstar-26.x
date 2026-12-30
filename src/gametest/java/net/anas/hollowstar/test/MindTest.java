package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.client.HollowStarSky;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.moves.MindBook;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

import static net.anas.hollowstar.test.InfectionTest.all;
import static net.anas.hollowstar.test.InfectionTest.clear;
import static net.anas.hollowstar.test.InfectionTest.onLevel;
import static net.anas.hollowstar.test.InfectionTest.player;
import static net.anas.hollowstar.test.InfectionTest.shot;

/** The star: how it is called, how it fights, how it loses its arms, and what is left of the world when it is dead. */
public class MindTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final String SOME = System.getenv("SHOWCASE_MOBS");
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("mind")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("mind-rules")) {
            rules(context);
        }
        if (only == null || only.equals("mind-end")) {
            end(context);
        }
        if (only == null || only.equals("mind-moves")) {
            moves(context);
        }
        if (only == null || only.equals("mind-looks")) {
            looks(context);
        }
        if ("mind-film".equals(only)) {
            film(context);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    // ------------------------------------------------------------ how it comes, and how it loses its arms

    private static void rules(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ()));

            // who may call it, and when
            onLevel(world, level -> {
                ServerPlayer player = survivor(level, home[0], 0);
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HIVE_LURE));
                check(Descent.call(level, player) == Descent.Answer.TOO_FAR, "it hears a call in phase 5");
                player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
                check(player.getMainHandItem().is(ModItems.HIVE_LURE), "a call that nobody hears costs the lure");
                Outbreak.set(level.getServer(), Phase.MASS_MUTATION);
                level.setBlock(home[0].above(3), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                check(Descent.call(level, player) == Descent.Answer.NO_SKY, "it comes through a roof");
                level.setBlock(home[0].above(3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                check(all(level, HiveMind.class).isEmpty() && Descent.star(level) == Descent.ABOVE, "it is here already");
            });
            context.waitTicks(70); // the lure has to rest
            HiveMind[] mind = new HiveMind[1];
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
                check(player.getMainHandItem().isEmpty(), "the lure is still there");
                mind[0] = all(level, HiveMind.class).stream().findFirst().orElse(null);
                check(mind[0] != null && mind[0].isFalling() && mind[0].getY() > FLAT + 50, "nothing falls out of the sky: " + mind[0]);
            });
            if (mind[0] == null) {
                return;
            }
            context.waitTicks(20);
            int client = context.computeOnClient(mc -> Descent.star(mc.level));
            onLevel(world, level -> {
                check(client == Descent.HERE && Descent.isHere(level), "the sky still has a star: " + client);
                float health = mind[0].getHealth();
                mind[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 100);
                check(mind[0].getHealth() == health, "it can be hurt in the air");
                check(Descent.call(level, player(level)) == Descent.Answer.HERE_ALREADY, "two stars in one sky");
            });
            int[] fell = {20};
            check(until(context, world, 400, level -> {
                fell[0] += 2;
                return !mind[0].isFalling();
            }), "it never lands");
            onLevel(world, level -> {
                say("it fell for " + fell[0] + " ticks and landed at " + round(mind[0].position().subtract(Vec3.atBottomCenterOf(home[0]))) + ", health " + mind[0].getHealth() + ", " + round(new Vec3(mind[0].getBbWidth(), mind[0].getBbHeight(), 0)));
                check(mind[0].getY() < FLAT + 2.5, "it hangs at " + mind[0].getY());
                check(player(level).isAlive(), "whoever calls it is dead before it begins");
                check(mind[0].getHealth() == 1024 && mind[0].arms() == HiveMind.ARMS, "it arrives with " + mind[0].arms() + " arms");
                mind[0].setNoAi(true);
                player(level).setGameMode(GameType.CREATIVE);
            });

            // every sixth part takes the arm that is nearest to the attacker
            List<String> lost = new ArrayList<>();
            for (int part = 0; part < 5; part++) {
                int step = part;
                double side = step % 2 == 0 ? 7 : -7; // it looks south, so its left arm is in the east
                int before = context.computeOnClient(mc -> mind[0].arms());
                boolean[] had = new boolean[HiveMind.ARMS];
                onLevel(world, level -> {
                    mind[0].setYBodyRot(0);
                    mind[0].setYRot(0);
                    player(level).connection.teleport(mind[0].getX() + side, FLAT, mind[0].getZ() + 1, 90, 0);
                    for (ApexKind kin : ApexKind.values()) {
                        had[kin.ordinal()] = mind[0].has(kin);
                    }
                });
                int[] blows = {0};
                until(context, world, 400, level -> {
                    if (mind[0].arms() == before && mind[0].tickCount % 12 < 2) {
                        blows[0]++;
                        mind[0].hurtServer(level, level.damageSources().playerAttack(player(level)), step == 0 ? 900 : 200);
                    }
                    return mind[0].arms() < before;
                });
                onLevel(world, level -> {
                    int gone = before - mind[0].arms();
                    check(gone == (step == 4 ? 2 : 1), "blow " + step + " took " + gone + " arms");
                    for (ApexKind kin : ApexKind.values()) {
                        if (had[kin.ordinal()] && !mind[0].has(kin)) {
                            lost.add((side > 0 ? "left " : "right ") + kin.id + " after " + blows[0]);
                        }
                    }
                    check(mind[0].isDown(), "it does not feel that an arm is gone");
                    float health = mind[0].getHealth();
                    mind[0].heal(1000);
                    check(mind[0].getHealth() <= 1024F * Math.max(1, mind[0].arms()) / 6 + 0.1F && mind[0].arms() == before - gone, "it grows back: " + health + " and then " + mind[0].getHealth());
                });
                context.waitTicks(14);
            }
            say("it lost " + lost);
            check(lost.size() == 6, "it lost " + lost);
            onLevel(world, level -> {
                long free = all(level, Mob.class).stream().filter(mob -> mob != mind[0] && Infection.isParasite(mob)).count();
                say(free + " bodies came out of its arms");
                check(free >= 8 && free <= 24, free + " bodies came out of its arms");
                check(all(level, HiveMind.class).size() == 1, "there are " + all(level, HiveMind.class).size());
                // a second one does not stay
                HiveMind other = ModEntities.HIVE_MIND.create(level, EntitySpawnReason.COMMAND);
                other.snapTo(home[0].getX() + 20, FLAT, home[0].getZ(), 0, 0);
                level.addFreshEntity(other);
            });
            context.waitTicks(14);
            onLevel(world, level -> check(all(level, HiveMind.class).size() == 1, "a second star stays"));

            // nobody is there any more
            onLevel(world, level -> {
                clearOnly(level, mob -> !(mob instanceof HiveMind));
                mind[0].setNoAi(false);
                player(level).setGameMode(GameType.SPECTATOR);
            });
            int[] waited = {0};
            check(until(context, world, 1500, level -> {
                waited[0] += 2;
                return mind[0].isRemoved();
            }), "it stays although nobody is there");
            onLevel(world, level -> {
                say("it left after " + waited[0] + " ticks alone");
                check(Descent.star(level) == Descent.ABOVE && !level.hasAttached(ModAttachments.MIND), "the star is not back in the sky");
                check(Outbreak.phase(level) == Phase.MASS_MUTATION, "the world is in phase " + Outbreak.phase(level));
            });
        }
    }

    // ------------------------------------------------------------ the end of the outbreak

    private static void end(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            HiveMind[] mind = new HiveMind[1];
            List<Mob> kin = new ArrayList<>();
            HiveHeart[] heart = new HiveHeart[1];
            onLevel(world, level -> {
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                Outbreak.set(level.getServer(), Phase.DOOMSDAY);
                player(level).connection.teleport(home[0].getX() + 0.5, FLAT, home[0].getZ() + 14.5, 180, -20);
            });
            // on the last day it comes on its own
            onLevel(world, level -> {
                player(level).setGameMode(GameType.SURVIVAL);
                player(level).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 9999, 4, false, false, false));
                level.setAttached(ModAttachments.NEXT_MIND, 30L);
            });
            check(until(context, world, 120, level -> !all(level, HiveMind.class).isEmpty()), "it does not come on the last day");
            onLevel(world, level -> all(level, HiveMind.class).forEach(HiveMind::discard));
            context.waitTicks(4);
            onLevel(world, level -> {
                player(level).setGameMode(GameType.CREATIVE);
                level.removeAttached(ModAttachments.MIND);
                mind[0] = ModEntities.HIVE_MIND.create(level, EntitySpawnReason.COMMAND);
                mind[0].snapTo(home[0].getX() + 0.5, FLAT + 0.5, home[0].getZ() + 0.5, 0, 0);
                level.addFreshEntity(mind[0]);
                for (int i = 0; i < 3; i++) {
                    Mob husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                    husk.snapTo(home[0].getX() + 8 + 2 * i, FLAT, home[0].getZ() + 6, 0, 0);
                    husk.setPersistenceRequired();
                    level.addFreshEntity(husk);
                    kin.add(Infection.turn(husk, 2 + i));
                }
                mind[0].setHealth(1);
                heart[0] = Hives.found(level, home[0].offset(18, 0, -16), 2);
            });
            context.waitTicks(12);
            onLevel(world, level -> {
                mind[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 500);
                check(mind[0].isDeadOrDying(), "it does not die: " + mind[0].getHealth());
                check(Outbreak.phase(level) == Phase.DOOMSDAY, "the world is saved before it has fallen");
            });
            for (int i = 0; i < 6; i++) {
                context.waitTicks(i == 0 ? 8 : HiveMind.COLLAPSE / 6);
                shot(context, "end_" + i);
            }
            onLevel(world, level -> check(!mind[0].isRemoved(), "it is gone before the end"));
            check(until(context, world, 100, level -> mind[0].isRemoved()), "it falls for longer than " + HiveMind.COLLAPSE);
            onLevel(world, level -> {
                check(Outbreak.phase(level) == Phase.QUIET && Descent.isOver(level), "the world is in phase " + Outbreak.phase(level) + " with star " + Descent.star(level));
                List<String> drops = all(level, ItemEntity.class).stream().map(item -> item.getItem().getCount() + " " + item.getItem().getItem()).toList();
                say("it leaves " + drops);
                check(drops.stream().anyMatch(drop -> drop.contains("hive_mind_heart")), "it leaves no heart: " + drops);
            });
            context.waitTicks(20);
            shot(context, "end_title");
            int[] took = {20, 0};
            check(until(context, world, 1200, level -> {
                took[0] += 2;
                return kin.stream().allMatch(mob -> !mob.isAlive());
            }), "they live on without it: " + kin);
            check(until(context, world, 1200, level -> {
                took[1] += 2;
                return !heart[0].isAlive();
            }), "the hive lives on without it: " + heart[0].getHealth());
            say("the others lived for " + took[0] + " ticks, and the hive for " + took[1] + " more");
            context.waitTicks(300);
            shot(context, "end_empty_sky");
            context.waitTicks(700);
            shot(context, "end_healed_sky");
            onLevel(world, level -> {
                check(Outbreak.phase(level) == Phase.QUIET, "it begins again by itself: " + Outbreak.phase(level));
                check(Descent.call(level, player(level)) == Descent.Answer.NOBODY, "somebody still answers");
            });

            // the heart
            Mob[] hunter = new Mob[2];
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), Phase.PACKS);
                check(Descent.star(level) == Descent.ABOVE, "a new outbreak has no star");
                ServerPlayer player = survivor(level, home[0], 0);
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.HIVE_MIND_HEART));
                PlayerInfection.set(player, 60);
                Mob husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                husk.snapTo(home[0].getX() + 0.5, FLAT, home[0].getZ() - 4.5, 0, 0);
                level.addFreshEntity(husk);
                hunter[0] = Infection.turn(husk, 2);
            });
            context.waitTicks(80);
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                say("with the heart: infection 60 -> " + PlayerInfection.get(player) + ", health " + player.getHealth() + ", target " + hunter[0].getTarget());
                check(hunter[0].getTarget() != player && player.getHealth() == player.getMaxHealth(), "they still hunt whoever holds the heart");
                check(PlayerInfection.get(player) < 60, "the heart does not heal");
                PlayerInfection.expose(player, 20);
                check(PlayerInfection.get(player) < 60, "whoever holds the heart can still fall ill");
                hunter[0].snapTo(player.getX(), FLAT, player.getZ() - 3, 0, 0);
                float before = hunter[0].getHealth();
                player.gameMode.useItem(player, level, player.getOffhandItem(), InteractionHand.OFF_HAND);
                check(hunter[0].getHealth() < before, "the beat hurts nobody");
                check(player.getOffhandItem().is(ModItems.HIVE_MIND_HEART), "the heart is used up");
            });
            context.waitTicks(6);
            shot(context, "end_heart_beats");
            onLevel(world, level -> {
                check(!hunter[0].isAlive() || hunter[0].distanceTo(player(level)) > 4, "the beat pushes nobody: " + hunter[0].distanceTo(player(level)));
                player(level).setGameMode(GameType.CREATIVE);
            });
        }
    }

    // ------------------------------------------------------------ what it can do

    private static void moves(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                Outbreak.set(level.getServer(), Phase.DOOMSDAY);
            });
            for (Move move : MindBook.all()) {
                if (SOME != null && !List.of(SOME.split(",")).contains(move.name())) {
                    continue;
                }
                HiveMind[] mind = new HiveMind[1];
                Mob[] prey = new Mob[4];
                double gap = Math.clamp(8, move.near() + 1, move.far() * 0.7);
                onLevel(world, level -> {
                    clear(level);
                    flatten(level, home[0], 34);
                    mind[0] = put(level, home[0].offset(0, 0, -8), 0);
                    mind[0].setAttached(ModAttachments.NEXT_MOVE, Long.MAX_VALUE);
                    if (move.name().equals("last_word")) {
                        mind[0].setHealth(150);
                        for (ApexKind kin : ApexKind.values()) {
                            mind[0].tear(level, kin);
                        }
                        clearOnly(level, mob -> mob != mind[0]);
                    }
                    ServerPlayer player = survivor(level, home[0], -8 + mind[0].getBbWidth() / 2 + gap);
                    player.connection.teleport(player.getX() + 1.5, FLAT, player.getZ(), 180, -28);
                    player.removeAllEffects();
                    player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
                    player.setHealth(1024);
                    for (int i = 0; i < 4; i++) {
                        if (move.name().equals("come_home")) {
                            Mob husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                            husk.snapTo(home[0].getX() + 12 * (i % 2 == 0 ? 1 : -1), FLAT, home[0].getZ() - 8 + 6 * (i / 2), 0, 0);
                            level.addFreshEntity(husk);
                            prey[i] = Infection.turn(husk, 2);
                            mind[0].setHealth(500);
                        } else {
                            prey[i] = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                            prey[i].snapTo(home[0].getX() - 6 + 3.4 * i, FLAT, home[0].getZ() - 8 + mind[0].getBbWidth() / 2 + gap + i, 180, 0);
                            level.addFreshEntity(prey[i]);
                            prey[i].removeFreeWill();
                            prey[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
                            prey[i].setHealth(1024);
                        }
                    }
                    mind[0].setTarget(player);
                    check(MindBook.can(mind[0], move), move.name() + " is not possible");
                    Moves.begin(level, mind[0], move, player);
                });
                int[] took = {0};
                float[] seen = new float[2];
                boolean over = until(context, world, move.length() + 60, level -> {
                    took[0] += 2;
                    if (took[0] == move.warning() + (move.length() - move.warning()) / 2 / 2 * 2) {
                        seen[1] = 1;
                    }
                    if (!move.name().equals("come_home")) {
                        for (Mob one : prey) {
                            Infection.cure(one);
                        }
                    }
                    seen[0] = Math.max(seen[0], PlayerInfection.get(player(level)));
                    PlayerInfection.set(player(level), Math.min(60, PlayerInfection.get(player(level))));
                    return !Moves.isBusy(mind[0]);
                });
                context.waitTicks(24);
                onLevel(world, level -> {
                    ServerPlayer player = player(level);
                    float hurt = 1024 - player.getHealth();
                    double others = 0;
                    for (Mob one : prey) {
                        others += move.name().equals("come_home") ? 0 : 1024 - one.getHealth();
                    }
                    long copies = all(level, RisenPlayer.class).stream().filter(RisenPlayer::isCopy).count();
                    say(String.format(Locale.ROOT, "%s in %d ticks: %.0f damage to the player, %.0f to four villagers, %.0f %% infection, %d copies, health %.0f", move.name(), took[0], hurt, others, seen[0], copies, mind[0].getHealth()));
                    check(over, move.name() + " never ends");
                    switch (move.name()) {
                        case "look_at_me" -> check(seen[0] > 8 && copies == 1, "it looks at you and nothing happens: " + seen[0] + " and " + copies + " copies");
                        case "come_home" -> check(mind[0].getHealth() > 540 && all(level, Mob.class).size() <= 3, "nobody comes home: " + mind[0].getHealth());
                        default -> check(hurt + others > 0, move.name() + " does nothing to anybody");
                    }
                    check(all(level, Mob.class).size() < 40, move.name() + " leaves " + all(level, Mob.class).size() + " mobs");
                    check(mind[0].getY() > FLAT - 3 && mind[0].getY() < FLAT + 4, move.name() + " ends at " + mind[0].position());
                });
            }

            // by itself, against somebody who only stands there
            onLevel(world, level -> {
                clear(level);
                flatten(level, home[0], 34);
                HiveMind mind = put(level, home[0].offset(0, 0, -14), 0);
                ServerPlayer player = survivor(level, home[0], 8);
                player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
                player.setHealth(1024);
                mind.setTarget(player);
            });
            Set<String> used = new java.util.TreeSet<>();
            until(context, world, 1100, level -> {
                all(level, HiveMind.class).forEach(mind -> used.add(mind.lastMove));
                PlayerInfection.set(player(level), 0);
                return false;
            });
            onLevel(world, level -> {
                say(String.format(Locale.ROOT, "a minute with it: %.0f damage without armour, it used %s, %d shots, %d things in the ground, %d mobs", 1024 - player(level).getHealth(), used, all(level, Shot.class).size(), all(level, Blight.class).size(), all(level, Mob.class).size()));
                check(used.size() >= 5, "it only used " + used);
                check(player(level).getHealth() < 1000, "it hardly touches anybody");
                player(level).getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
                player(level).setGameMode(GameType.CREATIVE);
            });
        }
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            world.getServer().runCommand("time set 11600");
            BlockPos[] home = new BlockPos[1];
            HiveMind[] mind = new HiveMind[1];
            onLevel(world, level -> {
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            context.waitTicks(30);
            context.waitTicks(10);
            context.runOnClient(mc -> HollowStarSky.show(9));
            context.getInput().pressKey(options -> options.keyToggleGui);
            world.getServer().runCommand("tp @p " + home[0].getX() + " " + FLAT + " " + home[0].getZ() + " 180 -24");
            context.waitTicks(30);
            shot(context, "mind_0_in_the_sky");
            // it comes down
            onLevel(world, level -> mind[0] = Descent.come(level, Vec3.atBottomCenterOf(home[0].offset(0, 0, -26))));
            for (int i = 0; i < 5; i++) {
                context.waitTicks(22);
                shot(context, "mind_1_falls_" + i);
            }
            until(context, world, 300, level -> !mind[0].isFalling());
            context.waitTicks(3);
            shot(context, "mind_2_lands");
            onLevel(world, level -> mind[0].setNoAi(true));
            int n = 0;
            for (double[] eye : new double[][]{{20, 2, 9, 0}, {21, 2, 9, 40}, {21, 2, 9, -40}, {22, 2, 9, 90}, {22, 2, 9, 180}, {9, 1.7, 7, 0}, {48, 12, 9, 20}}) {
                onLevel(world, level -> {
                    mind[0].snapTo(home[0].getX() + 0.5, FLAT + 0.4, home[0].getZ() - 25.5, 0, 0);
                    mind[0].setYBodyRot(0);
                    mind[0].setYHeadRot(0);
                });
                view(world, home[0].offset(0, 0, -26), eye[0], eye[1], eye[2], eye[3]);
                context.waitTicks(14);
                shot(context, "mind_3_" + n++);
            }
            // arm after arm
            view(world, home[0].offset(0, 0, -26), 23, 2, 8, 0);
            for (ApexKind kin : ApexKind.values()) {
                onLevel(world, level -> {
                    mind[0].tear(level, kin);
                    clearOnly(level, mob -> mob != mind[0]);
                });
                context.waitTicks(14);
                shot(context, "mind_4_" + kin.id + "_a");
                context.waitTicks(16);
                shot(context, "mind_4_" + kin.id + "_b");
                context.waitTicks(70);
            }
            shot(context, "mind_5_only_the_eye");
        }
    }

    // ------------------------------------------------------------ the film

    private static void film(ClientGameTestContext context) {
        String[] scenes = System.getenv().getOrDefault("SHOWCASE_SCENES", "falls").split(",");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            world.getServer().runCommand("time set 11800");
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (String scene : scenes) {
                HiveMind[] mind = new HiveMind[1];
                Mob[] prey = new Mob[3];
                BlockPos at = home[0].offset(0, 0, -20);
                boolean falls = scene.equals("falls");
                boolean dies = scene.equals("dies");
                boolean tears = scene.startsWith("tear_");
                Move move = falls || dies || tears ? null : MindBook.all().stream().filter(m -> m.name().equals(scene)).findFirst().orElseThrow();
                onLevel(world, level -> {
                    clear(level);
                    level.removeAttached(ModAttachments.MIND);
                    Outbreak.set(level.getServer(), falls ? Phase.DOOMSDAY : Phase.CATACLYSM);
                    flatten(level, home[0], 40);
                    if (!falls) {
                        mind[0] = put(level, at, 0);
                        mind[0].setNoAi(true);
                        if (dies || scene.equals("last_word")) {
                            mind[0].setHealth(150);
                            for (ApexKind kin : ApexKind.values()) {
                                mind[0].tear(level, kin);
                            }
                            clearOnly(level, mob -> mob != mind[0]);
                        }
                    }
                });
                context.waitTicks(10);
                context.runOnClient(mc -> HollowStarSky.show(falls ? 10 : 9));
                view(world, at, falls ? 30 : 25, falls ? 1.8 : 3, falls ? 22 : 7.5, 18);
                context.waitTicks(falls ? 40 : 110);
                int length = falls ? 230 : dies ? HiveMind.COLLAPSE + 60 : tears ? 110 : Math.min(150, move.length() + 20);
                long[] time = new long[1];
                onLevel(world, level -> time[0] = level.getGameTime());
                for (int tick = 0; tick < length; tick++) {
                    int now = tick;
                    onLevel(world, level -> {
                        if (now == 8) {
                            if (falls) {
                                Descent.come(level, Vec3.atBottomCenterOf(at));
                            } else if (dies) {
                                mind[0].setHealth(1);
                                mind[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 500);
                            } else if (tears) {
                                mind[0].tear(level, ApexKind.valueOf(scene.substring(5).toUpperCase(Locale.ROOT)));
                                clearOnly(level, mob -> mob != mind[0]);
                            } else {
                                for (int i = 0; i < 3; i++) {
                                    if (scene.equals("come_home")) {
                                        Mob husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                                        husk.snapTo(at.getX() - 12 + 12 * i, FLAT, at.getZ() + 12, 180, 0);
                                        level.addFreshEntity(husk);
                                        prey[i] = Infection.turn(husk, 3);
                                        mind[0].setHealth(500);
                                    } else {
                                        prey[i] = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                                        prey[i].snapTo(at.getX() - 5 + 5 * i, FLAT, at.getZ() + 10 + i, 180, 0);
                                        level.addFreshEntity(prey[i]);
                                        prey[i].removeFreeWill();
                                        prey[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
                                        prey[i].setHealth(1024);
                                    }
                                }
                                mind[0].setNoAi(false);
                                mind[0].setTarget(prey[1]);
                                Moves.begin(level, mind[0], move, prey[1]);
                            }
                        }
                        if (move != null && prey[0] != null && !scene.equals("come_home")) {
                            for (Mob one : prey) {
                                Infection.cure(one);
                            }
                        }
                    });
                    shot(context, String.format("film_%s_%03d", scene, tick));
                    context.waitTicks(1);
                }
                onLevel(world, level -> say(scene + " filmed: " + length + " pictures of " + (level.getGameTime() - time[0]) + " ticks"));
            }
        }
    }

    // ------------------------------------------------------------ helpers

    private static void clearOnly(ServerLevel level, java.util.function.Predicate<Entity> what) {
        all(level, Entity.class).stream().filter(what).forEach(Entity::discard);
    }

    private static HiveMind put(ServerLevel level, BlockPos at, float turn) {
        level.removeAttached(ModAttachments.MIND);
        HiveMind mind = ModEntities.HIVE_MIND.create(level, EntitySpawnReason.COMMAND);
        mind.snapTo(at.getX() + 0.5, FLAT + 0.4, at.getZ() + 0.5, turn, 0);
        mind.setYBodyRot(turn);
        mind.setYHeadRot(turn);
        level.addFreshEntity(mind);
        return mind;
    }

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
                "gamerule random_tick_speed 0", "difficulty normal", "time set 18000", "kill @e[type=!player]")) {
            world.getServer().runCommand(command);
        }
        onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
    }

    private static ServerPlayer survivor(ServerLevel level, BlockPos home, double z) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();
        PlayerInfection.set(player, 0);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.teleportTo(level, home.getX() + 0.5, FLAT, home.getZ() + 0.5 + z, Set.of(), 180, 0, true);
        return player;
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

    private static void flatten(ServerLevel level, BlockPos home, int reach) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-reach, -3, -reach), home.offset(reach, 9, reach))) {
            int y = pos.getY() - FLAT;
            Block block = y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos.immutable(), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static Vec3 round(Vec3 v) {
        return new Vec3(Math.round(v.x * 10) / 10.0, Math.round(v.y * 10) / 10.0, Math.round(v.z * 10) / 10.0);
    }

    private static void say(String text) {
        System.out.println("[mind] " + text);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            System.out.println("[mind] PROBLEM: " + problem);
        }
    }
}
