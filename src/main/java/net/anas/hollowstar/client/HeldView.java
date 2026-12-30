package net.anas.hollowstar.client;

import net.anas.hollowstar.moves.Moves;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** In the jaws of something you see nothing but its throat, so the camera steps back until you are free. */
final class HeldView {
    private static boolean changed;

    private HeldView() {
    }

    static void tick(Minecraft mc) {
        boolean held = mc.player != null && Moves.isHeld(mc.player);
        if (held && !changed && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            changed = true;
        } else if (!held && changed) {
            if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            changed = false;
        }
    }
}
