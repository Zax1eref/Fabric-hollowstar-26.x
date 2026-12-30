package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.infection.Infection;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.BeeSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.bee.Bee;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The friendly hum ends when the bee is no longer a bee. */
@Mixin(BeeSoundInstance.class)
abstract class BeeSoundInstanceMixin extends AbstractTickableSoundInstance {
    @Shadow
    @Final
    protected Bee bee;

    private BeeSoundInstanceMixin(SoundEvent sound, SoundSource source, RandomSource random) {
        super(sound, source, random);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void hollowstar$silence(CallbackInfo ci) {
        if (Infection.isParasite(this.bee)) {
            this.stop();
            ci.cancel();
        }
    }
}
