package net.anas.hollowstar.infection;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * How much larger the hitbox of a mob gets on every stage. A chicken that has become as large as a horse has to be hit
 * like one. Made by tools/mob_models/bodies.py, which measures the looks.
 */
final class Bodies {
    private static final double[] USUAL = {1, 1.12, 1.25, 1.45};
    private static final Map<String, double[]> GROWTH = read();

    private Bodies() {
    }

    static double growth(EntityType<?> type, int stage) {
        double[] growth = GROWTH.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), USUAL);
        return growth[Math.clamp(stage, 1, growth.length) - 1];
    }

    private static Map<String, double[]> read() {
        try (Reader reader = new InputStreamReader(Bodies.class.getResourceAsStream("/hollowstar_bodies.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, double[]>>() {
            }.getType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
