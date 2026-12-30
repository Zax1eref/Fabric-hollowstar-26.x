package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.client.JournalScreen;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In the journal, what was never seen is only a shadow with something in it that looks back. */
@Mixin(PictureInPictureRenderer.class)
abstract class PictureInPictureRendererMixin {
    @ModifyExpressionValue(method = "blitTexture", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int hollowstar$shadow(int color, @Local(argsOnly = true) PictureInPictureRenderState state) {
        return state instanceof GuiEntityRenderState picture && Boolean.TRUE.equals(picture.renderState().getData(JournalScreen.SHADOW)) ? 0xFF26181C : color;
    }
}
