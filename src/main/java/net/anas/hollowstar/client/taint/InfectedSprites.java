package net.anas.hollowstar.client.taint;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.anas.hollowstar.HollowStar;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The mod only brings what grows on a texture. This lays it over the texture that the player really has, whatever resource pack it comes from,
 * and puts the result next to the healthy one.
 */
public record InfectedSprites(List<String> prefixes) implements SpriteSource {
    public static final MapCodec<InfectedSprites> CODEC = Codec.STRING.listOf().fieldOf("prefixes").xmap(InfectedSprites::new, InfectedSprites::prefixes);
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LARGEST = 64; // finer resource packs are made coarser here, otherwise the picture with all sprites gets too large
    private static volatile Map<String, Look> looks = Map.of();

    /**
     * One texture: how large it is, how many looks it has in each stage, and the colour it usually gets from the biome (-1 if none).
     * What lies on such a texture must not be coloured. It is drawn on its own, unless it is `whole`: then everything has the usual colour.
     */
    public record Look(int width, int height, int count, int tint, boolean whole) {
        boolean above() {
            return tint != -1 && !whole;
        }

        /** Every sprite has a wide border in the picture with all sprites, so looks share one: those of one stage, or all three stages of what has a single look. */
        int rows() {
            return count == 1 && width <= 32 ? 3 : 1;
        }

        int sheets() {
            return 3 / rows();
        }

        private static Look of(JsonArray a) {
            return new Look(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.size() > 3 ? a.get(3).getAsInt() : -1, a.size() > 3 && a.get(4).getAsInt() == 1);
        }
    }

    static Look look(Identifier texture) {
        return texture.getNamespace().equals("minecraft") ? looks.get(texture.getPath()) : null;
    }

    static Identifier name(Identifier texture, int sheet) {
        return HollowStar.id("infected/" + sheet + "/" + texture.getPath());
    }

    @Override
    public MapCodec<InfectedSprites> codec() {
        return CODEC;
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        Map<String, Look> all = new HashMap<>();
        resources.listResources("infected", id -> id.getNamespace().equals(HollowStar.MOD_ID) && id.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (InputStreamReader in = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                    all.put(e.getKey(), Look.of(e.getValue().getAsJsonArray()));
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Unable to read {}", id, e);
            }
        });
        looks = Map.copyOf(all);
        if (prefixes.stream().anyMatch("block/"::startsWith)) {
            Plants.load(resources);
        }
        all.forEach((path, look) -> {
            if (prefixes.stream().noneMatch(path::startsWith)) {
                return;
            }
            Identifier texture = Identifier.withDefaultNamespace(path);
            Optional<Resource> under = resources.getResource(TEXTURE_ID_CONVERTER.idToFile(texture));
            Optional<Resource> over = resources.getResource(HollowStar.id("textures/infected/" + path + ".png"));
            if (under.isEmpty() || over.isEmpty()) {
                return;
            }
            Pair pair = new Pair(under.get(), over.get(), look);
            for (int i = 0; i < look.sheets(); i++) {
                int sheet = i;
                Identifier name = name(texture, i);
                output.add(name, (DiscardableLoader) loader -> pair.sprite(name, sheet));
            }
        });
    }

    /** A picture as plain numbers. */
    private record Picture(int width, int height, int[] pixels) {
        static Picture read(Resource resource) throws IOException {
            try (InputStream in = resource.open(); NativeImage image = NativeImage.read(in)) {
                return new Picture(image.getWidth(), image.getHeight(), image.getPixels());
            }
        }
    }

    /** A texture and everything that may lie on it. Both are read once for all looks. */
    private static final class Pair {
        private final Resource under;
        private final Resource over;
        private final Look look;
        private Picture healthy;
        private Picture growth;
        private Optional<AnimationMetadataSection> animation = Optional.empty();
        private Optional<TextureMetadataSection> settings = Optional.empty();
        private boolean clear; // it is see-through in more than one way, like stained glass
        private int left;

        Pair(Resource under, Resource over, Look look) {
            this.under = under;
            this.over = over;
            this.look = look;
            this.left = look.sheets();
        }

        private synchronized boolean load() {
            if (healthy == null) {
                try {
                    healthy = Picture.read(under);
                    growth = Picture.read(over);
                    animation = under.metadata().getSection(AnimationMetadataSection.TYPE);
                    settings = under.metadata().getSection(TextureMetadataSection.TYPE);
                    for (int c : healthy.pixels) {
                        clear |= c >>> 24 > 8 && c >>> 24 < 248;
                    }
                } catch (IOException | RuntimeException e) {
                    LOGGER.error("Unable to infect {}", under.sourcePackId(), e);
                    healthy = new Picture(0, 0, new int[0]);
                }
            }
            return healthy.width > 0 && growth != null && growth.width >= look.width * look.count && growth.height >= look.height * 3;
        }

        private synchronized void done() {
            if (--left <= 0) {
                healthy = null;
                growth = null;
            }
        }

        SpriteContents sprite(Identifier name, int sheet) {
            if (!load()) {
                return null;
            }
            Picture b = healthy;
            Picture g = growth;
            FrameSize frame = animation.map(a -> a.calculateFrameSize(b.width, b.height)).orElseGet(() -> new FrameSize(b.width, b.height));
            if (b.width % frame.width() != 0 || b.height % frame.height() != 0) {
                return null;
            }
            int step = 1;
            while (animation.isEmpty() && frame.width() / step > Math.max(LARGEST, look.width) && frame.width() % (step * 2) == 0 && frame.height() % (step * 2) == 0) {
                step *= 2;
            }
            int fw = frame.width() / step;
            int fh = frame.height() / step;
            int rows = look.rows();
            int across = b.width / frame.width();
            int down = b.height / frame.height();
            NativeImage image = new NativeImage(fw * look.count * across, fh * rows * down, false);
            for (int y = 0; y < image.getHeight(); y++) {
                int fy = y % (fh * rows); // inside of its frame
                int row = sheet + fy / fh;
                int by = y / (fh * rows) * frame.height() + fy % fh * step;
                int gy = fy % fh * look.height / fh + row * look.height;
                for (int x = 0; x < image.getWidth(); x++) {
                    int fx = x % (fw * look.count);
                    int bx = x / (fw * look.count) * frame.width() + fx % fw * step;
                    int gx = fx % fw * look.width / fw + fx / fw * look.width;
                    image.setPixel(x, y, lay(b.pixels[by * b.width + bx], g.pixels[gy * g.width + gx]));
                }
            }
            done();
            FrameSize size = new FrameSize(fw * look.count, fh * rows);
            Optional<AnimationMetadataSection> moving = animation.map(a -> new AnimationMetadataSection(a.frames(), Optional.of(size.width()), Optional.of(size.height()), a.defaultFrameTime(), a.interpolatedFrames()));
            return new SpriteContents(name, size, image, moving, List.of(), settings);
        }

        private int lay(int under, int over) {
            float a = (under >>> 24) / 255f;
            float c = (over >>> 24) / 255f;
            if (look.above() && c < .39f) {
                return 0;
            }
            float alpha = c + a * (1 - c);
            if (alpha <= 0) {
                return 0;
            }
            int out = 0;
            for (int s = 0; s <= 16; s += 8) {
                float u = (under >> s & 255) * (look.tint == -1 ? 1 : (look.tint >> s & 255) / 255f);
                out |= Math.round(((over >> s & 255) * c + u * a * (1 - c)) / alpha) << s;
            }
            // what is either there or not there stays like that
            int solid = look.above() ? 255 : clear ? Math.round(alpha * 255) : alpha >= .5f ? 255 : 0;
            return solid == 0 ? 0 : out | solid << 24;
        }
    }
}
