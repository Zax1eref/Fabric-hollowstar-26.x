package net.anas.hollowstar.moves;

import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.mind.HiveMind;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/** Decides when a parasite uses its special move. From stage 2 on every mob has one. */
public final class Moves {
    public static final int FIRST_STAGE = 2;
    private static final double[] REST = {1, 0.85, 0.7};
    /** A mob in reach waits this many ticks on average, so that a group does not strike at once. */
    private static final int PATIENCE = 14;
    /** Off the ground, after a step back. */
    private static final int HURRY = 5;
    /** How seldom one that is too close jumps back first. */
    private static final int STEPS_BACK = 35;
    private static final double PROVOKED = 24;

    private Moves() {
    }

    public static Move of(Mob mob) {
        return mob instanceof HiveMind mind ? MindBook.of(mind) : mob instanceof Apex apex ? ApexBook.of(apex) : mob instanceof Brood brood ? BroodBook.of(brood) : MoveBook.of(mob.getType());
    }

    public static ParticleOptions gore() {
        return Infection.crumbs();
    }

    /** What the mob is doing right now, for everybody to see. */
    public static @Nullable Performance performance(Entity entity) {
        return entity.getAttached(ModAttachments.PERFORMANCE);
    }

    /** It has fallen apart or sunk into the ground. */
    public static boolean isGone(Entity entity) {
        Performance performance = performance(entity);
        return performance != null && performance.isGone(entity.level().getGameTime());
    }

    /** Stuck in the jaws of something and not able to climb out just like that. */
    public static boolean isHeld(Entity rider) {
        Performance performance = rider.getVehicle() == null || !rider.getVehicle().isAlive() ? null : performance(rider.getVehicle());
        return performance != null && performance.held() && performance.victim() == rider.getId();
    }

    /** Where the one it has caught is held. */
    public static Vec3 holds(LivingEntity mob, Entity prey) {
        Performance performance = performance(mob);
        Stance stance = performance == null ? Stance.GULP : performance.stance();
        if (mob instanceof Brood brood && brood.kind() == BroodKind.RIBTRAP) { // both halves are round it
            return mob.position().add(prey.getVehicleAttachmentPoint(mob)).add(0, 0.2, 0);
        }
        Vec3 at = switch (stance) {
            case DIVE -> mob.position().add(0, -prey.getBbHeight() * 0.9, 0);
            case LEAP -> mob.position().add(0, Math.max(0, (mob.getBbHeight() - prey.getBbHeight()) / 2), 0);
            default -> {
                Vec3 look = Act.flat(Vec3.directionFromRotation(0, mob.yBodyRot));
                double middle = Math.max(prey.getBbHeight() * 0.55, mob.getBbHeight() * 0.62);
                yield mob.position().add(look.scale(mob.getBbWidth() * 0.5 + prey.getBbWidth() * 0.3 + 0.15 * Infection.stage(mob))).add(0, middle - prey.getBbHeight() * 0.5, 0);
            }
        };
        return at.add(prey.getVehicleAttachmentPoint(mob));
    }

    // ------------------------------------------------------------ on the server

    public static boolean isBusy(Mob mob) {
        return mob.hasAttached(ModAttachments.ACT);
    }

    /** Called while the mob has a prey. */
    public static void consider(ServerLevel level, Mob mob, int stage, @Nullable LivingEntity prey) {
        if (stage < FIRST_STAGE || prey == null || isBusy(mob) || mob.isNoAi() || mob.isPassenger() || level.getGameTime() < mob.getAttachedOrElse(ModAttachments.NEXT_MOVE, 0L)
                || !Infection.isPrey(mob, prey) || Infection.isCocoon(mob) || mob instanceof HiveMind mind && (mind.isDown() || mind.isFalling())) {
            return;
        }
        Move move = of(mob);
        double gap = Act.gap(mob, prey);
        if (gap < move.near && !Infection.isBoss(mob) && !(mob instanceof Apex) && !(mob instanceof HiveMind) && !(mob instanceof Brood brood && brood.kind().body == BroodKind.Body.STANDS) && mob.getRandom().nextInt(STEPS_BACK) == 0) { // it needs room for this one
            Vec3 away = Act.flat(mob.position().subtract(prey.position()));
            mob.setDeltaMovement(away.scale(0.35 + 0.12 * move.near).add(0, 0.34, 0));
            mob.needsSync = true;
            return;
        }
        if (mob.getRandom().nextInt(mob.onGround() || mob.isInWater() || Locomotion.flies(mob) ? PATIENCE : HURRY) != 0) {
            return;
        }
        if (gap >= move.near && gap <= move.far && (!move.sees || mob.hasLineOfSight(prey)) && move.fit.test(mob)) {
            begin(level, mob, move, prey);
        }
    }

    /** Starts the move whatever the distance. */
    public static void begin(ServerLevel level, Mob mob, Move move, LivingEntity prey) {
        if (mob instanceof Apex apex) {
            apex.lastMove = move.name;
        } else if (mob instanceof Brood brood) {
            brood.lastMove = move.name;
        } else if (mob instanceof HiveMind mind) {
            mind.lastMove = move.name;
        }
        mob.setAttached(ModAttachments.ACT, new Act(level, mob, move, prey, Infection.isBoss(mob)));
        if (Infection.isBoss(mob) || mob.isPassenger()) {
            return;
        }
        mob.ejectPassengers();
    }

    /** Uses its move now, on its target or on the closest prey. */
    public static boolean provoke(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level) || Infection.stage(mob) < FIRST_STAGE || isBusy(mob) || mob.isNoAi() || Infection.isCocoon(mob)) {
            return false;
        }
        LivingEntity prey = mob.getTarget() != null && Infection.isPrey(mob, mob.getTarget()) ? mob.getTarget()
                : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(PROVOKED), other -> Infection.isPrey(mob, other)).stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        if (prey == null) {
            return false;
        }
        begin(level, mob, of(mob), prey);
        return true;
    }

    /** Ends a move early, for example because the mob is dead. Whoever it holds is free. */
    public static void stop(Mob mob) {
        Act act = mob.removeAttached(ModAttachments.ACT);
        if (act != null) {
            act.end();
        }
    }

    /** Does the next step of a move. Returns false if there is none. */
    public static boolean perform(Mob mob) {
        Act act = mob.getAttached(ModAttachments.ACT);
        if (act == null) {
            return false;
        }
        if (!act.tick()) {
            act.end();
            mob.removeAttached(ModAttachments.ACT);
            double rest = act.move.rest * 20 * REST[Math.clamp(act.stage - FIRST_STAGE, 0, REST.length - 1)] * (mob.level().getDifficulty() == Difficulty.EASY ? 1.4 : mob.level().getDifficulty() == Difficulty.HARD ? 0.85 : 1);
            mob.setAttached(ModAttachments.NEXT_MOVE, mob.level().getGameTime() + (long) (rest * (0.85 + mob.getRandom().nextDouble() * 0.3)));
        }
        return true;
    }
}
