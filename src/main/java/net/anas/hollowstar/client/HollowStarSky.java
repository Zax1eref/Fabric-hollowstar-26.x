package net.anas.hollowstar.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Mood;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * The Hollow Star itself. It hangs above the north and neither rises nor sets. With every phase it is closer, and
 * towards the end one can see that it was never a star. The pictures come from tools/sky/build.py.
 */
public final class HollowStarSky {
    /** Radius for every phase, at a distance of 100. The disc of the sun would be 7. */
    private static final float[] RADIUS = {0.5F, 1.2F, 2, 3.2F, 5, 8, 12, 17, 23, 30, 37};
    /** How well it can be seen. */
    private static final float[] PRESENCE = {0, 0.75F, 0.8F, 0.85F, 0.9F, 0.93F, 0.96F, 1, 1, 1, 1};
    private static final float ELEVATION = 41;
    private static final float DISTANCE = 100;
    /** A picture reaches two radii in each direction. */
    private static final float REACH = 2;
    /** Where the eye is, as in the script. */
    private static final float EYE_X = 0.1F;
    private static final float EYE_Y = -0.06F;
    /** Ticks for one phase to turn into the next. */
    private static final double TURN = 400;

    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withLocation(HollowStar.id("pipeline/hollow_star"))
            .withVertexShader("core/position_tex")
            .withFragmentShader("core/position_tex")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    /** The pictures of each phase. They have to be loaded before the frame begins. */
    private static final List<Map<String, AbstractTexture>> PICTURES = new ArrayList<>();
    private static GpuBuffer quad;
    private static ClientLevel level;
    private static double mood;
    /** 1 while the star hangs in the sky, 0 while it is down here or dead. */
    private static float up = 1;
    /** Ticks in which it leaves the sky, and in which the sky forgets it. */
    private static final float LEAVES = 70;
    private static final double HEALS = 700;

    private HollowStarSky() {
    }

    static void register() {
        ToDoubleFunction<Level> server = Mood.reader;
        Mood.reader = level -> level.isClientSide() ? mood : server.applyAsDouble(level);
        ClientTickEvents.END_CLIENT_TICK.register(HollowStarSky::tick);
    }

    /** Turns the sky at once and holds it there until the next phase. */
    public static void show(double phase) {
        level = Minecraft.getInstance().level;
        mood = phase;
        load(Mth.ceil(phase));
    }

    private static void load(int phase) {
        if (quad == null) {
            quad = quad();
        }
        while (PICTURES.size() <= phase) {
            int next = PICTURES.size();
            Map<String, AbstractTexture> pictures = new HashMap<>();
            if (next > 0) {
                pictures.put("star", texture("star_" + next));
            }
            if (next >= Phase.HIVE_LORDS.number()) {
                pictures.put("iris", texture("iris_" + next));
                for (int lids = 0; lids < 3; lids++) {
                    pictures.put("lids" + lids, texture("lids_" + next + "_" + lids));
                }
            }
            PICTURES.add(pictures);
        }
    }

    private static AbstractTexture texture(String name) {
        return Minecraft.getInstance().getTextureManager().getTexture(HollowStar.id("textures/environment/" + name + ".png"));
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            level = null;
            mood = 0;
            return;
        }
        int phase = Outbreak.phase(client.level).number();
        boolean over = Descent.isOver(client.level);
        float there = Descent.star(client.level) == Descent.ABOVE ? 1 : 0;
        if (client.level != level) {
            up = there;
        } else if (!client.isPaused()) {
            up += Mth.clamp(there - up, -1 / LEAVES, 1 / LEAVES);
        }
        if (client.level == level && over && mood > phase) { // it is dead, and the sky slowly heals
            if (!client.isPaused()) {
                mood = Math.max(phase, mood - Phase.LAST / HEALS);
            }
        } else if (client.level != level || phase < mood - 1) { // somebody has just come, or the clock was turned back
            level = client.level;
            mood = phase;
        } else if (!client.isPaused()) {
            mood += Mth.clamp(phase - mood, -1 / TURN, Math.max(1, phase - mood) / TURN);
        }
        load(Mth.ceil(mood));
    }

    // ------------------------------------------------------------ drawing

    public static void draw(RenderPass pass, float clear) {
        if (level == null || mood <= 0.001 || up <= 0 || PICTURES.size() <= Mth.ceil(mood)) {
            return;
        }
        int low = (int) mood;
        float t = (float) (mood - low);
        int high = t > 0 ? low + 1 : low;
        // far away it disappears behind the rain, later it does not any more
        float veil = Mth.lerp(clear, Mth.clamp((float) (mood - 3) / 4, 0.2F, 1), 1);
        float presence = Mth.lerp(t, PRESENCE[low], PRESENCE[high]) * veil * up;
        // everybody sees it blink at the same moment
        double time = (level.getGameTime() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
        float radius = Mth.lerp(t, RADIUS[low], RADIUS[high]) * (1 + 0.012F * (float) Math.sin(time * 0.52));

        pass.pushDebugGroup(() -> "Hollow star");
        pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
        RenderSystem.bindDefaultUniforms(pass);
        if (low > 0) {
            star(pass, low, radius, presence, time);
        }
        if (high > low) {
            star(pass, high, radius, low == 0 ? presence : presence * t, time);
        }
        pass.popDebugGroup();
    }

    private static void star(RenderPass pass, int phase, float radius, float alpha, double time) {
        Map<String, AbstractTexture> pictures = PICTURES.get(phase);
        layer(pass, pictures.get("star"), radius, 0, 0, alpha, time);
        if (phase >= Phase.HIVE_LORDS.number()) {
            float reach = 0.05F * (phase - 6);
            layer(pass, pictures.get("iris"), radius, EYE_X + reach * gaze(time, 1), EYE_Y + 0.4F * reach * gaze(time, 2), alpha, time);
            layer(pass, pictures.get("lids" + blink(time)), radius, 0, 0, alpha, time);
        }
    }

    /** It looks at you. Now and then it looks at something else, slowly, and comes back. */
    private static float gaze(double time, int axis) {
        double turn = time / 6.5;
        long now = (long) turn;
        float way = Mth.smoothstep(Mth.clamp((float) (turn - now) * 4.5F, 0, 1));
        return Mth.lerp(way, glance(now - 1, axis), glance(now, axis));
    }

    private static float glance(long turn, int axis) {
        return Math.floorMod(turn, 3) != 1 ? 0 : dice(turn, axis) * 2 - 1;
    }

    /** 0 for open, 1 for half and 2 for shut. */
    private static int blink(double time) {
        double turn = time / 17;
        double since = (turn - (long) turn) * 17 - 9 * dice((long) turn, 3);
        return since < 0 || since > 0.62 ? 0 : since < 0.12 || since > 0.42 ? 1 : 2;
    }

    private static float dice(long turn, int salt) {
        return (Mth.murmurHash3Mixer((int) (turn * 31 + salt * 7919)) & 0xFFFF) / 65535F;
    }

    private static void layer(RenderPass pass, AbstractTexture texture, float radius, float x, float y, float alpha, double time) {
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.rotateX((ELEVATION - 90) * Mth.DEG_TO_RAD); // now up is the middle of the star, and z is up
        stack.rotateY(0.02F * (float) Math.sin(time * 0.16));
        stack.translate(x * radius, DISTANCE, y * radius);
        stack.scale(radius * REACH, 1, radius * REACH);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(stack), new Vector4f(1, 1, 1, alpha));
        stack.popMatrix();
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setUniform("DynamicTransforms", transforms);
        pass.setUniform("Sampler0", texture.getTextureView(), texture.getSampler());
        pass.setVertexBuffer(0, quad.slice());
        pass.setIndexBuffer(indices.getBuffer(6), indices.type());
        pass.drawIndexed(6, 1, 0, 0, 0);
    }

    private static GpuBuffer quad() {
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION_TEX.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
            builder.addVertex(-1, 0, -1).setUv(0, 1);
            builder.addVertex(1, 0, -1).setUv(1, 1);
            builder.addVertex(1, 0, 1).setUv(1, 0);
            builder.addVertex(-1, 0, 1).setUv(0, 0);
            try (MeshData mesh = builder.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(() -> "Hollow star quad", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            }
        }
    }
}
