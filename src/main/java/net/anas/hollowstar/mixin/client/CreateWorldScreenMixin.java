package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** How much time the world has is chosen right below how hard its monsters hit. */
@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
abstract class CreateWorldScreenMixin {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/CycleButton;onOffBuilder(Z)Lnet/minecraft/client/gui/components/CycleButton$Builder;"))
    private void hollowstar$pace(CreateWorldScreen screen, CallbackInfo ci, @Local GridLayout.RowHelper rows) {
        CycleButton<Pace> button = rows.addChild(CycleButton.builder(Pace::title, screen.getUiState().getGameRules().get(Outbreak.PACE))
                .withValues(Pace.values())
                .withTooltip(pace -> Tooltip.create(pace.about()))
                .create(0, 0, 210, 20, Component.translatable(Outbreak.PACE.getDescriptionId()), (b, pace) -> screen.getUiState().getGameRules().set(Outbreak.PACE, pace, null)));
        screen.getUiState().addListener(state -> button.setValue(state.getGameRules().get(Outbreak.PACE))); // it can also be changed among the game rules
    }
}
