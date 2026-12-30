package net.anas.hollowstar.brood;

import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.Act;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Stays far enough away to use what it has, and close enough to reach. Strikes only when somebody corners it. */
final class StandOffGoal extends Goal {
    private static final int REST = 24;

    private final Brood brood;
    private final double near;
    private final double far;
    private int strike;
    private int think;

    StandOffGoal(Brood brood, double near, double far) {
        this.brood = brood;
        this.near = near;
        this.far = far;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity prey = this.brood.getTarget();
        return prey != null && Infection.isPrey(this.brood, prey);
    }

    @Override
    public void start() {
        this.brood.setAggressive(true);
        this.think = 0;
    }

    @Override
    public void stop() {
        this.brood.setAggressive(false);
        this.brood.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity prey = this.brood.getTarget();
        if (prey == null || !(this.brood.level() instanceof ServerLevel level)) {
            return;
        }
        this.brood.getLookControl().setLookAt(prey, 30, 30);
        double gap = Act.gap(this.brood, prey);
        if (--this.strike <= 0 && gap < 0.7) {
            this.strike = REST;
            this.brood.blow(level, prey);
        }
        if (--this.think > 0) {
            return;
        }
        this.think = 10;
        if (gap < this.near) {
            Vec3 away = DefaultRandomPos.getPosAway(this.brood, 12, 6, prey.position());
            if (away != null && away.distanceToSqr(prey.position()) > this.brood.distanceToSqr(prey)) {
                this.brood.getNavigation().moveTo(away.x, away.y, away.z, 1.15);
            }
        } else if (gap > this.far || !this.brood.getSensing().hasLineOfSight(prey)) {
            this.brood.getNavigation().moveTo(prey, 1);
        } else {
            this.brood.getNavigation().stop();
        }
    }
}
