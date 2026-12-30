package net.anas.hollowstar.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Slimes and other cubes hop where their move control points, and that class is not public. */
@Mixin(targets = "net.minecraft.world.entity.monster.cubemob.AbstractCubeMob$CubeMobMoveControl")
public interface CubeMoveControlAccessor {
    @Invoker("setDirection")
    void hollowstar$face(float yRot, boolean hurry);

    @Invoker("setWantedMovement")
    void hollowstar$hop(double speed);
}
