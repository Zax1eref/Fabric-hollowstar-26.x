package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.MoveBook;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Some mobs make their sounds only on this side: the crackle of a blaze, the wind of a breeze, the heart of a warden. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @ModifyVariable(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V", at = @At("HEAD"), argsOnly = true)
    private SoundEvent hollowstar$voice(SoundEvent sound, @Local(argsOnly = true) Entity from) {
        return from instanceof Mob mob && Infection.isParasite(mob) ? ModSounds.warp(mob, sound) : sound;
    }

    @ModifyVariable(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V", at = @At("HEAD"), argsOnly = true)
    private SoundEvent hollowstar$voiceAt(SoundEvent sound, @Local(argsOnly = true, ordinal = 0) double x, @Local(argsOnly = true, ordinal = 1) double y, @Local(argsOnly = true, ordinal = 2) double z) {
        String[] path = sound.location().getPath().split("\\.");
        if (path.length < 3 || !path[0].equals("entity")) {
            return sound;
        }
        // nobody says who made it, but the sound has the name of its mob
        Level level = (Level) (Object) this;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, AABB.ofSize(new Vec3(x, y, z), 3, 3, 3), Infection::isParasite)) {
            if (path[1].equals(MoveBook.name(mob.getType()))) {
                return ModSounds.warp(mob, sound);
            }
        }
        return sound;
    }
}
