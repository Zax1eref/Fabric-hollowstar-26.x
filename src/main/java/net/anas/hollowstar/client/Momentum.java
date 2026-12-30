package net.anas.hollowstar.client;

import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.moves.Performance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The weight of one body. Limbs, tails and the trunk hang on springs: they are pulled towards what the mob is doing, arrive
 * a little late, swing past it and settle. Worked out once per tick on the client.
 */
final class Momentum {
    private static final Map<LivingEntity, Momentum> ALL = new WeakHashMap<>();
    /** Ticks without being drawn after which it starts afresh. */
    private static final int FORGET = 12;
    /** How long a blow takes. Those that come sooner are not shown, or the body would only shake. */
    private static final int BLOW = 17;
    /** The game turns the way a mob has walked into the swing of its legs with this. */
    static final float STEP = 0.6662F;
    /** Steps in radians per tick up to which the whole body swings with them. Any faster and the eye sees two bodies at once. */
    private static final float CALM = 0.22F;
    /** The widest part of a step in one tick, in radians. Many legs that step faster than this look like twice as many. */
    private static final float CADENCE = 0.45F;
    /** So much faster do legs go when they run. */
    private static final float SPRINT = 0.15F;
    /** Blocks per tick: up to the first it walks, from the second on it runs. */
    private static final float WALKS = 0.185F;
    private static final float RUNS = 0.245F;
    /** How far the legs swing at a run, in radians. */
    private static final float BOUND = 1;
    /** How fast loose things wave on land and in the water. */
    private static final float ASHORE = 0.4F;
    private static final float AFLOAT = 0.6F;
    private static final float SLOWLY = 0.5F;
    /** The same for the Hollow: they weigh as much as a house. */
    private static final int[] HUGE_BLOW = {26, 32, 44};
    private static final float[] HUGE_TIME = {0.42F, 0.36F, 0.28F};
    private static final float[] HUGE_FLOW = {0.4F, 0.36F, 0.3F};

    /** One value on a spring. */
    private static final class Spring {
        private final float pull;
        private final float drag;
        private float now;
        private float old;
        private float speed;
        float goal;

        Spring(float pull, float drag) {
            this.pull = pull;
            this.drag = drag;
        }

        /** `time` is less than 1 for bodies that are slower than others. */
        void step(float time) {
            this.old = this.now;
            this.speed += ((this.goal - this.now) * this.pull - this.speed * this.drag) * time;
            this.now += this.speed * time;
        }

        void push(float by) {
            this.speed += by;
        }

        void rest() {
            this.now = this.old = this.goal;
            this.speed = 0;
        }

        float at(float partial) {
            return Mth.lerp(partial, this.old, this.now);
        }
    }

    // loose things: slow and with a long swing
    private final Spring trail = new Spring(0.14F, 0.2F);
    private final Spring swing = new Spring(0.13F, 0.19F);
    private final Spring heave = new Spring(0.15F, 0.22F);
    // muscles: fast, with one swing past the goal
    private final Spring fore = new Spring(0.24F, 0.42F);
    private final Spring foreLate = new Spring(0.17F, 0.36F);
    private final Spring lift = new Spring(0.22F, 0.42F);
    private final Spring liftLate = new Spring(0.16F, 0.36F);
    private final Spring sweep = new Spring(0.22F, 0.4F);
    private final Spring sweepLate = new Spring(0.16F, 0.36F);
    private final Spring fold = new Spring(0.24F, 0.55F);
    private final Spring bite = new Spring(0.3F, 0.7F);
    private final Spring crane = new Spring(0.2F, 0.5F);
    private final Spring eat = new Spring(0.09F, 0.5F);
    private final Spring rage = new Spring(0.05F, 0.4F);
    private final Spring run = new Spring(0.12F, 0.55F);
    // the trunk
    private final Spring lean = new Spring(0.2F, 0.44F);
    private final Spring bank = new Spring(0.16F, 0.4F);
    private final Spring twist = new Spring(0.24F, 0.46F);
    private final Spring rise = new Spring(0.24F, 0.5F);
    private final Spring back = new Spring(0.2F, 0.5F);
    private final Spring rear = new Spring(0.22F, 0.42F);
    private final Spring stretch = new Spring(0.26F, 0.4F);
    private final Spring grow = new Spring(0.26F, 0.36F);
    private final Spring[] all = {this.trail, this.swing, this.heave, this.fore, this.foreLate, this.lift, this.liftLate, this.sweep, this.sweepLate, this.fold,
            this.bite, this.crane, this.eat, this.rage, this.run, this.lean, this.bank, this.twist, this.rise, this.back, this.rear, this.stretch, this.grow};

    private int tick = Integer.MIN_VALUE;
    private float flow;
    private float oldFlow;
    private float struck;
    /** Ticks since the last blow. */
    private int blow = BLOW;
    private int length = BLOW;
    private float haste = 0.6F;
    private float calm = ASHORE;
    private float side = 1;
    /** The gait: where in its step it is, and how much and how wide it steps. */
    private float walked;
    private float oldWalked;
    private float pace;
    private float oldPace;
    private float hurry;
    private float oldHurry;
    private float leg;
    private float firstBite;
    private float rolled;
    private float oldRolled;

    /** The state of this mob right now. */
    static void extract(LivingEntity entity, ParasiteRenderState state, float leg, float partialTick) {
        Momentum momentum = ALL.computeIfAbsent(entity, e -> new Momentum());
        momentum.leg = leg;
        momentum.update(entity, state, partialTick);
    }

    private void update(LivingEntity entity, ParasiteRenderState state, float partialTick) {
        if (entity instanceof Apex apex) {
            int form = apex.stage() - Apex.FIRST;
            this.length = HUGE_BLOW[form];
            this.haste = HUGE_TIME[form];
            this.calm = HUGE_FLOW[form];
            state.huge = true;
        } else if (entity instanceof HiveMind) {
            this.length = 40;
            this.haste = 0.3F;
            this.calm = 0.35F;
            state.huge = true;
        } else if (Gait.of(entity.getType()) == Gait.SWIM) {
            this.calm = AFLOAT;
        }
        int missed = entity.tickCount - this.tick;
        this.tick = entity.tickCount;
        if (missed < 0 || missed > FORGET) {
            this.aim(entity);
            for (Spring spring : this.all) {
                spring.rest();
            }
            this.flow = this.oldFlow = state.time;
            this.struck = entity.getSwingAnimation(1);
            this.walked = this.oldWalked = state.seed * 1.7F % Mth.TWO_PI;
            this.pace = this.oldPace = this.hurry = this.oldHurry = 0;
        } else {
            for (int i = 0; i < missed; i++) {
                this.step(entity);
            }
        }
        float now = entity.level().getGameTime() + partialTick;
        state.flow = Mth.lerp(partialTick, this.oldFlow, this.flow);
        state.loose = entity instanceof Player ? 0 : 1;
        state.ease = Sculpt.ease(entity);
        state.run = state.loose * Math.clamp(this.run.at(partialTick), 0, 1);
        state.gallop = Gait.of(entity.getType()).gallops ? state.run : 0;
        if (state.loose == 0) {
            state.gait = state.walkAnimationPos * STEP;
            state.stride = Math.min(1, state.walkAnimationSpeed * 1.25F);
            state.step = state.walkAnimationSpeed;
        } else {
            float pace = Mth.lerp(partialTick, this.oldPace, this.pace);
            state.gait = Mth.lerp(partialTick, this.oldWalked, this.walked);
            float hurry = Gait.of(entity.getType()) == Gait.SWIM ? 0 : Mth.lerp(partialTick, this.oldHurry, this.hurry); // water slows everything down
            state.stride = Math.min(1, pace * 3.2F) * (0.75F + 0.25F * pace) * Math.min(1, CALM * state.ease / Math.max(0.001F, hurry));
            state.step = step(pace, state.run);
        }
        state.rolled = Mth.lerp(partialTick, this.oldRolled, this.rolled);
        state.attack = this.blow >= this.length ? 0 : (this.blow + partialTick) / this.length;
        state.rage = this.rage.at(partialTick);
        state.eat = Math.max(0, this.eat.at(partialTick));
        state.bites = (now - this.firstBite) / Carcass.BITE;
        state.trail = this.trail.at(partialTick);
        state.swing = this.swing.at(partialTick);
        state.heave = this.heave.at(partialTick);
        state.fore = this.fore.at(partialTick);
        state.foreLate = this.foreLate.at(partialTick);
        state.lift = this.lift.at(partialTick);
        state.liftLate = this.liftLate.at(partialTick);
        state.sweep = this.sweep.at(partialTick);
        state.sweepLate = this.sweepLate.at(partialTick);
        state.fold = this.fold.at(partialTick);
        state.bite = Math.max(0, this.bite.at(partialTick));
        state.crane = this.crane.at(partialTick);
        state.pitch = this.lean.at(partialTick);
        state.roll = this.bank.at(partialTick);
        state.yaw = this.twist.at(partialTick);
        state.setData(Trunk.KEY, new Trunk(this.rise.at(partialTick), this.back.at(partialTick), this.rear.at(partialTick), this.stretch.at(partialTick), this.grow.at(partialTick)));
    }

    /** Slow walkers take wide steps too, or their legs would only tremble. */
    private static float step(float pace, float run) {
        return Mth.lerp(run, Math.min(1, pace * 3.2F) * (0.42F + 0.4F * pace), BOUND);
    }

    /**
     * The game moves all legs as if they were as long as those of a cow. Here a body goes as far with one step as its legs
     * reach, so the feet stay where they are put down: long legs swing slowly and wide. Who runs is in the air for a third of the way.
     */
    private void walk(LivingEntity entity) {
        this.oldWalked = this.walked;
        this.oldPace = this.pace;
        this.pace = entity.isPassenger() || !entity.isAlive() ? 0 : entity.walkAnimation.speed();
        float way = (float) Math.min(1, Math.sqrt(Mth.square(entity.getX() - entity.xo) + Mth.square(entity.getZ() - entity.zo)));
        float run = Math.clamp(this.run.now, 0, 1);
        float swung = Math.min(CADENCE + SPRINT * run, way * Mth.PI / (2 * this.leg * Mth.sin(Math.max(0.3F, step(this.pace, run))) * (1 + 0.5F * run)));
        this.walked += swung;
        this.oldHurry = this.hurry;
        this.hurry += (swung - this.hurry) * 0.3F;
        this.oldRolled = this.rolled;
        Vec3 look = Vec3.directionFromRotation(0, entity.yBodyRot);
        this.rolled += (float) Math.clamp((entity.getX() - entity.xo) * look.x + (entity.getZ() - entity.zo) * look.z, -2, 2) / entity.getScale();
    }

    private void step(LivingEntity entity) {
        this.aim(entity);
        this.walk(entity);
        float struck = entity.getSwingAnimation(1);
        this.blow++;
        if (struck > 0 && (this.struck == 0 || struck < this.struck) && this.blow >= this.length) {
            this.blow = 0;
            this.strike(Moves.performance(entity));
        }
        this.struck = struck;
        for (Spring spring : this.all) {
            spring.step(this.haste);
        }
        this.oldFlow = this.flow;
        this.flow += this.calm * (1 + 0.25F * this.rage.goal + 0.25F * this.eat.goal + 0.2F * Math.min(1, Math.abs(this.trail.goal) * 2) + 0.3F * Math.clamp(Math.abs(this.fore.goal) + Math.abs(this.lift.goal), 0, 1));
    }

    /** A bite, a blow or a shot. The arms fly out, the trunk goes after them, and everything swings back on its own. */
    private void strike(@Nullable Performance performance) {
        this.side = -this.side;
        boolean shoots = performance != null && switch (performance.stance()) {
            case AIM, SWELL, PULSE -> true;
            default -> false;
        };
        this.fore.push(shoots ? 0.2F : 0.5F);
        this.foreLate.push(shoots ? 0.12F : 0.3F);
        this.lift.push(shoots ? 0.2F : -0.16F);
        this.sweep.push(this.side * 0.24F);
        this.sweepLate.push(this.side * 0.16F);
        this.lean.push(shoots ? -0.09F : 0.13F);
        this.twist.push(this.side * 0.09F);
        this.bank.push(this.side * -0.05F);
        this.bite.push(0.4F);
        this.rise.push(shoots ? 0 : -0.012F);
        this.stretch.push(shoots ? -0.03F : 0.03F);
    }

    /** Where everything wants to be. */
    private void aim(LivingEntity entity) {
        boolean flies = entity instanceof EnderDragon;
        float facing = flies ? entity.getYRot() + 180 : entity.yBodyRot;
        float turned = flies ? entity.getYRot() - entity.yRotO : entity.yBodyRot - entity.yBodyRotO;
        Vec3 moved = new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo);
        if (moved.lengthSqr() > 9) {
            moved = Vec3.ZERO; // it was put somewhere else
        }
        Vec3 look = Vec3.directionFromRotation(0, facing);
        float forward = (float) (moved.x * look.x + moved.z * look.z);
        this.trail.goal = 1.1F * (float) Math.atan(forward * 2);
        this.swing.goal = Math.clamp(Mth.wrapDegrees(turned) * Mth.DEG_TO_RAD * 3, -0.9F, 0.9F);
        this.heave.goal = (float) Math.atan(moved.y * 1.6);
        this.rage.goal = entity instanceof Mob mob && mob.isAggressive() ? 1 : 0;
        Long meal = entity.getAttached(ModAttachments.EATING);
        this.eat.goal = meal == null ? 0 : 1;
        if (meal != null) {
            this.firstBite = meal;
        }
        this.fore.goal = this.lift.goal = this.sweep.goal = this.fold.goal = this.bite.goal = this.crane.goal = 0;
        this.lean.goal = this.trail.goal * 0.16F;
        this.bank.goal = this.swing.goal * -0.22F;
        this.twist.goal = this.rise.goal = this.back.goal = this.rear.goal = this.stretch.goal = this.grow.goal = 0;
        Performance performance = Moves.performance(entity);
        boolean legs = Gait.of(entity.getType()).runs && performance == null && !entity.isInWater() && !entity.isPassenger() && entity.isAlive();
        this.run.goal = legs ? Math.clamp(((float) moved.horizontalDistance() - WALKS) / (RUNS - WALKS), 0, 1) : 0;
        if (performance != null) {
            this.perform(performance, entity.level().getGameTime());
        }
        if ((entity instanceof Apex || entity instanceof HiveMind mind && (mind.isDown() || !mind.isAlive())) && (entity instanceof HiveMind || !entity.isAlive())) { // everything that held it up gives way
            this.limbs(0.3F, -0.5F, 0, 1.35F, 0.6F, -0.8F);
            this.rage.goal = 0;
        }
        this.foreLate.goal = this.fore.goal;
        this.liftLate.goal = this.lift.goal;
        this.sweepLate.goal = this.sweep.goal;
    }

    private void limbs(float fore, float lift, float sweep, float fold, float bite, float crane) {
        this.fore.goal = fore;
        this.lift.goal = lift;
        this.sweep.goal = sweep;
        this.fold.goal = fold;
        this.bite.goal = bite;
        this.crane.goal = crane;
    }

    /** Leaning forward, round and to the side in degrees, up in heights and back in widths of the body. */
    private void trunk(float lean, float twist, float bank, float rise, float back) {
        this.lean.goal = lean * Mth.DEG_TO_RAD;
        this.twist.goal = twist * Mth.DEG_TO_RAD;
        this.bank.goal = bank * Mth.DEG_TO_RAD;
        this.rise.goal = rise;
        this.back.goal = back;
    }

    /** Draws back during the warning, lets go when it begins, and does something of its own as long as it lasts. */
    private void perform(Performance performance, long now) {
        float w = Mth.sin(performance.windUp(now) * Mth.HALF_PI);
        float t = performance.acting(now);
        float age = now - performance.start();
        float aged = SLOWLY * age; // whatever goes back and forth in it
        float acted = SLOWLY * t;
        boolean acts = t >= 0;
        float on = acts ? Math.clamp((performance.act() - t) / 6, 0, 1) : 1; // lets go before the end
        switch (performance.stance()) {
            case RAM -> {
                if (acts) { // gallops with its head down, everything flies behind it
                    this.limbs(-0.5F * on, 0.25F * on, 0, 0.2F * on, 0.35F * on, -0.7F * on);
                    this.trunk((15 + 5 * Mth.sin(acted * 0.55F)) * on, 0, 3 * Mth.sin(acted * 0.28F) * on, 0.03F * Mth.sin(acted * 0.55F + 1.2F) * on, 0);
                } else { // rocks back and forth on its legs before it runs
                    this.limbs(-0.6F * w, 0.35F * w, 0, 0.4F * w, 0.2F * w, -0.5F * w);
                    this.trunk((-9 + 5 * Mth.sin(aged * 0.45F)) * w, 0, 3 * Mth.sin(aged * 0.22F) * w, -0.05F * w, (0.14F + 0.06F * Mth.sin(aged * 0.45F)) * w);
                }
            }
            case REAR -> {
                if (acts) {
                    float blow = Math.max(0, 1 - t / 9);
                    this.limbs(0.6F * blow, (-0.7F * blow + 0.2F * Mth.sin(acted * 0.3F)) * on, 0, 0.2F * on, 0.5F * on, 0);
                    this.trunk(5 * Mth.sin(acted * 0.3F) * on, 0, 4 * Mth.sin(acted * 0.15F) * on, -0.03F * blow, 0);
                } else {
                    this.limbs(0.25F * w, w, 0, 0.55F * w, 0.6F * w, 0.3F * w);
                    this.rear.goal = 40 * Mth.DEG_TO_RAD * w;
                }
            }
            case LEAP -> {
                if (acts) {
                    float fly = Math.max(0, 1 - t / 14);
                    this.limbs((0.35F + 0.7F * fly) * on, 0.45F * fly, 0.35F * Mth.sin(acted * 0.32F) * (1 - fly) * on, 0.2F * (1 - fly) * on, (0.5F + 0.5F * fly) * on, 0.2F * fly);
                    this.trunk((6 + 7 * fly + 5 * Mth.sin(acted * 0.3F) * (1 - fly)) * on, 9 * Mth.sin(acted * 0.16F) * (1 - fly) * on, 0, 0, 0);
                    this.stretch.goal = 0.16F * fly;
                } else { // crouches lower and lower
                    this.limbs(-0.75F * w, -0.1F * w, 0, 0.9F * w, 0.3F * w, 0.3F * w);
                    this.trunk(9 * w, 5 * Mth.sin(aged * 0.3F) * w, 0, -0.05F * w, 0.12F * w);
                    this.stretch.goal = -0.22F * w;
                }
            }
            case SPIN -> { // {@link Stances} turns the body
                if (acts) {
                    this.limbs(0, 0.9F * on, 0.8F * on, -0.2F * on, 0.4F * on, 0);
                    this.trunk(7 * on, 0, 6 * Mth.sin(acted * 0.3F) * on, 0, 0);
                } else {
                    this.limbs(0.2F * w, 0.1F * w, -0.8F * w, 0.8F * w, 0.2F * w, 0);
                    this.trunk(8 * w, 0, 0, -0.05F * w, 0);
                }
            }
            case ROLL -> this.limbs(0.2F * w * on, -0.4F * w * on, 0, 1.3F * w * on, 0, -0.6F * w * on);
            case SWELL -> {
                if (acts) { // bursts, falls in on itself and breathes on
                    float burst = Math.max(0, 1 - t / 7);
                    this.limbs(0, 1.1F * burst - 0.3F * (1 - burst) * on, 0, 0.2F * (1 - burst) * on, burst, 0.5F * burst);
                    this.trunk(8 * (1 - burst) * on, 0, 4 * Mth.sin(acted * 0.2F) * on, 0, 0);
                } else { // heaves as if it had to be sick
                    this.limbs(-0.2F * w, 0.8F * w * w, 0, 0.3F * w, 0.3F * w, 0.6F * w);
                    this.trunk((-4 + 8 * Mth.sin(aged * 0.34F)) * w, 0, 3 * Mth.sin(aged * 0.17F) * w, 0.03F * w, 0);
                    this.grow.goal = 0.24F * w * w + 0.05F * w * Mth.sin(aged * 0.34F);
                }
            }
            case ROAR -> {
                if (acts) { // leans into it and pours it out from side to side
                    this.limbs(-0.7F * on, (0.75F + 0.2F * Mth.sin(acted * 0.3F)) * on, 0.3F * Mth.sin(acted * 0.21F) * on, -0.1F * on, on, 0.25F * on);
                    this.trunk((13 + 4 * Mth.sin(acted * 0.3F)) * on, 10 * Mth.sin(acted * 0.21F) * on, 4 * Mth.sin(acted * 0.21F + 1) * on, 0, 0);
                } else { // one long breath
                    this.limbs(-0.35F * w, -0.2F * w, 0, 0.5F * w, 0.25F * w, 0.9F * w);
                    this.trunk(-13 * w, 0, 0, 0.04F * w, 0.12F * w);
                    this.grow.goal = 0.07F * w;
                }
            }
            case AIM -> {
                if (acts) {
                    this.limbs(0.35F * on, 0.15F * on, 0.15F * Mth.sin(acted * 0.24F) * on, 0, 0.5F * on, 0.1F * on);
                    this.trunk(-2 * on, 4 * Mth.sin(acted * 0.24F) * on, 3 * Mth.sin(acted * 0.12F) * on, 0, 0);
                } else {
                    this.limbs(-0.4F * w, 0.4F * w, 0, 0.4F * w, 0.45F * w, 0.2F * w);
                    this.trunk(-8 * w, 0, 5 * Mth.sin(aged * 0.2F) * w, 0, 0.1F * w);
                }
            }
            case DIVE -> {
                if (acts) {
                    this.limbs(0.9F * on, (-0.1F + 0.35F * Mth.sin(acted * 0.3F)) * on, 0, -0.1F * on, 0.7F * on, 0.2F * on);
                    this.trunk(26 * on, 0, 9 * Mth.sin(acted * 0.17F) * on, 0, 0);
                } else {
                    this.limbs(-0.5F * w, 0.9F * w, 0, 0.3F * w, 0.3F * w, 0.3F * w);
                    this.trunk(-15 * w, 0, 5 * Mth.sin(aged * 0.3F) * w, 0.04F * w, 0.1F * w);
                }
            }
            case SINK -> { // digs itself in
                this.limbs(0.7F * Mth.sin(aged * 0.5F) * w, -0.4F * w, 0.6F * Mth.sin(aged * 0.5F + 1.6F) * w, 0.7F * w, 0.6F * w, -0.6F * w);
                this.trunk(16 * w, 20 * Mth.sin(aged * 0.42F) * w, 8 * Mth.sin(aged * 0.42F + 1) * w, 0, 0);
            }
            case CLOUD -> {
                this.limbs(0, 0.8F * w * on, 0.6F * Mth.sin(aged * 0.25F) * w * on, 0, 0.7F * w * on, 0.4F * w * on);
                this.trunk(0, 24 * Mth.sin(aged * 0.25F) * w * on, 7 * Mth.sin(aged * 0.19F) * w * on, 0, 0);
                this.stretch.goal = -0.2F * w * w * on;
                this.grow.goal = 0.1F * w * on;
            }
            case LASH -> {
                if (acts) { // round to the other side, and back again for as long as it lasts
                    float way = t < 8 ? 1 : Mth.cos((t - 8) * 0.26F * SLOWLY) * 0.6F;
                    this.limbs(0.3F * on, 0.3F * on, 1.25F * way * on, -0.1F * on, 0.5F * on, 0);
                    this.trunk(6 * on, 46 * way * on, -7 * way * on, 0, 0);
                } else {
                    this.limbs(-0.25F * w, 0.35F * w, -w, 0.35F * w, 0.2F * w, 0);
                    this.trunk(-4 * w, -46 * w, 6 * w, -0.03F * w, 0);
                }
            }
            case GULP -> {
                if (acts) { // arms close round what it holds, and the jaws work
                    this.limbs(0.95F * on, 0.12F * Mth.sin(acted * 0.3F) * on, 0, 0.65F * on, (0.55F + 0.45F * Mth.sin(acted * 0.4F)) * on, -0.15F * on);
                    this.trunk((12 + 7 * Mth.sin(acted * 0.4F)) * on, 9 * Mth.sin(acted * 0.2F) * on, 6 * Mth.sin(acted * 0.2F + 0.9F) * on, 0, 0);
                    this.grow.goal = 0.04F * on;
                } else {
                    this.limbs(0.35F * w, 0.9F * w, 0, -0.3F * w, 0.9F * w, 0.4F * w);
                    this.trunk(-12 * w, 0, 4 * Mth.sin(aged * 0.25F) * w, 0.03F * w, 0.1F * w);
                }
            }
            case PULSE -> { // slowly up and down, like something under water
                float beat = Mth.sin(aged * 0.23F);
                this.limbs(0.3F * Mth.sin(aged * 0.23F + 1.5F) * w * on, (0.5F + 0.35F * beat) * w * on, 0.25F * Mth.sin(aged * 0.115F) * w * on, -0.15F * w * on, (0.35F + 0.25F * beat) * w * on, 0.55F * w * on);
                this.trunk((-4 + 5 * beat) * w * on, 7 * Mth.sin(aged * 0.115F) * w * on, 6 * Mth.sin(aged * 0.115F + 1.4F) * w * on, (0.04F + 0.03F * beat) * w * on, 0);
                this.grow.goal = (0.03F + 0.04F * beat) * w * on;
            }
            case STUNNED -> { // hangs in its own bones
                this.limbs(0.15F, -0.55F * on, 0.2F * Mth.sin(acted * 0.2F) * on, 0.35F * on, 0.4F * on, -0.8F * on);
                this.trunk(17 * on, 6 * Mth.sin(acted * 0.13F) * on, 10 * Mth.sin(acted * 0.2F) * on, -0.06F * on, 0);
            }
        }
        if (acts && performance.held()) {
            this.eat.goal = Math.max(this.eat.goal, 0.55F * on);
            this.firstBite = performance.start() + performance.wind();
        }
    }
}
