package net.anas.hollowstar.test;

import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** SHOWCASE=plants: what plants turn into, from where a player would stand. SHOWCASE_STAGES as in the test of the blocks. */
public class PlantLookTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final String[] TREES = {"oak", "birch", "spruce", "jungle_tree", "acacia", "cherry", "mangrove", "dark_oak", "pale_oak", "orange_poplar", "crimson_fungus_planted", "warped_fungus_planted", "huge_red_mushroom", "huge_brown_mushroom"};
    private static final String[][] BEDS = {
            {"poppy", "dandelion", "golden_dandelion", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip"},
            {"oxeye_daisy", "cornflower", "lily_of_the_valley", "wither_rose", "torchflower", "open_eyeblossom", "closed_eyeblossom", "cactus_flower", "pink_petals[flower_amount=4]", "wildflowers[flower_amount=4]"},
            {"red_mushroom", "brown_mushroom", "crimson_fungus", "warped_fungus", "crimson_roots", "warped_roots", "nether_sprouts", "firefly_bush", "bush", "red_shrub"},
            {"oak_sapling", "birch_sapling", "spruce_sapling", "jungle_sapling", "acacia_sapling", "cherry_sapling", "dark_oak_sapling", "pale_oak_sapling", "poplar_sapling", "mangrove_propagule"},
            {"dead_bush", "short_dry_grass", "tall_dry_grass", "fern", "leaf_litter[segment_amount=4]", "bamboo_sapling", "azalea", "flowering_azalea", "potted_poppy", "potted_oak_sapling"},
            {"sunflower[half=%s]", "lilac[half=%s]", "rose_bush[half=%s]", "peony[half=%s]", "pitcher_plant[half=%s]", "tall_grass[half=%s]", "large_fern[half=%s]", "small_dripleaf[half=%s,facing=south]", "sunflower[half=%s]", "rose_bush[half=%s]"}
    };

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"plants".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        NormalView.apply(context);
        String scenes = System.getenv().getOrDefault("SHOWCASE_SCENES", "beds,trees,meadow,farm,cave,sea");
        String stages = System.getenv().getOrDefault("SHOWCASE_STAGES", "0123");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                    "gamerule random_tick_speed 0", "difficulty peaceful", "time set 4000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.CREATIVE));
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.runOnClient(mc -> mc.options.renderDistance().set(8));
            for (String scene : scenes.split(",")) {
                BlockPos home = new BlockPos(200 * (1 + "bedstreesmeadowfarmcavesea".indexOf(scene)), FLAT, 0);
                Vec3 h = Vec3.atBottomCenterOf(home);
                stand(world, h.add(0, 6, 12), h);
                context.waitTicks(60);
                if (scene.equals("trees")) {
                    for (int i = 0; i < TREES.length; i++) {
                        BlockPos pos = home.offset(-21 + i % 7 * 7, 0, -9 * (i / 7));
                        if (TREES[i].contains("fungus")) {
                            onLevel(world, level -> level.setBlock(pos.below(), Blocks.CRIMSON_NYLIUM.defaultBlockState(), Block.UPDATE_CLIENTS));
                            if (TREES[i].contains("warped")) {
                                onLevel(world, level -> level.setBlock(pos.below(), Blocks.WARPED_NYLIUM.defaultBlockState(), Block.UPDATE_CLIENTS));
                            }
                        }
                        world.getServer().runCommand("place feature minecraft:" + TREES[i] + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                    }
                }
                onLevel(world, level -> {
                    switch (scene) {
                        case "beds" -> beds(level, home);
                        case "meadow" -> meadow(level, home);
                        case "farm" -> farm(level, home);
                        case "cave" -> cave(level, home);
                        case "sea" -> sea(level, home);
                        default -> {
                        }
                    }
                });
                for (char stage : stages.toCharArray()) {
                    onLevel(world, level -> taint(level, home, 30, 24, stage - '0'));
                    switch (scene) {
                        case "beds" -> {
                            shot(context, world, h.add(0, 1.6, 7.2), h.add(0, 0, 1.2), "beds1_" + stage);
                            shot(context, world, h.add(0, 1.6, -0.8), h.add(0, 0, -6.8), "beds2_" + stage);
                        }
                        case "trees" -> {
                            shot(context, world, h.add(-7, 0, 9), h.add(-8, 4, -4), "trees1_" + stage);
                            shot(context, world, h.add(9, 0, 9), h.add(12, 4, -4), "trees2_" + stage);
                        }
                        case "meadow" -> {
                            shot(context, world, h.add(0, 0, 12), h.add(0, 0.5, 0), "meadow1_" + stage);
                            shot(context, world, h.add(-9, 5, 14), h.add(2, 0, 0), "meadow2_" + stage);
                            context.runOnClient(mc -> System.out.println("[plants] meadow " + stage + ": fps " + mc.getFps()));
                        }
                        case "farm" -> {
                            shot(context, world, h.add(0, 1, 10), h.add(0, 0, 1), "farm1_" + stage);
                            shot(context, world, h.add(9, 1, 4), h.add(9, 1.4, -5), "farm2_" + stage);
                        }
                        case "cave" -> {
                            shot(context, world, h.add(0, 0, 6), h.add(0, 2.2, -2), "cave1_" + stage);
                            shot(context, world, h.add(-4, 0, 2), h.add(5, 2.4, -4), "cave2_" + stage);
                        }
                        default -> {
                            shot(context, world, h.add(0, 0.6, 5.2), h.add(0, 1.2, -3), "sea1_" + stage);
                            shot(context, world, h.add(-6, 5.6, 5), h.add(1, 3.4, -4), "sea2_" + stage);
                        }
                    }
                }
            }
        }
    }

    private static void beds(ServerLevel level, BlockPos home) {
        for (int r = 0; r < BEDS.length; r++) {
            for (int i = 0; i < BEDS[r].length; i++) {
                BlockPos pos = home.offset(-9 + i * 2, 0, (r < 3 ? 4 : -4) - r % 3 * 2);
                String name = BEDS[r][i];
                level.setBlock(pos.below(), name.contains("dead") || name.contains("dry") ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                set(level, pos, name.replace("%s", "lower"));
                if (name.contains("%s")) {
                    set(level, pos.above(), name.replace("%s", "upper"));
                }
            }
        }
    }

    private static void meadow(ServerLevel level, BlockPos home) {
        RandomSource dice = RandomSource.createThreadLocalInstance(5);
        String[] flowers = {"poppy", "dandelion", "oxeye_daisy", "cornflower", "azure_bluet", "allium", "red_tulip", "pink_tulip"};
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-24, 0, -24), home.offset(24, 0, 9))) {
            int n = dice.nextInt(100);
            BlockPos pos = p.immutable();
            if (n < 38) {
                set(level, pos, "short_grass");
            } else if (n < 44) {
                set(level, pos, "tall_grass[half=lower]");
                set(level, pos.above(), "tall_grass[half=upper]");
            } else if (n < 52) {
                set(level, pos, flowers[dice.nextInt(flowers.length)]);
            } else if (n < 53) {
                String tall = new String[]{"sunflower", "rose_bush", "peony", "lilac"}[dice.nextInt(4)];
                set(level, pos, tall + "[half=lower]");
                set(level, pos.above(), tall + "[half=upper]");
            }
        }
    }

    private static void farm(ServerLevel level, BlockPos home) {
        String[] crops = {"wheat", "carrots", "potatoes", "beetroots", "torchflower_crop", "sweet_berry_bush"};
        int[] ages = {7, 7, 7, 3, 1, 3};
        for (int i = 0; i < crops.length; i++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 8; z++) {
                    BlockPos pos = home.offset(-9 + i * 3 + x, 0, 5 - z);
                    set(level, pos.below(), crops[i].startsWith("sweet") ? "grass_block" : "farmland[moisture=7]");
                    set(level, pos, crops[i] + "[age=" + Math.max(0, ages[i] - z * (ages[i] + 1) / 8) + "]");
                }
            }
        }
        for (int z = 0; z < 6; z++) {
            BlockPos pos = home.offset(11, 0, 4 - z);
            set(level, pos.below(), "soul_sand");
            set(level, pos, "nether_wart[age=" + Math.max(0, 3 - z / 2) + "]");
        }
        // behind them what grows on itself
        for (int x = -10; x < 14; x += 3) {
            BlockPos pos = home.offset(x, 0, -6);
            switch ((x + 10) / 3) {
                case 0, 3 -> {
                    String fruit = x < -8 ? "melon" : "pumpkin";
                    set(level, pos.below(), "farmland[moisture=7]");
                    set(level, pos, "attached_" + fruit + "_stem[facing=east]");
                    set(level, pos.east(), fruit);
                    set(level, pos.south(), fruit + "_stem[age=7]");
                    set(level, pos.south().below(), "farmland[moisture=7]");
                }
                case 1 -> column(level, pos, "sugar_cane", "sugar_cane", 3);
                case 2 -> column(level, pos.east(), "bamboo", "bamboo", 7);
                case 4 -> {
                    set(level, pos.below(), "sand");
                    column(level, pos, "cactus", "cactus", 3);
                }
                case 5 -> {
                    column(level, pos, "jungle_log", "jungle_log", 5);
                    set(level, pos.offset(0, 1, 1), "cocoa[facing=north,age=2]");
                    set(level, pos.offset(0, 3, 1), "cocoa[facing=north,age=1]");
                    set(level, pos.offset(1, 2, 0), "cocoa[facing=west,age=2]");
                    set(level, pos.offset(-1, 3, 0), "cocoa[facing=east,age=0]");
                }
                case 6 -> {
                    column(level, pos, "oak_log", "oak_log", 4);
                    set(level, pos.offset(0, 1, 1), "shelf_mushroom[facing=south,age=1]");
                    set(level, pos.offset(0, 2, 1), "vine[north=true]");
                }
                default -> {
                    set(level, pos.below(), "farmland[moisture=7]");
                    set(level, pos, "pitcher_crop[half=lower,age=4]");
                    set(level, pos.above(), "pitcher_crop[half=upper,age=4]");
                }
            }
        }
    }

    private static void column(ServerLevel level, BlockPos pos, String piece, String end, int high) {
        for (int y = 0; y < high; y++) {
            set(level, pos.above(y), y == high - 1 ? end : piece);
        }
    }

    private static void cave(ServerLevel level, BlockPos home) {
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-10, -1, -8), home.offset(10, 6, 9))) {
            boolean shell = p.getY() == home.getY() - 1 || p.getY() == home.getY() + 6 || p.getX() == home.getX() - 10 || p.getX() == home.getX() + 10 || p.getZ() == home.getZ() - 8;
            set(level, p.immutable(), shell ? p.getY() < home.getY() ? "moss_block" : "stone" : "air");
        }
        for (int i = 0; i < 6; i++) {
            set(level, home.offset(-9 + i * 4, 6, 2), "glowstone");
        }
        String[] hanging = {"cave_vines", "weeping_vines", "pale_hanging_moss", "cave_vines", "weeping_vines", "pale_hanging_moss"};
        for (int i = 0; i < 6; i++) {
            int x = -8 + i * 3;
            int z = -5 + i % 3 * 2;
            for (int k = 0; k < 2 + i % 3; k++) {
                boolean end = k == 1 + i % 3;
                String name = hanging[i];
                set(level, home.offset(x, 5 - k, z), name.equals("pale_hanging_moss") ? name + "[tip=" + end + "]" : (end ? name : name + "_plant") + (name.startsWith("cave") ? "[berries=" + (k % 2 == 0) + "]" : ""));
            }
        }
        set(level, home.offset(-3, 5, -1), "spore_blossom");
        set(level, home.offset(4, 5, 0), "spore_blossom");
        set(level, home.offset(1, 5, 1), "hanging_roots");
        set(level, home.offset(-6, 5, 1), "hanging_roots");
        for (int i = 0; i < 16; i++) {
            set(level, home.offset(-8 + i, 1 + i * 7 % 4, -7), i % 3 == 0 ? "glow_lichen[north=true]" : "vine[north=true]");
        }
        column(level, home.offset(-7, 0, -3), "twisting_vines_plant", "twisting_vines", 4);
        column(level, home.offset(8, 0, -4), "twisting_vines_plant", "twisting_vines", 3);
        for (int i = 0; i < 2; i++) {
            BlockPos leaf = home.offset(-4 + i * 7, 0, -4);
            set(level, leaf, "big_dripleaf_stem[facing=south]");
            set(level, leaf.above(), "big_dripleaf_stem[facing=south]");
            set(level, leaf.above(2), "big_dripleaf[facing=south]");
        }
        set(level, home.offset(-1, 0, -2), "small_dripleaf[facing=south,half=lower]");
        set(level, home.offset(-1, 1, -2), "small_dripleaf[facing=south,half=upper]");
        set(level, home.offset(6, 0, -1), "azalea");
        set(level, home.offset(-6, 0, 0), "flowering_azalea");
        // and a piece of the End
        set(level, home.offset(0, -1, -5), "end_stone");
        set(level, home.offset(0, 0, -5), "chorus_plant[up=true,down=true]");
        set(level, home.offset(0, 1, -5), "chorus_plant[up=true,down=true,east=true]");
        set(level, home.offset(1, 1, -5), "chorus_plant[up=true,west=true]");
        set(level, home.offset(1, 2, -5), "chorus_flower");
        set(level, home.offset(0, 2, -5), "chorus_plant[down=true,up=true]");
        set(level, home.offset(0, 3, -5), "chorus_flower[age=5]");
    }

    private static void sea(ServerLevel level, BlockPos home) {
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-12, -1, -6), home.offset(12, 6, 6))) {
            boolean edge = p.getY() == home.getY() - 1 || Math.abs(p.getX() - home.getX()) == 12 || p.getZ() == home.getZ() - 6;
            set(level, p.immutable(), edge ? "sand" : p.getZ() == home.getZ() + 6 ? "glass" : p.getY() < home.getY() + 5 ? "water" : "air");
        }
        String[] corals = {"tube_coral", "brain_coral", "bubble_coral", "fire_coral", "horn_coral"};
        for (int i = 0; i < 5; i++) {
            set(level, home.offset(-8 + i * 4, 0, 2), corals[i]);
            set(level, home.offset(-6 + i * 4, 0, 0), corals[i] + "_fan");
            set(level, home.offset(-8 + i * 4, 2, -5), corals[i] + "_wall_fan[facing=south]");
        }
        for (int i = 0; i < 9; i++) {
            BlockPos pos = home.offset(-9 + i * 2, 0, -2 - i % 3);
            if (i % 3 == 0) {
                column(level, pos, "kelp_plant", "kelp", 3 + i % 2);
            } else if (i % 3 == 1) {
                set(level, pos, "tall_seagrass[half=lower]");
                set(level, pos.above(), "tall_seagrass[half=upper]");
            } else {
                set(level, pos, "seagrass");
            }
        }
        for (int i = 0; i < 8; i++) {
            set(level, home.offset(-10 + i * 3, 0, 3 + i % 2), i % 2 == 0 ? "seagrass" : "sea_pickle[pickles=" + (1 + i / 2) + "]");
            set(level, home.offset(-10 + i * 3, 5, 4 - i % 3), "lily_pad");
        }
    }

    private static void taint(ServerLevel level, BlockPos middle, int wide, int high, int stage) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -2, -wide), middle.offset(wide, high, wide))) {
            if (Taint.canTake(level.getBlockState(pos)) && !level.getBlockState(pos).isAir()) {
                Taint.set(level, pos, stage);
            }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, String block) {
        try {
            var state = net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK), block, false).blockState();
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(block, e);
        }
    }

    private static void stand(TestSingleplayerContext world, Vec3 feet, Vec3 look) {
        onLevel(world, level -> {
            player(level).getAbilities().flying = true;
            player(level).onUpdateAbilities();
            Vec3 way = look.subtract(feet.x, feet.y + 1.62, feet.z);
            player(level).connection.teleport(feet.x, feet.y, feet.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
        });
    }

    private static void shot(ClientGameTestContext context, TestSingleplayerContext world, Vec3 feet, Vec3 look, String name) {
        stand(world, feet, look);
        for (int i = 0; i < 2; i++) {
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
            });
            world.getConnection().waitForChunksRender(false, 1200);
        }
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }

    private static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static void onLevel(TestSingleplayerContext world, Consumer<ServerLevel> action) {
        world.getServer().runOnServer(server -> action.accept(((MinecraftServer) server).overworld()));
    }
}
