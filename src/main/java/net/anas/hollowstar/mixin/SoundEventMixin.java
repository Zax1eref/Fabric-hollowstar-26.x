package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.ModSounds;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEvent.class)
abstract class SoundEventMixin {
    @ModifyReturnValue(method = "getRange", at = @At("RETURN"))
    private float hollowstar$carry(float usual, float volume) {
        return ModSounds.range((SoundEvent) (Object) this, volume, usual);
    }
}
