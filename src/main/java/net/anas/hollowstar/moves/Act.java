package net.anas.hollowstar.moves;

import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.Locomotion;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.StagePowers;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A special move while it happens. {@link MoveBook} writes moves with the verbs in here. The mob does nothing else in
 * the meantime, except for bosses, which go on fighting.
 */
public final class Act {
    /** Faster than anybody runs, but slow enough to see it coming. */
    private static final double CHARGE = 0.5;
    /** Blocks per tick. A leap at somebody too far away lands short. */
    private static final double LEAP = 0.8;
    private static final int MOST_LARVAE = 10;
    /** The aim is fixed this many ticks before the strike, so that whoever moves in time gets away. */
    private static final int AIM_TICKS = 6;
    private static final double DODGED = 1.25;
    /** Losing this share of its health during the warning breaks the move off. */
    private static final float STAGGER = 0.12F;
    private static final int STAGGER_TICKS = 30;
    /** How often somebody has to struggle to get free. */
    private static final int STRUGGLES = 6;

    public final ServerLevel level;
    public final Mob mob;
    public final Move move;
    public final int stage;
    public final RandomSource random;
    /** Ticks since the action began. */
    public int t;
    /** Where the prey was when the mob made up its mind. */
    public Vec3 aim;
    /** Free for the moves: a place, a direction and a number to remember. */
    public Vec3 spot;
    public @Nullable Vec3 heading;
    public int count;
    /** How often somebody has done what they should not do. */
    public final Map<LivingEntity, Integer> seen = new HashMap<>();

    private final boolean boss;
    private final double power;
    private LivingEntity target;
    private int age;
    private int swung = -100;
    private int stunned;
    private int blocked;
    private boolean finished;
    private float health;
    private @Nullable LivingEntity caught;
    private boolean held;
    private boolean pressed;
    private int struggles;
    private final Map<LivingEntity, Integer> struck = new HashMap<>();
    private @Nullable Vec3 takeOff;
    private double dip;

    /** The hardest that a move may hit, so that it can be survived. The Hollow are above everything that was once a mob. */
    private static double most(Mob mob, int stage, double hard) {
        if (mob instanceof HiveMind) {
            return 44;
        }
        return mob instanceof Apex ? 6 * stage - 4 : (3 + 3 * stage) * hard * (mob instanceof Brood ? 1.3 : 1);
    }

    Act(ServerLevel level, Mob mob, Move move, LivingEntity target, boolean boss) {
        this.level = level;
        this.mob = mob;
        this.move = move;
        this.target = target;
        this.boss = boss;
        this.stage = Infection.stage(mob);
        this.random = mob.getRandom();
        this.power = Math.clamp(Infection.strength(mob), 1.5 * this.stage, most(mob, this.stage, this.stage == Infection.MAX_STAGE ? Outbreak.phase(level).strength() : 1));
        this.aim = middle(target);
        this.spot = mob.position();
        this.health = mob.getHealth();
        this.show(new Performance(level.getGameTime(), move.wind, move.act, move.stance, -1, Tether.NONE, false));
        this.cry(ModSounds.voice(mob.getType()).cry());
    }

    // ------------------------------------------------------------ the course of it

    /** Returns false when it is over. */
    boolean tick() {
        if (!this.mob.isAlive() || Infection.isCocoon(this.mob)) {
            return false;
        }
        if (this.stunned > 0) {
            this.stand();
            if (this.stunned % 6 == 0) {
                this.puff(ModParticles.BLOOD, 5);
            }
            return --this.stunned > 0;
        }
        if (this.age < this.move.wind) {
            this.windUp();
            this.age++;
            return true;
        }
        this.struggle();
        this.mob.resetFallDistance();
        this.halt();
        this.move.action.accept(this);
        this.t++;
        return this.stunned > 0 || !this.finished && this.t < this.move.act;
    }

    private void windUp() {
        this.stand();
        if (this.age <= this.move.wind - AIM_TICKS || !this.move.sees) {
            this.aim = middle(this.target);
            this.face(this.aim, 14);
        }
        if (this.age % 3 == 0) {
            this.puff(this.move.sparks, 2 + this.stage);
        }
        this.move.warning.accept(this);
        if (this.health - this.mob.getHealth() > Math.max(6, this.mob.getMaxHealth() * STAGGER) && !this.boss) {
            this.stun(STAGGER_TICKS);
        }
    }

    /** Lets go of everything. */
    void end() {
        this.release();
        this.mob.removeAttached(ModAttachments.PERFORMANCE);
        this.mob.needsSync = true;
    }

    public void finish() {
        this.finished = true;
    }

    /** It ran into something or was hit too hard, and cannot do anything for a while. */
    public void stun(int ticks) {
        if (this.boss) {
            return;
        }
        this.release();
        this.stunned = ticks;
        this.show(new Performance(this.level.getGameTime(), 0, ticks, Stance.STUNNED, -1, Tether.NONE, false));
        this.cry(ModSounds.STUN);
    }

    boolean isStunned() {
        return this.stunned > 0;
    }

    private void show(Performance performance) {
        this.mob.setAttached(ModAttachments.PERFORMANCE, performance);
    }

    private void stand() {
        this.halt();
        if (!this.boss) {
            Vec3 speed = this.mob.getDeltaMovement();
            this.mob.setDeltaMovement(speed.x * 0.4, this.floats() ? speed.y * 0.5 : speed.y, speed.z * 0.4);
        }
    }

    private void halt() {
        if (!this.boss) {
            this.mob.getNavigation().stop();
            this.mob.setXxa(0);
            this.mob.setYya(0);
            this.mob.setZza(0);
        }
    }

    // ------------------------------------------------------------ questions

    /** One value for each of the stages 2, 3 and 4. */
    public int n(int two, int three, int four) {
        return this.stage <= 2 ? two : this.stage == 3 ? three : four;
    }

    public double n(double two, double three, double four) {
        return this.stage <= 2 ? two : this.stage == 3 ? three : four;
    }

    public boolean every(int ticks) {
        return this.t % ticks == 0;
    }

    /** Ticks since the warning began. */
    public int age() {
        return this.age;
    }

    @SafeVarargs
    public final <T> T pick(T... things) {
        return things[this.random.nextInt(things.length)];
    }

    /** Where it is looking, without up and down. */
    public Vec3 look() {
        return flat(Vec3.directionFromRotation(0, this.mob.getYRot()));
    }

    /** The direction away from its prey. */
    public Vec3 away() {
        return flat(this.mob.position().subtract(this.target.position()));
    }

    /** The top of its back. */
    public Vec3 back() {
        return new Vec3(this.mob.getX(), this.mob.getY(1), this.mob.getZ());
    }

    /** Somewhere around a place, on the ground. */
    public Vec3 scatter(Vec3 at, double spread) {
        return this.off(at, this.random.nextDouble() * 360, spread * Math.sqrt(this.random.nextDouble()));
    }

    /** At this angle and distance from a place, on the ground. */
    public Vec3 off(Vec3 at, double degrees, double distance) {
        double angle = Math.toRadians(degrees);
        return this.ground(at.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
    }

    /** A place turned round the mob by some degrees. */
    public Vec3 turned(Vec3 at, double degrees) {
        Vec3 from = this.mouth();
        return from.add(at.subtract(from).yRot((float) Math.toRadians(degrees)));
    }

    /** Everybody it has struck in this move who can still be hurt. */
    public List<LivingEntity> struck() {
        return this.struck.keySet().stream().filter(this::isPrey).toList();
    }

    public LivingEntity target() {
        return this.target;
    }

    public Vec3 prey() {
        return middle(this.target);
    }

    /** The ground below the prey. */
    public Vec3 below(LivingEntity prey) {
        return this.ground(prey.position());
    }

    public static Vec3 middle(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    /** In front of the face. */
    public Vec3 mouth() {
        Vec3 look = flat(Vec3.directionFromRotation(0, this.mob.getYHeadRot()));
        return new Vec3(this.mob.getX(), this.mob.getY(0.72), this.mob.getZ()).add(look.scale(this.mob.getBbWidth() * 0.6));
    }

    public double height() {
        return this.mob.getBbHeight();
    }

    /** Free space between the two bodies. */
    public static double gap(Entity one, Entity other) {
        AABB a = one.getBoundingBox();
        AABB b = other.getBoundingBox();
        double x = Math.max(0, Math.max(b.minX - a.maxX, a.minX - b.maxX));
        double y = Math.max(0, Math.max(b.minY - a.maxY, a.minY - b.maxY));
        double z = Math.max(0, Math.max(b.minZ - a.maxZ, a.minZ - b.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    public static Vec3 flat(Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0, way.z);
        return flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    public boolean isPrey(LivingEntity other) {
        return Infection.isPrey(this.mob, other);
    }

    /** Everybody it wants to hurt whose body is at most this far away. */
    public List<LivingEntity> near(double reach) {
        return this.level.getEntitiesOfClass(LivingEntity.class, this.mob.getBoundingBox().inflate(reach), other -> this.isPrey(other) && gap(this.mob, other) <= reach);
    }

    public List<LivingEntity> near(Vec3 at, double reach) {
        return this.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach + 3), other -> this.isPrey(other) && this.distance(at, other) <= reach);
    }

    private double distance(Vec3 at, Entity other) {
        return Math.sqrt(other.getBoundingBox().distanceToSqr(at));
    }

    /** Everybody in front of it, within half of `degrees` to each side. */
    public List<LivingEntity> ahead(double reach, double degrees) {
        Vec3 look = flat(Vec3.directionFromRotation(0, this.mob.getYRot()));
        double least = Math.cos(Math.toRadians(degrees / 2));
        List<LivingEntity> found = this.near(reach);
        found.removeIf(other -> gap(this.mob, other) > 0.4 && flat(other.position().subtract(this.mob.position())).dot(look) < least);
        return found;
    }

    public boolean sees(Entity other) {
        return this.mob.hasLineOfSight(other);
    }

    private boolean floats() {
        return Locomotion.flies(this.mob) || this.mob.isInWater() && Locomotion.swims(this.mob);
    }

    /** The top of the first solid block below a place. */
    public Vec3 ground(Vec3 at) {
        HitResult hit = this.level.clip(new ClipContext(at.add(0, 1.2, 0), at.add(0, -12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.mob));
        boolean deep = hit.getLocation().y < at.y - 2.5 && !this.level.getFluidState(BlockPos.containing(at)).isEmpty();
        return hit.getType() == HitResult.Type.MISS || deep ? at : hit.getLocation(); // in open water there is no ground
    }

    // ------------------------------------------------------------ hurting

    /** What a factor of 1 is worth: between 4.5 and 9 on stage 2, up to 15 on stage 4. */
    public float damage(double factor) {
        return (float) (this.power * factor);
    }

    public boolean hurt(LivingEntity other, double factor) {
        return this.isPrey(other) && other.hurtServer(this.level, this.level.damageSources().mobAttack(this.mob), this.damage(factor));
    }

    /** The same, but not again within `ticks`. */
    public boolean hurtOnce(LivingEntity other, double factor, int ticks) {
        Integer last = this.struck.get(other);
        if (last != null && this.t - last < ticks) {
            return false;
        }
        this.struck.put(other, this.t);
        return this.hurt(other, factor);
    }

    /** Throws somebody away from a place. */
    public void push(LivingEntity other, Vec3 from, double away, double up) {
        double hold = 1 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 way = flat(other.position().subtract(from)).scale(away * hold);
        this.fling(other, new Vec3(way.x, up * hold, way.z));
    }

    public void push(LivingEntity other, double away, double up) {
        this.push(other, this.mob.position(), away, up);
    }

    /** Players move on their own computer, so they have to be told. */
    public void fling(LivingEntity other, Vec3 speed) {
        other.setDeltaMovement(speed);
        other.needsSync = true;
        other.syncVelocity = true;
    }

    /** Pulls somebody towards a place, stronger when they are far from it. */
    public void draw(LivingEntity other, Vec3 to, double strength) {
        Vec3 way = to.subtract(middle(other));
        double hold = 1 - 0.6 * other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 pull = way.normalize().scale(Math.min(strength, way.length() * 0.4) * hold);
        this.fling(other, new Vec3(pull.x, Math.max(pull.y, other.onGround() ? 0.08 : -0.3), pull.z));
    }

    public void effect(LivingEntity other, Holder<MobEffect> effect, double seconds, int level) {
        if (this.isPrey(other)) {
            other.addEffect(new MobEffectInstance(effect, (int) (seconds * 20), level), this.mob);
        }
    }

    /** Cannot walk or jump. */
    public void root(LivingEntity other, double seconds) {
        this.effect(other, MobEffects.SLOWNESS, seconds, 6);
        this.fling(other, new Vec3(0, -0.1, 0));
    }

    /** A strike with claws or jaws at everybody in front. Returns how many it hit. */
    public int slash(double reach, double degrees, double factor, double away, double up) {
        this.swing();
        int hits = 0;
        for (LivingEntity other : this.ahead(reach, degrees)) {
            if (this.hurt(other, factor)) {
                this.push(other, away, up);
                this.bleed(other, 8);
                hits++;
            }
        }
        this.puff(ModParticles.RAKE, this.mouth().add(this.look().scale(0.8)), 1 + this.stage / 2, 0.4, 0);
        this.cry(hits > 0 ? ModSounds.TEAR : ModSounds.SLASH);
        return hits;
    }

    /** Everybody sees it strike. One blow at a time, also when it shoots faster than that. */
    public void swing() {
        if (this.age - this.swung < Parasite.STRIKE_TICKS) {
            return;
        }
        this.swung = this.age;
        this.mob.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, true);
    }

    /** Hits the ground: hurts everybody around, less at the edge, and throws them up. */
    public void slam(Vec3 at, double reach, double factor, double up) {
        for (LivingEntity other : this.near(at, reach)) {
            double close = 1 - 0.6 * Math.min(1, this.distance(at, other) / reach);
            if (this.hurt(other, factor * close)) {
                this.push(other, at, up * close, up * close);
            }
        }
        if (at.closerThan(this.mob.position(), this.mob.getBbWidth() + 1.5)) {
            this.swing();
        }
        this.crack(at, reach);
        this.cry(ModSounds.SLAM);
    }

    /** Dust from the ground in a circle. */
    public void crack(Vec3 at, double reach) {
        BlockState floor = this.floor(at);
        int n = (int) Math.min(70, 12 * reach);
        for (int i = 0; i < n; i++) {
            double angle = Math.PI * 2 * i / n;
            double r = reach * Math.sqrt(this.random.nextDouble());
            this.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x + Math.cos(angle) * r, at.y + 0.15, at.z + Math.sin(angle) * r, 2, 0.15, 0.1, 0.15, 0.2);
        }
        this.level.sendParticles(ModParticles.SHADE, at.x, at.y + 0.2, at.z, (int) (4 * reach), reach * 0.5, 0.1, reach * 0.5, 0.05);
    }

    private BlockState floor(Vec3 at) {
        BlockState state = this.level.getBlockState(BlockPos.containing(at.x, at.y - 0.4, at.z));
        return state.isAir() ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : state;
    }

    /** A ring that runs outwards. Whoever is in the air when it passes is not hurt. */
    public void wave(Vec3 at, double from, double speed, int start, double factor, double up, @Nullable ParticleOptions look) {
        int since = this.t - start;
        if (since < 0) {
            return;
        }
        double r = from + speed * since;
        int n = (int) Math.min(80, 10 + r * 7);
        ParticleOptions dust = look == null ? new BlockParticleOption(ParticleTypes.BLOCK, this.floor(at)) : look;
        for (int i = 0; i < n; i++) {
            double angle = Math.PI * 2 * (i + this.random.nextDouble()) / n;
            if (Math.sin(angle * 5 + start) + Math.sin(angle * 3 + 1.7) < -0.5) {
                continue; // the ground does not break evenly
            }
            double d = r + (this.random.nextDouble() - 0.5) * 0.9;
            this.level.sendParticles(dust, at.x + Math.cos(angle) * d, at.y + 0.2, at.z + Math.sin(angle) * d, 1, 0.1, 0.15, 0.1, 0.08);
        }
        for (LivingEntity other : this.near(at, r + 1)) {
            double d = Math.hypot(other.getX() - at.x, other.getZ() - at.z) - other.getBbWidth() / 2;
            if (Math.abs(d - r) < speed + 0.5 && other.getY() < at.y + 0.6 && this.hurtOnce(other, factor, 12)) {
                this.push(other, at, up, up);
            }
        }
    }

    /** Costs it some of its own flesh, but never its life. */
    public void sacrifice(double share) {
        this.mob.setHealth(Math.max(1, this.mob.getHealth() - this.mob.getMaxHealth() * (float) share));
    }

    /** Hits everybody it touches. Returns how many. */
    public int trample(double reach, double factor, int ticks, double away, double up, boolean swing) {
        int hits = 0;
        for (LivingEntity prey : this.near(reach)) {
            if (this.hurtOnce(prey, factor, ticks)) {
                this.push(prey, away, up);
                hits++;
            }
        }
        if (hits > 0 && swing) {
            this.swing();
        }
        return hits;
    }

    /** Throws its prey up into the air with its tusks. */
    public void toss(double factor, double up) {
        this.swing();
        if (this.hurt(this.target, factor)) {
            this.fling(this.target, new Vec3(0, up, 0));
            this.bleed(this.target, 10);
        }
        this.cry(ModSounds.THROW);
    }

    /** A ray that hurts everybody it goes through. */
    public void beam(Vec3 way, double length, double factor, boolean throughWalls, ParticleOptions look) {
        Vec3 from = this.mouth();
        Vec3 to = from.add(way.scale(length));
        if (!throughWalls) {
            to = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.mob)).getLocation();
        }
        this.line(look, from, to);
        for (LivingEntity prey : this.level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), this::isPrey)) {
            AABB body = prey.getBoundingBox().inflate(throughWalls ? 0.8 : 0.35);
            if ((body.contains(from) || body.clip(from, to).isPresent()) && this.hurtOnce(prey, factor, 10)) {
                this.push(prey, 0.4, 0.15);
            }
        }
    }

    public void heal(double share) {
        this.mob.heal((float) (this.mob.getMaxHealth() * share));
        this.puff(Moves.gore(), 8);
    }

    /** An explosion that leaves the blocks alone. */
    public void explode(Vec3 at, double reach, double factor) {
        this.puff(ModParticles.SHADE, at, (int) (9 * reach), reach * 0.3, 0.12);
        this.puff(ParticleTypes.LAVA, at, (int) reach, reach * 0.2, 0);
        this.puff(ModParticles.BLOOD, at, (int) (12 * reach), reach * 0.3, 0.25);
        this.level.playSound(null, at.x, at.y, at.z, ModSounds.BLAST, this.mob.getSoundSource(), 1.4F, 0.85F + this.random.nextFloat() * 0.3F);
        for (LivingEntity other : this.near(at, reach)) {
            double close = 1 - 0.7 * Math.min(1, this.distance(at, other) / reach);
            if (this.hurt(other, factor * close)) {
                this.push(other, at, 0.9 * close, 0.5 * close);
            }
        }
    }

    // ------------------------------------------------------------ moving

    public void face(Vec3 at, float most) {
        if (this.boss) {
            return;
        }
        Vec3 way = at.subtract(this.mob.position());
        this.turn(way, most);
        double flat = Math.hypot(way.x, way.z);
        this.mob.setXRot((float) Math.clamp(-Math.toDegrees(Math.atan2(at.y - this.mob.getEyeY(), flat)), -50, 50));
    }

    private void turn(Vec3 way, float most) {
        if (this.mob instanceof Brood brood && brood.kind() == BroodKind.RIBTRAP) {
            return; // it lies there, it has no front
        }
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        this.mob.setYRot(Mth.approachDegrees(this.mob.getYRot(), yaw, most));
        this.mob.setYHeadRot(this.mob.getYRot());
        this.mob.setYBodyRot(this.mob.getYRot());
    }

    /** Moves by exactly this much in the next step. */
    public void drift(Vec3 speed) {
        if (!this.boss) {
            this.mob.setDeltaMovement(speed);
            this.mob.needsSync = true;
        }
    }

    /**
     * Runs, flies or swims straight on and hits everybody on the way once. It bends a little towards its prey. Returns
     * true when it has run into a wall.
     */
    public boolean charge(double speed, double turn, double factor, double away, double up) {
        boolean free = this.floats();
        Vec3 to = this.prey().subtract(middle(this.mob));
        Vec3 goal = free ? to.normalize() : flat(to);
        if (this.heading == null) {
            this.heading = goal;
            this.blocked = 0;
            this.struck.clear();
        }
        if (this.heading.dot(goal) > 0.2) { // it does not turn round for somebody it has passed
            this.heading = this.heading.add(goal.scale(turn)).normalize();
        }
        this.turn(this.heading, 60);
        Vec3 step = this.heading.scale(speed * CHARGE);
        double fall = free ? step.y : Math.min(this.mob.getDeltaMovement().y, 0.6);
        if (this.t > 1 && this.mob.horizontalCollision) {
            this.blocked++;
            if (this.stage >= 3 && !(this.mob instanceof Apex)) {
                StagePowers.smash(this.level, this.mob, this.stage, this.heading);
            }
            if (!free && this.mob.onGround()) {
                fall = 0.46; // a step or a fence stops nobody
            }
        } else {
            this.blocked = 0;
        }
        this.drift(new Vec3(step.x, fall, step.z));
        if (this.mob instanceof Apex apex) {
            apex.clear(this.level, this.heading);
        }
        for (LivingEntity other : this.near(0.45)) {
            if (this.hurtOnce(other, factor, 100)) {
                this.push(other, middle(this.mob).subtract(this.heading), away, up);
                this.swing();
                this.bleed(other, 8);
                this.cry(ModSounds.SNAP);
            }
        }
        if (!free && this.every(2)) {
            this.crack(this.mob.position(), this.mob.getBbWidth() * 0.4);
        }
        return this.blocked > 5;
    }

    /** Starts a new run in the direction of its prey. */
    public void again() {
        this.heading = null;
        this.blocked = 0;
    }

    /**
     * Follows an arc to a place between the ticks `start` and `start + ticks`. Returns true on the tick it arrives.
     */
    public boolean arc(Vec3 to, double height, int start, int ticks) {
        int i = this.t - start;
        if (i < 0 || i > ticks) {
            return false;
        }
        if (i == 0) {
            this.takeOff = this.mob.position();
        }
        if (i == ticks) {
            this.drift(new Vec3(0, -0.1, 0));
            return true;
        }
        double k = (i + 1.0) / ticks;
        Vec3 way = to.subtract(this.takeOff);
        Vec3 next = this.takeOff.add(way.scale(k * Math.min(1, ticks * LEAP / Math.max(way.length(), 0.01)))).add(0, height * 4 * k * (1 - k), 0);
        Vec3 step = next.subtract(this.mob.position());
        this.turn(way, 40);
        this.drift(step.length() > 3 ? step.normalize().scale(3) : step);
        return false;
    }

    /** Leaps at its prey. Returns true when it lands close enough to grab it; when it misses, the move is over. */
    public boolean pounce(int ticks, double height) {
        if (this.t == 0) {
            this.spot = this.beside(this.target);
        }
        if (!this.arc(this.spot, height, 0, ticks)) {
            return false;
        }
        if (this.isPrey(this.target) && gap(this.mob, this.target) < 1.3) {
            return true;
        }
        this.finish();
        return false;
    }

    /** Goes on towards its prey with even steps and lets nothing stop it. `turn` is how much it bends towards it. */
    public void stride(double speed, double turn) {
        Vec3 goal = flat(this.prey().subtract(middle(this.mob)));
        this.heading = this.heading == null ? goal : flat(this.heading.add(goal.scale(turn)));
        this.turn(this.heading, 8);
        if (this.mob instanceof Apex apex) {
            apex.clear(this.level, this.heading);
        }
        Vec3 now = this.mob.getDeltaMovement();
        double hold = gap(this.mob, this.target) < 0.3 ? 0.2 : 1;
        this.drift(new Vec3(this.heading.x * speed * hold, this.floats() ? now.y : this.mob.horizontalCollision && this.mob.onGround() ? 0.46 : now.y, this.heading.z * speed * hold));
    }

    /** Walks straight at its prey, faster than it could on its own. */
    public void press(double speed) {
        Vec3 to = this.prey().subtract(middle(this.mob));
        this.turn(to, 40);
        if (gap(this.mob, this.target) < 0.2) {
            return;
        }
        if (this.floats()) {
            this.drift(to.normalize().scale(speed));
        } else {
            Vec3 way = flat(to).scale(speed);
            this.drift(new Vec3(way.x, this.mob.horizontalCollision && this.mob.onGround() ? 0.46 : this.mob.getDeltaMovement().y, way.z));
        }
    }

    /** Comes down, goes through its prey and rises on the other side. */
    public void swoop(int start, int ticks, double past, double rise) {
        int i = this.t - start;
        if (i == 0) {
            this.spot = this.around(this.target, 150 + this.random.nextInt(60), past).add(0, rise, 0);
            this.dip = this.target.getY(0.4) - (this.mob.getY() + this.spot.y) / 2;
        }
        this.arc(this.spot, this.dip, start, ticks);
    }

    /** Turns up at a place if there is room for it. */
    public boolean place(Vec3 at) {
        if (!this.level.noCollision(this.mob, this.mob.getDimensions(this.mob.getPose()).makeBoundingBox(at).deflate(0.01))) {
            return false;
        }
        this.mob.teleportTo(at.x, at.y, at.z);
        return true;
    }

    /** Changes places with its prey. */
    public boolean swap(LivingEntity prey) {
        Vec3 here = this.mob.position();
        Vec3 there = prey.position();
        if (prey.isPassenger() || !this.level.noCollision(prey, prey.getDimensions(prey.getPose()).makeBoundingBox(here).deflate(0.01))) {
            return false;
        }
        if (!this.place(there)) {
            return false;
        }
        prey.teleportTo(here.x, here.y, here.z);
        this.puff(ModParticles.SHADE, 14);
        this.puff(ModParticles.SHADE, middle(prey), 14, 0.4, 0.05);
        this.cry(ModSounds.VANISH);
        return true;
    }

    /** Next to the prey on this side of it, on the ground if it cannot fly. */
    public Vec3 beside(LivingEntity prey) {
        Vec3 back = flat(this.mob.position().subtract(prey.position()));
        Vec3 at = prey.position().add(back.scale((prey.getBbWidth() + this.mob.getBbWidth()) * 0.45));
        return this.floats() ? at.add(0, (prey.getBbHeight() - this.mob.getBbHeight()) / 2, 0) : this.ground(at);
    }

    /** Runs round the prey. */
    public void circle(double radius, double speed) {
        Vec3 out = flat(this.mob.position().subtract(this.target.position()));
        Vec3 side = new Vec3(-out.z, 0, out.x);
        double off = radius - Math.hypot(this.mob.getX() - this.target.getX(), this.mob.getZ() - this.target.getZ());
        Vec3 way = side.scale(speed).add(out.scale(Math.clamp(off * 0.3, -speed, speed)));
        double y = this.floats() ? Math.clamp((this.prey().y - middle(this.mob).y) * 0.2, -0.4, 0.4) : this.mob.horizontalCollision && this.mob.onGround() ? 0.46 : Math.min(0, this.mob.getDeltaMovement().y);
        this.turn(way, 40);
        this.drift(new Vec3(way.x, y, way.z));
    }

    /** Vanishes and turns up somewhere else. */
    public boolean blink(Vec3 to, ParticleOptions smoke, SoundEvent sound) {
        Vec3 from = this.mob.position();
        boolean moved = this.mob.randomTeleport(to.x, to.y + 0.5, to.z, false, state -> !state.getFluidState().isEmpty());
        if (moved) {
            this.puff(smoke, from.add(0, this.height() / 2, 0), 14, 0.5, 0.05);
            this.puff(smoke, 14);
            this.face(this.prey(), 180);
            this.cry(sound);
        }
        return moved;
    }

    /** A place at this angle around the prey. 0 is where the mob is now. */
    public Vec3 around(LivingEntity prey, double degrees, double distance) {
        Vec3 out = flat(this.mob.position().subtract(prey.position())).yRot((float) Math.toRadians(degrees));
        return prey.position().add(out.scale(distance));
    }

    // ------------------------------------------------------------ catching

    /** Shoots out something long at the prey. Misses whoever has moved away since it took aim. */
    public boolean lash(Tether tether, double reach) {
        if (this.dodged() || gap(this.mob, this.target) > reach || !this.sees(this.target)) {
            return false;
        }
        this.hook(this.target, tether);
        return true;
    }

    public boolean dodged() {
        return !this.isPrey(this.target) || middle(this.target).distanceTo(this.aim) > DODGED;
    }

    /** Ties somebody to it. */
    public void hook(LivingEntity prey, Tether tether) {
        this.caught = prey;
        this.held = false;
        this.cry(ModSounds.REEL);
        this.show(this.mob.getAttachedOrThrow(ModAttachments.PERFORMANCE).with(prey.getId(), tether, false));
    }

    /** Only a line, to somebody it does not want to hurt. */
    public void tie(LivingEntity other, Tether tether) {
        this.show(this.mob.getAttachedOrThrow(ModAttachments.PERFORMANCE).with(other.getId(), tether, false));
    }

    /** Whoever is on the line or in its jaws. */
    public @Nullable LivingEntity caught() {
        if (this.caught != null && !this.isPrey(this.caught)) {
            this.release();
        }
        return this.caught;
    }

    /** Pulls the one on the line. Returns true when they have arrived. */
    public boolean reel(double speed) {
        LivingEntity prey = this.caught();
        if (prey == null) {
            return false;
        }
        this.draw(prey, this.mouth(), speed);
        return gap(this.mob, prey) < 0.7;
    }

    /** Holds somebody fast. Too large a prey is only bitten. They can get free by struggling. */
    public boolean seize(LivingEntity prey) {
        double size = this.mob.getBbWidth() * this.mob.getBbWidth() * this.mob.getBbHeight();
        if (this.mob.isSaddled() || prey.getBbWidth() * prey.getBbWidth() * prey.getBbHeight() > size * 1.6 || prey.isPassenger() && prey.getVehicle() != this.mob || !prey.startRiding(this.mob, true, false)) {
            return false;
        }
        this.caught = prey;
        this.held = true;
        this.struggles = 0;
        this.pressed = true;
        this.cry(ModSounds.GRAB);
        this.show(this.mob.getAttachedOrThrow(ModAttachments.PERFORMANCE).with(prey.getId(), Tether.NONE, true));
        return true;
    }

    /** Every press of the sneak key counts. Other mobs struggle on their own. */
    private void struggle() {
        if (!this.held || this.caught() == null) {
            return;
        }
        boolean press = this.caught instanceof Player ? this.caught.isShiftKeyDown() : this.t % 8 == 0;
        if (press && !this.pressed) {
            this.struggles++;
            this.bleed(this.caught, 4);
            this.cry(ModSounds.STRUGGLE);
        }
        this.pressed = press;
        if (this.caught instanceof Player player && this.t % 8 == 0) {
            player.sendOverlayMessage(Component.translatable("message.hollowstar.struggle", this.struggles, STRUGGLES));
        }
        if (this.struggles >= STRUGGLES + (this.caught instanceof Player ? 0 : 20) || this.caught.getVehicle() != this.mob) {
            this.stun(20);
        }
    }

    public void release() {
        if (this.caught == null) {
            return;
        }
        LivingEntity prey = this.caught;
        this.caught = null;
        if (this.held && prey.getVehicle() == this.mob) {
            Vec3 at = prey.position();
            prey.stopRiding();
            if (this.level.noCollision(prey, prey.getDimensions(prey.getPose()).makeBoundingBox(at).deflate(0.05))) {
                prey.teleportTo(at.x, at.y, at.z);
            }
        }
        this.held = false;
        Performance now = this.mob.getAttached(ModAttachments.PERFORMANCE);
        if (now != null) {
            this.show(now.with(-1, Tether.NONE, false));
        }
    }

    /** Turns its head with the one it holds. */
    public void shake() {
        this.turn(this.look().yRot((float) (this.t / 12 % 2 == 0 ? 0.9 : -0.9)), 60);
    }

    /** Throws the one it holds. */
    public void hurl(Vec3 speed) {
        LivingEntity prey = this.caught;
        if (prey != null) {
            this.release();
            this.fling(prey, speed);
        }
    }

    /** Hurts the one it has caught and heals itself. */
    public void chew(double factor) {
        LivingEntity prey = this.caught();
        if (prey != null && this.hurt(prey, factor)) {
            this.swing();
            this.mob.heal(this.damage(factor) * 0.5F);
            Infection.burst(prey, 6);
            this.bleed(prey, 8);
            this.cry(ModSounds.EAT);
        }
    }

    // ------------------------------------------------------------ shooting

    private Shot shot(ShotKind kind, Vec3 from, double factor) {
        Shot shot = ModEntities.SHOT.create(this.level, EntitySpawnReason.MOB_SUMMONED);
        shot.load(kind, this.mob, this.damage(factor));
        shot.setPos(from);
        return shot;
    }

    private Shot launch(Shot shot, Vec3 speed) {
        shot.setDeltaMovement(speed);
        shot.faceWay();
        this.level.addFreshEntity(shot);
        this.swing();
        return shot;
    }

    /** Straight at where the prey is now, as far as gravity allows. `spread` is in degrees. */
    public Shot shoot(ShotKind kind, double speed, double factor, double spread) {
        return this.shoot(kind, this.mouth(), this.prey(), speed, factor, spread);
    }

    public Shot shoot(ShotKind kind, Vec3 from, Vec3 at, double speed, double factor, double spread) {
        Vec3 way = at.subtract(from);
        double ticks = Math.max(1, way.length() / speed);
        Vec3 fly = new Vec3(way.x / ticks, way.y / ticks + 0.5 * kind.gravity * ticks, way.z / ticks);
        return this.launch(this.shot(kind, from, factor), this.stray(fly, spread));
    }

    /** Hangs in the air and flies at the prey after `wait` ticks. */
    public Shot hang(ShotKind kind, Vec3 at, int wait, double speed, double factor) {
        Shot shot = this.shot(kind, at, factor).hover(this.target, wait, speed);
        this.level.addFreshEntity(shot);
        return shot;
    }

    private Vec3 stray(Vec3 way, double degrees) {
        double most = Math.toRadians(degrees);
        double yaw = (this.random.nextDouble() - this.random.nextDouble()) * most;
        double up = (this.random.nextDouble() - this.random.nextDouble()) * most * 0.6;
        return way.yRot((float) yaw).add(0, up * way.length(), 0);
    }

    /** Several at once, evenly spread over `degrees`. */
    public void fan(ShotKind kind, int n, double degrees, double speed, double factor) {
        Vec3 from = this.mouth();
        Vec3 at = this.prey().subtract(from);
        for (int i = 0; i < n; i++) {
            double angle = n == 1 ? 0 : degrees * ((double) i / (n - 1) - 0.5);
            this.shoot(kind, from, from.add(at.yRot((float) Math.toRadians(angle))), speed, factor, 0);
        }
    }

    /** In all directions, the first one straight at its prey. `offset` turns the ring, in degrees. */
    public void ring(ShotKind kind, int n, double speed, double up, double factor, double offset) {
        Vec3 from = middle(this.mob);
        Vec3 at = this.prey().subtract(from);
        double first = Math.toDegrees(Math.atan2(at.x, at.z)) + offset;
        for (int i = 0; i < n; i++) {
            Vec3 way = new Vec3(0, 0, speed).yRot((float) Math.toRadians(first + 360.0 * i / n));
            this.launch(this.shot(kind, from.add(way.normalize().scale(this.mob.getBbWidth() * 0.5)), factor), way.add(0, up, 0));
        }
    }

    /** In a high arc, to land on a place after `ticks`. */
    public Shot lob(ShotKind kind, Vec3 from, Vec3 at, int ticks, double factor) {
        double g = Math.max(kind.gravity, 0.03);
        Vec3 way = at.subtract(from);
        Shot shot = this.shot(kind, from, factor);
        shot.weigh(g);
        return this.launch(shot, new Vec3(way.x / ticks, way.y / ticks + 0.5 * g * ticks, way.z / ticks));
    }

    /** Falls from the sky around a place. */
    public Shot rain(ShotKind kind, Vec3 at, double spread, double height, double factor) {
        double angle = this.random.nextDouble() * Math.PI * 2;
        double r = spread * Math.sqrt(this.random.nextDouble());
        Vec3 goal = at.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
        Vec3 from = goal.add(this.random.nextDouble() * 2 - 1, height, this.random.nextDouble() * 2 - 1);
        return this.launch(this.shot(kind, from, factor), goal.subtract(from).normalize().scale(0.7));
    }

    // ------------------------------------------------------------ on the ground

    public Blight blight(BlightKind kind, Vec3 at, double radius, int delay, double seconds, double factor) {
        Blight blight = ModEntities.BLIGHT.create(this.level, EntitySpawnReason.MOB_SUMMONED);
        blight.load(kind, this.mob, (float) radius, delay, (int) (seconds * 20), this.damage(factor));
        blight.setPos(at);
        blight.setYRot(this.random.nextFloat() * 360);
        this.level.addFreshEntity(blight);
        return blight;
    }

    /** A puddle or a cloud that stays. */
    public Blight pool(BlightKind kind, Vec3 at, double radius, double seconds, double factor) {
        return this.blight(kind, this.ground(at), radius, 0, seconds, factor);
    }

    /** Something breaks out of the ground after a warning. */
    public Blight erupt(BlightKind kind, Vec3 at, double radius, int delay, double factor) {
        return this.blight(kind, this.ground(at), radius, delay, 0.9, factor);
    }

    // ------------------------------------------------------------ the brood

    /** Larvae jump out of a place. There is a limit to how many can crawl around at once. */
    public int larvae(int n, Vec3 from, double speed) {
        int crawling = this.level.getEntitiesOfClass(Parasite.class, this.mob.getBoundingBox().inflate(24), Infection::isLarva).size();
        int born = 0;
        for (; born < n && crawling + born < MOST_LARVAE; born++) {
            Parasite larva = ModEntities.PARASITES.get(ParasiteKind.LARVA).create(this.level, EntitySpawnReason.MOB_SUMMONED);
            larva.snapTo(from.x, from.y, from.z, this.random.nextFloat() * 360, 0);
            larva.setDeltaMovement((this.random.nextDouble() - 0.5) * speed, 0.2 + this.random.nextDouble() * 0.25, (this.random.nextDouble() - 0.5) * speed);
            larva.setTarget(this.target);
            this.level.addFreshEntity(larva);
        }
        if (born > 0) {
            this.puff(Moves.gore(), from, 20, 0.3, 0.1);
            this.level.playSound(null, from.x, from.y, from.z, ModSounds.SPLAT, this.mob.getSoundSource(), 1, 0.9F);
        }
        return born;
    }

    /** Small parasites come out of it. No more than `most` of a kind crawl around it. */
    public int bear(BroodKind kind, int n, int most, Vec3 from, double speed) {
        int here = this.level.getEntitiesOfClass(Brood.class, this.mob.getBoundingBox().inflate(28), brood -> brood.kind() == kind).size();
        int born = 0;
        for (; born < Math.min(n, most - here); born++) {
            Brood brood = ModEntities.BROODS.get(kind).create(this.level, EntitySpawnReason.MOB_SUMMONED);
            brood.snapTo(from.x, from.y, from.z, this.random.nextFloat() * 360, 0);
            brood.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(brood.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
            brood.setDeltaMovement((this.random.nextDouble() - 0.5) * speed, 0.25, (this.random.nextDouble() - 0.5) * speed);
            brood.setTarget(this.target);
            this.level.addFreshEntity(brood);
            this.puff(Moves.gore(), from, 20, 0.3, 0.1);
        }
        return born;
    }

    /** Bodies climb out of it, unless there are already `most` around. Returns how many. */
    @SafeVarargs
    public final int shed(int n, int stage, int most, Vec3 from, double speed, EntityType<? extends Mob>... bodies) {
        int room = most - Hunts.crowd(this.level, this.mob);
        int born = 0;
        for (; born < Math.min(n, room); born++) {
            Mob host = this.pick(bodies).create(this.level, EntitySpawnReason.MOB_SUMMONED);
            if (host == null) {
                break;
            }
            host.snapTo(from.x, from.y, from.z, this.random.nextFloat() * 360, 0);
            host.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(host.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
            this.level.addFreshEntity(host);
            Mob taken = Infection.take(host, stage);
            this.fling(taken, new Vec3((this.random.nextDouble() - 0.5) * speed, 0.3, (this.random.nextDouble() - 0.5) * speed).add(this.look().scale(speed * 0.5)));
            taken.setTarget(this.target);
            this.puff(Moves.gore(), from, 24, 0.5, 0.1);
        }
        return born;
    }

    /** Every parasite in reach comes for the same prey, faster than usual. */
    public int call(double reach) {
        int came = 0;
        for (Mob other : this.level.getEntitiesOfClass(Mob.class, this.mob.getBoundingBox().inflate(reach, reach / 2, reach), other -> other != this.mob && Infection.isParasite(other) && !Infection.isCocoon(other))) {
            if (other.getTarget() == null && Infection.isPrey(other, this.target)) {
                other.setTarget(this.target);
            }
            other.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
            this.puff(ModParticles.EYE, other.getEyePosition().add(0, 0.6, 0), 3, 0.4, 0);
            came++;
        }
        return came;
    }

    // ------------------------------------------------------------ to see and hear

    public void puff(ParticleOptions particle, int n) {
        this.level.sendParticles(particle, this.mob.getX(), this.mob.getY(0.5), this.mob.getZ(), n, this.mob.getBbWidth() * 0.45, this.mob.getBbHeight() * 0.35, this.mob.getBbWidth() * 0.45, 0.04);
    }

    public void puff(ParticleOptions particle, Vec3 at, int n, double spread, double speed) {
        this.level.sendParticles(particle, at.x, at.y, at.z, n, spread, spread, spread, speed);
    }

    /** Along a line, one for every half block. */
    public void line(ParticleOptions particle, Vec3 from, Vec3 to) {
        int n = (int) Math.min(80, from.distanceTo(to) * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.lerp(to, (double) i / Math.max(1, n));
            this.level.sendParticles(particle, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    /** Here and there around a place, never in a neat circle. */
    public void gather(ParticleOptions particle, Vec3 at, double radius, int n) {
        for (int i = 0; i < n; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            double r = radius * (0.55 + 0.5 * this.random.nextDouble());
            this.level.sendParticles(particle, at.x + Math.cos(angle) * r, at.y + (this.random.nextDouble() - 0.3) * 1.6, at.z + Math.sin(angle) * r, 1, 0.1, 0.1, 0.1, 0);
        }
    }

    /** Faces leave its mouth. */
    public void wail(Vec3 way, int n, double speed) {
        Vec3 from = this.mouth();
        for (int i = 0; i < n; i++) {
            Vec3 fly = way.yRot((float) ((this.random.nextDouble() - 0.5) * 0.9)).scale(speed * (0.6 + 0.6 * this.random.nextDouble()));
            this.level.sendParticles(ModParticles.WAIL, from.x, from.y, from.z, 0, fly.x, fly.y + (this.random.nextDouble() - 0.4) * 0.1, fly.z, 1);
        }
    }

    public void bleed(Entity other, int n) {
        this.level.sendParticles(ModParticles.BLOOD, other.getX(), other.getY(0.6), other.getZ(), n, other.getBbWidth() * 0.3, other.getBbHeight() * 0.2, other.getBbWidth() * 0.3, 0.09);
    }

    /** The further it has come, the deeper it sounds. */
    public void cry(SoundEvent sound) {
        this.cry(sound, 1.6F, ModSounds.depth(this.mob, this.random));
    }

    public void cry(SoundEvent sound, float pitch) {
        this.cry(sound, 1.6F, pitch);
    }

    public void cry(SoundEvent sound, float volume, float pitch) {
        this.level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), sound, this.mob.getSoundSource(), volume, pitch);
    }
}
