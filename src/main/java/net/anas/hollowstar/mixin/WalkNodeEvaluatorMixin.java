package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WalkNodeEvaluator.class)
abstract class WalkNodeEvaluatorMixin {
    /** Villagers know what infected ground does to them. They walk around it as they do around a cactus, and only across it if there is no other way. */
    @ModifyReturnValue(method = "getPathTypeOfMob", at = @At("RETURN"))
    private PathType hollowstar$aroundTheInfection(PathType type, PathfindingContext context, int x, int y, int z, Mob mob) {
        return type == PathType.WALKABLE && mob instanceof AbstractVillager && mob.level() instanceof ServerLevel level && !Infection.isParasite(mob)
                && Taint.stage(level, new BlockPos(x, y - 1, z)) > 0 ? PathType.DAMAGING_IN_NEIGHBOR : type;
    }
}
