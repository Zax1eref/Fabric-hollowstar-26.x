package net.anas.hollowstar.test;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.moves.ApexBook;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.March;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static net.anas.hollowstar.test.InfectionTest.all;
import static net.anas.hollowstar.test.InfectionTest.clear;
import static net.anas.hollowstar.test.InfectionTest.onLevel;
import static net.anas.hollowstar.test.InfectionTest.player;
import static net.anas.hollowstar.test.InfectionTest.shot;
import static net.anas.hollowstar.test.InfectionTest.sturdy;

/** Stages 5 to 7: how three become one, what becomes of that one, what it can do, and how it looks. */
public class ApexTest implements FabricClientGameTest {
    /** The ground of a superflat world. */
    private static final int FLAT = -60;
    private static final int VIEW = 10;
    private static final String SOME = System.getenv("SHOWCASE_MOBS");
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("apex")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("apex-rules")) {
            rules(context);
        }
        if (only == null || only.equals("apex-ways")) {
            ways(context);
        }
        for (int stage = Apex.FIRST; stage <= Apex.LAST; stage++) {
            if (only == null || only.equals("apex-moves") || only.equals("apex-moves-" + stage)) {
                moves(context, stage);
            }
        }
        if (only == null || only.equals("apex-looks")) {
            looks(context);
        }
        if ("apex-film".equals(only)) {
            film(context);
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    // ------------------------------------------------------------ how they come about

    private static void rules(ClientGameTestContext context) {
        TestWorldSave save;
        int[] x = new int[2];
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            onLevel(world, level -> {
                x[0] = player(level).getBlockX();
                x[1] = player(level).getBlockZ() - 16;
            });
            BlockPos home = new BlockPos(x[0], FLAT, x[1]);

            // three full bodies of one kin find each other and melt
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                body(level, EntityTypes.ZOMBIE, home.offset(-9, 0, 0)).setAttached(ModAttachments.BIOMASS, Ascent.MELTS);
                body(level, EntityTypes.SKELETON, home.offset(9, 0, 2));
                body(level, EntityTypes.PILLAGER, home.offset(0, 0, -8));
            });
            context.waitTicks(60);
            onLevel(world, level -> {
                check(all(level, Chrysalis.class).isEmpty(), "they melt before their phase");
                Outbreak.set(level.getServer(), Phase.MASS_MUTATION);
            });
            check(until(context, world, 500, level -> !all(level, Chrysalis.class).isEmpty()), "three full bodies do not melt");
            onLevel(world, level -> {
                for (Chrysalis one : all(level, Chrysalis.class)) {
                    check(one.bodies() == 3 && one.kind() == ApexKind.PEOPLE, "in the skin are " + one.bodies() + " bodies of " + one.kind());
                }
                check(taken(level).isEmpty(), "the three are still there: " + taken(level));
                player(level).connection.teleport(home.getX() + 0.5, FLAT, home.getZ() + 9.5, 180, -6);
            });
            context.waitTicks(150);
            shot(context, "chrysalis_half");
            context.waitTicks(100);
            shot(context, "chrysalis_ripe");
            check(until(context, world, 100, level -> !all(level, Apex.class).isEmpty()), "nothing comes out of the skin");
            onLevel(world, level -> {
                Apex apex = all(level, Apex.class).getFirst();
                say("out of three came " + apex.getDisplayName().getString() + " with " + apex.getHealth() + " health, " + apex.getBbWidth() + " x " + apex.getBbHeight());
                check(apex.stage() == 5 && apex.kind() == ApexKind.PEOPLE && apex.getHealth() == apex.getMaxHealth() && apex.getMaxHealth() >= 180, "wrong: " + apex.stage() + " " + apex.kind() + " " + apex.getHealth());
                check(all(level, Chrysalis.class).isEmpty(), "the skin is still there");
            });
            shot(context, "just_risen");

            // whoever breaks the skin only has to deal with the three
            onLevel(world, level -> {
                clear(level);
                for (int i = 0; i < 3; i++) {
                    body(level, EntityTypes.COW, home.offset(3 * i - 3, 0, 0));
                }
            });
            world.getServer().runCommand("hollowstar merge @e[type=hollowstar:infected_cow]");
            context.waitTicks(40);
            onLevel(world, level -> {
                check(all(level, Chrysalis.class).size() == 1, "the command made " + all(level, Chrysalis.class));
                for (Chrysalis one : all(level, Chrysalis.class)) {
                    float before = one.getHealth();
                    one.hurtServer(level, level.damageSources().onFire(), 10);
                    check(before - one.getHealth() > 9, "fire takes " + (before - one.getHealth()));
                    one.hurtServer(level, level.damageSources().playerAttack(player(level)), 10000);
                }
            });
            context.waitTicks(30);
            onLevel(world, level -> {
                List<Mob> left = taken(level);
                check(left.size() == 3 && left.stream().allMatch(mob -> Infection.stage(mob) == 4 && mob.getHealth() < mob.getMaxHealth()), "out of the broken skin came " + left);
                clear(level);
                Outbreak.set(level.getServer(), Phase.HIVE_LORDS);
                Hives.found(level, home, 3);
            });

            // the further the world has fallen, the more can come out of a skin
            onLevel(world, level -> {
                clear(level);
                for (HiveHeart heart : all(level, HiveHeart.class)) {
                    heart.discard();
                }
                int[][] came = new int[3][3];
                Phase[] when = {Phase.MASS_MUTATION, Phase.HIVE_LORDS, Phase.CATACLYSM};
                for (int p = 0; p < 3; p++) {
                    Outbreak.set(level.getServer(), when[p]);
                    for (int i = 0; i < 1200; i++) {
                        came[p][Ascent.outcome(level, Vec3.atCenterOf(home)) - Apex.FIRST]++;
                    }
                }
                say("of 1200 each came " + java.util.Arrays.deepToString(came));
                check(came[0][0] == 1200 && came[1][1] > 350 && came[1][2] == 0 && came[2][1] > 250 && came[2][2] > 50 && came[2][2] < 160, "the wrong ones come out: " + java.util.Arrays.deepToString(came));
            });

            // whatever they were, what comes out is more than the strongest of them
            double[] golem = new double[2];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                List<Mob> three = new ArrayList<>();
                for (EntityType<? extends Mob> type : List.of(EntityTypes.IRON_GOLEM, EntityTypes.SPIDER, EntityTypes.SLIME)) {
                    three.add(body(level, type, home.offset(4 * three.size() - 4, 0, 0)));
                }
                for (Mob mob : three) {
                    golem[0] = Math.max(golem[0], mob.getMaxHealth());
                    golem[1] = Math.max(golem[1], Infection.strength(mob));
                }
            });
            world.getServer().runCommand("hollowstar merge @e[type=!player,type=!item]");
            check(until(context, world, 400, level -> !all(level, Apex.class).isEmpty()), "nothing comes out of the golem's skin");
            float[] wound = new float[3];
            onLevel(world, level -> {
                Apex apex = all(level, Apex.class).getFirst();
                say("a golem with " + golem[0] + " health that hits for " + golem[1] + " became " + apex.getDisplayName().getString() + " with " + apex.toughness() + " that hits for " + Infection.strength(apex));
                check(apex.toughness() > golem[0] * 1.2 && Infection.strength(apex) >= golem[1] - 0.01, "it is weaker than the golem in it");
                check(!apex.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "poison takes hold of it");
                clear(level);
                Apex other = stand(level, ApexKind.PEOPLE, 5, home, 0);
                other.setNoAi(false);
                other.setHealth(200);
                Mob prey = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                prey.snapTo(home.getX() + 0.5, FLAT, home.getZ() + 9.5, 0, 0);
                prey.setNoAi(true);
                level.addFreshEntity(prey);
                prey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
                prey.setHealth(1024);
                other.setTarget(prey);
                wound[0] = other.getHealth();
            });
            context.waitTicks(100);
            onLevel(world, level -> {
                Apex apex = all(level, Apex.class).getFirst();
                wound[1] = apex.getHealth();
                apex.hurtServer(level, level.damageSources().onFire(), 1);
                wound[2] = apex.getHealth();
                check(apex.getTarget() != null, "it does not fight");
            });
            context.waitTicks(70);
            onLevel(world, level -> {
                float now = all(level, Apex.class).getFirst().getHealth();
                say("while it fights 5 seconds bring it from " + wound[0] + " to " + wound[1] + ", and after a burn 3.5 seconds from " + wound[2] + " to " + now);
                check(wound[1] > wound[0] + 4, "its wounds do not close");
                check(now <= wound[2], "its wounds close although it was burnt");
                clear(level);
            });

            // one of them builds hives, and nothing it eats makes it anything else
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                Apex lord = stand(level, ApexKind.THINGS, 6, home.offset(16, 0, 6), 90);
                say(lord.getDisplayName().getString() + " has " + lord.getHealth() + " health");
                check(lord.isLord() && lord.getMaxHealth() > 600, "it has " + lord.getMaxHealth() + " health");
                lord.setHealth(100);
                Infection.feed(lord, 400);
                check(lord.getHealth() == 500, "a meal of 400 brings it from 100 to " + lord.getHealth());
                Infection.feed(lord, 5000);
                for (int i = 0; i < 200; i++) {
                    check(Ascent.outcome(level, lord.position()) != Apex.FIRST + 1, "a second one with a hive comes out next to it");
                }
                lord.builds = 1;
            });
            check(until(context, world, 900, level -> Hives.all(level).size() == 1), "it builds no hive");
            onLevel(world, level -> {
                check(all(level, Apex.class).stream().allMatch(apex -> apex.stage() == 6 && !Infection.isCocoon(apex)), "it became something else");
                for (HiveHeart heart : all(level, HiveHeart.class)) {
                    heart.discard();
                }
                clear(level);
                flatten(level, home, 44, FLAT);

                // stage 4 hardens with the world
                Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES);
                Mob zombie = body(level, EntityTypes.HUSK, home.offset(4, 0, 0));
                Mob dog = body(level, EntityTypes.WOLF, home.offset(-4, 0, 0));
                check(zombie.getMaxHealth() == 120 && dog.getMaxHealth() == 48, "in phase 5 a husk has " + zombie.getMaxHealth() + " and a wolf " + dog.getMaxHealth());
                zombie.setHealth(60);
            });
            float[] share = {0.5F};
            for (Phase phase : new Phase[]{Phase.MASS_MUTATION, Phase.CATACLYSM, Phase.DOOMSDAY, Phase.PACKS}) {
                onLevel(world, level -> Outbreak.set(level.getServer(), phase));
                context.waitTicks(205);
                onLevel(world, level -> {
                    for (Mob mob : taken(level)) {
                        boolean husk = mob.is(EntityTypes.HUSK);
                        double full = (husk ? 20 : 8) * 6 * phase.toughness();
                        double hits = (husk ? 3 : 4) * 6 * phase.strength();
                        say("phase " + phase.number() + ": " + mob.getName().getString() + " " + mob.getHealth() + "/" + mob.getMaxHealth() + ", hits for " + Infection.strength(mob));
                        check(Math.abs(mob.getMaxHealth() - full) < 0.5, "phase " + phase.number() + ": " + mob + " has " + mob.getHealth() + "/" + mob.getMaxHealth() + ", not " + full);
                        // it stays as wounded as it was, but for what heals in ten seconds
                        float now = mob.getHealth() / mob.getMaxHealth();
                        check(husk ? now > share[0] - 0.01F && now < share[0] + 0.13F : now > 0.99F, "phase " + phase.number() + ": " + mob + " had " + share[0] + " of its health and has " + now);
                        share[0] = husk ? now : share[0];
                        check(Math.abs(Infection.strength(mob) - hits) < 0.5, "phase " + phase.number() + ": " + mob + " hits for " + Infection.strength(mob) + ", not " + hits);
                    }
                    check(taken(level).size() == 2, "left are " + taken(level));
                });
            }

            // and the giant, of which there is only one
            onLevel(world, level -> {
                clear(level);
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                Apex last = stand(level, ApexKind.THINGS, 7, home, 0);
                say("the giant " + last.getDisplayName().getString() + " has " + last.getHealth() + " health, " + last.getBbWidth() + " x " + last.getBbHeight());
                check(Ascent.isEnding(level) && Ascent.last(level).id().equals(last.getUUID()), "nobody knows of the giant");
                for (int i = 0; i < 400; i++) {
                    check(Ascent.outcome(level, last.position()) != Apex.LAST, "there can be two giants");
                }
            });
            context.waitTicks(5);
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            check(until(context, world, 200, level -> !all(level, Apex.class).isEmpty()), "after loading it is gone");
            int[] ticks = new int[1];
            onLevel(world, level -> {
                Apex last = all(level, Apex.class).getFirst();
                check(last.stage() == 7 && last.getMaxHealth() >= 700 && last.getBbHeight() > 7, "after loading it is of stage " + last.stage() + " with " + last.getMaxHealth() + " health");
                check(Ascent.isEnding(level), "after loading nobody knows of it");
                level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(Outbreak.DAY * 5L, 0, level.getOverworldClockTime()));
                // blows of one sort hurt it less and less, fire always does
                player(level).setGameMode(GameType.CREATIVE);
                float[] lost = new float[12];
                for (int i = 0; i < lost.length; i++) {
                    float before = last.getHealth();
                    last.damageCooldownTime = 0;
                    last.hurtServer(level, level.damageSources().playerAttack(player(level)), 40);
                    lost[i] = before - last.getHealth();
                }
                float before = last.getHealth();
                last.damageCooldownTime = 0;
                last.hurtServer(level, level.damageSources().onFire(), 20);
                say("twelve blows of 40 take " + lost[0] + " to " + lost[11] + ", fire of 20 takes " + (before - last.getHealth()));
                check(lost[11] < lost[0] * 0.75, "it does not get used to blows: " + lost[0] + " to " + lost[11]);
                check(before - last.getHealth() > 12, "fire takes only " + (before - last.getHealth()));
                last.setHealth(1);
                last.damageCooldownTime = 0;
                last.hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                check(last.isDeadOrDying(), "it does not die");
                check(Outbreak.clock(level.getServer()).spent() == 3 * Outbreak.DAY, "its death leaves the clock at " + Outbreak.clock(level.getServer()));
                ticks[0] = last.collapse();
            });
            check(until(context, world, ticks[0] + 30, level -> all(level, Apex.class).isEmpty()), "it does not fall apart");
            onLevel(world, level -> {
                check(!Ascent.isEnding(level), "the last one is dead and still counts");
                List<ItemStack> left = all(level, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
                say("it left " + left + " and " + all(level, Parasite.class).size() + " larvae");
                check(left.size() >= 4, "it left only " + left);
                check(all(level, Parasite.class).size() >= 5, "only " + all(level, Parasite.class).size() + " larvae came out");
            });
            for (String command : List.of("summon hollowstar:apex_people ~ ~ ~20", "execute as @p at @p run hollowstar cataclysm")) {
                world.getServer().runCommand(command);
                context.waitTicks(10);
            }
            onLevel(world, level -> check(all(level, Apex.class).size() == 2, "the commands made " + all(level, Apex.class)));
        }
    }

    // ------------------------------------------------------------ how they get around

    /** All of them walk through a wall to somebody and hit them. */
    private static void ways(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
            });
            for (int stage = Apex.FIRST; stage <= Apex.LAST; stage++) {
                for (ApexKind kind : ApexKind.values()) {
                    if (SOME != null && !SOME.contains(kind.id)) {
                        continue;
                    }
                    String who = kind.id + " " + stage;
                    Apex[] apex = new Apex[1];
                    Mob[] prey = new Mob[1];
                    int s = stage;
                    onLevel(world, level -> {
                        clear(level);
                        flatten(level, home[0], 30, FLAT);
                        for (BlockPos pos : BlockPos.betweenClosed(home[0].offset(-9, 0, -1), home[0].offset(9, 7, 0))) {
                            boolean pillar = pos.getX() == home[0].getX() + 7;
                            level.setBlock(pos, (pillar ? Blocks.OBSIDIAN : Blocks.OAK_PLANKS).defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                        apex[0] = stand(level, kind, s, home[0].offset(0, kind.flies() ? 5 : 0, -13), 0);
                        apex[0].setAttached(ModAttachments.NEXT_MOVE, Long.MAX_VALUE);
                        prey[0] = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                        prey[0].snapTo(home[0].getX() + 0.5, FLAT, home[0].getZ() + (kind.lies(s) ? -9 : 11) + 0.5, 180, 0);
                        level.addFreshEntity(prey[0]);
                        prey[0].removeFreeWill();
                        sturdy(prey[0]);
                        player(level).connection.teleport(home[0].getX() + 30.5, FLAT + 16, home[0].getZ() + 0.5, 90, 25);
                    });
                    context.waitTicks(5);
                    onLevel(world, level -> apex[0].setTarget(prey[0]));
                    int[] took = new int[]{-1};
                    boolean hit = until(context, world, 460, level -> {
                        Infection.cure(prey[0]);
                        if (apex[0].getTarget() != prey[0]) {
                            apex[0].setTarget(prey[0]);
                        }
                        took[0] += 2;
                        return prey[0].getHealth() < 1023;
                    });
                    onLevel(world, level -> {
                        int wall = 0;
                        int pillar = 0;
                        for (BlockPos pos : BlockPos.betweenClosed(home[0].offset(-9, 0, -1), home[0].offset(9, 7, 0))) {
                            wall += level.getBlockState(pos).is(Blocks.OAK_PLANKS) ? 1 : 0;
                            pillar += level.getBlockState(pos).is(Blocks.OBSIDIAN) ? 1 : 0;
                        }
                        say(who + ": " + (hit ? "hits after " + took[0] + " ticks for " + (1024 - prey[0].getHealth()) : "never hits, at " + apex[0].position().subtract(Vec3.atLowerCornerOf(home[0]))) + ", " + (288 - wall) + " planks are gone");
                        check(hit, who + " never reaches its prey, it is at " + apex[0].position().subtract(Vec3.atLowerCornerOf(home[0])));
                        check(pillar == 16, who + " breaks obsidian");
                        check(kind.lies(s) || kind.flies() || wall < 280, who + " did not break the wall");
                        check(apex[0].isAlive() && apex[0].getY() > FLAT - 1, who + " is at " + apex[0].position());
                    });
                }
            }
            // the ones in the air stay up when nobody is there
            onLevel(world, level -> {
                clear(level);
                flatten(level, home[0], 30, FLAT);
                for (int s = 5; s <= 7; s++) {
                    stand(level, ApexKind.WINGS, s, home[0].offset(16 * (s - 6), 1, 0), 0);
                }
                stand(level, ApexKind.WATER, 5, home[0].offset(0, 0, 16), 0).addTag("lies");
            });
            context.waitTicks(200);
            onLevel(world, level -> {
                for (Apex apex : all(level, Apex.class)) {
                    double high = apex.getY() - FLAT;
                    say(apex.kind().id + " " + apex.stage() + " hangs " + high + " above the ground");
                    check(apex.entityTags().contains("lies") ? high < 0.1 : high > new double[]{2, 3.5, 6}[apex.stage() - 5], apex.kind().id + " " + apex.stage() + " hangs at " + high);
                }
                clear(level);
            });
        }
    }

    // ------------------------------------------------------------ what they can do

    /** Moves that do not hurt anybody by themselves. */
    private static final Set<String> LURES = Set.of("helpless");

    private static final class Trial {
        double gap;
        Apex apex;
        Move move;
        Mob prey;
        long start;
        long end = -1;
        float dealt;
    }

    /** Every move of every kin of this stage, on somebody who stands there and lets it happen. */
    private static void moves(ClientGameTestContext context, int stage) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            BlockPos[] home = new BlockPos[1];
            List<Object[]> todo = new ArrayList<>();
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                for (int i = 0; i < 4; i++) {
                    for (ApexKind kind : ApexKind.values()) {
                        List<Move> all = ApexBook.of(kind, stage);
                        if (i < all.size() && (SOME == null || SOME.contains(kind.id))) {
                            todo.add(new Object[]{kind, all.get(i)});
                        }
                    }
                }
                say("stage " + stage + ": " + todo.size() + " moves");
            });
            StringBuilder line = new StringBuilder("stage " + stage + ":");
            for (int round = 0; round < 3 && !todo.isEmpty(); round++) { // whoever misses gets two more chances
                List<Object[]> missed = new ArrayList<>();
                for (int first = 0; first < todo.size(); first += 2) {
                    List<Trial> trials = new ArrayList<>();
                    List<Object[]> batch = List.copyOf(todo.subList(first, Math.min(todo.size(), first + 2)));
                    onLevel(world, level -> {
                        clear(level);
                        flatten(level, home[0], 46, FLAT);
                        for (int i = 0; i < batch.size(); i++) {
                            ApexKind kind = (ApexKind) batch.get(i)[0];
                            Trial t = new Trial();
                            t.move = (Move) batch.get(i)[1];
                            BlockPos at = home[0].offset(46 * i - 23, kind.flies() ? 4 : 0, -8);
                            t.apex = stand(level, kind, stage, at, 0);
                            double gap = Math.clamp(5, t.move.near() + 0.8, Math.max(1, t.move.far() * 0.6));
                            t.prey = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                            t.prey.snapTo(at.getX() + 0.5, FLAT, at.getZ() + 0.5 + t.apex.getBbWidth() / 2 + gap + 0.3, 180, 0);
                            level.addFreshEntity(t.prey);
                            t.prey.removeFreeWill();
                            sturdy(t.prey);
                            t.start = level.getGameTime();
                            t.gap = t.prey.distanceTo(t.apex);
                            t.apex.setTarget(t.prey);
                            Moves.begin(level, t.apex, t.move, t.prey);
                            trials.add(t);
                        }
                        player(level).connection.teleport(home[0].getX() + 0.5, FLAT + 9, home[0].getZ() + 26.5, 180, 14);
                    });
                    int longest = trials.stream().mapToInt(t -> t.move.length()).max().orElse(0) + 90;
                    until(context, world, longest, level -> {
                        boolean over = true;
                        for (Trial t : trials) {
                            Infection.cure(t.prey);
                            t.dealt = Math.max(t.dealt, 1024 - t.prey.getHealth());
                            if (t.end < 0 && !Moves.isBusy(t.apex)) {
                                t.end = level.getGameTime();
                                t.apex.setNoAi(true); // nothing but the move counts
                            }
                            over &= t.end >= 0;
                        }
                        return over && all(level, Shot.class).isEmpty() && all(level, Blight.class).stream().allMatch(b -> b.age(0) > 5);
                    });
                    onLevel(world, level -> {
                        for (int i = 0; i < trials.size(); i++) {
                            Trial t = trials.get(i);
                            String who = t.apex.kind().id + " " + stage + " " + t.move.name();
                            check(t.end >= 0, who + " never ends");
                            check(Moves.performance(t.apex) == null, who + " keeps its pose");
                            check(t.apex.isAlive() && t.apex.stage() == stage, who + " does not survive its own move");
                            check(t.apex.getPassengers().isEmpty() && t.prey.getVehicle() != t.apex, who + " does not let go"); // those it sheds may have got hold of it
                            check(t.apex.getY() > FLAT - 1.5, who + " ends up at " + t.apex.position());
                            check(t.prey.getY() > FLAT - 1.5, who + " pushes its prey through the ground");
                            int others = all(level, Mob.class).size();
                            check(others < 60, who + " leaves " + others + " mobs");
                            if (LURES.contains(t.move.name())) { // it only brings you closer
                                double nearer = t.gap - t.prey.distanceTo(t.apex);
                                check(nearer > 1.5, who + " brings its prey only " + nearer + " closer");
                                line.append(String.format(Locale.ROOT, " %s/%s %.1f closer in %d,", t.apex.kind().id.substring(5), t.move.name(), nearer, t.end - t.start));
                            } else if (t.dealt <= 0) {
                                missed.add(batch.get(i));
                            } else {
                                line.append(String.format(Locale.ROOT, " %s/%s %.0f in %d,", t.apex.kind().id.substring(5), t.move.name(), t.dealt, t.end - t.start));
                            }
                        }
                    });
                }
                todo.clear();
                todo.addAll(missed);
                if (!missed.isEmpty()) {
                    say("stage " + stage + " missed: " + missed.stream().map(one -> ((ApexKind) one[0]).id + "/" + ((Move) one[1]).name()).toList());
                }
            }
            for (int i = 0; i < line.length(); i += 330) {
                say(stage + "." + (char) ('a' + i / 330) + " " + line.substring(i, Math.min(line.length(), i + 330)));
            }
            todo.forEach(one -> check(false, ((ApexKind) one[0]).id + " never hurts anybody with " + ((Move) one[1]).name() + " on stage " + stage));
        }
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.setGenerateStructures(true)).create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            context.runOnClient(mc -> mc.options.renderDistance().set(VIEW)); // not earlier: the wait above gives up on so many chunks
            BlockPos[] place = new BlockPos[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.BLOOD_SKY);
                place[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT).south(6);
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            world.getServer().runCommand("tp @p " + place[0].getX() + " " + (FLAT + 3) + " " + (place[0].getZ() + 30) + " 180 0");
            world.getServer().runCommand("time set 11500");
            context.waitTicks(260);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (ApexKind kind : ApexKind.values()) {
                if (SOME != null && !SOME.contains(kind.id)) {
                    continue;
                }
                for (int stage = Apex.FIRST; stage <= Apex.LAST; stage++) {
                    int s = stage;
                    double[] size = new double[2];
                    onLevel(world, level -> {
                        clear(level);
                        BlockPos at = place[0].offset(0, 0, 14);
                        double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                        Apex apex = stand(level, kind, s, at.atY((int) ground + (kind.flies() ? s == 5 ? 2 : 4 : 0)), 0);
                        apex.setNoAi(true);
                        size[0] = apex.getBbWidth();
                        size[1] = apex.getBbHeight() + (kind.flies() ? 4 : 0);
                    });
                    double far = 3 + size[0] * 0.75 + Math.max(size[1] * 0.85, size[0] * 0.7);
                    view(world, place[0].offset(0, 0, 14), far, 1.62, size[1] * 0.45, 12);
                    context.waitTicks(30);
                    world.getConnection().waitForChunksRender(false, 1200);
                    int[] fps = new int[1];
                    context.waitTicks(30);
                    fps[0] = context.computeOnClient(mc -> mc.getFps());
                    say(kind.id + " " + stage + ": " + fps[0] + " fps from " + (int) far + " blocks away");
                    shot(context, kind.id + "_" + stage);
                }
            }
            // three of them die
            for (ApexKind kind : List.of(ApexKind.BEASTS, ApexKind.WINGS, ApexKind.PEOPLE)) {
                if (SOME != null && !SOME.contains(kind.id)) {
                    continue;
                }
                onLevel(world, level -> {
                    clear(level);
                    BlockPos at = place[0].offset(0, 0, 14);
                    Apex apex = stand(level, kind, 5, at.above(kind.flies() ? 4 : 0), 0);
                    apex.setHealth(1);
                    apex.hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                });
                view(world, place[0].offset(0, 0, 14), 13, 1.62, 2.4, 12);
                context.waitTicks(24);
                shot(context, "falls_" + kind.id + "_1");
                context.waitTicks(16);
                shot(context, "falls_" + kind.id + "_2");
            }
        }
    }

    // ------------------------------------------------------------ films

    private static void film(ClientGameTestContext context) {
        String[] scenes = System.getenv().getOrDefault("SHOWCASE_SCENES", "walk").split(",");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            world.getServer().runCommand("time set 11800");
            BlockPos[] home = new BlockPos[1];
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.CATACLYSM);
                home[0] = new BlockPos(player(level).getBlockX(), FLAT, player(level).getBlockZ());
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            if (List.of(scenes).contains("merge")) { // one picture for every third tick
                onLevel(world, level -> {
                    Outbreak.set(level.getServer(), Phase.MASS_MUTATION);
                    clear(level);
                    flatten(level, home[0], 46, FLAT);
                    body(level, EntityTypes.HUSK, home[0].offset(-5, 0, -1));
                    body(level, EntityTypes.VILLAGER, home[0].offset(5, 0, -1));
                    body(level, EntityTypes.PILLAGER, home[0].offset(0, 0, -5));
                });
                view(world, home[0], 15, 2.8, 2.4, 0); // far enough away that all three are in the picture
                context.waitTicks(15);
                for (int i = 0; i < 150; i++) {
                    if (i == 8) {
                        world.getServer().runCommand("hollowstar merge @e[type=!player,distance=..200]");
                    }
                    shot(context, String.format("film_merge_%03d", i));
                    context.waitTicks(3);
                }
                onLevel(world, level -> Outbreak.set(level.getServer(), Phase.CATACLYSM));
            }
            for (String scene : List.of(scenes).stream().filter(name -> !name.equals("merge")).toList()) { // such as walk_people_5, hymn_people_5 or fall_wings_6
                int one = scene.lastIndexOf('_', scene.length() - 3);
                String what = scene.substring(0, one);
                ApexKind kind = ApexKind.valueOf(scene.substring(one + 1, scene.length() - 2).toUpperCase(Locale.ROOT));
                int stage = scene.charAt(scene.length() - 1) - '0';
                Apex[] apex = new Apex[1];
                Mob[] prey = new Mob[1];
                boolean walks = what.equals("walk");
                onLevel(world, level -> {
                    clear(level);
                    flatten(level, home[0], 46, FLAT);
                    BlockPos at = home[0].offset(walks ? -9 : -3, kind.flies() ? stage == 7 ? 8 : 4 : 0, 0);
                    apex[0] = stand(level, kind, stage, at, walks ? -75 : -60);
                    if (walks) {
                        apex[0].setAttached(ModAttachments.MARCH, March.at(home[0].offset(40, 0, 11)));
                        apex[0].setAttached(ModAttachments.NEXT_MOVE, Long.MAX_VALUE);
                    } else {
                        apex[0].setNoAi(true);
                    }
                });
                double far = 5 + 1.15 * Math.max(kind.form(stage).height(), kind.form(stage).width()) * kind.form(stage).size();
                if (kind == ApexKind.BEASTS && stage == 7) { // it is much longer than it is wide, and it comes a long way
                    far *= 2;
                }
                view(world, home[0], far, 2.2, kind.form(stage).height() * kind.form(stage).size() * 0.42 + (kind.flies() ? stage == 7 ? 7 : 3 : 0), 0);
                context.waitTicks(15);
                int length = walks ? 130 : what.equals("fall") ? Math.min(110, new int[]{50, 70, 110}[stage - 5]) : 130;
                for (int tick = 0; tick < length; tick++) {
                    int now = tick;
                    onLevel(world, level -> {
                        if (now == 6 && what.equals("fall")) {
                            apex[0].setNoAi(false);
                            apex[0].setHealth(1);
                            apex[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                        } else if (now == 6 && !walks && !what.equals("stand")) {
                            Move move = ApexBook.of(kind, stage).stream().filter(m -> m.name().equals(what)).findFirst().orElseThrow();
                            double gap = Math.clamp(5, move.near() + 0.8, Math.max(1, move.far() * 0.6));
                            Vec3 way = Vec3.directionFromRotation(0, -60).scale(apex[0].getBbWidth() / 2 + gap);
                            prey[0] = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                            prey[0].snapTo(apex[0].getX() + way.x, FLAT, apex[0].getZ() + way.z, 120, 0);
                            level.addFreshEntity(prey[0]);
                            prey[0].removeFreeWill();
                            sturdy(prey[0]);
                            apex[0].setNoAi(false);
                            apex[0].setTarget(prey[0]);
                            Moves.begin(level, apex[0], move, prey[0]);
                        }
                        if (prey[0] != null) {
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

    /** From so far away, looking at the middle of it, with the usual field of view. */
    private static void view(TestSingleplayerContext world, BlockPos at, double far, double up, double look, double angle) {
        onLevel(world, level -> {
            double x = at.getX() + 0.5 + Math.sin(Math.toRadians(angle)) * far;
            double z = at.getZ() + 0.5 + Math.cos(Math.toRadians(angle)) * far;
            double y = at.getY() + up - 1.62;
            Vec3 way = new Vec3(at.getX() + 0.5, at.getY() + look, at.getZ() + 0.5).subtract(x, y + 1.62, z);
            player(level).connection.teleport(x, y, z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
        });
    }

    // ------------------------------------------------------------ helpers

    private static void calm(TestSingleplayerContext world) {
        for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                "gamerule random_tick_speed 0", "difficulty hard", "time set 18000", "kill @e[type=!player]")) {
            world.getServer().runCommand(command);
        }
        onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
    }

    private static Apex stand(ServerLevel level, ApexKind kind, int stage, BlockPos at, float turn) {
        return Ascent.stand(level, kind, stage, Vec3.atBottomCenterOf(at), turn);
    }

    /** One that has grown up. */
    private static Mob body(ServerLevel level, EntityType<? extends Mob> type, BlockPos at) {
        Mob mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.setPersistenceRequired();
        mob.snapTo(at.getX() + 0.5, FLAT, at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(mob);
        mob = Infection.turn(mob, 4);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static List<Mob> taken(ServerLevel level) {
        return all(level, Mob.class).stream().filter(mob -> Infection.stage(mob) > 0 && Infection.stage(mob) < Apex.FIRST && !Infection.isLarva(mob) && mob.isAlive()).toList();
    }

    private static String where(TestSingleplayerContext world) {
        String[] out = new String[1];
        onLevel(world, level -> out[0] = all(level, Apex.class).stream().map(apex -> apex.position() + " marching " + apex.getAttached(ModAttachments.MARCH) + ", target " + apex.getTarget()).toList().toString());
        return out[0];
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

    /** A superflat world as it was. */
    private static void flatten(ServerLevel level, BlockPos home, int reach, int ground) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-reach, -3, -reach), home.offset(reach, 12, reach))) {
            int y = pos.getY() - ground;
            Block block = y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos.immutable(), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void say(String text) {
        System.out.println("[apex] " + text);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            FAILURES.add(problem);
            System.out.println("[apex] PROBLEM: " + problem);
        }
    }
}
