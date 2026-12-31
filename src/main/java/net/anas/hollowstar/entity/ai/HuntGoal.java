package net.anas.hollowstar.entity.ai;

import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.StagePowers;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Outbreak;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/** Finds the nearest healthy body, gets to it and strikes. Works for mobs that were never meant to fight. */
public class HuntGoal extends Goal {
    private static final int STRIKE_DELAY = 20;

    private final Mob mob;
    private final double speed;
    private @Nullable LivingEntity prey;
    private int unseen;
    private int nextStrike;

    public HuntGoal(Mob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: FloatGoal holds that in deep water, and the hunt would end there
    }

    @Override
    public boolean canUse() {
        if (this.mob.getRandom().nextInt(reducedTickDelay(10)) != 0) {
            return false;
        }
        LivingEntity attacker = this.mob.getLastHurtByMob();
        LivingEntity target = this.mob.getTarget();
        this.prey = attacker != null && this.wants(attacker) ? attacker : target != null && this.wants(target) ? target : this.search();
        return this.prey != null;
    }

    private @Nullable LivingEntity search() {
        LivingEntity best = null;
        double range = this.range();
        double nearest = range * range;
        for (LivingEntity other : this.mob.level().getEntitiesOfClass(LivingEntity.class, this.mob.getBoundingBox().inflate(range, range / 2, range), this::wants)) {
            double distance = this.mob.distanceToSqr(other);
            if (distance < nearest && this.mob.getSensing().hasLineOfSight(other)) {
                nearest = distance;
                best = other;
            }
        }
        return best;
    }

    /** Their senses grow with the phase of the world. */
    private double range() {
        return Outbreak.phase(this.mob.level()).senses;
    }

    private boolean wants(LivingEntity other) {
        return Infection.isPrey(this.mob, other);
    }

    public @Nullable LivingEntity prey() {
        return this.prey;
    }

    @Override
    public boolean canContinueToUse() {
        return this.prey != null && this.unseen < 100 && this.wants(this.prey) && this.mob.distanceToSqr(this.prey) < Mth.square(this.range() * 1.5);
    }

    @Override
    public void start() {
        this.unseen = 0;
        this.mob.setAggressive(true);
        this.mob.setTarget(this.prey);
    }

    @Override
    public void stop() {
        this.prey = null;
        this.mob.setAggressive(false);
        this.mob.setTarget(null);
        this.mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.prey == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        if (Infection.looksAround(this.mob)) {
            this.prey = Infection.closest(this.mob, this.prey);
            this.mob.setTarget(this.prey);
        }
        this.unseen = this.mob.getSensing().hasLineOfSight(this.prey) ? 0 : this.unseen + 1;
        this.mob.getLookControl().setLookAt(this.prey, 30, 30);
        this.nextStrike--;
        if (this.mob.getTarget() == null) { // those that think with a brain do not show their target
            Moves.consider(level, this.mob, Infection.stage(this.mob), this.prey);
        }
        if (!touches(this.mob, this.prey)) {
            Locomotion.approach(this.mob, this.prey, this.speed);
            StagePowers.chase(level, this.mob, this.prey);
        } else if (this.nextStrike <= 0) {
            this.nextStrike = STRIKE_DELAY;
            strike(level, this.mob, this.prey);
        }
    }

    private static boolean touches(Mob mob, LivingEntity prey) {
        return mob.getBoundingBox().inflate(0.6, 0.3, 0.6).intersects(prey.getBoundingBox());
    }

    private static void strike(ServerLevel level, Mob mob, LivingEntity prey) {
        if (mob.getMainHandItem().isEmpty()) {
            mob.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
        } else {
            mob.swingForAttack(InteractionHand.MAIN_HAND);
        }
        prey.hurtServer(level, level.damageSources().mobAttack(mob), (float) Infection.strength(mob));
    }

    /** Hurts whatever it bumps into. For slimes and other monsters that only know how to hurt players. */
    public static class Touch extends Goal {
        private final Mob mob;
        private int nextStrike;

        public Touch(Mob mob) {
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() != null;
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (--this.nextStrike <= 0 && target != null && !(target instanceof Player)
                    && touches(this.mob, target) && this.mob.level() instanceof ServerLevel level) {
                this.nextStrike = STRIKE_DELAY / 2;
                strike(level, this.mob, target);
            }
        }
    }
}
