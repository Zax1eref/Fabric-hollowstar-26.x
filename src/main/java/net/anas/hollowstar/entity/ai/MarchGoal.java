package net.anas.hollowstar.entity.ai;

import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.StagePowers;
import net.anas.hollowstar.outbreak.March;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/** Walks with its pack towards people it cannot see yet. */
public class MarchGoal extends Goal {
    private static final int LOOK = 30;

    private final Mob mob;
    private final double speed;
    private March.@Nullable Goal goal;
    private int ticks;

    public MarchGoal(Mob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.mob.hasAttached(ModAttachments.MARCH) || this.mob.getTarget() != null || this.mob.getRandom().nextInt(reducedTickDelay(10)) != 0) {
            return false;
        }
        this.goal = March.goal(this.mob);
        return this.isUnderway();
    }

    private boolean isUnderway() {
        return this.goal != null && this.mob.position().distanceToSqr(this.goal.point()) > this.goal.near() * this.goal.near();
    }

    @Override
    public boolean canContinueToUse() {
        return this.mob.getTarget() == null && this.isUnderway();
    }

    @Override
    public void start() {
        this.ticks = 0;
    }

    @Override
    public void stop() {
        this.goal = null;
        this.mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (++this.ticks % LOOK == 0) {
            this.goal = March.goal(this.mob); // people move
        }
        if (this.goal == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.ticks % 20 < 10) { // now and then it looks around on its way
            this.mob.getLookControl().setLookAt(this.goal.point().x, this.mob.getEyeY(), this.goal.point().z, 20, 20);
        }
        Locomotion.travel(this.mob, this.goal.point(), this.speed);
        StagePowers.breakThrough(level, this.mob, Infection.stage(this.mob), this.goal.point());
    }
}
