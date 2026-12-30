package net.anas.hollowstar.mixin;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Enderman.class)
abstract class EndermanMixin {
    /** The sound it leaves behind where it stood does not come from itself, so {@link EntityMixin} never sees it. */
    @ModifyArg(method = "teleport(DDD)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"), index = 4)
    private SoundEvent hollowstar$voice(SoundEvent sound) {
        Enderman self = (Enderman) (Object) this;
        return Infection.isParasite(self) ? ModSounds.warp(self, sound) : sound;
    }
}
