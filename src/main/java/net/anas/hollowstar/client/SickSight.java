package net.anas.hollowstar.client;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.infection.PlayerInfection;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What an infected player sees: a row of cells above the food, veins that creep in from the edges, and blurred sight. */
public final class SickSight {
    private static final Identifier ROW = HollowStar.id("infection");
    private static final Identifier ROW_CREATIVE = HollowStar.id("infection_creative");
    private static final Identifier VEINS = HollowStar.id("infection_veins");

    private static final Identifier EMPTY = HollowStar.id("hud/infection_empty");
    private static final Identifier HALF = HollowStar.id("hud/infection_half");
    private static final Identifier FULL = HollowStar.id("hud/infection_full");
    private static final Identifier HALF_SUPPRESSED = HollowStar.id("hud/infection_half_suppressed");
    private static final Identifier FULL_SUPPRESSED = HollowStar.id("hud/infection_full_suppressed");

    /** Every picture shows more than the one before: thin veins, thick veins, flesh, eyes. The value is where it starts and where it is complete. */
    private static final float[][] LAYERS = {{8, 25}, {30, 50}, {55, 75}, {78, 92}};
    private static final Identifier[] TEXTURES = new Identifier[LAYERS.length];

    /** There is one post effect for every strength, see tools/screen. */
    public static final int STRONGEST = 14;
    private static final Identifier[] BLUR = new Identifier[STRONGEST];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = HollowStar.id("textures/misc/infection_veins_" + (i + 1) + ".png");
        }
        for (int i = 0; i < STRONGEST; i++) {
            BLUR[i] = HollowStar.id("sick_sight_" + (i + 1));
        }
    }

    private SickSight() {
    }

    static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, VEINS, SickSight::veins);
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, ROW, (graphics, delta) -> row(graphics, HudStatusBarHeightRegistry.getHeight(ROW)));
        HudStatusBarHeightRegistry.addRight(ROW, player -> PlayerInfection.get(player) > 0 ? 10 : 0);
        // Status bars are not drawn in creative mode, but whoever tries the mod there wants to see it too.
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, ROW_CREATIVE, (graphics, delta) -> {
            if (!Minecraft.getInstance().gameMode.canHurtPlayer()) {
                row(graphics, 33);
            }
        });
    }

    private static @Nullable LocalPlayer player() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null || player.isSpectator() ? null : player;
    }

    /** Medicine clears the sight as well. */
    private static float felt(Player player) {
        float infection = PlayerInfection.get(player);
        return player.hasEffect(ModEffects.SUPPRESSED) ? infection * 0.6F : infection;
    }

    // ------------------------------------------------------------ blur

    /** The post effect for this frame, or null for clear sight. */
    public static @Nullable Identifier blur(float partialTick) {
        LocalPlayer player = player();
        if (player == null || !player.isAlive()) {
            return null;
        }
        int strength = blurStrength(felt(player), player.tickCount + partialTick, Minecraft.getInstance().options.screenEffectScale().get().floatValue());
        return strength == 0 ? null : BLUR[strength - 1];
    }

    /** It comes in waves from 25 percent on. From the middle on the sight never clears completely. */
    static int blurStrength(float infection, float time, float scale) {
        if (infection < 25) {
            return 0;
        }
        float sickness = (infection - 25) / 75;
        float period = Mth.lerp(sickness, 280, 120);
        float wave = Math.max(0, Mth.sin(time / period * Mth.TWO_PI) * 1.3F - 0.3F);
        float strength = 7 * Math.max(0, sickness - 0.2F) + (4 + 5 * sickness) * wave * wave;
        return Mth.clamp(Math.round(strength * scale), 0, STRONGEST);
    }

    // ------------------------------------------------------------ edges of the screen

    private static void veins(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        LocalPlayer player = player();
        if (player == null) {
            return;
        }
        float infection = felt(player);
        float time = player.tickCount + delta.getGameTimeDeltaPartialTick(false);
        float beat = Mth.frac(time / (infection > 90 ? 16 : infection > 75 ? 26 : 40)); // the same rhythm as the heart, see PlayerInfection
        float throb = infection < 50 ? 0 : (float) Math.exp(-beat * 5) * 0.25F;
        for (int i = 0; i < LAYERS.length; i++) {
            float shown = Mth.clamp((infection - LAYERS[i][0]) / (LAYERS[i][1] - LAYERS[i][0]), 0, 1);
            if (shown > 0) {
                int w = graphics.guiWidth();
                int h = graphics.guiHeight();
                graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[i], 0, 0, 0, 0, w, h, w, h, ARGB.white(Mth.clamp(shown * 0.8F + shown * throb, 0, 1)));
            }
        }
    }

    // ------------------------------------------------------------ the row of cells

    private static void row(GuiGraphicsExtractor graphics, int height) {
        LocalPlayer player = player();
        float infection = player == null ? 0 : PlayerInfection.get(player);
        if (infection <= 0) {
            return;
        }
        boolean suppressed = player.hasEffect(ModEffects.SUPPRESSED);
        int halves = Mth.ceil(infection / 5);
        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - height;
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            int y = top;
            if (infection >= 75 && !suppressed) {
                y += Math.floorMod(player.tickCount * 7 + i * 13, 11) == 0 ? -1 : 0; // the cells twitch
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, x, y, 9, 9);
            if (i * 2 + 1 < halves) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, suppressed ? FULL_SUPPRESSED : FULL, x, y, 9, 9);
            } else if (i * 2 + 1 == halves) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, suppressed ? HALF_SUPPRESSED : HALF, x, y, 9, 9);
            }
        }
    }
}
