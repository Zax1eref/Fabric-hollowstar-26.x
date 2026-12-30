package net.anas.hollowstar.infection;

import net.anas.hollowstar.entity.ai.EatCarcassGoal;
import net.anas.hollowstar.entity.ai.HuntGoal;
import net.anas.hollowstar.entity.ai.MarchGoal;
import net.anas.hollowstar.mixin.MobAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;

/** Replaces the mind of a host that keeps its own body. */
final class TakenMind {
    private TakenMind() {
    }

    /**
     * Monsters keep the way they fight, so a taken skeleton still shoots and a taken creeper still explodes. They only
     * choose other targets. Everything else forgets what it was and hunts. Does nothing the second time.
     */
    static void replace(Mob mob) {
        GoalSelector goals = mob.getGoalSelector();
        if (Infection.isBoss(mob) || goals.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof EatCarcassGoal)) {
            return;
        }
        wake(mob);
        GoalSelector targets = ((MobAccessor) mob).hollowstar$targetSelector();
        targets.removeAllGoals(goal -> true);
        mob.setTarget(null);

        boolean fighter = mob instanceof Enemy && !goals.getAvailableGoals().isEmpty(); // some monsters think with a brain instead
        if (fighter) {
            goals.removeAllGoals(goal -> goal instanceof AvoidEntityGoal || goal instanceof PanicGoal);
            if (mob instanceof Vex) { // its own charge ends before the two bodies touch, the larger it is the sooner
                goals.addGoal(1, new HuntGoal(mob, 1.25));
            } else {
                if (mob instanceof PathfinderMob walker) {
                    targets.addGoal(1, new HurtByTargetGoal(walker));
                }
                if (mob instanceof AbstractCubeMob || !(mob instanceof PathfinderMob)) {
                    goals.addGoal(1, new HuntGoal.Touch(mob));
                }
                targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, LivingEntity.class, 10, true, false, (other, level) -> Infection.isPrey(mob, other)));
            }
        } else {
            mob.removeFreeWill();
            boolean swims = Locomotion.swims(mob);
            boolean flies = Locomotion.flies(mob);
            if (!Locomotion.dives(mob) && !flies) {
                goals.addGoal(0, new FloatGoal(mob));
            }
            goals.addGoal(1, new HuntGoal(mob, mob instanceof Rabbit || mob instanceof Bee || mob instanceof Parrot ? 2.2 : 1.25)); // below that a rabbit rests between two leaps
            if (mob instanceof PathfinderMob walker) {
                goals.addGoal(5, swims ? new RandomSwimmingGoal(walker, 1, 40)
                        : flies ? new WaterAvoidingRandomFlyingGoal(walker, 1)
                        : Locomotion.dives(mob) ? new RandomStrollGoal(walker, 1, 40) : new WaterAvoidingRandomStrollGoal(walker, 1));
            }
            goals.addGoal(6, new RandomLookAroundGoal(mob));
        }
        goals.addGoal(fighter ? 2 : 3, new EatCarcassGoal(mob));
        goals.addGoal(4, new MarchGoal(mob, fighter ? 1 : 1.2));
    }

    /** Nothing keeps sleeping, sitting or hiding once it is taken. */
    private static void wake(Mob mob) {
        mob.stopSleeping();
        switch (mob) {
            case TamableAnimal pet -> {
                pet.setOrderedToSit(false);
                pet.setInSittingPose(false);
            }
            case Bat bat -> bat.setResting(false);
            case Camel camel -> camel.standUpInstantly();
            case Armadillo armadillo -> armadillo.switchToState(Armadillo.ArmadilloState.IDLE);
            case Fox fox -> fox.setSitting(false);
            case Panda panda -> {
                panda.sit(false);
                panda.setOnBack(false);
            }
            default -> {
            }
        }
    }
}
