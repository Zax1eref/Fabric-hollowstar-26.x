package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumSet;
import java.util.Set;

@Mixin(Mob.class)
abstract class MobMixin {
    /** How something comes into the world by itself, without anybody who made or called it. */
    @Unique
    private static final Set<EntitySpawnReason> WILD = EnumSet.of(EntitySpawnReason.NATURAL, EntitySpawnReason.SPAWNER, EntitySpawnReason.JOCKEY, EntitySpawnReason.PATROL, EntitySpawnReason.REINFORCEMENT);

    /** A mob in the middle of a special move does not think about anything else. */
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void hollowstar$perform(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (!Infection.isBoss(self) && Moves.perform(self)) {
            ci.cancel();
        }
    }

    /** Or a taken villager would be a blur. In water they are slow enough. */
    @ModifyVariable(method = "setSpeed", at = @At("HEAD"), argsOnly = true)
    private float hollowstar$slow(float speed) {
        Mob self = (Mob) (Object) this;
        if (!Infection.isParasite(self) || self.isInWater()) {
            return speed;
        }
        MoveControl<?> control = self.getMoveControl();
        boolean own = control.getClass() != MoveControl.class && !(control instanceof FlyingMoveControl) && !Locomotion.swims(self); // turtles and frogs, see MoveControlMixin for all others
        return Math.min(own ? Infection.hurry(self, speed) : speed, Infection.fastest(self));
    }

    /** Even a mob that never made a sound has something to say now. */
    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;playAmbientSound()V"))
    private void hollowstar$murmur(Mob self, Operation<Void> original) {
        if (!Infection.isParasite(self)) {
            original.call(self);
        } else if (!self.level().isClientSide() && !Infection.isCocoon(self) && !Moves.isBusy(self)) {
            self.playSound(ModSounds.voice(self.getType()).idle(), self instanceof Apex apex ? apex.getSoundVolume() : 1, ModSounds.depth(self, self.getRandom()));
        }
    }

    @Inject(method = "doHurtTarget", at = @At("RETURN"))
    private void hollowstar$bite(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        if (cir.getReturnValueZ() && Infection.isParasite(self)) {
            self.playSound(ModSounds.BITE, 1, ModSounds.depth(self, self.getRandom()));
        }
    }

    /** The longer the world is ill, the more of what is born is ill too. Once the infection has broken out, nothing healthy is born on ground that is taken. */
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void hollowstar$born(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
        boolean generated = reason == EntitySpawnReason.CHUNK_GENERATION;
        if (!generated && !WILD.contains(reason) || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Mob self = (Mob) (Object) this;
        Phase phase = Outbreak.phase(level.getLevel());
        boolean rotten = !generated && phase.reached(Phase.OUTBREAK) && Taint.stage(level.getLevel(), self.blockPosition().below()) > 0; // new land is clean
        if (rotten || (generated || reason == EntitySpawnReason.NATURAL) && level.getRandom().nextFloat() < phase.born && Hunts.reaches(level.getLevel(), phase)) {
            Infection.born(self);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hollowstar$stage(ValueInput input, CallbackInfo ci) {
        Infection.read((Mob) (Object) this, input);
    }

    /** From the fourth phase on the sun does not hurt them any more, and near the end there is no sun that could hurt anybody. */
    @ModifyReturnValue(method = "isSunBurnTick", at = @At("RETURN"))
    private boolean hollowstar$pale(boolean burns) {
        if (!burns) {
            return false;
        }
        Phase phase = Outbreak.phase(((Mob) (Object) this).level());
        return !phase.reached(Phase.CATACLYSM) && !(phase.reached(Phase.PACKS) && Infection.isParasite((Mob) (Object) this));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void hollowstar$infection(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        Infection.tick(self);
    }
}
