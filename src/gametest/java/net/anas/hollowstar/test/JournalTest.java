package net.anas.hollowstar.test;

import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.client.JournalScreen;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.journal.Journal;
import net.anas.hollowstar.journal.Learning;
import net.anas.hollowstar.moves.MoveBook;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Function;

/** The parasite journal: how it is filled, that nothing is missing in it, and how it looks. */
public class JournalTest implements FabricClientGameTest {
    private static final int FLAT = -60;
    private static final List<String> FAILURES = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("journal")) {
            return;
        }
        FAILURES.clear();
        NormalView.apply(context);
        if (only == null || only.equals("journal-rules")) {
            rules(context);
        }
        if (only == null || only.equals("journal-looks") || only.equals("journal-chapters")) {
            looks(context);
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

    private static Mob parasite(ServerLevel level, EntityType<? extends Mob> type, int x, int z, int stage) {
        BlockPos home = player(level).blockPosition();
        Mob mob = Infection.turn(spawn(level, type, new BlockPos(home.getX() + x, FLAT, home.getZ() + z)), stage);
        mob.setNoAi(true);
        return mob;
    }

    /** A click on a creature, the way the server hears of it. */
    private static void use(ServerLevel level, Entity target) {
        UseEntityCallback.EVENT.invoker().interact(player(level), level, InteractionHand.MAIN_HAND, target, null);
    }

    private static void rules(ClientGameTestContext context) {
        TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.connection.teleport(player.getX(), FLAT, player.getZ(), 0, 0); // looks to the south
                player.getInventory().add(new ItemStack(ModItems.PARASITE_JOURNAL));
                parasite(level, EntityTypes.SHEEP, 0, 8, 2);
                parasite(level, EntityTypes.WOLF, 0, -8, 1);
            });
            check(until(context, world, 60, level -> Learning.of(player(level)).of("sheep").hasSeen(2)), "a parasite in front of the eyes is not written down");
            context.waitTicks(20);
            onLevel(world, level -> {
                Journal journal = Learning.of(player(level));
                check(journal.of("wolf").seen() == 0, "something behind the back was written down");
                check(!journal.of("sheep").known() && !journal.of("sheep").hasSeen(1), "too much was learned from a look: " + journal);
            });
            onLevel(world, level -> {
                clear(level);
                for (int i = 0; i < Learning.KILLS; i++) {
                    check(!Learning.of(player(level)).of("wolf").known(), "known after " + i + " kills");
                    Mob wolf = parasite(level, EntityTypes.WOLF, 0, -4 - i, 1);
                    wolf.hurtServer(level, level.damageSources().playerAttack(player(level)), 10000);
                }
                Journal.Entry wolf = Learning.of(player(level)).of("wolf");
                check(wolf.known() && wolf.killed() == Learning.KILLS, "kills teach nothing: " + wolf);
                Mob cow = parasite(level, EntityTypes.COW, 2, -3, 3);
                player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INFECTION_SCANNER));
                use(level, cow);
                check(Learning.of(player(level)).of("cow").known(), "the scanner teaches nothing");
                Mob spider = parasite(level, EntityTypes.SPIDER, -2, -3, 1);
                player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_SYRINGE));
                use(level, spider);
                check(Learning.of(player(level)).of("spider").known(), "a sample teaches nothing");
                player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PARASITE_JOURNAL));
                clear(level);
            });
            context.waitTicks(5);
            // on a busy computer it can take a moment to arrive
            for (int i = 0; i < 40 && !context.computeOnClient(mc -> Learning.of(mc.player).equals(Learning.of(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()))); i++) {
                context.waitTick();
            }
            context.runOnClient(mc -> {
                Journal reader = Learning.of(mc.player);
                Journal writer = Learning.of(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
                check(reader.equals(writer), "the reader's side does not know what was written: " + reader + " is not " + writer);
            });
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(4);
            context.runOnClient(mc -> check(mc.gui.screen() instanceof JournalScreen, "the book does not open"));
            context.runOnClient(mc -> mc.gui.setScreen(null));
            complete(world);
            context.runOnClient(mc -> pages());
            // it is still there after death and after the world was closed
            onLevel(world, level -> {
                player(level).setGameMode(GameType.SURVIVAL);
                player(level).kill(level);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> mc.player.respawn());
            context.waitTicks(20);
            onLevel(world, level -> check(Learning.of(player(level)).of("wolf").known(), "death made the player forget"));
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            onLevel(world, level -> check(Learning.of(player(level)).of("wolf").killed() == Learning.KILLS, "forgotten after the world was closed"));
        }
    }

    /** Every mob that can carry a parasite has a page. */
    private static void complete(TestSingleplayerContext world) {
        onLevel(world, level -> {
            TreeSet<String> missing = new TreeSet<>();
            Set<String> pages = JournalScreen.parasites().stream().map(name -> name.split("\\.")[0]).collect(java.util.stream.Collectors.toSet());
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                Entity entity = type.create(level, EntitySpawnReason.LOAD);
                if (entity instanceof Mob && !pages.contains(MoveBook.name(type))) {
                    missing.add(MoveBook.name(type));
                }
            }
            check(missing.isEmpty(), "no page for " + missing);
            for (String name : pages) {
                check(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.withDefaultNamespace(name)) || BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("hollowstar:" + name)), "there is no " + name);
            }
            System.out.println("[journal] " + JournalScreen.parasites().size() + " pages");
        });
    }

    private static void pages() {
        for (String title : JournalScreen.titles()) {
            check(!title.toLowerCase(java.util.Locale.ROOT).contains("infected") && !title.contains("."), "a page is called " + title);
        }
        List<String> titles = JournalScreen.titles();
        long taken = titles.stream().filter(title -> title.startsWith("Hollow ")).count();
        System.out.println("[journal] " + taken + " taken: " + titles.stream().filter(title -> title.startsWith("Hollow ")).toList() + ", never anything else: " + titles.stream().filter(title -> !title.startsWith("Hollow ")).toList());
        check(titles.containsAll(List.of("Hollow Cow", "Hollow Wandering Trader", "Hollow Player", "The Xenyx", "Parasite Larva", "Face Hugger", "The Choir")), "the names in the book: " + titles);
        for (String mob : JournalScreen.parasites()) {
            for (String part : new String[]{"does", "counter"}) {
                check(Language.getInstance().has("journal.hollowstar.mob." + mob + "." + part), "no text: " + mob + " " + part);
            }
        }
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            calm(world);
            List<String> names = context.computeOnClient(mc -> JournalScreen.parasites());
            onLevel(world, level -> player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PARASITE_JOURNAL)));
            write(world, 0, 0, Map.of());
            Map<String, Journal.Entry> all = new HashMap<>();
            for (String name : names) {
                all.put(name, new Journal.Entry(0b11111111, true, 3));
            }
            // somebody who has only just begun
            write(world, 3, 0, Map.of("cow", new Journal.Entry(0b0110, true, 4), "pig", new Journal.Entry(0b0010, false, 1), "chicken", new Journal.Entry(0b0110, false, 0)));
            context.runOnClient(mc -> mc.gui.setScreen(new JournalScreen()));
            context.waitTicks(3);
            page(context, "begun_known", screen -> screen.open("cow", 2));
            page(context, "begun_seen", screen -> screen.open("chicken", 2));
            page(context, "begun_unseen", screen -> screen.open("horse", 1));
            page(context, "begun_world", screen -> screen.open(JournalScreen.Chapter.WORLD, 0));
            for (int phase = 1; phase < 10; phase++) {
                write(world, phase, 0, all);
                context.waitTicks(4);
                page(context, "phase_" + phase, screen -> screen.open(JournalScreen.Chapter.WORLD, 0));
            }
            write(world, 10, 72, all);
            context.waitTicks(4);
            for (JournalScreen.Chapter chapter : JournalScreen.Chapter.values()) {
                if (chapter != JournalScreen.Chapter.PARASITES) {
                    page(context, "chapter_" + chapter.name().toLowerCase(java.util.Locale.ROOT), screen -> screen.open(chapter, 0));
                    int spreads = context.computeOnClient(mc -> ((JournalScreen) mc.gui.screen()).spreads());
                    for (int i = 1; i < Math.max(3, spreads); i++) {
                        int spread = i;
                        page(context, "chapter_" + chapter.name().toLowerCase(java.util.Locale.ROOT) + "_" + (i + 1), screen -> screen.open(chapter, spread));
                    }
                }
            }
            write(world, 7, 0, all);
            context.waitTicks(4);
            if ("journal-chapters".equals(System.getenv("SHOWCASE"))) {
                names = List.of("cow");
            }
            for (String name : names) {
                page(context, "mob_" + name.replace('.', '_'), screen -> screen.open(name, 4));
            }
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
    }

    private static void page(ClientGameTestContext context, String name, Consumer<JournalScreen> open) {
        context.runOnClient(mc -> open.accept((JournalScreen) mc.gui.screen()));
        context.waitTicks(3);
        context.runOnClient(mc -> check(((JournalScreen) mc.gui.screen()).fits(), "there is no room for " + name));
        shot(context, name);
    }

    private static void write(TestSingleplayerContext world, int phase, float infection, Map<String, Journal.Entry> entries) {
        onLevel(world, level -> {
            Outbreak.set(level.getServer(), Phase.of(phase));
            player(level).setAttached(ModAttachments.JOURNAL, new Journal(entries));
            PlayerInfection.set(player(level), infection);
        });
    }

    // ------------------------------------------------------------ helpers

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T mob = type.create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(mob);
        return mob;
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
            System.out.println("[journal] PROBLEM: " + problem);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }
}
