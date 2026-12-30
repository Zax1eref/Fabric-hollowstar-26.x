package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MagmaCube.class)
abstract class MagmaCubeMixin {
    /** It rests four times as long as a slime between two hops, so nobody was ever caught by one. */
    @ModifyReturnValue(method = "getJumpDelay", at = @At("RETURN"))
    private int hollowstar$hop(int delay) {
        return Infection.isParasite((MagmaCube) (Object) this) ? delay / 4 : delay;
    }
}
