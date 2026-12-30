package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Vex.class)
abstract class VexMixin {
    /** What an evoker has called lives for a minute or two. What lives in it now does not care. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/monster/Vex;hasLimitedLife:Z"))
    private boolean hollowstar$lives(boolean limited) {
        return limited && !Infection.isParasite((Vex) (Object) this);
    }

    /** It flies about this place when it has nothing to do. Nothing holds it, so without the ground below it would be lost in the sky or under the world. */
    @ModifyReturnValue(method = "getBoundOrigin", at = @At("RETURN"))
    private @Nullable BlockPos hollowstar$home(@Nullable BlockPos origin) {
        Vex self = (Vex) (Object) this;
        if (!Infection.isParasite(self)) {
            return origin;
        }
        Level level = self.level();
        BlockPos home = self.blockPosition();
        if (!level.isEmptyBlock(home)) {
            return home.above(5);
        }
        for (int i = 0; i < 8 && level.isEmptyBlock(home.below()) && home.getY() > level.getMinY(); i++) {
            home = home.below();
        }
        return home.above(3);
    }
}
