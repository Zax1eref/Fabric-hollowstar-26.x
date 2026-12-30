package net.anas.hollowstar.brood;

import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.Act;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Walks round people until it stands behind them. Then it comes. */
final class StalkGoal extends Goal {
    private static final double DISTANCE = 9;
    /** After this long it loses its patience. */
    private static final int PATIENCE = 260;
    private static final int REST = 18;

    private final Brood brood;
    private int side = 1;
    private int waited;
    private int think;
    private int strike;

    StalkGoal(Brood brood) {
        this.brood = brood;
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
        this.waited = this.think = 0;
        this.side = this.brood.getRandom().nextBoolean() ? 1 : -1;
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

    /** Whether this one looks towards it. */
    static boolean isWatched(Brood brood, LivingEntity prey) {
        return Act.flat(brood.position().subtract(prey.position())).dot(Act.flat(prey.getLookAngle())) > 0.25;
    }

    @Override
    public void tick() {
        LivingEntity prey = this.brood.getTarget();
        if (prey == null || !(this.brood.level() instanceof ServerLevel level)) {
            return;
        }
        this.brood.getLookControl().setLookAt(prey, 30, 30);
        double gap = Act.gap(this.brood, prey);
        if (--this.strike <= 0 && gap < 0.8) {
            this.strike = REST;
            this.brood.blow(level, prey);
        }
        boolean waits = isWatched(this.brood, prey) && this.waited++ < PATIENCE && gap > 3 && this.brood.getHealth() > this.brood.getMaxHealth() * 0.5F;
        if (--this.think > 0) {
            return;
        }
        this.think = 8;
        if (!waits) {
            this.brood.getNavigation().moveTo(prey, 1.25);
            return;
        }
        Vec3 out = Act.flat(this.brood.position().subtract(prey.position()));
        Vec3 way = out.yRot((float) Math.toRadians(38 * this.side)).scale(DISTANCE).add(prey.position());
        if (!this.brood.getNavigation().moveTo(way.x, way.y, way.z, 1)) {
            this.side = -this.side;
        }
    }
}
