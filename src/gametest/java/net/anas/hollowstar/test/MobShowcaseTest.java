package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Photographs every stage of every parasite on a stage of its own: standing, striking, walking, in a horde and at night. */
public class MobShowcaseTest implements FabricClientGameTest {
    private static final int FLOOR = 150;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getenv("SHOWCASE") != null && !"mobs".equals(System.getenv("SHOWCASE"))) {
            return; // only the other test was asked for
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("time set 5000", "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "difficulty hard")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-24, FLOOR, -24, 24, FLOOR, 24)) {
                    level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                }
                ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SPECTATOR);
            });

            onLevel(world, level -> level.getServer().getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
            context.waitTicks(5);
            context.setScreen(() -> {
                var mc = net.minecraft.client.Minecraft.getInstance();
                return new CreativeModeInventoryScreen(mc.player, mc.player.level().enabledFeatures(), false);
            });
            context.waitTicks(3);
            context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen())
                    .setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(ModItems.TAB)));
            context.waitTicks(3);
            shot(context, "mob_eggs");
            context.setScreen(() -> null);
            onLevel(world, level -> level.getServer().getPlayerList().getPlayers().getFirst().setGameMode(GameType.SPECTATOR));
            context.getInput().pressKey(options -> options.keyToggleGui);

            for (ParasiteKind kind : ParasiteKind.values()) {
                List<Parasite> mobs = new ArrayList<>();
                onLevel(world, level -> {
                    clear(level);
                    for (int stage = 1; stage <= kind.stages(); stage++) {
                        double x = kind.stages() == 1 ? 0 : (stage - 2.5) * 4 + (stage - 2.5) * (stage - 2.5) * 0.12;
                        mobs.add(spawn(level, kind, stage, x, 0, 0));
                    }
                });
                camera(world, kind == ParasiteKind.LARVA ? 4 : 11.5, kind == ParasiteKind.LARVA ? 1.5 : 3);
                context.waitTicks(20);
                shot(context, kind.id + "_front");
                turn(world, mobs, 180);
                context.waitTicks(20);
                shot(context, kind.id + "_back");
                turn(world, mobs, -40);
                context.waitTicks(20);
                onLevel(world, level -> mobs.forEach(m -> {
                    m.setAggressive(true);
                    m.swingForAttack(InteractionHand.MAIN_HAND);
                }));
                context.waitTicks(16);
                onLevel(world, level -> mobs.forEach(m -> m.swingForAttack(InteractionHand.MAIN_HAND)));
                context.waitTicks(5);
                shot(context, kind.id + "_attack");
            }

            night(context, world);
            walk(context, world);
            horde(context, world);
            fight(context, world);
        }
    }

    /** The final host stage of everything in the dark, where the glow shows, with larvae in front. */
    private static void night(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("time set 18000");
        onLevel(world, level -> {
            clear(level);
            ParasiteKind[] kinds = {ParasiteKind.COW, ParasiteKind.ZOMBIE, ParasiteKind.SPIDER, ParasiteKind.PIG};
            for (int i = 0; i < kinds.length; i++) {
                spawn(level, kinds[i], 4, (i - 1.5) * 4.6, Math.abs(i - 1.5), (1.5F - i) * 12);
            }
            for (int i = 0; i < 9; i++) {
                spawn(level, ParasiteKind.LARVA, 1, (i - 4) * 1.3 + i % 3 * 0.3, 5 + i * 7 % 4 * 0.6, (i * 53 % 90) - 45);
            }
        });
        camera(world, 13, 3);
        context.waitTicks(30);
        shot(context, "night");
        world.getServer().runCommand("time set 5000");
    }

    /** Side view of every stage in the middle of a step. */
    private static void walk(ClientGameTestContext context, TestSingleplayerContext world) {
        for (ParasiteKind kind : ParasiteKind.values()) {
            List<Parasite> mobs = new ArrayList<>();
            onLevel(world, level -> {
                clear(level);
                for (int stage = 1; stage <= kind.stages(); stage++) {
                    Parasite mob = spawn(level, kind, stage, stage * 4 - 13, 0, -90);
                    mob.removeFreeWill();
                    mob.setNoAi(false);
                    mobs.add(mob);
                }
            });
            camera(world, 11, 2.5);
            context.waitTicks(10); // they have to touch the ground before they can find a path
            onLevel(world, level -> mobs.forEach(m -> m.getNavigation().moveTo(m.getX() + 12, m.getY(), m.getZ(), 1)));
            context.waitTicks(22);
            shot(context, kind.id + "_walk");
        }
    }

    /** What a horde costs: frames per second with nothing, with vanilla zombies and with final host stages in view. */
    private static void horde(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(mc -> {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
        });
        for (String what : List.of("nothing", "vanilla", "stage2", "stage4", "stage4 far away")) {
            onLevel(world, level -> {
                clear(level);
                for (int i = 0; i < 40 && !what.equals("nothing"); i++) {
                    double x = (i % 8 - 3.5) * 2.5;
                    double z = -i / 8 * 3.5 - (what.endsWith("away") ? 40 : 2);
                    if (what.equals("vanilla")) {
                        var zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
                        zombie.snapTo(x, FLOOR + 1, z, 0, 0);
                        zombie.setNoAi(true);
                        level.addFreshEntity(zombie);
                    } else {
                        spawn(level, ParasiteKind.values()[1 + i % 4], what.equals("stage2") ? 2 : 4, x, z, 0);
                    }
                }
            });
            camera(world, 12, 4);
            context.waitTicks(60);
            context.runOnClient(mc -> System.out.println("[mobs] 40 x " + what + ": " + mc.getFps() + " fps, " + mc.getFrameTimeNs() / 1000 + " us"));
            if (what.equals("stage4")) {
                shot(context, "horde");
            }
        }
    }

    /** With their minds switched on: everything has to walk to a golem and hit it. */
    private static void fight(ClientGameTestContext context, TestSingleplayerContext world) {
        List<Parasite> mobs = new ArrayList<>();
        onLevel(world, level -> {
            clear(level);
            IronGolem golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
            golem.snapTo(0.5, FLOOR + 1, 0.5, 0, 0);
            golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            golem.setHealth(1000);
            golem.setNoAi(true);
            level.addFreshEntity(golem);
            int i = 0;
            for (ParasiteKind kind : ParasiteKind.values()) {
                double angle = i++ * Math.PI * 2 / 5;
                Parasite mob = spawn(level, kind, kind.stages() == 1 ? 1 : 1 + i % 4, Math.cos(angle) * 9, Math.sin(angle) * 9, 0);
                mob.setNoAi(false);
                mob.setTarget(golem);
                mobs.add(mob);
            }
        });
        camera(world, 13, 5);
        context.waitTicks(22);
        shot(context, "walking");
        context.waitTicks(60);
        shot(context, "fighting");
        context.waitTicks(60);
        onLevel(world, level -> {
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, mobs.getFirst().getBoundingBox().inflate(40))) {
                System.out.println("[mobs] golem took " + (1000 - golem.getHealth()) + " damage");
                if (golem.getHealth() >= 1000) {
                    throw new AssertionError("No parasite managed to hurt the golem");
                }
            }
            for (Parasite mob : mobs) {
                System.out.println("[mobs] " + mob.kind() + " stage " + mob.stage() + ": health " + mob.getHealth() + "/" + mob.getMaxHealth()
                        + ", damage " + mob.getAttributeValue(Attributes.ATTACK_DAMAGE) + ", size " + mob.getBbWidth() + "x" + mob.getBbHeight());
            }
        });
        eggs(world);
    }

    /** An egg has to give the stage that is written on it, at full health. */
    private static void eggs(TestSingleplayerContext world) {
        onLevel(world, level -> {
            clear(level);
            for (ParasiteKind kind : ParasiteKind.values()) {
                for (int stage = 1; stage <= kind.stages(); stage++) {
                    Parasite mob = ModEntities.PARASITES.get(kind).spawn(level, ModEntities.spawnEgg(kind, stage), null,
                            new BlockPos(0, FLOOR + 1, 0), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
                    if (mob == null || mob.stage() != stage || mob.getHealth() != (float) kind.maxHealth(stage)) {
                        throw new AssertionError("Egg of " + kind + " stage " + stage + " gave " + mob);
                    }
                }
            }
        });
    }

    private static Parasite spawn(ServerLevel level, ParasiteKind kind, int stage, double x, double z, float turn) {
        Parasite mob = ModEntities.PARASITES.get(kind).create(level, EntitySpawnReason.COMMAND);
        mob.setStage(stage);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        place(mob, 0.5 + x, 0.5 + z, turn);
        level.addFreshEntity(mob);
        return mob;
    }

    private static void turn(TestSingleplayerContext world, List<Parasite> mobs, float turn) {
        onLevel(world, level -> mobs.forEach(m -> place(m, m.getX(), m.getZ(), turn)));
    }

    /** The camera stands at positive z, so a mob with turn 0 looks at it. */
    private static void place(Parasite mob, double x, double z, float turn) {
        mob.snapTo(x, FLOOR + 1, z, turn, 0);
        mob.setYBodyRot(turn);
        mob.setYHeadRot(turn);
    }

    private static void camera(TestSingleplayerContext world, double distance, double height) {
        world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 1 + height - 1.62) + " " + (0.5 + distance) + " 180 "
                + Math.toDegrees(Math.atan2(height - (distance < 4 ? 0.2 : 1.7), distance)));
    }

    private static void clear(ServerLevel level) {
        List<net.minecraft.world.entity.Entity> old = new ArrayList<>();
        level.getAllEntities().forEach(e -> {
            if (!(e instanceof ServerPlayer)) {
                old.add(e);
            }
        });
        old.forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(server.overworld()));
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
