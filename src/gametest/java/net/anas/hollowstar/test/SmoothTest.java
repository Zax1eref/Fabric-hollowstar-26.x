package net.anas.hollowstar.test;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.client.InfectedLook;
import net.anas.hollowstar.client.LooseParts;
import net.anas.hollowstar.client.ParasiteRenderState;
import net.anas.hollowstar.client.Sculpt;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.GameType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.DataOutputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static net.anas.hollowstar.test.InfectionTest.*;

/** SHOWCASE=motion-smooth: where every box of a body is in the frames between two ticks, for players with more than 20 frames per second. */
public class SmoothTest implements FabricClientGameTest {
    private static final int FRAMES = 6;
    private static final int TICKS = 50;

    private static final class Track {
        final List<String> names = new ArrayList<>();
        final List<float[]> frames = new ArrayList<>();
        final List<float[]> states = new ArrayList<>();
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"motion-smooth".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule hollowstar:meteors false", "difficulty normal", "time set 18000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.SPECTATOR));
            world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 2) + " 9 180 5");
            world.getServer().runCommand("effect give @p minecraft:night_vision infinite 0 true");
            if (System.getenv("SHOWCASE_MOBS") != null) {
                everyone(context, Integer.parseInt(System.getenv("SHOWCASE_MOBS")));
                return;
            }
            String own = System.getenv("SHOWCASE_FILM"); // "1 villager zombie" films those as well, FRAMES pictures per tick, "w4 cod" in the water
            if (own != null) {
                String[] words = own.split(" ");
                boolean wet = words[0].startsWith("w");
                world.getServer().runCommand("time set 6000");
                record(context, world, "own", Integer.parseInt(words[0].substring(wet ? 1 : 0)), wet, List.of(words).subList(1, words.length).toArray(String[]::new));
                onLevel(world, InfectionTest::clear);
                return;
            }
            record(context, world, "hunt4", 4, false, "zombie", "cow", "wolf", "spider", "villager");
            record(context, world, "hunt1", 1, false, "zombie", "cow", "wolf", "spider", "villager");
            record(context, world, "healthy", 0, false, "zombie", "husk", "spider");
            record(context, world, "water4", 4, true, "cod", "dolphin", "squid");
            onLevel(world, InfectionTest::clear);
        }
    }

    /** SHOWCASE_MOBS=1: every mob in this stage at a run, without a world round it. */
    private static void everyone(ClientGameTestContext context, int stage) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            context.runOnClient(mc -> {
                if (!(type.create(mc.level, EntitySpawnReason.COMMAND) instanceof Mob one) || Infection.isBoss(one) || one instanceof Brood || one instanceof HiveMind || one instanceof EnderDragon) {
                    return;
                }
                Mob mob = LooseParts.body(mc, type, stage);
                Track track = new Track();
                for (int tick = 0; tick < 60; tick++) {
                    LooseParts.walk(mob, 0.27);
                    mob.tickCount++;
                    for (int k = 0; k < FRAMES; k++) {
                        frame(mc, mob, k / (float) FRAMES, track);
                    }
                }
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
                write(name, track);
                check(name, track, stage == 1 && name.matches("armadillo|turtle|(cave_)?spider")); // see Gait.RATES
            });
            context.waitTick();
        }
    }

    private static void record(ClientGameTestContext context, TestSingleplayerContext world, String scene, int stage, boolean water, String... names) {
        int n = names.length;
        Mob[] mobs = new Mob[n];
        Entity[] prey = new Entity[n];
        onLevel(world, level -> {
            MoveTest.field(level, 20, water);
            for (int i = 0; i < n; i++) {
                double z = (i - (n - 1) / 2.0) * (scene.equals("own") ? 3 : 6);
                prey[i] = MoveTest.dummy(level, EntityTypes.VILLAGER, 9, z);
                mobs[i] = stage == 0 ? spawn(level, MotionTest.type(names[i]), -8, z, -90) : MoveTest.parasite(level, MotionTest.type(names[i]), stage, -8, z, -90);
                if (water) {
                    mobs[i].removeFreeWill();
                    mobs[i].snapTo(mobs[i].getX(), FLOOR + 2.5, mobs[i].getZ(), -90, 0);
                }
            }
        });
        context.waitTicks(15);
        Track[] tracks = new Track[n];
        for (int i = 0; i < n; i++) {
            tracks[i] = new Track();
        }
        for (int tick = 0; tick < TICKS; tick++) {
            if (water) {
                onLevel(world, level -> {
                    for (int i = 0; i < n; i++) {
                        Locomotion.approach(mobs[i], prey[i], 0.8);
                    }
                });
            }
            context.waitTick();
            if (scene.equals("own")) {
                int now = tick;
                context.runOnClient(mc -> film(mc, now));
            }
            context.runOnClient(mc -> {
                for (int i = 0; i < n; i++) {
                    if (mc.level.getEntity(mobs[i].getId()) instanceof Mob mob) {
                        for (int k = 0; k < FRAMES; k++) {
                            frame(mc, mob, k / (float) FRAMES, tracks[i]);
                        }
                    }
                }
            });
        }
        for (int i = 0; i < n; i++) {
            write(scene + "_" + names[i], tracks[i]);
            if (stage > 0) {
                check(scene + " " + names[i], tracks[i], stage == 1 && names[i].matches("villager|wolf"));
            }
        }
        System.out.println("[motion] " + scene + " recorded");
    }

    /** What made them look like two bodies at once: turning round within one tick, and a trunk that whips from side to side when it runs. */
    private static void check(String who, Track track, boolean runs) {
        double whip = 0;
        int n = 0;
        for (int i = 1; i < track.frames.size(); i++) {
            float[] now = track.states.get(i);
            float[] before = track.states.get(i - 1);
            float turned = Math.abs(Mth.wrapDegrees(now[3] - before[3])) * FRAMES;
            if (turned > Infection.TURN + 1) {
                throw new AssertionError(who + " turns " + turned + " degrees in a tick");
            }
            float[] a = track.frames.get(i);
            float[] b = track.frames.get(i - 1);
            for (int k = 0; k < a.length && a.length == b.length; k += 3, n++) {
                whip += Mth.length(a[k] - b[k] - now[0] + before[0], a[k + 1] - b[k + 1] - now[1] + before[1], a[k + 2] - b[k + 2] - now[2] + before[2]) * 20 * FRAMES;
            }
        }
        System.out.printf("[motion] %s: its parts move at %.2f blocks per second%n", who, whip / n);
        if (runs && whip / n > 1.1) {
            throw new AssertionError(who + " whips about");
        }
    }

    /** The pictures that a player sees during one tick. The framework itself lets the game go on after every picture. */
    private static void film(Minecraft mc, int tick) {
        try {
            Files.createDirectories(Path.of("screenshots"));
            Constructor<DeltaTracker.DefaultValue> delta = DeltaTracker.DefaultValue.class.getDeclaredConstructor(float.class);
            delta.setAccessible(true);
            for (int k = 0; k < FRAMES; k++) {
                Path to = Path.of("screenshots", "film_%02d_%d.png".formatted(tick, k));
                DeltaTracker at = delta.newInstance(k / (float) FRAMES);
                mc.gameRenderer.update(at);
                mc.gameRenderer.extract(at, true);
                mc.gameRenderer.render();
                RenderSystem.getDevice().createCommandEncoder().submit();
                Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
                    try (image) {
                        image.writeToFile(to);
                    } catch (IOException e) {
                        throw new java.io.UncheckedIOException(e);
                    }
                });
            }
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void frame(Minecraft mc, Mob mob, float partial, Track track) {
        EntityRenderer<Mob, EntityRenderState> renderer = (EntityRenderer<Mob, EntityRenderState>) (Object) mc.getEntityRenderDispatcher().getRenderer(mob);
        EntityRenderState state = renderer.createRenderState(mob, partial);
        boolean first = track.names.isEmpty();
        List<float[]> boxes = new ArrayList<>();
        int[] count = new int[1];
        SubmitNodeCollector[] self = new SubmitNodeCollector[1];
        InvocationHandler note = (proxy, method, args) -> {
            if (method.getName().equals("order")) {
                return self[0];
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            if (method.getName().equals("submitModel")) {
                Model<Object> model = (Model<Object>) args[0];
                model.setupAnim(args[1]);
                Sculpt.pose(model, args[1]);
                List<ModelPart> hidden = Sculpt.hide(model, args[1]);
                collect(model.root(), new Matrix4f(((PoseStack) args[2]).last().pose()), count[0]++ + ":" + model.getClass().getSimpleName(), first ? track.names : null, boxes);
                Sculpt.show(hidden);
            }
            return null;
        };
        self[0] = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, note);
        PoseStack pose = new PoseStack();
        pose.translate(state.x, state.y - FLOOR, state.z);
        renderer.submit(state, pose, self[0], new CameraRenderState());
        float[] all = new float[boxes.size() * 3];
        for (int i = 0; i < boxes.size(); i++) {
            System.arraycopy(boxes.get(i), 0, all, i * 3, 3);
        }
        track.frames.add(all);
        LivingEntityRenderState living = (LivingEntityRenderState) state;
        ParasiteRenderState m = state.getData(InfectedLook.MOTION);
        track.states.add(m == null ? new float[]{(float) state.x, (float) state.y, (float) state.z, living.bodyRot, living.walkAnimationPos, living.walkAnimationSpeed, 0, 0, 0, 0, 0}
                : new float[]{(float) state.x, (float) state.y, (float) state.z, living.bodyRot, living.walkAnimationPos, living.walkAnimationSpeed, m.stride, m.trail, m.swing, m.heave, m.attack});
    }

    private static void collect(ModelPart part, Matrix4f above, String path, List<String> names, List<float[]> boxes) {
        if (!part.visible) {
            return;
        }
        Matrix4f at = new Matrix4f(above).translate(part.x / 16, part.y / 16, part.z / 16).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale);
        ModelPartAccessor inside = (ModelPartAccessor) (Object) part;
        if (!part.skipDraw) {
            for (Vector3f box : LooseParts.middles(part)) {
                Vector3f middle = at.transformPosition(box.div(16));
                boxes.add(new float[]{middle.x, middle.y, middle.z});
                if (names != null) {
                    names.add(path);
                }
            }
        }
        inside.hollowstar$children().forEach((name, child) -> collect(child, at, path + "/" + name, names, boxes));
    }

    private static void write(String name, Track track) {
        try {
            Files.createDirectories(Path.of("screenshots"));
            Files.write(Path.of("screenshots", name + ".txt"), track.names);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(Path.of("screenshots", name + ".bin"))))) {
                out.writeInt(track.frames.size());
                for (int i = 0; i < track.frames.size(); i++) {
                    for (float f : track.states.get(i)) {
                        out.writeFloat(f);
                    }
                    out.writeInt(track.frames.get(i).length);
                    for (float f : track.frames.get(i)) {
                        out.writeFloat(f);
                    }
                }
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
