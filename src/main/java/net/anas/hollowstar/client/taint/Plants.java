package net.anas.hollowstar.client.taint;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.anas.hollowstar.HollowStar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.slf4j.Logger;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The shapes that plants take on when they are taken, as `tools/block_models/plants_build.py` wrote them. */
final class Plants {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float UNIT = 1 / 4096F;
    private static volatile Map<Block, Rule> rules = Map.of();

    private Plants() {
    }

    /** How a shape stands in the world. */
    enum Kind {
        /** On the ground, turned any way. */
        GROUND,
        /** Turned the way the block faces. */
        FACING,
        /** Piece upon piece, with an end on top. */
        COLUMN,
        /** Piece below piece, with an end at the bottom. */
        HANG,
        /** Flat on every wall that the block clings to. */
        CLING,
        /** Bones from the middle towards all neighbours. */
        JOINT,
        /** The block stays what it is. This grows out of its sides. */
        SIDE
    }

    /** All looks of one plant. Each is a list of faces: a corner, the edges along u and v, and where they are in the texture. */
    static final class Shape {
        final Identifier texture;
        final boolean holes;
        final int steps;
        final int looks;
        private final float[][] faces;

        private Shape(String name, DataInputStream in) throws IOException {
            texture = HollowStar.id("block/plant/" + name);
            float width = in.readUnsignedShort();
            float height = in.readUnsignedShort();
            holes = in.readUnsignedShort() == 1;
            steps = in.readUnsignedShort();
            looks = in.readUnsignedShort();
            faces = new float[2 * steps * looks][];
            for (int i = 0; i < faces.length; i++) {
                float[] f = new float[in.readUnsignedShort() * 13];
                for (int k = 0; k < f.length; k++) {
                    int at = k % 13;
                    f[k] = in.readShort() * (at < 9 ? UNIT : 1 / (at % 2 == 1 ? width : height));
                }
                faces[i] = f;
            }
        }

        /** `stage` is 2 or 3. */
        float[] faces(int stage, int step, int look) {
            return faces[((stage - 2) * steps + step) * looks + look];
        }
    }

    record Rule(Shape shape, Kind kind, boolean tall, String by, int[] steps, float[] chance, int[] weights) {
        /** How far this plant has grown. */
        int step(BlockState state) {
            if (by == null) {
                return 0;
            }
            for (Property<?> property : state.getProperties()) {
                if (property.getName().equals(by)) {
                    return steps[Math.min(place(state, property), steps.length - 1)];
                }
            }
            return 0;
        }

        private static <T extends Comparable<T>> int place(BlockState state, Property<T> property) {
            T value = state.getValue(property);
            return value instanceof Boolean yes ? yes ? 1 : 0 : property.getPossibleValues().indexOf(value);
        }

        int look(int dice) {
            if (weights == null) {
                return dice % shape.looks;
            }
            int sum = 0;
            for (int w : weights) {
                sum += w;
            }
            int left = dice % sum;
            int look = 0;
            while (left >= weights[look]) {
                left -= weights[look++];
            }
            return look;
        }
    }

    static Rule of(Block block) {
        return rules.get(block);
    }

    static void load(ResourceManager resources) {
        Map<Block, Rule> all = new HashMap<>();
        Map<String, Shape> shapes = new HashMap<>();
        try (InputStreamReader in = new InputStreamReader(resources.open(HollowStar.id("plants/plants.json")), StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                Identifier name = Identifier.withDefaultNamespace(e.getKey());
                if (!BuiltInRegistries.BLOCK.containsKey(name)) {
                    LOGGER.warn("There is no plant called {}", name);
                    continue;
                }
                JsonObject o = e.getValue().getAsJsonObject();
                String file = o.get("file").getAsString();
                Shape shape = shapes.get(file);
                if (shape == null) {
                    try (DataInputStream data = new DataInputStream(new BufferedInputStream(resources.open(HollowStar.id("plants/" + file + ".bin"))))) {
                        shape = new Shape(file, data);
                    }
                    shapes.put(file, shape);
                }
                float[] chance = {1, 1};
                if (o.has("chance")) {
                    List<JsonElement> c = o.getAsJsonArray("chance").asList();
                    chance = new float[]{c.get(0).getAsFloat(), c.get(1).getAsFloat()};
                }
                all.put(BuiltInRegistries.BLOCK.getValue(name), new Rule(shape, Kind.valueOf(o.get("kind").getAsString().toUpperCase(Locale.ROOT)), o.has("tall"),
                        o.has("by") ? o.get("by").getAsString() : null, numbers(o.getAsJsonArray("steps")), chance, numbers(o.getAsJsonArray("weights"))));
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Unable to read the infected plants", e);
        }
        rules = Map.copyOf(all);
    }

    private static int[] numbers(JsonArray a) {
        return a == null ? null : a.asList().stream().mapToInt(JsonElement::getAsInt).toArray();
    }
}
