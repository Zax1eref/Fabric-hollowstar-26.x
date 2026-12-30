package net.anas.hollowstar.client;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.anas.hollowstar.moves.ApexBook;
import net.anas.hollowstar.moves.BroodBook;
import net.anas.hollowstar.moves.MindBook;
import net.anas.hollowstar.moves.Move;
import net.anas.hollowstar.moves.MoveBook;
import net.anas.hollowstar.moves.Performance;
import net.anas.hollowstar.moves.Stance;
import net.anas.hollowstar.moves.Tether;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Nothing may hang in the air. Every body walks, eats, fights and does all of its moves here without being drawn, and whatever
 * belongs to the body while it stands still has to touch it all the time. SHOWCASE=loose, or loose-1 to loose-3 for a third of it.
 */
public class LooseParts implements FabricClientGameTest {
    /** In pixels of the model: how far apart two boxes may be and still touch, at rest and in motion. */
    private static final float TOUCH = 1;
    private static final float HOLD = 1.6F;
    /** What is smaller than this, in cubic pixels, or nearer than this to the rest, nobody can see. */
    private static final float SMALL = 12;
    private static final float NEAR = 3;
    /** So much larger may the gap be on something as high as a house. */
    private static final float PART_OF_HEIGHT = 0.02F;
    private static final float TOUCH_OF_HEIGHT = 0.01F;
    /** These are meant to fly around it. */
    private static final Set<String> FLYING = Set.of("swarm", "halo", "bug", "mote", "crystal", "bullet", "wind", "fangs", "orbit", "part", "copy", "rift");

    private static int ids = 100000;
    private final Map<String, String> found = Collections.synchronizedMap(new TreeMap<>());

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("loose")) {
            return;
        }
        int third = only != null && only.startsWith("loose-") ? only.charAt(6) - '1' : -1;
        String some = System.getenv("SHOWCASE_MOBS");
        ExecutorService pool = Executors.newFixedThreadPool(5);
        Semaphore room = new Semaphore(10);
        int[] looks = new int[2];
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            List<EntityType<?>> types = new ArrayList<>();
            context.runOnClient(mc -> {
                for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                    if (type.create(mc.level, EntitySpawnReason.COMMAND) instanceof Mob) {
                        types.add(type);
                    }
                }
            });
            for (int i = 0; i < types.size(); i++) {
                EntityType<?> type = types.get(i);
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
                if (some != null ? !List.of(some.split(",")).contains(name) : third >= 0 && i % 3 != third) {
                    continue;
                }
                context.runOnClient(mc -> {
                    Mob one = (Mob) type.create(mc.level, EntitySpawnReason.COMMAND);
                    if (!turnsBack(mc, type)) {
                        this.found.put(name, "PROBLEM " + name + ": what turning did to its bones stays there");
                    }
                    int from = one instanceof Apex ? Apex.FIRST : 1;
                    int to = one instanceof Apex ? Apex.LAST : one instanceof Brood || one instanceof HiveMind || one instanceof Parasite && Infection.isLarva(one) ? 1 : Infection.MAX_STAGE;
                    for (int stage = from; stage <= to; stage++) {
                        try {
                            List<Pose> poses = poses(mc, type, stage);
                            if (poses.isEmpty()) {
                                continue;
                            }
                            looks[0]++;
                            looks[1] += poses.size();
                            String who = name + " " + stage;
                            if (some != null) {
                                write(who.replace(' ', '_'), poses);
                            }
                            room.acquireUninterruptibly();
                            pool.execute(() -> {
                                try {
                                    this.compare(who, poses);
                                } catch (RuntimeException e) {
                                    this.found.put(who, "PROBLEM " + who + ": " + e + " " + Arrays.toString(e.getStackTrace()).substring(0, 300));
                                } finally {
                                    room.release();
                                }
                            });
                        } catch (RuntimeException e) {
                            this.found.put(name + " " + stage, "PROBLEM " + name + " " + stage + ": " + e + " " + Arrays.toString(e.getStackTrace()).substring(0, 400));
                        }
                    }
                });
                context.waitTick();
            }
            pool.shutdown();
            if (!pool.awaitTermination(5, TimeUnit.MINUTES)) {
                throw new AssertionError("still comparing");
            }
            Files.createDirectories(Path.of("screenshots"));
            Files.write(Path.of("screenshots", "loose" + (third < 0 ? "" : third + 1) + ".txt"), this.found.values());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        System.out.println("[loose] " + looks[0] + " looks in " + looks[1] + " poses");
        this.found.values().forEach(line -> System.out.println("[loose] " + line));
        if (!this.found.isEmpty()) {
            throw new AssertionError(this.found.size() + " parts hang in the air");
        }
    }

    // ------------------------------------------------------------ what it does

    /** All boxes of a body at one moment: where they are and half of each edge, twelve numbers each. */
    private record Pose(String what, List<String> parts, float[] boxes) {
    }

    /** For looking at it afterwards: every pose with the place of every box. */
    private static void write(String who, List<Pose> poses) {
        StringBuilder out = new StringBuilder();
        for (Pose pose : poses) {
            out.append("# ").append(pose.what).append('\n');
            for (int i = 0; i < pose.parts.size(); i++) {
                out.append(pose.parts.get(i));
                for (int k = 0; k < 12; k++) {
                    out.append(' ').append(Math.round(pose.boxes[i * 12 + k] * 100) / 100F);
                }
                out.append('\n');
            }
        }
        try {
            Files.createDirectories(Path.of("screenshots"));
            Files.writeString(Path.of("screenshots", "pose_" + who + ".txt"), out);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static List<Move> moves(Mob mob) {
        return mob instanceof Apex apex ? ApexBook.of(kind(apex), apex.stage()) : mob instanceof Brood brood ? BroodBook.of(brood.kind()) : mob instanceof HiveMind ? MindBook.all()
                : MoveBook.has(mob.getType()) ? List.of(MoveBook.of(mob.getType())) : List.of();
    }

    private static ApexKind kind(Apex apex) {
        return ModEntities.APEXES.entrySet().stream().filter(e -> e.getValue() == apex.getType()).findFirst().orElseThrow().getKey();
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object of, Class<?> in, String name) {
        try {
            Field field = in.getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Pose> poses(Minecraft mc, EntityType<?> type, int stage) {
        List<Pose> out = new ArrayList<>();
        Mob mob = body(mc, type, stage);
        if (!add(out, mc, mob, "stands")) {
            return List.of();
        }
        long now = mc.level.getGameTime();
        for (int t = 1; t <= 40; t++) {
            step(mc, mob, out, "stands", t % 13 == 0);
        }
        for (double way : new double[]{0.16, 0.26}) {
            mob = body(mc, type, stage);
            for (int t = 1; t <= 44; t++) {
                walk(mob, way);
                step(mc, mob, out, way > 0.2 ? "runs" : "walks", t > 12 && t % 4 == 0);
            }
        }
        mob = body(mc, type, stage);
        mob.setAggressive(true);
        for (int t = 1; t <= 50; t++) {
            if (t % 24 == 1) {
                mob.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
            }
            step(mc, mob, out, "strikes", t % 3 == 0);
        }
        mob = body(mc, type, stage);
        for (int t = 1; t <= 60; t++) {
            mob.setAttached(ModAttachments.EATING, now - t);
            step(mc, mob, out, "eats", t % 5 == 0);
        }
        for (Move move : moves(mob)) {
            Stance stance = field(move, Move.class, "stance");
            play(mc, type, stage, move.name(), stance, move.warning(), move.length() - move.warning(), out);
        }
        play(mc, type, stage, "is stunned", Stance.STUNNED, 0, 30, out);
        return out;
    }

    private static void play(Minecraft mc, EntityType<?> type, int stage, String what, Stance stance, int wind, int act, List<Pose> out) {
        Mob mob = body(mc, type, stage);
        mob.setAggressive(true);
        long now = mc.level.getGameTime();
        for (int t = 0; t < Math.min(wind + act, 90) + 8; t++) {
            mob.setAttached(ModAttachments.PERFORMANCE, t > wind + act ? null : new Performance(now - t, wind, act, stance, -1, Tether.NONE, stance == Stance.GULP));
            step(mc, mob, out, what, t % 4 == 3);
        }
    }

    /** The game puts every bone back before it poses a model. One that it does not know of would grow with every picture. */
    private static boolean turnsBack(Minecraft mc, EntityType<?> type) {
        Mob mob = (Mob) type.create(mc.level, EntitySpawnReason.COMMAND);
        mob.setId(ids++);
        if (Infection.isBoss(mob) || !((Object) renderer(mc, mob) instanceof LivingEntityRenderer<?, ?, ?> living)) {
            return true;
        }
        EntityModel<EntityRenderState> model = cast(living.getModel());
        EntityRenderState state = state(mc, body(mc, type, 3)); // it has knees from now on
        model.setupAnim(state);
        Sculpt.pose(model, state);
        for (int left = Infection.TURNING_TICKS; left > 0; left -= 20) {
            mob.setAttached(ModAttachments.TURNS_AT, mc.level.getGameTime() + left);
            state = state(mc, mob);
            model.setupAnim(state);
            Sculpt.pose(model, state);
        }
        model.resetPose();
        return model.root().getAllParts().stream().allMatch(part -> part.xScale == part.getInitialPose().xScale() && part.xRot == part.getInitialPose().xRot());
    }

    public static Mob body(Minecraft mc, EntityType<?> type, int stage) {
        Mob mob = (Mob) type.create(mc.level, EntitySpawnReason.COMMAND);
        mob.setId(ids++);
        mob.setPos(0, 100, 0);
        mob.xo = mob.getX();
        mob.yo = mob.getY();
        mob.zo = mob.getZ();
        Infection.setStage(mob, stage);
        mob.setYBodyRot(0);
        mob.yBodyRotO = 0;
        mob.setYHeadRot(0);
        mob.yHeadRotO = 0;
        mob.tickCount = 100;
        state(mc, mob);
        return mob;
    }

    /** One tick of walking, as far as the game and its models can tell. */
    public static void walk(Mob mob, double way) {
        mob.xo = mob.getX();
        mob.zo = mob.getZ();
        mob.setPos(mob.getX(), mob.getY(), mob.getZ() + way);
        mob.walkAnimation.update((float) Math.min(1, way * 4.4), 0.4F, 1);
    }

    private static void step(Minecraft mc, Mob mob, List<Pose> out, String what, boolean keep) {
        mob.tickCount++;
        Object swings = field(mob, net.minecraft.world.entity.LivingEntity.class, "swingState");
        try {
            var tick = swings.getClass().getDeclaredMethod("tick");
            tick.setAccessible(true);
            tick.invoke(swings);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        if (keep) {
            add(out, mc, mob, what);
        } else {
            state(mc, mob);
        }
    }

    private static EntityRenderState state(Minecraft mc, Mob mob) {
        return renderer(mc, mob).createRenderState(mob, 1);
    }

    private static EntityRenderer<Mob, EntityRenderState> renderer(Minecraft mc, Mob mob) {
        return cast(mc.getEntityRenderDispatcher().getRenderer(mob));
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object o) {
        return (T) o;
    }

    /** False if nothing grows on it. */
    private static boolean add(List<Pose> out, Minecraft mc, Mob mob, String what) {
        EntityRenderer<Mob, EntityRenderState> renderer = renderer(mc, mob);
        EntityRenderState state = renderer.createRenderState(mob, 1);
        List<String> parts = new ArrayList<>();
        List<float[]> boxes = new ArrayList<>();
        if ((Object) renderer instanceof WholeRenderer<?> whole) {
            RigModel model = whole.look(((ParasiteRenderState) state).stage).growth();
            model.setupAnim((ParasiteRenderState) state);
            collect(model.root(), new Matrix4f(), "", parts, boxes);
        } else if ((Object) renderer instanceof ParasiteRenderer) {
            ParasiteLook[] looks = field(renderer, ParasiteRenderer.class, "looks");
            ParasiteLook look = looks[((ParasiteRenderState) state).stage - 1];
            if (look.host() != null) {
                look.host().model().setupAnim((ParasiteRenderState) state);
                collect(look.host().model().root(), new Matrix4f(), "host:", parts, boxes);
            }
            look.growth().setupAnim((ParasiteRenderState) state);
            collect(look.growth().root(), new Matrix4f(), "", parts, boxes);
        } else {
            Sculpt sculpt = Sculpt.of(state);
            EntityModel<EntityRenderState> model = (Object) renderer instanceof LivingEntityRenderer<?, ?, ?> living ? cast(living.getModel())
                    : sculpt == null ? null : cast(field(renderer, renderer.getClass(), "model"));
            if (sculpt == null || model == null) {
                return false;
            }
            TakenGrowth<EntityRenderState> growth = TakenGrowth.of(model, sculpt, TakenGrowth.Detail.NEAR);
            growth.setupAnim(state);
            List<ModelPart> hidden = Sculpt.hide(model, state);
            collect(model.root(), new Matrix4f(), "host:", parts, boxes);
            Sculpt.show(hidden);
            collect(growth.root(), new Matrix4f(), "", parts, boxes);
        }
        float[] all = new float[boxes.size() * 12];
        for (int i = 0; i < boxes.size(); i++) {
            System.arraycopy(boxes.get(i), 0, all, i * 12, 12);
        }
        out.add(new Pose(what, parts, all));
        return true;
    }

    /** The middle of every box of a part as it is drawn now. */
    public static List<Vector3f> middles(ModelPart part) {
        List<Vector3f> out = new ArrayList<>();
        for (ModelPart.Cube c : ((ModelPartAccessor) (Object) part).hollowstar$cubes()) {
            if (c instanceof BentCube bent) {
                Vector3f sum = new Vector3f();
                bent.now().forEach(slice -> sum.add(slice[0]));
                out.add(sum.div(bent.now().size()));
            } else {
                out.add(new Vector3f(c.minX + c.maxX, c.minY + c.maxY, c.minZ + c.maxZ).div(2));
            }
        }
        return out;
    }

    private static void collect(ModelPart part, Matrix4f above, String path, List<String> parts, List<float[]> boxes) {
        if (!part.visible) {
            return;
        }
        Matrix4f at = new Matrix4f(above).translate(part.x, part.y, part.z).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale);
        ModelPartAccessor inside = (ModelPartAccessor) (Object) part;
        if (!part.skipDraw) {
            for (ModelPart.Cube c : inside.hollowstar$cubes()) {
                if (c instanceof BentCube bent) {
                    for (Vector3f[] slice : bent.now()) {
                        Vector3f m = at.transformPosition(slice[0]);
                        Vector3f x = at.transformDirection(slice[1]);
                        Vector3f y = at.transformDirection(slice[2]);
                        Vector3f z = at.transformDirection(slice[3]);
                        parts.add(path);
                        boxes.add(new float[]{m.x, m.y, m.z, x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z});
                    }
                    continue;
                }
                Vector3f low = new Vector3f(c.minX, c.minY, c.minZ);
                Vector3f high = new Vector3f(c.maxX, c.maxY, c.maxZ);
                for (ModelPart.Polygon side : c.polygons) { // many boxes are drawn a little larger than they are
                    for (ModelPart.Vertex corner : side.vertices()) {
                        low.min(new Vector3f(corner.x(), corner.y(), corner.z()));
                        high.max(new Vector3f(corner.x(), corner.y(), corner.z()));
                    }
                }
                Vector3f middle = at.transformPosition(new Vector3f(low).add(high).mul(0.5F));
                Vector3f half = high.sub(low).mul(0.5F);
                Vector3f x = at.transformDirection(new Vector3f(half.x, 0, 0));
                Vector3f y = at.transformDirection(new Vector3f(0, half.y, 0));
                Vector3f z = at.transformDirection(new Vector3f(0, 0, half.z));
                parts.add(path);
                boxes.add(new float[]{middle.x, middle.y, middle.z, x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z});
            }
        }
        inside.hollowstar$children().entrySet().stream().filter(e -> !FLYING.contains(Limb.base(e.getKey()).replaceAll("\\d+$", ""))).forEach(e -> collect(e.getValue(), at, path + "/" + e.getKey(), parts, boxes));
    }

    // ------------------------------------------------------------ what comes off

    private void compare(String who, List<Pose> poses) {
        Pose rest = poses.getFirst();
        int n = rest.parts.size();
        float high = height(rest);
        float hold = Math.max(HOLD, 1.6F * TOUCH_OF_HEIGHT * high);
        int[] whole = groups(rest.boxes, Math.max(TOUCH, TOUCH_OF_HEIGHT * high));
        int main = largest(rest.boxes, whole);
        Map<String, float[]> worst = new TreeMap<>();
        Map<String, String> when = new TreeMap<>();
        this.note(rest, rest, whole, main, null, worst, when);
        for (Pose pose : poses.subList(1, poses.size())) {
            if (pose.parts.size() != n) { // it has drawn a weapon or put its arms away
                int[] other = groups(pose.boxes, hold);
                this.note(pose, pose, other, largest(pose.boxes, other), null, worst, when);
                continue;
            }
            int[] now = groups(pose.boxes, hold);
            boolean[] belongs = new boolean[n];
            for (int i = 0; i < n; i++) {
                belongs[i] = whole[i] == main;
            }
            this.note(rest, pose, now, largest(pose.boxes, now), belongs, worst, when);
        }
        worst.forEach((part, w) -> this.found.put(who + " " + part, String.format(Locale.ROOT, "%s: %s (%.0f boxes, %.0f px3) %.1f px off, %s", who, part, w[1], w[2], w[0], when.get(part))));
    }

    /** Everything that does not touch the largest piece. Only what `belongs` to the body counts, if that is given. */
    private void note(Pose rest, Pose pose, int[] group, int main, boolean[] belongs, Map<String, float[]> worst, Map<String, String> when) {
        int n = group.length;
        float[] volume = new float[n];
        boolean[] grown = new boolean[n];
        for (int i = 0; i < n; i++) {
            if (belongs == null || belongs[i]) {
                volume[group[i]] += volume(pose.boxes, i);
            }
            grown[group[i]] |= !pose.parts.get(i).startsWith("host:");
        }
        float least = Math.max(NEAR, PART_OF_HEIGHT * height(rest));
        for (int g = 0; g < n; g++) {
            if (g == main || volume[g] < SMALL || !grown[g]) {
                continue;
            }
            String part = null;
            float gap = Float.MAX_VALUE;
            int boxes = 0;
            for (int i = 0; i < n; i++) {
                if (group[i] != g) {
                    continue;
                }
                boxes++;
                part = part == null ? pose.parts.get(i) : common(part, pose.parts.get(i));
                for (int j = 0; j < n; j++) {
                    if (group[j] == main && round(pose.boxes, i, j) < gap) {
                        gap = Math.min(gap, apart(pose.boxes, i, j, gap));
                    }
                }
            }
            if (gap < least || part.startsWith("/on_root/worm")) { // worms come out of the sand beside it
                continue;
            }
            String key = (belongs == null ? "floats " : "") + part;
            float[] before = worst.get(key);
            if (before == null || gap > before[0]) {
                worst.put(key, new float[]{gap, boxes, volume[g]});
                when.put(key, pose.what + holder(rest, group, g));
            }
        }
    }

    private static float height(Pose pose) {
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        for (int i = 1; i < pose.boxes.length; i += 12) {
            low = Math.min(low, pose.boxes[i]);
            high = Math.max(high, pose.boxes[i]);
        }
        return high - low;
    }

    /** What it sits on while nothing moves. */
    private static String holder(Pose rest, int[] group, int g) {
        String on = "?";
        float least = Float.MAX_VALUE;
        for (int i = 0; i < group.length; i++) {
            for (int j = 0; group[i] == g && j < group.length; j++) {
                if (group[j] != g && round(rest.boxes, i, j) < least) {
                    float gap = apart(rest.boxes, i, j, least);
                    if (gap < least) {
                        least = gap;
                        on = rest.parts.get(i) + " on " + rest.parts.get(j);
                    }
                }
            }
        }
        return String.format(Locale.ROOT, ", %.1f px: %s", least, on);
    }

    private static String common(String a, String b) {
        int slash = 0;
        int i = 0;
        for (; i < Math.min(a.length(), b.length()) && a.charAt(i) == b.charAt(i); i++) {
            if (a.charAt(i) == '/') {
                slash = i;
            }
        }
        boolean ends = (i == a.length() || a.charAt(i) == '/') && (i == b.length() || b.charAt(i) == '/');
        return a.substring(0, ends ? i : slash);
    }

    private static float volume(float[] b, int i) {
        float v = 8;
        for (int k = 3; k < 12; k += 3) {
            v *= Math.max(0.25F, (float) Math.sqrt(b[i * 12 + k] * b[i * 12 + k] + b[i * 12 + k + 1] * b[i * 12 + k + 1] + b[i * 12 + k + 2] * b[i * 12 + k + 2]));
        }
        return v;
    }

    private static int largest(float[] boxes, int[] group) {
        float[] volume = new float[group.length];
        int best = 0;
        for (int i = 0; i < group.length; i++) {
            volume[group[i]] += volume(boxes, i);
            best = volume[group[i]] > volume[best] ? group[i] : best;
        }
        return best;
    }

    /** Which boxes hang together. The number of a group is that of one of its boxes. */
    private static int[] groups(float[] b, float touch) {
        int n = b.length / 12;
        int[] up = new int[n];
        float[] reach = new float[n * 3];
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            up[i] = i;
            order[i] = i;
            for (int k = 0; k < 3; k++) {
                reach[i * 3 + k] = Math.abs(b[i * 12 + 3 + k]) + Math.abs(b[i * 12 + 6 + k]) + Math.abs(b[i * 12 + 9 + k]);
            }
        }
        Arrays.sort(order, (i, j) -> Float.compare(b[i * 12] - reach[i * 3], b[j * 12] - reach[j * 3]));
        for (int s = 0; s < n; s++) {
            int i = order[s];
            float end = b[i * 12] + reach[i * 3] + touch;
            for (int r = s + 1; r < n; r++) {
                int j = order[r];
                if (b[j * 12] - reach[j * 3] > end) {
                    break;
                }
                if (Math.abs(b[i * 12 + 1] - b[j * 12 + 1]) > reach[i * 3 + 1] + reach[j * 3 + 1] + touch || Math.abs(b[i * 12 + 2] - b[j * 12 + 2]) > reach[i * 3 + 2] + reach[j * 3 + 2] + touch) {
                    continue;
                }
                int x = root(up, i);
                int y = root(up, j);
                if (x != y && apart(b, i, j, touch) <= touch) {
                    up[x] = y;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            up[i] = root(up, i);
        }
        return up;
    }

    private static int root(int[] up, int i) {
        while (up[i] != i) {
            up[i] = up[up[i]];
            i = up[i];
        }
        return i;
    }

    /** No more than the distance between the two. */
    private static float round(float[] b, int i, int j) {
        float x = b[i * 12] - b[j * 12];
        float y = b[i * 12 + 1] - b[j * 12 + 1];
        float z = b[i * 12 + 2] - b[j * 12 + 2];
        return (float) Math.sqrt(x * x + y * y + z * z) - size(b, i) - size(b, j);
    }

    private static float size(float[] b, int i) {
        float s = 0;
        for (int k = 3; k < 12; k++) {
            s += b[i * 12 + k] * b[i * 12 + k];
        }
        return (float) Math.sqrt(s);
    }

    /** How far two boxes are apart, or below 0 if they overlap. Stops looking once it is more than `enough`. */
    private static float apart(float[] b, int i, int j, float enough) {
        int p = i * 12;
        int q = j * 12;
        float dx = b[q] - b[p];
        float dy = b[q + 1] - b[p + 1];
        float dz = b[q + 2] - b[p + 2];
        float most = -Float.MAX_VALUE;
        for (int a = 0; a < 15 && most <= enough; a++) {
            float x;
            float y;
            float z;
            if (a < 6) { // the faces. Of a flat box one edge is missing, so its other two are used
                int o = (a < 3 ? p : q) + 3;
                int e = a % 3 * 3;
                int f = (e + 3) % 9;
                int g = (e + 6) % 9;
                x = b[o + f + 1] * b[o + g + 2] - b[o + f + 2] * b[o + g + 1];
                y = b[o + f + 2] * b[o + g] - b[o + f] * b[o + g + 2];
                z = b[o + f] * b[o + g + 1] - b[o + f + 1] * b[o + g];
            } else {
                int e = p + 3 + (a - 6) / 3 * 3;
                int f = q + 3 + (a - 6) % 3 * 3;
                x = b[e + 1] * b[f + 2] - b[e + 2] * b[f + 1];
                y = b[e + 2] * b[f] - b[e] * b[f + 2];
                z = b[e] * b[f + 1] - b[e + 1] * b[f];
            }
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            if (length < 1.0E-4F) {
                continue;
            }
            float r = 0;
            for (int k = 3; k < 12; k += 3) {
                r += Math.abs(b[p + k] * x + b[p + k + 1] * y + b[p + k + 2] * z) + Math.abs(b[q + k] * x + b[q + k + 1] * y + b[q + k + 2] * z);
            }
            most = Math.max(most, (Math.abs(dx * x + dy * y + dz * z) - r) / length);
        }
        return most;
    }
}
