package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.moves.Moves;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
    /** Nobody climbs out of a mouth with one press of a key. */
    @ModifyReturnValue(method = "wantsToStopRiding", at = @At("RETURN"))
    private boolean hollowstar$held(boolean wants) {
        return wants && !Moves.isHeld((Player) (Object) this);
    }
}
