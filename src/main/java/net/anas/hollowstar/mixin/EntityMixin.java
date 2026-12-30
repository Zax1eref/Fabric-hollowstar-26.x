package net.anas.hollowstar.mixin;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin {
    /** Nothing that has been taken still sounds like itself. */
    @ModifyVariable(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), argsOnly = true)
    private SoundEvent hollowstar$voice(SoundEvent sound) {
        return (Object) this instanceof Mob mob && Infection.isParasite(mob) ? ModSounds.warp(mob, sound) : sound;
    }

    /** "Infected Sheep" in death messages and elsewhere. */
    @Inject(method = "getTypeName", at = @At("RETURN"), cancellable = true)
    private void hollowstar$infectedName(CallbackInfoReturnable<Component> cir) {
        Entity self = (Entity) (Object) this;
        if (self.hasAttached(ModAttachments.STAGE) && !(self instanceof RisenPlayer)) {
            cir.setReturnValue(Component.translatable("entity.hollowstar.infected", cir.getReturnValue()));
        }
    }
}
