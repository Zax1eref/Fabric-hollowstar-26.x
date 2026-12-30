package net.anas.hollowstar.outbreak;

import net.anas.hollowstar.ModParticles;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** What the phases do to the sky and the light. On the client one mood turns slowly into the next. */
public final class Mood {
    /**
     * @param sky     colour of the sky and how much of it there is
     * @param fog     the same for the horizon
     * @param cloud   and for the clouds
     * @param sight   the distance at which the haze closes
     * @param light   how much is left of the light of the sky
     * @param tint    the colour of that light
     * @param flakes  how often a piece of skin drifts by
     */
    private record Row(int sky, float skyShare, int fog, float fogShare, int cloud, float cloudShare, float sight, float light, int tint, float tintShare, float flakes) {
    }

    private static final Row[] ROWS = {
            new Row(0x6C7F9A, 0, 0x8C97A3, 0, 0xFFFFFF, 0, 1024, 1, 0xFFFFFF, 0, 0),
            new Row(0x6C7F9A, 0.12F, 0x8C97A3, 0.1F, 0xD8D4DC, 0.1F, 1024, 1, 0xFFFFFF, 0, 0),
            new Row(0x67748E, 0.25F, 0x858B98, 0.22F, 0xC4BECB, 0.25F, 900, 0.99F, 0xF2ECFF, 0.1F, 0),
            new Row(0x5F6880, 0.4F, 0x7D7F8B, 0.36F, 0xAFA7B6, 0.4F, 700, 0.97F, 0xEFE4F4, 0.2F, 0),
            new Row(0x575A70, 0.52F, 0x75717C, 0.48F, 0x978C9E, 0.55F, 520, 0.95F, 0xEBDCE8, 0.3F, 0),
            new Row(0x554C5E, 0.64F, 0x71626B, 0.6F, 0x84727F, 0.65F, 420, 0.92F, 0xE8D0D6, 0.4F, 0.0006F),
            new Row(0x563D49, 0.75F, 0x744F54, 0.72F, 0x77565F, 0.75F, 340, 0.88F, 0xE6BFC0, 0.5F, 0.0012F),
            new Row(0x6E1417, 0.9F, 0x7F2A24, 0.88F, 0x5C1E21, 0.88F, 280, 0.82F, 0xF09A88, 0.6F, 0.003F),
            new Row(0x540D12, 0.93F, 0x661D1B, 0.91F, 0x451418, 0.9F, 235, 0.74F, 0xEA8A7A, 0.66F, 0.005F),
            new Row(0x33080D, 0.95F, 0x471213, 0.94F, 0x2C0C10, 0.93F, 195, 0.6F, 0xE07A6E, 0.72F, 0.008F),
            new Row(0x170407, 0.97F, 0x2C0A0C, 0.96F, 0x190709, 0.95F, 160, 0.44F, 0xD66C62, 0.78F, 0.012F),
    };

    private static final float USUAL_SKY = 0.62F;
    private static final float NIGHT_LIGHT = 0.24F;
    private static final float DUSK = 7;

    /** The client replaces this with a slower one. */
    public static ToDoubleFunction<Level> reader = level -> Outbreak.phase(level).number();

    private Mood() {
    }

    /** Called when a level is made, on both sides. The Nether only gets the flakes, and only once it is reached. */
    public static void addLayers(EnvironmentAttributeSystem.Builder system, Level level) {
        if (level.dimension() == Level.NETHER) {
            system.addTimeBasedLayer(EnvironmentAttributes.AMBIENT_PARTICLES, (usual, tick) -> {
                double mood = reader.applyAsDouble(level);
                return mood < Phase.HIVE_LORDS.number() ? usual : with(usual, at(mood).flakes);
            });
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        colour(system, level, EnvironmentAttributes.SKY_COLOR, Row::sky, Row::skyShare, true);
        colour(system, level, EnvironmentAttributes.FOG_COLOR, Row::fog, Row::fogShare, true);
        colour(system, level, EnvironmentAttributes.SKY_LIGHT_COLOR, Row::tint, Row::tintShare, false);
        system.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (usual, tick) -> {
            Row row = at(reader.applyAsDouble(level));
            Vector3fc mixed = mix(new Vector3f(usual.x(), usual.y(), usual.z()), row.cloud, row.cloudShare, true);
            return new Vector4f(mixed.x(), mixed.y(), mixed.z(), usual.w());
        });
        system.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (usual, tick) -> new Vector4f(usual.x(), usual.y(), usual.z(), usual.w() * (1 - 0.8F * at(reader.applyAsDouble(level)).skyShare)));
        system.addTimeBasedLayer(EnvironmentAttributes.FOG_END_DISTANCE, (usual, tick) -> Math.min(usual, at(reader.applyAsDouble(level)).sight));
        system.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (usual, tick) -> Math.max(Math.min(usual, NIGHT_LIGHT), usual * at(reader.applyAsDouble(level)).light));
        system.addTimeBasedLayer(EnvironmentAttributes.STAR_BRIGHTNESS, (usual, tick) -> usual * (1 - 0.9F * at(reader.applyAsDouble(level)).fogShare));
        system.addTimeBasedLayer(EnvironmentAttributes.AMBIENT_PARTICLES, (usual, tick) -> with(usual, at(reader.applyAsDouble(level)).flakes));
        // on the last day the evening has come and stays
        system.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_LEVEL, (usual, tick) -> {
            double mood = reader.applyAsDouble(level);
            return mood <= Phase.CATACLYSM.number() ? usual : Math.min(usual, Mth.lerp((float) (mood - Phase.CATACLYSM.number()), 15F, DUSK));
        });
    }

    private interface Colour {
        int of(Row row);
    }

    private interface Share {
        float of(Row row);
    }

    private static void colour(EnvironmentAttributeSystem.Builder system, Level level, EnvironmentAttribute<Vector3fc> what, Colour colour, Share share, boolean dims) {
        system.addTimeBasedLayer(what, (usual, tick) -> {
            Row row = at(reader.applyAsDouble(level));
            float amount = share.of(row);
            return amount <= 0 ? usual : mix(usual, colour.of(row), amount, dims);
        });
    }

    /** At night the new colour is as dark as the old one, but it never disappears completely. */
    private static Vector3fc mix(Vector3fc usual, int colour, float amount, boolean dims) {
        Vector3fc goal = ARGB.vector3fFromRGB24(colour);
        if (dims) {
            float bright = Mth.clamp(ARGB.greyscale(usual).x() / USUAL_SKY, 0.16F, 1);
            goal = ARGB.scaleRGB(goal, bright);
        }
        return ARGB.srgbLerp(amount, usual, goal);
    }

    private static List<AmbientParticle> with(List<AmbientParticle> usual, float flakes) {
        if (flakes <= 0) {
            return usual;
        }
        List<AmbientParticle> all = new ArrayList<>(usual);
        all.add(new AmbientParticle(ModParticles.FLAKE, flakes));
        return all;
    }

    private static Row at(double mood) {
        int i = Mth.clamp((int) mood, 0, Phase.LAST);
        float t = (float) (mood - i);
        if (t <= 0 || i == Phase.LAST) {
            return ROWS[i];
        }
        Row a = ROWS[i];
        Row b = ROWS[i + 1];
        return new Row(ARGB.srgbLerp(t, a.sky, b.sky), Mth.lerp(t, a.skyShare, b.skyShare), ARGB.srgbLerp(t, a.fog, b.fog), Mth.lerp(t, a.fogShare, b.fogShare),
                ARGB.srgbLerp(t, a.cloud, b.cloud), Mth.lerp(t, a.cloudShare, b.cloudShare), Mth.lerp(t, a.sight, b.sight), Mth.lerp(t, a.light, b.light),
                ARGB.srgbLerp(t, a.tint, b.tint), Mth.lerp(t, a.tintShare, b.tintShare), Mth.lerp(t, a.flakes, b.flakes));
    }
}
