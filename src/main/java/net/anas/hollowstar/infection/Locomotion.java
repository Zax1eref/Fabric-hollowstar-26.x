package net.anas.hollowstar.infection;

import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.mixin.CubeMoveControlAccessor;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Gets any mob to its prey, whether it walks, flies, swims or hops. */
public final class Locomotion {
    private static final double CLOSE = 2;
    /** What flies keeps this far above the ground until it is there. */
    private static final double HIGH = 12;
    private static final int STAGE_LENGTH = 14;

    private Locomotion() {
    }

    public static boolean flies(Mob mob) {
        return mob instanceof Apex apex ? apex.kind().flies() : mob.getNavigation() instanceof FlyingPathNavigation || drifts(mob) && !(mob instanceof Squid) || mob.isNoGravity();
    }

    public static boolean swims(Mob mob) {
        return mob instanceof Apex apex ? apex.kind() == ApexKind.WATER : mob instanceof Squid || mob instanceof WaterAnimal || mob.getNavigation() instanceof WaterBoundPathNavigation;
    }

    /** At home in water or on lava, so it does not have to keep its head above it. */
    static boolean dives(Mob mob) {
        return swims(mob) || mob.is(EntityTypeTags.AQUATIC) || mob.canStandOnFluid(Fluids.LAVA.defaultFluidState());
    }

    /** Steers by its own speed instead of following paths. */
    private static boolean drifts(Mob mob) {
        return mob instanceof Squid || mob instanceof Ghast || mob instanceof HappyGhast || mob instanceof Phantom || mob instanceof Vex || mob instanceof AmbientCreature;
    }

    /** To be called every tick during a hunt. */
    public static void approach(Mob mob, Entity goal, double speed) {
        if (drifts(mob)) {
            Vec3 way = goal.getBoundingBox().getCenter().subtract(mob.getBoundingBox().getCenter());
            if (!(mob instanceof Squid) || mob.isInWater()) {
                drift(mob, way, 0.09 * speed);
            }
            face(mob, way);
        } else if (mob.getMoveControl() instanceof CubeMoveControlAccessor cube) {
            cube.hollowstar$face(yaw(goal.position().subtract(mob.position())), true);
            cube.hollowstar$hop(speed);
        } else if (mob instanceof PathfinderMob) {
            if (mob.tickCount % 8 == 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(goal, speed);
            }
            if (mob.getNavigation().isDone() && mob.distanceToSqr(goal) < Mth.square(CLOSE + mob.getBbWidth())) { // paths end up to a block away
                mob.getMoveControl().setWantedPosition(goal.getX(), goal.getY(), goal.getZ(), speed);
            }
        } else if (mob.onGround() && mob.tickCount % 14 == 0) {
            Vec3 way = goal.position().subtract(mob.position());
            Vec3 leap = new Vec3(way.x, 0, way.z).normalize().scale(0.45 * speed);
            mob.setDeltaMovement(leap.x, 0.42, leap.z);
            mob.needsSync = true;
            face(mob, way);
        }
    }

    /** To be called every tick on a long way. Finds it piece by piece, because a path does not reach that far. */
    public static void travel(Mob mob, Vec3 goal, double speed) {
        Vec3 way = goal.subtract(mob.position());
        if (drifts(mob)) {
            if (!(mob instanceof Squid) || mob.isInWater()) {
                Vec3 up = way.horizontalDistance() > HIGH * 2 ? new Vec3(way.x, way.y + HIGH, way.z) : way;
                drift(mob, up, 0.08 * speed);
            }
            face(mob, way);
        } else if (mob.getMoveControl() instanceof CubeMoveControlAccessor cube) {
            cube.hollowstar$face(yaw(way), true);
            cube.hollowstar$hop(speed);
        } else if (mob instanceof PathfinderMob walker) {
            if (mob.tickCount % 40 == 0 || mob.getNavigation().isDone() && mob.tickCount % 5 == 0) {
                Vec3 next = way.horizontalDistance() < STAGE_LENGTH ? goal : DefaultRandomPos.getPosTowards(walker, STAGE_LENGTH, 7, goal, Mth.PI / 5);
                if (next == null) {
                    next = DefaultRandomPos.getPosTowards(walker, STAGE_LENGTH, 7, goal, Mth.HALF_PI); // around the lake
                }
                if (next != null) {
                    mob.getNavigation().moveTo(next.x, next.y, next.z, speed);
                }
            }
        } else if (mob.onGround() && mob.tickCount % 14 == 0) {
            Vec3 leap = new Vec3(way.x, 0, way.z).normalize().scale(0.45 * speed);
            mob.setDeltaMovement(leap.x, 0.42, leap.z);
            mob.needsSync = true;
            face(mob, way);
        }
    }

    private static void drift(Mob mob, Vec3 way, double push) {
        if (mob.getMoveControl().hasWanted()) { // or it is still drawn to where it was going before
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
        }
        mob.setDeltaMovement(mob.getDeltaMovement().scale(0.7).add(way.normalize().scale(push)));
    }

    private static void face(Mob mob, Vec3 way) {
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw(way), 30));
        mob.setYHeadRot(mob.getYRot());
        mob.yBodyRot = mob.getYRot();
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }
}
