package net.anas.hollowstar.test;

import net.anas.hollowstar.taint.Taint;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * SHOWCASE=blocks: how the blocks of the game look when they are infected, from where a player would stand.
 * SHOWCASE_STAGES: 0 healthy, 1 to 3 everything in this stage, m a stain that is worst in the middle.
 */
public class BlockLookTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final int WIDE = 30;
    private static final int HIGH = 15;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"blocks".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        NormalView.apply(context);
        String scenes = System.getenv().getOrDefault("SHOWCASE_SCENES", "village,room,garden,wall");
        String stages = System.getenv().getOrDefault("SHOWCASE_STAGES", "0123");
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(ui -> ui.setGenerateStructures(true)).create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "gamerule hollowstar:outbreak_speed 0",
                    "gamerule random_tick_speed 0", "difficulty peaceful", "time set 4000")) {
                world.getServer().runCommand(command);
            }
            context.runOnClient(mc -> mc.options.renderDistance().set(10));
            BlockPos[] place = new BlockPos[2];
            int[] walls = new int[1];
            onLevel(world, level -> {
                player(level).setGameMode(GameType.CREATIVE);
                player(level).getAbilities().flying = true;
                player(level).onUpdateAbilities();
                place[0] = level.findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO, 100, false).atY(FLAT).south(6);
                place[1] = place[0].offset(200, 0, 0);
            });
            stand(world, Vec3.atBottomCenterOf(place[1]).add(0, 3, 20), Vec3.atBottomCenterOf(place[1]));
            context.waitTicks(100);
            onLevel(world, level -> {
                BlockPos home = place[1];
                clear(level, home);
                room(level, home);
                garden(level, home.offset(60, 0, 0));
                walls[0] = wall(level, home.offset(-15, 0, 60));
                heads(level, home.offset(0, 0, 36));
            });
            stand(world, Vec3.atBottomCenterOf(place[0]).add(0, 3, 20), Vec3.atBottomCenterOf(place[0]));
            context.waitTicks(200);
            context.getInput().pressKey(options -> options.keyToggleGui);
            if (scenes.contains("heads")) {
                Vec3 middle = Vec3.atBottomCenterOf(place[1].offset(0, 0, 36));
                shot(context, world, middle.add(0, 2.4, 5.5), middle.add(0, 2.2, -1), "heads");
            }
            for (char stage : stages.toCharArray()) {
                Vec3 v = Vec3.atBottomCenterOf(place[0]);
                Vec3 h = Vec3.atBottomCenterOf(place[1]);
                if (scenes.contains("village")) {
                    onLevel(world, level -> {
                        level.getEntitiesOfClass(Entity.class, new AABB(place[0]).inflate(150), one -> !(one instanceof ServerPlayer)).forEach(Entity::discard);
                        taint(level, place[0], 40, 14, stage);
                    });
                    shot(context, world, v.add(3, 1.0, 17), v.add(0, 2, 0), "village_" + stage);
                    shot(context, world, v.add(-14, 7, 16), v.add(0, 1, -6), "village2_" + stage);
                }
                if (scenes.contains("room")) {
                    onLevel(world, level -> taint(level, place[1], 24, 12, stage));
                    shot(context, world, h.add(0, 0, 5.2), h.add(0, 1.3, 0), "room_" + stage);
                    shot(context, world, h.add(0, 1, 16), h.add(0, 3, 0), "house_" + stage);
                }
                if (scenes.contains("garden")) {
                    onLevel(world, level -> taint(level, place[1].offset(60, 0, 0), 20, 8, stage));
                    shot(context, world, h.add(59.5, 2.2, 8.5), h.add(59.5, 0.4, 0), "garden_" + stage);
                }
                if (scenes.contains("wall")) {
                    for (int i = 0; i < walls[0]; i++) {
                        BlockPos corner = place[1].offset(-15 + i * (WIDE + 6), 0, 60);
                        Vec3 middle = Vec3.atLowerCornerOf(corner).add(WIDE / 2.0, HIGH / 2.0, 0.5);
                        onLevel(world, level -> {
                            for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-20, -1, -4), corner.offset(WIDE + 20, HIGH, 20))) { // the ice melts beside all these lamps
                                if (level.getBlockState(pos).is(Blocks.WATER)) {
                                    level.setBlock(pos, pos.getZ() == corner.getZ() && pos.getY() > corner.getY() + 6 ? Blocks.FROSTED_ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                                }
                            }
                            taint(level, corner.offset(WIDE / 2, HIGH / 2, 0), 24, 12, stage);
                        });
                        shot(context, world, middle.add(0, -1.62, 11.5), middle, "wall" + i + "_" + stage);
                    }
                }
            }
            context.runOnClient(mc -> System.out.println("[blocks] fps " + mc.getFps() + ", atlas " + mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getTexture()));
        }
    }

    /** Everything around this place is taken. */
    private static void taint(ServerLevel level, BlockPos middle, int wide, int high, char stage) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -high, -wide), middle.offset(wide, high, wide))) {
            double noise = (Mth.getSeed(pos) >> 16 & 255) / 255.0;
            double far = Math.sqrt(pos.distSqr(middle)) / wide;
            int here = stage == 'm' ? Mth.clamp((int) Math.ceil(3.6 - far * 4.2 + (noise - .5) * 1.5), 0, 3) : stage - '0';
            if (Taint.canTake(level.getBlockState(pos)) && !level.getBlockState(pos).isAir()) {
                Taint.set(level, pos, here);
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos home) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-20, 0, -14), home.offset(80, 14, 18))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A house without a front, with everything in it that people build. */
    private static void room(ServerLevel level, BlockPos home) {
        String at = " " + (home.getX()) + " " + home.getY() + " " + home.getZ();
        fill(level, home, -6, -1, -5, 6, -1, 2, "oak_planks");
        fill(level, home, -6, 0, -5, 6, 3, -5, "stone_bricks");
        fill(level, home, -6, 0, -5, -6, 3, 2, "bricks");
        fill(level, home, 6, 0, -5, 6, 3, 2, "cobblestone");
        fill(level, home, -6, 4, -5, 6, 4, 2, "spruce_planks");
        for (int x : new int[]{-6, 6}) {
            fill(level, home, x, 0, 2, x, 4, 2, "oak_log");
            fill(level, home, x, 0, -5, x, 4, -5, "oak_log");
        }
        for (int i = 0; i < 5; i++) {
            fill(level, home, -7, 4 + i, 3 - i, 7, 4 + i, 3 - i, "dark_oak_stairs[facing=north]");
            fill(level, home, -7, 4 + i, -6 + i, 7, 4 + i, -6 + i, "dark_oak_stairs[facing=south]");
        }
        fill(level, home, -2, 1, -5, 2, 2, -5, "glass_pane[east=true,west=true]");
        fill(level, home, -1, 0, -1, 1, 0, 0, "red_carpet");
        Object[][] things = {
                {-5, 0, -4, "bookshelf"}, {-5, 1, -4, "bookshelf"}, {-5, 2, -4, "bookshelf"}, {-4, 0, -4, "furnace[lit=true,facing=south]"}, {-4, 1, -4, "smoker[facing=south]"}, {-3, 0, -4, "crafting_table"},
                {-2, 0, -4, "chest[facing=south]"}, {-1, 0, -4, "barrel[facing=up]"}, {0, 0, -4, "enchanting_table"}, {1, 0, -4, "loom[facing=south]"}, {2, 0, -4, "blast_furnace[facing=south,lit=true]"}, {3, 0, -4, "jukebox"},
                {4, 0, -4, "bookshelf"}, {4, 1, -4, "white_wool"}, {5, 0, -4, "ender_chest[facing=south]"}, {5, 1, -3, "wall_torch[facing=west]"}, {-5, 1, -2, "wall_torch[facing=east]"},
                {-5, 0, -2, "red_bed[facing=north,part=head]"}, {-5, 0, -1, "red_bed[facing=north,part=foot]"}, {-5, 0, 1, "blue_shulker_box"}, {5, 0, -2, "anvil"}, {5, 0, -1, "brewing_stand"}, {5, 0, 0, "decorated_pot"}, {5, 0, 1, "cauldron"},
                {0, 3, -3, "lantern[hanging=true]"}, {3, 3, -3, "bell[attachment=ceiling]"}, {-3, 1, -4, "candle[candles=4,lit=true]"}, {1, 1, -4, "potted_poppy"}, {3, 0, -2, "oak_fence"}, {3, 1, -2, "oak_pressure_plate"},
                {-7, 0, 3, "oak_door[half=lower,facing=south]"}, {-7, 1, 3, "oak_door[half=upper,facing=south]"}, {7, 0, 3, "iron_door[half=lower,facing=south]"}, {7, 1, 3, "iron_door[half=upper,facing=south]"}, {7, 0, 4, "white_banner"},
                {-7, 0, 5, "carved_pumpkin[facing=south]"}, {-7, 0, 6, "hay_block"}
        };
        for (Object[] t : things) {
            set(level, home.offset((int) t[0], (int) t[1], (int) t[2]), (String) t[3]);
        }
        BlockPos chest = home.offset(-2, 0, -4);
        level.blockEvent(chest, Blocks.CHEST, 1, 1);
        System.out.println("[blocks] room at" + at);
    }

    /** What grows. */
    private static void garden(ServerLevel level, BlockPos home) {
        String[][] rows = {
                {"oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "mangrove_log", "cherry_log", "pale_oak_log", "crimson_stem", "warped_stem", "poplar_log"},
                {"cactus", "sugar_cane", "pumpkin", "melon", "brown_mushroom_block", "red_mushroom_block", "mushroom_stem", "moss_block", "azalea", "flowering_azalea", "sweet_berry_bush[age=3]", "hay_block"},
                {"wheat[age=7]", "wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "nether_wart[age=3]", "red_mushroom", "brown_mushroom", "fern", "dead_bush", "oak_sapling", "birch_sapling"},
                {"poppy", "dandelion", "blue_orchid", "allium", "azure_bluet", "red_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "wither_rose", "torchflower", "pink_petals[flower_amount=4]"},
                {"short_grass", "short_grass", "poppy", "short_grass", "short_grass", "dandelion", "short_grass", "cornflower", "short_grass", "short_grass", "oxeye_daisy", "short_grass"}
        };
        String[] ground = {"dirt", "sand", "farmland[moisture=7]", "grass_block", "grass_block"};
        String[] leaves = {"oak_leaves", "birch_leaves", "spruce_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "cherry_leaves", "pale_oak_leaves", "nether_wart_block", "warped_wart_block", "orange_poplar_leaves"};
        for (int r = 0; r < rows.length; r++) {
            for (int i = 0; i < 12; i++) {
                BlockPos pos = home.offset(-6 + i, 0, -4 + r * 2);
                String soil = "nether_wart[age=3]".equals(rows[r][i]) ? "soul_sand" : r == 1 && i > 1 ? "podzol" : ground[r];
                set(level, pos.below(), soil);
                set(level, pos.offset(0, -1, 1), new String[]{"coarse_dirt", "mycelium", "dirt_path", "grass_block", "gravel"}[r]);
                set(level, pos, rows[r][i]);
                if (r == 0) {
                    set(level, pos.above(), rows[r][i]);
                    set(level, pos.above(2), leaves[i].endsWith("leaves") ? leaves[i] + "[persistent=true]" : leaves[i]);
                    set(level, pos.above(3), leaves[i].endsWith("leaves") ? leaves[i] + "[persistent=true]" : leaves[i]);
                }
            }
        }
    }

    /** Heads and statues on steps: healthy ones in front, those behind are taken further and further. */
    private static void heads(ServerLevel level, BlockPos home) {
        String[] row = {"skeleton_skull[rotation=8]", "wither_skeleton_skull[rotation=8]", "zombie_head[rotation=8]", "creeper_head[rotation=8]", "piglin_head[rotation=8]", "player_head[rotation=8]", "dragon_head[rotation=8]",
                "copper_golem_statue[facing=south]", "exposed_copper_golem_statue[facing=south]", "weathered_copper_golem_statue[facing=south]", "oxidized_copper_golem_statue[facing=south]"};
        for (int stage = 0; stage < 4; stage++) {
            for (int i = 0; i < row.length; i++) {
                BlockPos pos = home.offset(i - row.length / 2, stage, -stage);
                fill(level, pos, 0, -stage - 1, 0, 0, -1, 0, "smooth_stone");
                set(level, pos, row[i]);
                Taint.set(level, pos, stage);
                Taint.set(level, pos.below(), stage);
            }
        }
    }

    /** Every block of the game that fills its whole place, side by side. */
    private static int wall(ServerLevel level, BlockPos home) {
        List<BlockState> all = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft") && Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) && !name.matches(".*(command|structure|gateway|jigsaw|test_|barrier|infested|waxed|_wood|beacon|hyphae|air|light$|portal|water|lava).*")) {
                all.add(name.matches("(frosted_)?ice") ? Blocks.PACKED_ICE.defaultBlockState() : state);
            }
        }
        int panels = (all.size() + WIDE * HIGH - 1) / (WIDE * HIGH);
        for (int i = 0; i < all.size(); i++) {
            BlockPos pos = home.offset(i / (WIDE * HIGH) * (WIDE + 6) + i % WIDE, HIGH - 1 - i / WIDE % HIGH, 0);
            level.setBlock(pos, all.get(i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(pos.north(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        System.out.println("[blocks] " + all.size() + " full blocks on " + panels + " walls");
        return panels;
    }

    private static void fill(ServerLevel level, BlockPos home, int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(x0, y0, z0), home.offset(x1, y1, z1))) {
            set(level, pos.immutable(), block);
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
        for (int i = 0; i < 4; i++) { // the server needs its time to infect a whole village at once, and so does the client to draw it
            context.waitTicks(30);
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
