package net.anas.hollowstar.test;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Not a test: writes the skeleton of every mob in the game to a file, for tools/mob_models. Runs only with SHOWCASE=dump.
 * Everything a renderer submits for a mob that stands still is kept: which model, with which texture, and how its parts stand.
 */
public class SkeletonDump implements FabricClientGameTest {
    private static final Pattern TEXTURE = Pattern.compile("([a-z0-9_.-]+:)?textures/[a-z0-9_./-]+\\.png");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"dump".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> {
                JsonObject out = new JsonObject();
                for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                    Entity entity = type.create(mc.level, EntitySpawnReason.COMMAND);
                    if (!(entity instanceof Mob mob) || !BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft")) {
                        continue;
                    }
                    String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
                    try {
                        out.add(name, dump(mc, mob));
                    } catch (RuntimeException e) {
                        System.out.println("[dump] PROBLEM " + name + ": " + e);
                        e.printStackTrace();
                    }
                }
                out.add("player", dump(mc, mc.player));
                try {
                    Files.writeString(Path.of("skeletons.json"), new GsonBuilder().create().toJson(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                System.out.println("[dump] " + out.size() + " mobs");
            });
        }
    }

    private static JsonObject dump(Minecraft mc, Entity mob) {
        if (mob != mc.player) {
            mob.setId(100_000 + BuiltInRegistries.ENTITY_TYPE.getId(mob.getType()));
        }
        mob.setPos(mc.player.position());
        JsonObject out = new JsonObject();
        out.addProperty("width", mob.getBbWidth());
        out.addProperty("height", mob.getBbHeight());
        EntityRenderer<? super Entity, EntityRenderState> renderer = renderer(mc, mob);
        out.addProperty("renderer", renderer.getClass().getSimpleName());
        EntityRenderState state = renderer.createRenderState(mob, 1);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180; // facing -z, as in the model
            living.yRot = 0;
            living.xRot = 0;
            living.ageInTicks = 0;
            if (renderer instanceof LivingEntityRenderer<?, ?, ?>) {
                out.addProperty("texture", texture(renderer, state));
            }
        }
        JsonArray submits = new JsonArray();
        SubmitNodeCollector[] self = new SubmitNodeCollector[1];
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getName().equals("order")) {
                return self[0];
            } else if (method.getName().equals("submitModel") && args.length == 9) {
                submits.add(submit((Model<?>) args[0], args[1], (PoseStack) args[2], args[3].toString(), (int) args[6]));
                return null;
            }
            return method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : null;
        };
        self[0] = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, handler);
        renderer.submit(state, new PoseStack(), self[0], new CameraRenderState());
        out.add("models", submits);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static EntityRenderer<? super Entity, EntityRenderState> renderer(Minecraft mc, Entity mob) {
        return (EntityRenderer<? super Entity, EntityRenderState>) mc.getEntityRenderDispatcher().getRenderer(mob);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String texture(EntityRenderer renderer, EntityRenderState state) {
        return ((LivingEntityRenderer) renderer).getTextureLocation((LivingEntityRenderState) state).toString();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static JsonObject submit(Model model, Object state, PoseStack pose, String type, int tint) {
        model.setupAnim(state);
        JsonObject out = new JsonObject();
        out.addProperty("model", model.getClass().getSimpleName());
        Matcher texture = TEXTURE.matcher(type);
        out.addProperty("texture", texture.find() ? texture.group() : type);
        out.addProperty("type", type.substring(0, Math.min(60, type.length())));
        out.addProperty("tint", tint);
        JsonArray at = new JsonArray();
        Matrix4f m = pose.last().pose();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                at.add(m.get(column, row));
            }
        }
        out.add("pose", at);
        out.add("root", part(model.root()));
        return out;
    }

    private static JsonObject part(ModelPart part) {
        ModelPartAccessor inside = (ModelPartAccessor) (Object) part;
        JsonObject out = new JsonObject();
        out.add("pos", floats(part.x, part.y, part.z));
        out.add("rot", floats(part.xRot, part.yRot, part.zRot));
        out.add("scale", floats(part.xScale, part.yScale, part.zScale));
        if (!part.visible) {
            out.addProperty("hidden", true);
        }
        if (part.skipDraw) {
            out.addProperty("skip", true);
        }
        JsonArray cubes = new JsonArray();
        for (ModelPart.Cube cube : inside.hollowstar$cubes()) {
            JsonObject c = new JsonObject();
            c.add("from", floats(cube.minX, cube.minY, cube.minZ));
            c.add("to", floats(cube.maxX, cube.maxY, cube.maxZ));
            JsonArray faces = new JsonArray();
            for (ModelPart.Polygon side : cube.polygons) {
                JsonArray f = new JsonArray();
                for (ModelPart.Vertex v : side.vertices()) {
                    for (float value : new float[]{v.x(), v.y(), v.z(), v.u(), v.v()}) {
                        f.add(value);
                    }
                }
                f.add(side.normal().x());
                f.add(side.normal().y());
                f.add(side.normal().z());
                faces.add(f);
            }
            c.add("faces", faces);
            cubes.add(c);
        }
        out.add("cubes", cubes);
        JsonObject children = new JsonObject();
        inside.hollowstar$children().forEach((name, child) -> children.add(name, part(child)));
        out.add("children", children);
        return out;
    }

    private static JsonArray floats(float... values) {
        JsonArray out = new JsonArray();
        for (float v : values) {
            out.add(v);
        }
        return out;
    }
}
