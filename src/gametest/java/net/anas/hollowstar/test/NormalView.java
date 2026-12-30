package net.anas.hollowstar.test;

import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** The view of somebody who plays: never zoomed in, and with the same settings as The Boss's own game. Every test starts with this. */
final class NormalView {
    static final int FOV = 75;
    private static final int GUI_SCALE = 2;

    private NormalView() {
    }

    /** The timings of all tests but one are those of a hard world. */
    static boolean hard = true;

    static {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> { // nobody here waits for days
            if (hard) {
                server.overworld().getGameRules().set(Outbreak.PACE, Pace.HARD, server);
            }
        });
    }

    static void apply(ClientGameTestContext context) {
        context.getInput().resizeWindow(1600, 900);
        context.runOnClient(mc -> {
            mc.options.fov().set(FOV);
            mc.options.guiScale().set(GUI_SCALE);
            // The test API resizes the picture but not the surface of the window. Without this the window
            // only shows the lower left corner of the picture, blown up to the size of the whole window.
            mc.invalidateSurfaceConfiguration();
        });
        context.waitTicks(2);
    }
}
