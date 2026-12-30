package net.anas.hollowstar.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.anas.hollowstar.HollowStar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Paints veins and raw flesh over the texture of any mob. The result only covers the pixels the mob really uses and
 * keeps their light and shadow, so faces and folds stay visible. Textures are made when they are first seen.
 */
public final class InfectedSkins {
    record Skin(Identifier overlay, Identifier glow) {
    }

    // The same colours as in tools/item_models/items.py, from dark to light.
    private static final int[] FLESH = {0x2a0a1c, 0x4a1028, 0x741a35, 0x9c2b44, 0xc24a58, 0xe07a78, 0xf5b3a6};
    private static final int[] BRUISE = {0x140716, 0x26102c, 0x3d1a42, 0x5a2858, 0x7d3b70, 0xa8568c};
    private static final int[] VEIN = {0x1b0826, 0x34104a, 0x55217a, 0x7a3aa6};
    private static final int[] TEAL = {0x11808a, 0x1fc2b8, 0x6ff5dc};
    private static final int[] VIOLET = {0x6a1fc0, 0xa24bf0, 0xd694ff};

    /** How much of the skin is gone and how thick the veins are, for each {@link InfectedLook#skin()}. */
    private static final float[] COVER = {0, 0, 0, 0.12F, 0.34F, 0.52F, 0.72F, 0.9F};
    private static final float[] VEINS = {0, 0.05F, 0.09F, 0.12F, 0.13F, 0.14F, 0.14F, 0.14F};
    private static final float[] REACH = {0, 0.4F, 0.7F, 1, 1, 1, 1, 1};

    private static final Map<Identifier, @Nullable Skin[]> SKINS = new HashMap<>();

    /** @param whole false for clothes and wool, which can be dyed: only the infected pixels are painted */
    private record Own(Identifier texture, Sculpt sculpt, boolean whole) {
    }

    private static final Map<Own, Optional<Skin>> OWN_SKINS = new HashMap<>();

    /** One step of a skin that changes while the host turns. */
    private record Passing(Identifier texture, @Nullable Sculpt sculpt, boolean whole, int step) {
    }

    /** As many as the eye takes for one movement: a new one every second. */
    private static final int STEPS = 20;
    private static final Map<Passing, Optional<Skin>> PASSING = new HashMap<>();

    private record Dead(Identifier texture, EntityType<?> mob, int stage) {
    }

    private static final Map<Dead, Identifier> DEAD = new HashMap<>();

    private InfectedSkins() {
    }

    static void clear() {
        for (Skin[] skins : SKINS.values()) {
            for (Skin skin : skins) {
                if (skin != null) {
                    release(skin);
                }
            }
        }
        SKINS.clear();
        OWN_SKINS.values().forEach(skin -> skin.ifPresent(InfectedSkins::release));
        OWN_SKINS.clear();
        PASSING.values().forEach(skin -> skin.ifPresent(InfectedSkins::release));
        PASSING.clear();
        DEAD.forEach((dead, made) -> {
            if (!made.equals(dead.texture)) {
                Minecraft.getInstance().getTextureManager().release(made);
            }
        });
        DEAD.clear();
    }

    /** The whole texture for a head or a statue of this mob that stands on infected ground: what the living one would look like. */
    public static Identifier dead(Identifier texture, EntityType<?> mob, int stage) {
        return DEAD.computeIfAbsent(new Dead(texture, mob, stage), InfectedSkins::bury);
    }

    private static Identifier bury(Dead dead) {
        Skin skin = get(dead.texture, 3 + dead.stage, Sculpt.of(dead.mob, dead.stage), true);
        if (skin == null || !(Minecraft.getInstance().getTextureManager().getTexture(skin.overlay) instanceof DynamicTexture over) || over.getPixels() == null) {
            return dead.texture;
        }
        Identifier[] made = {dead.texture};
        withPixels(dead.texture, host -> {
            NativeImage whole = new NativeImage(host.getWidth(), host.getHeight(), true);
            for (int y = 0; y < host.getHeight(); y++) {
                for (int x = 0; x < host.getWidth(); x++) {
                    int infected = over.getPixels().getPixel(x, y);
                    whole.setPixel(x, y, ARGB.alpha(infected) != 0 ? infected : host.getPixel(x, y));
                }
            }
            made[0] = skin.overlay.withSuffix("_dead");
            Minecraft.getInstance().getTextureManager().register(made[0], new DynamicTexture(made[0]::toString, whole));
            return skin;
        });
        return made[0];
    }

    private static void release(Skin skin) {
        Minecraft.getInstance().getTextureManager().release(skin.overlay);
        Minecraft.getInstance().getTextureManager().release(skin.glow);
    }

    static @Nullable Skin get(Identifier texture, InfectedLook look, @Nullable Sculpt sculpt, boolean whole) {
        if (!look.isTurning()) {
            return get(texture, look.skin(), sculpt, whole);
        }
        int step = Math.min(STEPS - 1, (int) (look.turning() * STEPS));
        return PASSING.computeIfAbsent(new Passing(texture, sculpt, whole, step), passing -> pass(passing, look)).orElse(null);
    }

    /** The veins creep on from where the larva got in. Later the skin of the new body comes through in patches. It does not shine yet. */
    private static Optional<Skin> pass(Passing passing, InfectedLook look) {
        Sculpt sculpt = passing.sculpt;
        NativeImage over = null;
        try {
            over = sculpt == null ? null : read(sculpt.overlay(passing.texture, false));
        } catch (IOException e) {
            // clothes that nothing was made for: only the veins
        }
        try (NativeImage own = over) {
            return Optional.ofNullable(withPixels(passing.texture, host -> {
                int w = host.getWidth();
                int h = host.getHeight();
                boolean fits = own != null && w * own.getHeight() == h * own.getWidth();
                float grown = look.grown();
                float way = Math.min(1, look.turning() * 1.5F);
                float unit = Math.max(1, w / 128F);
                int seed = passing.texture.hashCode();
                NativeImage overlay = new NativeImage(w, h, true);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int pixel = host.getPixel(x, y);
                        if (ARGB.alpha(pixel) < 26) {
                            continue;
                        }
                        float u = x / unit;
                        float v = y / unit;
                        int infected = fits && 0.5F + 0.42F * noise(u, v, 5, seed + 8) + 0.12F * noise(u, v, 1.6F, seed + 9) < grown ? own.getPixel(x * own.getWidth() / w, y * own.getHeight() / h) : 0;
                        int colour = ARGB.alpha(infected) != 0 ? infected : paint(u, v, pixel, 0.16F * way * way, 0.02F + 0.1F * way, 0.12F + 0.88F * way, seed);
                        if (colour == 0 || fits && passing.whole && ARGB.alpha(infected) == 0 && grown > 0.9F) { // the veins are not needed any more
                            colour = fits && passing.whole && ARGB.alpha(pixel) == 255 ? ARGB.multiply(pixel, ARGB.linearLerp(grown, -1, sculpt.tint)) : 0;
                        }
                        if (colour != 0) {
                            overlay.setPixel(x, y, colour);
                        }
                    }
                }
                Identifier name = HollowStar.id("infected/" + passing.texture.getNamespace() + "/" + passing.texture.getPath() + "/turning" + passing.step
                        + (sculpt == null ? "" : "_" + sculpt.mob + sculpt.stage) + (passing.whole ? "" : "_worn"));
                Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(name::toString, overlay));
                return new Skin(name, name);
            }));
        }
    }

    /** The skin made for this mob, or the painted one if there is none or if it does not fit the texture. */
    static @Nullable Skin get(Identifier texture, int level, @Nullable Sculpt sculpt, boolean whole) {
        if (sculpt != null) {
            Optional<Skin> skin = OWN_SKINS.computeIfAbsent(new Own(texture, sculpt, whole), InfectedSkins::fit);
            if (skin.isPresent()) {
                return skin.get();
            }
        }
        return get(texture, level);
    }

    private static Optional<Skin> fit(Own own) {
        try (NativeImage over = read(own.sculpt.overlay(own.texture, false)); NativeImage shine = read(own.sculpt.overlay(own.texture, true))) {
            Skin skin = withPixels(own.texture, host -> fit(own, host, over, shine));
            return Optional.ofNullable(skin);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static @Nullable Skin fit(Own own, NativeImage host, NativeImage over, NativeImage shine) {
        int w = host.getWidth();
        int h = host.getHeight();
        if (w * over.getHeight() != h * over.getWidth()) {
            return null;
        }
        NativeImage overlay = new NativeImage(w, h, true);
        NativeImage glow = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = host.getPixel(x, y);
                if (ARGB.alpha(pixel) < 26) {
                    continue;
                }
                int u = x * over.getWidth() / w;
                int v = y * over.getHeight() / h;
                int infected = over.getPixel(u, v);
                if (ARGB.alpha(infected) != 0) {
                    overlay.setPixel(x, y, infected);
                } else if (own.whole && ARGB.alpha(pixel) == 255) {
                    overlay.setPixel(x, y, ARGB.multiply(pixel, own.sculpt.tint));
                }
                if (ARGB.alpha(shine.getPixel(u, v)) != 0) {
                    glow.setPixel(x, y, shine.getPixel(u, v));
                }
            }
        }
        return register(own.texture, own.sculpt.mob + own.sculpt.stage + (own.whole ? "" : "_worn"), overlay, glow);
    }

    private static NativeImage read(Identifier texture) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture)) {
            return NativeImage.read(in);
        }
    }

    /** Null if the texture is neither a file nor the downloaded skin of a player. */
    private static @Nullable Skin withPixels(Identifier texture, Function<NativeImage, @Nullable Skin> use) {
        if (Minecraft.getInstance().getTextureManager().getTexture(texture) instanceof DynamicTexture made && made.getPixels() != null) {
            return use.apply(made.getPixels());
        }
        try (NativeImage host = read(texture)) {
            return use.apply(host);
        } catch (IOException e) {
            return null;
        }
    }

    private static Skin register(Identifier texture, String kind, NativeImage overlay, NativeImage glow) {
        String name = "infected/" + texture.getNamespace() + "/" + texture.getPath() + "/" + kind;
        Skin skin = new Skin(HollowStar.id(name), HollowStar.id(name + "_glow"));
        Minecraft.getInstance().getTextureManager().register(skin.overlay, new DynamicTexture(skin.overlay::toString, overlay));
        Minecraft.getInstance().getTextureManager().register(skin.glow, new DynamicTexture(skin.glow::toString, glow));
        return skin;
    }

    private static @Nullable Skin get(Identifier texture, int level) {
        Skin[] skins = SKINS.computeIfAbsent(texture, t -> new Skin[COVER.length]);
        if (skins[level] == null && skins[0] == null) {
            skins[level] = paint(texture, level);
            if (skins[level] == null) {
                skins[0] = new Skin(texture, texture); // not a file, so do not try again
            }
        }
        return skins[level];
    }

    private static @Nullable Skin paint(Identifier texture, int level) {
        return withPixels(texture, host -> paint(texture, host, level));
    }

    private static Skin paint(Identifier texture, NativeImage host, int level) {
        int w = host.getWidth();
        int h = host.getHeight();
        NativeImage overlay = new NativeImage(w, h, true);
        NativeImage glow = new NativeImage(w, h, true);
        float unit = Math.max(1, w / 128F); // high resolution packs get the same pattern in more detail
        int seed = texture.hashCode();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = host.getPixel(x, y);
                if (ARGB.alpha(pixel) >= 26) {
                    paint(overlay, glow, x, y, x / unit, y / unit, pixel, level, seed);
                }
            }
        }
        return register(texture, Integer.toString(level), overlay, glow);
    }

    /** Without anything that shines, and with a pattern of any strength. 0 where the skin of the host is left alone. */
    private static int paint(float x, float y, int host, float cover, float veins, float reach, int seed) {
        float shade = 0.18F + light(host) * 0.62F + noise(x, y, 1.7F, seed + 5) * 0.14F;
        float flesh = 0.62F * noise(x, y, 6, seed) + 0.38F * noise(x, y, 2.8F, seed + 1) + cover * 1.5F - 0.95F;
        if (flesh > 0) {
            return Math.abs(noise(x, y, 4.2F, seed + 6)) < 0.08F ? pick(VEIN, shade) : pick(FLESH, shade + 0.06F);
        }
        if (flesh > -0.16F) {
            return pick(BRUISE, shade);
        }
        float net = Math.min(Math.abs(noise(x, y, 6.5F, seed + 2)), Math.abs(noise(x, y, 9, seed + 3)) * 1.4F);
        return noise(x, y, 14, seed + 4) * 0.5F + 0.5F < reach && net < veins ? pick(VEIN, shade) : 0;
    }

    private static float light(int pixel) {
        return (ARGB.red(pixel) * 0.3F + ARGB.green(pixel) * 0.59F + ARGB.blue(pixel) * 0.11F) / 255;
    }

    private static void paint(NativeImage overlay, NativeImage glow, int px, int py, float x, float y, int host, int level, int seed) {
        float light = light(host);
        float grain = noise(x, y, 1.7F, seed + 5) * 0.14F;
        float shade = 0.18F + light * 0.62F + grain;
        float flesh = 0.62F * noise(x, y, 6, seed) + 0.38F * noise(x, y, 2.8F, seed + 1) + COVER[level] * 1.5F - 0.95F;
        float net = Math.min(Math.abs(noise(x, y, 6.5F, seed + 2)), Math.abs(noise(x, y, 9, seed + 3)) * 1.4F);
        boolean reached = noise(x, y, 14, seed + 4) * 0.5F + 0.5F < REACH[level];
        int colour;
        if (flesh > 0) {
            boolean vein = Math.abs(noise(x, y, 4.2F, seed + 6)) < 0.08F;
            colour = vein ? pick(VEIN, shade) : pick(FLESH, shade + 0.06F);
            if (vein && level >= 5 && noise(x, y, 7, seed + 7) > (level >= 7 ? -0.1F : 0.2F)) {
                colour = pick(level >= 7 ? VIOLET : TEAL, 0.35F + light * 0.5F + grain);
                glow.setPixel(px, py, colour);
            }
        } else if (flesh > -0.16F) {
            colour = pick(BRUISE, shade);
        } else if (reached && net < VEINS[level]) {
            colour = pick(VEIN, shade);
        } else {
            return;
        }
        overlay.setPixel(px, py, colour);
    }

    private static int pick(int[] ramp, float shade) {
        return ARGB.opaque(ramp[Mth.clamp((int) (shade * ramp.length), 0, ramp.length - 1)]);
    }

    /** Smooth noise from -1 to 1. */
    private static float noise(float x, float y, float size, int seed) {
        float u = x / size;
        float v = y / size;
        int i = Mth.floor(u);
        int j = Mth.floor(v);
        float a = (float) Mth.smoothstep(u - i);
        float b = (float) Mth.smoothstep(v - j);
        return Mth.lerp(b, Mth.lerp(a, lattice(i, j, seed), lattice(i + 1, j, seed)), Mth.lerp(a, lattice(i, j + 1, seed), lattice(i + 1, j + 1, seed)));
    }

    private static float lattice(int i, int j, int seed) {
        return (Mth.murmurHash3Mixer(i * 73856093 ^ j * 19349663 ^ seed * 83492791) & 0xFFFF) / 32767.5F - 1;
    }
}
