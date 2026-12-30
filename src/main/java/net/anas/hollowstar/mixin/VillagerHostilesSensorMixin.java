package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VillagerHostilesSensor.class)
abstract class VillagerHostilesSensorMixin {
    /** The game keeps a list of what villagers are afraid of, and nothing taken is on it. */
    @ModifyReturnValue(method = "isMatchingEntity", at = @At("RETURN"))
    private boolean hollowstar$dread(boolean hostile, ServerLevel level, LivingEntity villager, LivingEntity other) {
        return hostile || Infection.isParasite(other) && villager.distanceToSqr(other) <= Infection.DREADED * Infection.DREADED;
    }
}
