package net.anas.hollowstar.infection;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Set;

/** Where a taken ender dragon flies. A healthy one circles over the middle of its world, wherever its prey is. */
final class TakenDragon {
    /** What a healthy one does while it is not after anybody. */
    private static final Set<EnderDragonPhase<?>> IDLE = Set.of(EnderDragonPhase.HOLDING_PATTERN, EnderDragonPhase.HOVERING, EnderDragonPhase.STRAFE_PLAYER, EnderDragonPhase.LANDING_APPROACH);
    /** How far away it finds animals and monsters. Players it finds everywhere. */
    private static final double SIGHT = 96;
    /** It dives from this height, and circles this far away from its prey. */
    private static final double HEIGHT = 24, CIRCLE = 34;
    /** From here on it cannot change its way any more, so that whoever steps aside gets away. */
    private static final double COMMITTED = 20;
    /** Its head is this far ahead of it. */
    private static final double NECK = 7;
    /** It spits about once in this many ticks of a dive. */
    private static final int SPITS = 35;
    /** No flight takes longer. */
    private static final int PATIENCE = 200;

    private TakenDragon() {
    }

    static void hunt(ServerLevel level, EnderDragon dragon) {
        EnderDragonPhaseManager mind = dragon.getPhaseManager();
        EnderDragonPhase<?> phase = mind.getCurrentPhase().getPhase();
        boolean free = IDLE.contains(phase);
        if (dragon.isNoAi() || !free && phase != EnderDragonPhase.CHARGING_PLAYER) { // it sits or dies
            return;
        }
        LivingEntity prey = dragon.getTarget();
        if (prey != null && !Infection.isPrey(dragon, prey)) {
            prey = null;
        }
        if (free || prey == null && dragon.tickCount % 20 == 0) {
            prey = search(level, dragon);
            free |= prey != null;
        }
        dragon.setTarget(prey); // this is also what lets it use its special move
        Vec3 at = dragon.position();
        Vec3 aim = prey == null ? null : prey.position().add(0, 1, 0); // its belly stays above the ground
        Vec3 goal = mind.getCurrentPhase().getFlyTargetLocation();
        if (free || goal == null || dragon.tickCount % PATIENCE == 0) {
            goal = aim == null ? roam(level, dragon) : at.y < aim.y + HEIGHT / 3 || at.subtract(aim).horizontalDistance() < COMMITTED ? circle(at, aim) : aim;
        } else if (aim != null && goal.distanceTo(aim) < CIRCLE / 2 && at.distanceTo(aim) > COMMITTED) { // it dives
            goal = aim;
            if (dragon.getRandom().nextInt(SPITS) == 0 && dragon.getDeltaMovement().normalize().dot(aim.subtract(at).normalize()) > 0.8) {
                spit(level, dragon, prey);
            }
        }
        mind.setPhase(EnderDragonPhase.CHARGING_PLAYER);
        mind.getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(goal);
        climb(dragon, goal);
    }

    /** Looks for somebody. */
    private static Vec3 roam(ServerLevel level, EnderDragon dragon) {
        double y = level.dimensionType().hasCeiling() ? dragon.getY()
                : Math.max(dragon.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, dragon.getBlockX(), dragon.getBlockZ()) + HEIGHT);
        return new Vec3(0, 0, CIRCLE).yRot(dragon.getRandom().nextFloat() * (float) (Math.PI * 2)).add(dragon.getX(), y, dragon.getZ());
    }

    /** Up again and round its prey. */
    private static Vec3 circle(Vec3 at, Vec3 aim) {
        return new Vec3(at.x - aim.x, 0, at.z - aim.z).normalize().yRot(1).scale(CIRCLE).add(aim).add(0, HEIGHT, 0);
    }

    /** By itself it sinks and rises so slowly that it passes high above whatever it dives at. */
    private static void climb(EnderDragon dragon, Vec3 goal) {
        Vec3 speed = dragon.getDeltaMovement();
        double ticks = Math.max(1, (goal.subtract(dragon.position()).horizontalDistance() - NECK) / Math.max(0.3, speed.horizontalDistance()));
        double wanted = Math.clamp((goal.y - dragon.getY()) / ticks, -1, 0.7);
        dragon.setDeltaMovement(speed.x, speed.y + (wanted - speed.y) * 0.3, speed.z);
    }

    private static void spit(ServerLevel level, EnderDragon dragon, LivingEntity prey) {
        Vec3 mouth = dragon.head.position().add(0, 0.5, 0);
        DragonFireball ball = new DragonFireball(level, dragon, prey.getBoundingBox().getCenter().subtract(mouth).normalize());
        ball.setPos(mouth);
        level.addFreshEntity(ball);
        level.levelEvent(null, 1017, dragon.blockPosition(), 0); // the sound of it
    }

    /** People first. */
    private static @Nullable LivingEntity search(ServerLevel level, EnderDragon dragon) {
        Comparator<LivingEntity> nearest = Comparator.comparingDouble(dragon::distanceToSqr);
        return level.players().stream().filter(player -> Infection.isPrey(dragon, player)).map(LivingEntity.class::cast).min(nearest)
                .or(() -> level.getEntitiesOfClass(LivingEntity.class, dragon.getBoundingBox().inflate(SIGHT), other -> Infection.isPrey(dragon, other)).stream().min(nearest))
                .orElse(null);
    }
}
