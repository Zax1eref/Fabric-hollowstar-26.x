package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IronGolem.class)
abstract class IronGolemMixin extends AbstractGolem {
    private IronGolemMixin(EntityType<? extends AbstractGolem> type, Level level) {
        super(type, level);
    }

    /** It only knows monsters, and a taken cow or villager is none for the game. */
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void hollowstar$guard(CallbackInfo ci) {
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false, (other, level) -> Infection.isParasite(other)));
    }

    /** It never touches a creeper, but this is none any more. */
    @ModifyExpressionValue(method = "canAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z", ordinal = 1))
    private boolean hollowstar$creeper(boolean creeper, LivingEntity target) {
        return creeper && !Infection.isParasite(target);
    }
}
