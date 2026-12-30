package net.anas.hollowstar.client;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.brood.Brood;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** What somebody sees who has a face hugger on: the inside of a skin that is not theirs, and the world through its eyes. */
public final class SecondFace {
    private static final Identifier FACE = HollowStar.id("second_face");
    private static final Identifier PICTURE = HollowStar.id("textures/misc/second_face.png");
    /** What comes over the forehead first. Out of sight once it sits. */
    private static final Identifier EDGE = HollowStar.id("textures/misc/second_face_edge.png");
    /** Ticks until it has slid over the eyes. */
    private static final float SLIDES = 6;

    private static float shown;
    private static int last;

    private SecondFace() {
    }

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, FACE, SecondFace::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            shown = 0;
            return;
        }
        if (player.tickCount != last) {
            int ticks = Mth.clamp(player.tickCount - last, 0, 5);
            last = player.tickCount;
            shown = Mth.approach(shown, Brood.on(player) != null ? 1 : 0, ticks / SLIDES);
        }
        if (shown <= 0 || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float time = player.tickCount + delta.getGameTimeDeltaPartialTick(false);
        float breath = 0.5F + 0.5F * Mth.sin(time * 0.11F); // slow and heavy
        float in = ParasiteRenderState.smooth(shown);
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        graphics.pose().pushMatrix();
        graphics.pose().translate(w / 2F, h / 2F + (1 - in) * h * 1.3F + 3 * breath);
        graphics.pose().scale(1.07F + 0.035F * breath);
        graphics.pose().rotate(0.012F * Mth.sin(time * 0.047F));
        graphics.pose().translate(-w / 2F, -h / 2F);
        graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, 0, 0, 0, 0, w, h, w, h);
        if (in < 1) {
            int high = Mth.ceil(h * 54 / 270F);
            graphics.blit(RenderPipelines.GUI_TEXTURED, EDGE, 0, -high, 0, 0, w, high, w, high);
        }
        graphics.pose().popMatrix();
    }
}
