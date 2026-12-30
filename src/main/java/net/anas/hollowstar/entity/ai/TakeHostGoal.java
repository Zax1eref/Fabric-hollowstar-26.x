package net.anas.hollowstar.entity.ai;

import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/** A larva runs to the nearest healthy body and jumps on it. */
public class TakeHostGoal extends Goal {
    private static final double RANGE = 18;
    private static final int PATIENCE = 200;

    private final Parasite larva;
    private @Nullable Mob host;
    private int left;

    public TakeHostGoal(Parasite larva) {
        this.larva = larva;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity enemy = this.larva.getTarget();
        if (this.larva.isPassenger() || enemy != null && this.larva.distanceToSqr(enemy) < 16 || this.larva.getRandom().nextInt(reducedTickDelay(10)) != 0) {
            return false;
        }
        this.host = this.larva.level().getEntitiesOfClass(Mob.class, this.larva.getBoundingBox().inflate(RANGE, 6, RANGE), this::wants).stream()
                .sorted(Comparator.comparingDouble(this.larva::distanceToSqr)).limit(5)
                .filter(mob -> this.larva.getSensing().hasLineOfSight(mob)).findFirst().orElse(null);
        return this.host != null;
    }

    private boolean wants(Mob mob) {
        return Infection.canTake(mob) && mob.getPassengers().stream().noneMatch(Infection::isLarva);
    }

    @Override
    public boolean canContinueToUse() {
        return !this.larva.isPassenger() && this.host != null && this.left > 0 && this.wants(this.host);
    }

    @Override
    public void start() {
        this.left = PATIENCE;
        this.larva.setAggressive(true);
    }

    @Override
    public void stop() {
        this.host = null;
        this.larva.setAggressive(false);
        this.larva.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.host == null || this.larva.isPassenger()) {
            return; // goals can tick once more before they notice that they are done
        }
        this.left--;
        this.larva.getLookControl().setLookAt(this.host, 30, 30);
        if (this.larva.getBoundingBox().inflate(0.35).intersects(this.host.getBoundingBox())) {
            this.larva.latchOnto(this.host);
            return;
        }
        if (this.left % 5 == 0) {
            this.larva.getNavigation().moveTo(this.host, 1.35);
        }
        if (this.larva.isInWater() && this.larva.getNavigation().isDone()) { // paths end up to a block away
            this.larva.getMoveControl().setWantedPosition(this.host.getX(), this.host.getY(0.5), this.host.getZ(), 1.35);
        }
        if (this.larva.onGround() && this.larva.distanceToSqr(this.host) < 12 && this.left % 12 == 0) {
            Vec3 way = this.host.position().add(0, this.host.getBbHeight() * 0.6, 0).subtract(this.larva.position());
            this.larva.setDeltaMovement(way.x * 0.16, Math.min(0.65, 0.3 + way.y * 0.12), way.z * 0.16);
        }
    }
}
