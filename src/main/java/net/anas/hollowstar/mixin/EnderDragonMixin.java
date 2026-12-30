package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnderDragon.class)
abstract class EnderDragonMixin {
    /** The whole island hears a dragon die, and a taken one does not die with the voice of a dragon. */
    @WrapOperation(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;globalLevelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void hollowstar$lastBreath(ServerLevel level, int event, BlockPos pos, int data, Operation<Void> original) {
        EnderDragon self = (EnderDragon) (Object) this;
        if (Infection.isParasite(self)) {
            level.playSound(null, self.getX(), self.getY(), self.getZ(), ModSounds.voice(self.getType()).death(), self.getSoundSource(), 12, ModSounds.depth(self, self.getRandom()));
        } else {
            original.call(level, event, pos, data);
        }
    }

    /** It dives at people now, also at home. Chests are spared, as by all others, and so is the ground below its belly. */
    @ModifyExpressionValue(method = "checkWalls", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 1))
    private boolean hollowstar$spares(boolean immune, @Local BlockState state, @Local(ordinal = 0) BlockPos pos) {
        EnderDragon self = (EnderDragon) (Object) this;
        return immune || Infection.isParasite(self) && (state.hasBlockEntity() || pos.getY() < self.getBlockY());
    }
}
