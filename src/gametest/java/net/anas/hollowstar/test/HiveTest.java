package net.anas.hollowstar.test;

import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModComponents;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.fire.FlamethrowerItem;
import net.anas.hollowstar.fire.Inferno;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** The hives: how they grow, fight and die, and the fire that people bring. */
public class HiveTest implements FabricClientGameTest {
    /** The ground of a superflat world. */
    private static final int FLAT = -60;
    private static final int VIEW = 10;
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("hive")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("hive-rules")) {
            rules(context);
        }
        if (only == null || only.equals("hive-fire")) {
            fire(context);
        }
        if (only == null || only.equals("hive-looks") || only.equals("hive-film")) {
            looks(context, "hive-film".equals(only));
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
        onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
    }

    // ------------------------------------------------------------ rules

    private static void rules(ClientGameTestContext context) {
        TestWorldSave save;
        int[] kept = new int[3];
        BlockPos[] place = new BlockPos[1];
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            onLevel(world, level -> {
                Outbreak.set(level.getServer(), Phase.BLOOD_SKY);
                place[0] = at(level, 22, 0);
            });
            BlockPos home = place[0];
            HiveHeart[] heart = new HiveHeart[1];

            // it takes root
            int[] sizes = new int[5];
            for (int age = 1; age <= HiveHeart.OLDEST; age++) {
                int a = age;
                onLevel(world, level -> {
                    heart[0] = Hives.found(level, home, a);
                    check(heart[0] != null, "no hive of age " + a + " on open ground");
                    sizes[a] = count(level, home, 26, HiveBlocks.HIVE_FLESH);
                    System.out.println("[hive] age " + a + ": " + sizes[a] + " flesh, " + count(level, home, 26, HiveBlocks.HIVE_BONE) + " bone, " + count(level, home, 26, HiveBlocks.HIVE_KNOT) + " knots, "
                            + count(level, home, 26, HiveBlocks.HIVE_SAC) + " sacs, " + count(level, home, 26, HiveBlocks.HIVE_SKIN) + " skin, " + count(level, home, 26, HiveBlocks.HIVE_TENDRIL) + " tendrils");
                    check(sizes[a] > sizes[a - 1] + 40, "a hive of age " + a + " has only " + sizes[a] + " flesh");
                    check(count(level, home, 26, HiveBlocks.HIVE_KNOT) == new int[]{3, 3, 4, 5}[a - 1], "a hive of age " + a + " has " + count(level, home, 26, HiveBlocks.HIVE_KNOT) + " knots");
                    check(a == 1 || count(level, home, 26, HiveBlocks.HIVE_BONE) > 20 * a, "a hive of age " + a + " has " + count(level, home, 26, HiveBlocks.HIVE_BONE) + " bones");
                    check(Hives.all(level).size() == 0 || Hives.all(level).size() == 1, "the list holds " + Hives.all(level));
                });
                context.waitTicks(12);
                onLevel(world, level -> {
                    check(heart[0].tied() == new int[]{3, 3, 4, 5}[a - 1], "a heart of age " + a + " is tied to " + heart[0].tied());
                    check(Hives.all(level).equals(List.of(new Hives.Hive(home, a))), "the list holds " + Hives.all(level));
                    check(Hives.nearest(level, home.east(50)).pos().equals(home) && Hives.isFed(level, home.east(30)) && !Hives.isFed(level, home.east(60)), "nobody knows where the hive is");
                    if (a < HiveHeart.OLDEST) {
                        heart[0].discard();
                        clean(level, home);
                        check(Hives.all(level).isEmpty(), "a heart that is gone is still in the list");
                    }
                });
            }
            check(sizes[4] > 700, "the oldest hive has only " + sizes[4] + " flesh");

            // its knots keep it whole
            onLevel(world, level -> {
                float before = heart[0].getHealth();
                heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 40);
                float lost = before - heart[0].getHealth();
                check(lost > 0.5F && lost < 5, "with its knots a blow of 40 takes " + lost);
                for (BlockPos pos : find(level, home, 26, HiveBlocks.HIVE_KNOT)) {
                    level.destroyBlock(pos, false);
                }
            });
            context.waitTicks(25);
            onLevel(world, level -> {
                check(heart[0].tied() == 0, "cut knots still feed it: " + heart[0].tied());
                float before = heart[0].getHealth();
                heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 40);
                float lost = before - heart[0].getHealth();
                check(lost > 30, "without knots a blow of 40 takes " + lost);
            });
            context.waitTicks(25);
            onLevel(world, level -> {
                float before = heart[0].getHealth();
                heart[0].hurtServer(level, level.damageSources().onFire(), 10);
                check(before - heart[0].getHealth() > 12, "fire of 10 takes " + (before - heart[0].getHealth()));
            });

            // it fights
            onLevel(world, level -> {
                heart[0].setHealth(heart[0].getMaxHealth());
                ServerPlayer player = player(level);
                player.setGameMode(GameType.SURVIVAL);
                player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                player.setHealth(1000);
                player.teleportTo(home.getX() + 12.5, FLAT, home.getZ() + 0.5);
            });
            check(until(context, world, 200, level -> player(level).getHealth() < 995), "nothing comes out of the ground for somebody 12 blocks away");
            check(until(context, world, 300, level -> player(level).hasEffect(MobEffects.DARKNESS)), "an old heart does not look at anybody");
            shot(context, "bar");
            onLevel(world, level -> {
                player(level).setHealth(1000);
                player(level).teleportTo(home.getX() + 4.2, FLAT, home.getZ() + 0.5);
            });
            check(until(context, world, 120, level -> player(level).getHealth() < 992), "the ribs do not close");
            for (int i = 0; i < 21; i++) { // it only calls every ten seconds, and nobody may be taken over until then
                onLevel(world, level -> PlayerInfection.set(player(level), 0));
                context.waitTicks(10);
            }
            onLevel(world, level -> {
                PlayerInfection.set(player(level), 0);
                player(level).setHealth(1000);
                heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 10);
            });
            check(until(context, world, 60, level -> !parasites(level).isEmpty()), "the alarm opened no sac");
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.setGameMode(GameType.CREATIVE);
                player.removeAllEffects();
                PlayerInfection.set(player, 0);
                player.teleportTo(home.getX() - 21.5, FLAT, home.getZ() + 0.5);
                parasites(level).forEach(Entity::discard);
            });
            context.waitTicks(20);

            // a body on its flesh feeds it, and it feeds its kin
            int[] food = new int[1];
            Mob[] kin = new Mob[1];
            onLevel(world, level -> {
                kin[0] = Infection.turn(spawn(level, EntityTypes.ZOMBIE, home.offset(6, 1, 6)), 2);
                kin[0].setHealth(5);
                kin[0].setNoAi(true);
            });
            check(until(context, world, 200, level -> kin[0].getHealth() > 7), "it does not heal its kin: " + kin[0].getHealth());

            // it is saved
            onLevel(world, level -> {
                kept[0] = heart[0].age();
                kept[1] = count(level, home, 26, HiveBlocks.HIVE_FLESH);
                parasites(level).forEach(Entity::discard);
            });
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            BlockPos home = place[0];
            check(until(context, world, 100, level -> Hives.heart(level, home) != null), "after loading there is no heart");
            onLevel(world, level -> {
                HiveHeart heart = Hives.heart(level, home);
                check(heart.age() == kept[0], "after loading its age is " + heart.age());
                check(Hives.all(level).size() == 1, "after loading the list holds " + Hives.all(level));
                // it dies
                player(level).setGameMode(GameType.CREATIVE);
                level.getServer().globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Outbreak.Clock(Outbreak.DAY * 2L, 0, level.getOverworldClockTime()));
                Mob kin = Infection.turn(spawn(level, EntityTypes.ZOMBIE, home.offset(-8, 1, 3)), 2);
                kin.addTag("kin");
                heart.setHealth(1);
                find(level, home, 26, HiveBlocks.HIVE_KNOT).forEach(pos -> level.destroyBlock(pos, false));
                heart.hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                check(heart.isDeadOrDying(), "it does not die");
                check(Hives.all(level).isEmpty(), "a dead heart is still in the list");
                check(Outbreak.clock(level.getServer()).spent() == Outbreak.DAY, "its death leaves the clock at " + Outbreak.clock(level.getServer()));
                check(kin.hasEffect(MobEffects.SLOWNESS), "its kin do not notice");
            });
            context.waitTicks(30);
            shot(context, "dying");
            check(until(context, world, 300, level -> Hives.heart(level, home) == null && count(level, home, 26, HiveBlocks.HIVE_FLESH) == 0), "flesh is left after the death of the heart");
            onLevel(world, level -> {
                System.out.println("[hive] after its death: " + count(level, home, 26, HiveBlocks.DEAD_FLESH) + " dead flesh, " + count(level, home, 26, HiveBlocks.HIVE_SAC) + " sacs, " + count(level, home, 26, HiveBlocks.HIVE_SKIN) + " skin, "
                        + count(level, home, 26, HiveBlocks.HIVE_TENDRIL) + " tendrils");
                check(count(level, home, 26, HiveBlocks.DEAD_FLESH) > kept[1] * 0.8, "only " + count(level, home, 26, HiveBlocks.DEAD_FLESH) + " of " + kept[1] + " dried up");
                List<ItemStack> left = level.getEntitiesOfClass(ItemEntity.class, new AABB(home).inflate(12)).stream().map(ItemEntity::getItem).toList();
                System.out.println("[hive] dropped " + left);
                check(left.stream().anyMatch(item -> item.is(ModItems.HIVE_CORE)), "no core in " + left);
                level.getEntitiesOfClass(Entity.class, new AABB(home).inflate(60), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                clean(level, home);
            });

            // it grows
            int[] size = new int[2];
            onLevel(world, level -> {
                HiveHeart young = Hives.found(level, home, 1);
                for (BlockPos pos : find(level, home, 26, HiveBlocks.HIVE_FLESH)) {
                    if (pos.distSqr(home) > 20) {
                        level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                }
                size[0] = count(level, home, 26, HiveBlocks.HIVE_FLESH);
                young.eat(590);
            });
            context.waitTicks(20 * HiveHeart.BEAT);
            onLevel(world, level -> {
                HiveHeart young = Hives.heart(level, home);
                size[1] = count(level, home, 26, HiveBlocks.HIVE_FLESH);
                System.out.println("[hive] " + size[0] + " flesh became " + size[1] + " in 20 beats, age " + young.age());
                check(size[1] > size[0] + 15, "in 20 beats " + size[0] + " flesh became " + size[1]);
                check(young.age() == 2, "it ate enough and still has the age " + young.age());
                Outbreak.set(level.getServer(), Phase.OUTBREAK);
                young.eat(5000);
                check(young.age() == 2, "in phase 3 it reached the age " + young.age());
                young.discard();
                // flesh without a heart
                BlockPos lost = find(level, home, 26, HiveBlocks.HIVE_FLESH).getFirst();
                level.getBlockState(lost).randomTick(level, lost, level.getRandom());
                for (int i = 0; i < 60; i++) {
                    level.getBlockState(lost).randomTick(level, lost, level.getRandom());
                }
                check(!level.getBlockState(lost).is(HiveBlocks.HIVE_FLESH), "flesh lives without a heart");
                clean(level, home);

                // it comes by itself
                player(level).setGameMode(GameType.SURVIVAL);
                HiveHeart settled = Hives.settle(level, player(level), Phase.HIVE_LORDS);
                check(settled != null, "no hive found a place around the player");
                if (settled != null) {
                    double far = Math.sqrt(settled.distanceToSqr(player(level)));
                    System.out.println("[hive] a hive of age " + settled.age() + " settled " + (int) far + " blocks away");
                    check(far > 40 && far < 160 && settled.age() >= 2, "it settled " + far + " blocks away with the age " + settled.age());
                    check(Hives.haste(level.getServer()) == 0 || Hives.haste(level.getServer()) == 5, "it makes the end come faster by " + Hives.haste(level.getServer()));
                    settled.discard();
                    clean(level, settled.blockPosition());
                }
                check(Hives.most(Phase.PACKS) > 0 && Hives.most(Phase.VISITOR) == 0, "hives in the wrong phases");
                player(level).setGameMode(GameType.CREATIVE);
            });
            for (String command : List.of("hollowstar hive create 2", "hollowstar hive nearest", "hollowstar hive kill")) {
                world.getServer().runCommand(command);
                context.waitTicks(15);
            }
            onLevel(world, level -> check(Hives.all(level).isEmpty(), "the command left " + Hives.all(level)));
        }
    }

    // ------------------------------------------------------------ fire

    private static void fire(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            Mob[] mobs = new Mob[4];
            Carcass[] carcass = new Carcass[1];
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().clearContent();
                player.getInventory().setSelectedSlot(0);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLAMETHROWER));
                player.getInventory().setItem(9, new ItemStack(ModItems.FUEL_TANK, 2));
                player.snapTo(player.getX(), player.getY(), player.getZ(), 0, 8);
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 8);
                mobs[0] = Infection.turn(spawn(level, EntityTypes.IRON_GOLEM, at(level, 0, 5)), 2);
                mobs[1] = Infection.turn(spawn(level, EntityTypes.IRON_GOLEM, at(level, 5, 4)), 2);
                for (int i = 0; i < 2; i++) {
                    mobs[i].setNoAi(true);
                }
                for (int x = -2; x <= 2; x++) {
                    level.setBlockAndUpdate(at(level, x, 3).below(), HiveBlocks.HIVE_FLESH.defaultBlockState());
                }
            });
            context.waitTicks(10);
            float[] before = new float[2];
            onLevel(world, level -> {
                before[0] = mobs[0].getHealth();
                before[1] = mobs[1].getHealth();
            });
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(25);
            shot(context, "flame_first_person");
            context.waitTicks(36);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            onLevel(world, level -> {
                int fuel = FlamethrowerItem.fuel(player(level).getMainHandItem());
                System.out.println("[hive] 60 ticks of fire left " + fuel + " fuel, took " + (before[0] - mobs[0].getHealth()) + " and " + (before[1] - mobs[1].getHealth()) + " health");
                check(fuel < FlamethrowerItem.FULL - 40 && fuel > FlamethrowerItem.FULL - 75, "60 ticks of fire left " + fuel);
                check(before[0] - mobs[0].getHealth() > 20 && mobs[0].isOnFire(), "the flames took " + (before[0] - mobs[0].getHealth()));
                check(before[1] == mobs[1].getHealth() && !mobs[1].isOnFire(), "somebody beside the flames lost " + (before[1] - mobs[1].getHealth()));
                check(!player(level).isUsingItem(), "it goes on without a finger on it");
                mobs[1].discard();
            });
            // the ground burns
            onLevel(world, level -> player(level).connection.teleport(player(level).getX(), player(level).getY(), player(level).getZ(), 0, 35));
            context.waitTicks(3);
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(60);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            onLevel(world, level -> {
                int burnt = 0;
                for (int x = -2; x <= 2; x++) {
                    burnt += level.getBlockState(at(level, x, 3).below()).is(ModBlocks.SCORCHED_EARTH) ? 1 : 0;
                }
                System.out.println("[hive] " + burnt + " of 5 blocks of flesh burnt");
                check(burnt >= 1, "flesh does not burn");
                mobs[0].discard();
                // an empty tank
                player(level).getMainHandItem().set(ModComponents.FUEL, 10);
                clear(level);
                level.getEntitiesOfClass(Carcass.class, new AABB(player(level).blockPosition()).inflate(20)).forEach(Entity::discard);
            });
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(30);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            onLevel(world, level -> {
                int fuel = FlamethrowerItem.fuel(player(level).getMainHandItem());
                int tanks = player(level).getInventory().getItem(9).getCount();
                System.out.println("[hive] after it ran dry: " + fuel + " fuel, " + tanks + " tanks");
                check(tanks == 1, "after it ran dry " + tanks + " tanks are left");
                check(fuel > FlamethrowerItem.FULL - 30, "a new tank holds " + fuel);
                player(level).getInventory().setItem(9, ItemStack.EMPTY);
                player(level).getMainHandItem().set(ModComponents.FUEL, 0);
            });
            context.waitTicks(40);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
            onLevel(world, level -> check(FlamethrowerItem.fuel(player(level).getMainHandItem()) == 0 && !player(level).isUsingItem(), "it burns without fuel"));

            // the grenade
            Mob[] larvae = new Mob[3];
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PURGE_GRENADE, 2));
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 10);
                for (int i = 0; i < larvae.length; i++) {
                    larvae[i] = spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), at(level, i - 1, 9));
                    larvae[i].setNoAi(true);
                }
                mobs[2] = spawn(level, EntityTypes.COW, at(level, 2, 9));
                Infection.infect(mobs[2]);
                mobs[3] = spawn(level, EntityTypes.PIG, at(level, -2, 9));
                for (int x = -4; x <= 4; x++) {
                    for (int z = 6; z <= 12; z++) {
                        level.setBlockAndUpdate(at(level, x, z).below(), HiveBlocks.HIVE_FLESH.defaultBlockState());
                    }
                }
                check(Infection.isTurning(mobs[2]), "the cow is not infected");
            });
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(24);
            shot(context, "grenade");
            context.waitTicks(30);
            onLevel(world, level -> {
                check(player(level).getMainHandItem().getCount() == 1, player(level).getMainHandItem().getCount() + " grenades are left");
                List<Inferno> fires = level.getEntitiesOfClass(Inferno.class, new AABB(player(level).blockPosition()).inflate(30));
                check(fires.size() == 1, fires.size() + " fires");
                for (Mob larva : larvae) {
                    check(!larva.isAlive(), "a larva lives in the fire");
                }
                check(!Infection.isTurning(mobs[2]) && !Infection.isParasite(mobs[2]) && mobs[2].isAlive(), "the cow is not cured");
                check(mobs[3].getHealth() == mobs[3].getMaxHealth(), "a healthy pig was hurt");
                PlayerInfection.set(player(level), 30);
                player(level).setHealth(20);
                if (!fires.isEmpty()) {
                    player(level).teleportTo(fires.getFirst().getX(), fires.getFirst().getY(), fires.getFirst().getZ());
                }
            });
            context.waitTicks(62);
            onLevel(world, level -> {
                System.out.println("[hive] 3 seconds in the fire: infection " + PlayerInfection.get(player(level)) + ", health " + player(level).getHealth());
                check(PlayerInfection.get(player(level)) < 25 && PlayerInfection.get(player(level)) > 10, "3 seconds in the fire leave an infection of " + PlayerInfection.get(player(level)));
                check(player(level).getHealth() < 19 && player(level).getHealth() > 8, "3 seconds in the fire leave a health of " + player(level).getHealth());
            });
            context.waitTicks(60);
            onLevel(world, level -> {
                check(level.getEntitiesOfClass(Inferno.class, new AABB(player(level).blockPosition()).inflate(40)).isEmpty(), "the fire never ends");
                BlockPos middle = player(level).blockPosition();
                int burnt = count(level, middle, 9, ModBlocks.SCORCHED_EARTH);
                System.out.println("[hive] the grenade burnt " + burnt + " blocks, " + count(level, middle, 9, HiveBlocks.HIVE_FLESH) + " are left");
                check(burnt > 25, "the grenade burnt only " + burnt + " blocks");
                mobs[2].discard();
                mobs[3].discard();
                PlayerInfection.set(player(level), 0);
            });
        }
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context, boolean film) {
        // the last street of a village, with a hive in the middle of it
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
            world.getServer().runCommand("tp @p " + place[0].getX() + " " + (FLAT + 3) + " " + (place[0].getZ() + 20) + " 180 0");
            context.waitTicks(260);
            Map<BlockPos, BlockState> before = new HashMap<>();
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(place[0].offset(-32, -6, -32), place[0].offset(32, 28, 32))) {
                    before.put(pos.immutable(), level.getBlockState(pos));
                }
            });
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (int age = film ? HiveHeart.OLDEST : 1; age <= HiveHeart.OLDEST; age++) {
                int a = age;
                HiveHeart[] heart = new HiveHeart[1];
                onLevel(world, level -> {
                    heart[0] = Hives.found(level, place[0], a);
                    check(heart[0] != null, "no hive of age " + a);
                });
                context.waitTicks(5);
                context.runOnClient(mc -> { // it is planted facing anywhere, and nobody wants a picture of its back
                    for (Entity one : mc.level.entitiesForRendering()) {
                        if (one instanceof HiveHeart planted) {
                            planted.setYBodyRot(0);
                            planted.yBodyRotO = 0;
                        }
                    }
                });
                double far = 5.5 + 2.2 * age;
                view(context, world, place[0], far, 1.6, 0.35 * new double[]{2.8, 3.6, 4.5, 5.8}[a - 1], 0);
                context.waitTicks(40);
                world.getConnection().waitForChunksRender(false, 1200);
                if (film) {
                    onLevel(world, level -> {
                        heart[0].setAggressive(true);
                        Outbreak.set(level.getServer(), Phase.PACKS);
                    });
                    world.getServer().runCommand("time set 12600");
                    for (int i = 0; i < 400; i++) {
                        double near = Mth.smoothstep(Math.min(1, i / 230F)); // it draws whoever is looking closer
                        view(context, world, place[0], Mth.lerp(near, far, 9), 1.7, 2.6, 9 * Math.sin(i * 0.012));
                        onLevel(world, level -> { // there is nobody else to look at
                            level.getEntitiesOfClass(LivingEntity.class, new AABB(place[0]).inflate(60), one -> one instanceof AbstractVillager || one instanceof IronGolem).forEach(Entity::discard);
                        });
                        if (i == 260) {
                            onLevel(world, level -> {
                                find(level, place[0], 26, HiveBlocks.HIVE_KNOT).forEach(pos -> level.destroyBlock(pos, false));
                                heart[0].setHealth(1);
                            });
                        }
                        if (i == 290) {
                            onLevel(world, level -> heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 1000));
                        }
                        context.waitTicks(1);
                        context.takeScreenshot(TestScreenshotOptions.of("film_%04d".formatted(i)).disableCounterPrefix().withSize(1280, 720));
                    }
                    return;
                }
                shot(context, "hive_" + age + "_near");
                view(context, world, place[0], heart[0].reach() + 13, 9, 1, 40);
                context.waitTicks(30);
                world.getConnection().waitForChunksRender(false, 1200);
                shot(context, "hive_" + age + "_far");
                if (age == 3) {
                    BlockPos[] sac = new BlockPos[2];
                    onLevel(world, level -> {
                        sac[0] = find(level, place[0], 26, HiveBlocks.HIVE_KNOT).getFirst();
                        sac[1] = find(level, place[0], 26, HiveBlocks.HIVE_SAC).stream().findFirst().orElse(sac[0]);
                    });
                    view(context, world, sac[0], 3, 1.6, 0.6, 20);
                    context.waitTicks(12);
                    shot(context, "knot");
                    view(context, world, sac[1], 3, 1.6, 0.4, -20);
                    context.waitTicks(12);
                    shot(context, "sac");
                    world.getServer().runCommand("time set 18000");
                    view(context, world, place[0], far, 1.6, 1.6, 0);
                    context.waitTicks(20);
                    shot(context, "hive_night");
                    world.getServer().runCommand("time set 6000");
                }
                if (age == HiveHeart.OLDEST) { // it dies
                    onLevel(world, level -> {
                        find(level, place[0], 26, HiveBlocks.HIVE_KNOT).forEach(pos -> level.destroyBlock(pos, false));
                        heart[0].setHealth(1);
                        heart[0].hurtServer(level, level.damageSources().playerAttack(player(level)), 1000);
                    });
                    context.waitTicks(55);
                    shot(context, "dying");
                    context.waitTicks(230);
                    shot(context, "dead");
                } else {
                    onLevel(world, level -> {
                        heart[0].discard();
                        before.forEach((pos, state) -> {
                            if (level.getBlockState(pos) != state) {
                                level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                            }
                        });
                    });
                }
            }
            // somebody with a flamethrower, seen from outside
            onLevel(world, level -> {
                level.getEntitiesOfClass(Entity.class, new AABB(place[0]).inflate(80), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
                ServerPlayer player = player(level);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FLAMETHROWER));
                BlockPos foot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place[0].offset(-4, 0, 36));
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.connection.teleport(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 180, 5);
                for (int i = 0; i < 3; i++) {
                    BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, foot.offset(2 * i - 2, 0, -6));
                    Mob mob = Infection.turn(i == 1 ? spawn(level, EntityTypes.PILLAGER, pos) : spawn(level, EntityTypes.ZOMBIE, pos), 1 + i);
                    mob.setNoAi(true);
                }
            });
            context.waitTicks(20);
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(24);
            context.getInput().pressKey(options -> options.keyToggleGui); // without it the weapon is hidden as well
            context.waitTicks(4);
            shot(context, "flame_own_eyes");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(12);
            shot(context, "flame_from_behind");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(12);
            shot(context, "flame_from_front");
            context.getInput().releaseKey(options -> options.keyUse);
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            onLevel(world, level -> player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PURGE_GRENADE, 2)));
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            for (int i = 0; i < 4; i++) {
                context.waitTicks(i == 0 ? 16 : 8);
                shot(context, "grenade_" + i);
            }
        }
    }

    /** From so far away, looking at the middle of it, with the usual field of view. */
    private static void view(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at, double far, double up, double look, double angle) {
        onLevel(world, level -> {
            double x = at.getX() + 0.5 + Math.sin(Math.toRadians(angle)) * far;
            double z = at.getZ() + 0.5 + Math.cos(Math.toRadians(angle)) * far;
            double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            double y = Math.max(at.getY(), ground) + up - 1.6;
            Vec3 way = new Vec3(at.getX() + 0.5, at.getY() + look, at.getZ() + 0.5).subtract(x, y + 1.62, z);
            player(level).connection.teleport(x, y, z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
        });
    }

    // ------------------------------------------------------------ helpers

    private static BlockPos at(ServerLevel level, int x, int z) {
        BlockPos pos = player(level).blockPosition();
        return new BlockPos(pos.getX() + x, FLAT, pos.getZ() + z);
    }

    /** A superflat world as it was. */
    private static void clean(ServerLevel level, BlockPos home) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-32, -3, -32), home.offset(32, 20, 32))) {
            int y = pos.getY() - FLAT;
            Block block = y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos.immutable(), block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos home, int reach, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-reach, -12, -reach), home.offset(reach, 16, reach))) {
            if (level.getBlockState(pos).is(block)) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private static int count(ServerLevel level, BlockPos home, int reach, Block block) {
        return find(level, home, reach, block).size();
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(mob);
        return mob;
    }

    private static List<Mob> parasites(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, new AABB(player(level).blockPosition()).inflate(200), mob -> mob.isAlive() && Infection.isParasite(mob) && !(mob instanceof HiveHeart));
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
            System.out.println("[hive] PROBLEM: " + problem);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
