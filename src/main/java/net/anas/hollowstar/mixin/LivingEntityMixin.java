package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ParasiteLoot;
import net.anas.hollowstar.moves.Moves;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    /** Nothing moves inside a cocoon, and whoever is being taken over has no power over its body any more. */
    @Inject(method = "isImmobile", at = @At("RETURN"), cancellable = true)
    private void hollowstar$cocoon(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Infection.isHelpless((LivingEntity) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float hollowstar$softCocoon(float damage) {
        return Infection.isCocoon((LivingEntity) (Object) this) ? damage * Infection.COCOON_DAMAGE : damage;
    }

    /** Parasites never pick each other as targets, whatever their hosts used to fight. */
    @Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
    private void hollowstar$kin(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if ((Infection.isParasite(target) || target.hasEffect(ModEffects.KIN)) && Infection.isParasite((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    /** Its hurts and its death have a voice too, even if its host was silent. */
    @ModifyExpressionValue(method = {"playHurtSound", "handleDamageEvent"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)Lnet/minecraft/sounds/SoundEvent;"))
    private @Nullable SoundEvent hollowstar$hurt(@Nullable SoundEvent sound) {
        return (Object) this instanceof Mob mob && Infection.isParasite(mob) ? ModSounds.voice(mob.getType()).hurt() : sound;
    }

    @ModifyExpressionValue(method = {"hurtServer", "handleEntityEvent"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeathSound()Lnet/minecraft/sounds/SoundEvent;"))
    private @Nullable SoundEvent hollowstar$death(@Nullable SoundEvent sound) {
        return (Object) this instanceof Mob mob && Infection.isParasite(mob) ? ModSounds.voice(mob.getType()).death() : sound;
    }

    /** The voice of a host sinks while something else learns to use it. */
    @ModifyReturnValue(method = "getVoicePitch", at = @At("RETURN"))
    private float hollowstar$sink(float pitch) {
        LivingEntity self = (LivingEntity) (Object) this;
        return self instanceof Mob && Infection.isTurning(self) ? pitch * (1 - 0.45F * Infection.turned(self) / Infection.TURNING_TICKS) : pitch;
    }

    @Inject(method = "makeSound", at = @At("HEAD"), cancellable = true)
    private void hollowstar$depth(@Nullable SoundEvent sound, CallbackInfo ci) {
        if (sound != null && (Object) this instanceof Mob mob && Infection.isParasite(mob)) {
            mob.playSound(sound, mob instanceof Apex apex ? apex.getSoundVolume() : 1.2F, ModSounds.depth(mob, mob.getRandom()));
            ci.cancel();
        }
    }

    /** A horse that eats or rears does not think, and a taken one would stand there in the middle of its attack. */
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isImmobile()Z"))
    private boolean hollowstar$awake(boolean immobile) {
        if (Infection.isHelpless((LivingEntity) (Object) this)) {
            return true; // horses, llamas and foxes have an isImmobile of their own
        }
        return immobile && !((Object) this instanceof Mob mob && mob.isAlive() && Infection.isParasite(mob) && (mob instanceof AbstractHorse || Moves.isBusy(mob)));
    }

    /** Whoever is caught hangs in front of its mouth, below its claws or inside it, and not on its back. */
    @Inject(method = "getPassengerRidingPosition", at = @At("HEAD"), cancellable = true)
    private void hollowstar$held(Entity passenger, CallbackInfoReturnable<Vec3> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (Moves.isHeld(passenger)) {
            cir.setReturnValue(Moves.holds(self, passenger));
        }
    }

    // ------------------------------------------------------------ what is left of them

    @Inject(method = "dropCustomDeathLoot", at = @At("HEAD"))
    private void hollowstar$loot(ServerLevel level, DamageSource cause, boolean byPlayer, CallbackInfo ci) {
        ParasiteLoot.drop(level, (LivingEntity) (Object) this, cause, byPlayer);
    }

    @ModifyVariable(method = "dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;ZLnet/minecraft/resources/ResourceKey;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> hollowstar$spoil(Consumer<ItemStack> drops) {
        LivingEntity self = (LivingEntity) (Object) this;
        return Infection.isParasite(self) || Infection.isTurning(self) ? item -> drops.accept(ParasiteLoot.spoil(self, item)) : drops;
    }

    @ModifyReturnValue(method = "getExperienceReward", at = @At("RETURN"))
    private int hollowstar$experience(int usual) {
        return ParasiteLoot.experience((LivingEntity) (Object) this, usual);
    }
}
