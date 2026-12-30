package net.anas.hollowstar.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/** SHOWCASE=view: only stands in a new world for a few seconds, to compare the window on the screen with the picture that is saved. */
public class ViewTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!"view".equals(System.getenv("SHOWCASE"))) {
            return;
        }
        NormalView.apply(context);
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> ui.setSeed("hollow star")).create()) {
            world.getConnection().waitForChunksRender();
            context.waitTicks(60);
            context.takeScreenshot(TestScreenshotOptions.of("view").disableCounterPrefix());
            System.out.println("[view] " + context.computeOnClient(mc -> "fov option " + mc.options.fov().get() + ", window " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight()
                    + ", gui scale " + mc.getWindow().getGuiScale() + ", real fov " + mc.gameRenderer.mainCamera().getFov()));
            context.waitTicks(100);
        }
    }
}
