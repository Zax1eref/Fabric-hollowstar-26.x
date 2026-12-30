package net.anas.hollowstar.entity.ai;

import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/** Between fights a parasite eats what is lying around, to grow or to heal. */
public class EatCarcassGoal extends Goal {
    private static final double RANGE = 14;
    private static final int PATIENCE = 200;

    private final Mob mob;
    private @Nullable Carcass carcass;
    private int left;

    public EatCarcassGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.mob.getTarget() != null || this.mob.getRandom().nextInt(reducedTickDelay(20)) != 0
                || Infection.stage(this.mob) >= Infection.MAX_STAGE && !Ascent.isHungry(this.mob) && this.mob.getHealth() >= this.mob.getMaxHealth()) {
            return false;
        }
        this.carcass = this.mob.level().getEntitiesOfClass(Carcass.class, this.mob.getBoundingBox().inflate(RANGE, 5, RANGE), c -> !c.isOnFire()).stream()
                .min(Comparator.comparingDouble(this.mob::distanceToSqr)).orElse(null);
        return this.carcass != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.carcass != null && this.carcass.isAlive() && !this.carcass.isOnFire() && this.left > 0 && this.mob.getTarget() == null;
    }

    @Override
    public void start() {
        this.left = PATIENCE;
    }

    @Override
    public void stop() {
        this.carcass = null;
        this.mob.getNavigation().stop();
        this.mob.removeAttached(ModAttachments.EATING);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.carcass == null) {
            return;
        }
        this.left--;
        this.mob.getLookControl().setLookAt(this.carcass, 30, 30);
        if (!this.mob.getBoundingBox().inflate(0.5).intersects(this.carcass.getBoundingBox())) {
            Locomotion.approach(this.mob, this.carcass, 1.1);
        } else {
            this.mob.getNavigation().stop();
            this.left++;
            if (!this.mob.hasAttached(ModAttachments.EATING)) {
                this.mob.setAttached(ModAttachments.EATING, this.mob.level().getGameTime() + Carcass.BITE);
            }
            this.carcass.eat(this.mob);
        }
    }
}
