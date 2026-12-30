package net.anas.hollowstar.entity;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.BlightKind;
import net.anas.hollowstar.moves.Harm;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.moves.ShotKind;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** Something that a parasite has shot or thrown. Both sides move it, and the server corrects the way. */
public class Shot extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    /** It hangs in the air until this age. */
    private static final EntityDataAccessor<Integer> WAITS = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WEIGHT = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.FLOAT);
    private static final int LIFE = 140;

    private @Nullable Mob owner;
    private @Nullable LivingEntity prey;
    private float damage;
    private float homing;
    private double speed;
    private int turnsBack;
    private final Set<Entity> hit = new HashSet<>();

    public Shot(EntityType<? extends Shot> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void load(ShotKind kind, Mob owner, float damage) {
        this.entityData.set(KIND, kind.ordinal());
        this.entityData.set(WEIGHT, (float) kind.gravity);
        this.owner = owner;
        this.damage = damage;
    }

    /** Falls faster or slower than others of its kind. */
    public void weigh(double gravity) {
        this.entityData.set(WEIGHT, (float) gravity);
    }

    /** Turns after somebody by a share of its speed in every tick. */
    public Shot follow(LivingEntity prey, double homing) {
        this.prey = prey;
        this.homing = (float) homing;
        return this;
    }

    /** Hangs in the air for a while and then flies at where the prey is. */
    public Shot hover(LivingEntity prey, int ticks, double speed) {
        this.prey = prey;
        this.speed = speed;
        this.entityData.set(WAITS, ticks);
        return this;
    }

    /** Comes back to its owner after this many ticks and hits everybody on both ways. */
    public Shot returns(int ticks) {
        this.turnsBack = ticks;
        return this;
    }

    public ShotKind kind() {
        return ShotKind.values()[Mth.clamp(this.entityData.get(KIND), 0, ShotKind.values().length - 1)];
    }

    public boolean isWaiting() {
        return this.tickCount < this.entityData.get(WAITS);
    }

    public void faceWay() {
        Vec3 way = this.getDeltaMovement();
        if (way.lengthSqr() > 1.0E-6) {
            this.setYRot((float) Math.toDegrees(Mth.atan2(way.x, way.z)));
            this.setXRot((float) Math.toDegrees(Mth.atan2(way.y, way.horizontalDistance())));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(KIND, 0);
        data.define(WAITS, 0);
        data.define(WEIGHT, 0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount > LIFE) {
                this.discard();
                return;
            }
            this.steer();
            if (this.collide(level)) {
                return;
            }
        }
        if (this.isWaiting()) {
            return;
        }
        this.setPos(this.position().add(this.getDeltaMovement()));
        this.setDeltaMovement(this.getDeltaMovement().subtract(0, this.entityData.get(WEIGHT), 0));
        this.faceWay();
        ShotKind kind = this.kind();
        if (this.level().isClientSide() && kind.trail != null && this.tickCount % 2 == 0) {
            this.level().addParticle(kind.trail, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    private void steer() {
        if (this.speed > 0 && this.prey != null) {
            Vec3 way = this.prey.getBoundingBox().getCenter().subtract(this.position());
            if (this.isWaiting()) {
                this.setYRot((float) Math.toDegrees(Mth.atan2(way.x, way.z)));
                this.setXRot((float) Math.toDegrees(Mth.atan2(way.y, way.horizontalDistance())));
            } else {
                this.setDeltaMovement(way.normalize().scale(this.speed));
                this.speed = 0;
                this.needsSync = true;
            }
        }
        if (this.homing > 0 && this.prey != null && this.prey.isAlive()) {
            Vec3 speed = this.getDeltaMovement();
            Vec3 way = this.prey.getBoundingBox().getCenter().subtract(this.position()).normalize();
            this.setDeltaMovement(speed.add(way.scale(this.homing * (1 + this.tickCount / 30.0))).normalize().scale(Math.max(0.35, speed.length())));
            this.needsSync = true;
        }
        if (this.turnsBack > 0 && this.owner != null && this.tickCount >= this.turnsBack) {
            Vec3 way = this.owner.getBoundingBox().getCenter().subtract(this.position());
            if (this.tickCount == this.turnsBack) {
                this.hit.clear();
            }
            if (way.length() < 1.6 || !this.owner.isAlive()) {
                this.discard();
                return;
            }
            Vec3 speed = this.getDeltaMovement();
            this.setDeltaMovement(speed.scale(0.8).add(way.normalize().scale(0.25)));
            this.needsSync = true;
        }
    }

    /** Returns true when it is gone. */
    private boolean collide(ServerLevel level) {
        if (this.isRemoved()) {
            return true;
        }
        if (this.isWaiting()) {
            return false;
        }
        HitResult result = ProjectileUtil.getHitResultOnMoveVector(this, this::canHit);
        if (result.getType() == HitResult.Type.MISS) {
            return false;
        }
        if (result instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity victim) {
            this.hit.add(victim);
            if (Harm.hurt(level, victim, this, this.owner, this.damage)) {
                this.strike(level, victim);
            }
            this.playSound(this.kind().sound, 1, 0.9F + this.random.nextFloat() * 0.3F);
            if (this.turnsBack > 0) {
                return false;
            }
        } else if (this.turnsBack > 0) {
            this.turnsBack = Math.min(this.turnsBack, this.tickCount);
            this.setDeltaMovement(Vec3.ZERO);
            this.playSound(this.kind().sound, 1, 0.8F);
            return false;
        } else {
            this.land(level, result.getLocation());
        }
        this.discard();
        return true;
    }

    private boolean canHit(Entity other) {
        return other instanceof LivingEntity living && other.isPickable() && this.owner != null && !this.hit.contains(other) && Infection.isPrey(this.owner, living);
    }

    /** It has hit somebody. */
    private void strike(ServerLevel level, LivingEntity victim) {
        Vec3 way = this.getDeltaMovement();
        switch (this.kind()) {
            case ICE -> {
                victim.setTicksFrozen(Math.min(victim.getTicksFrozen() + 70, 300));
                this.give(victim, MobEffects.SLOWNESS, 60, 1);
            }
            case SPORE, VENOM, STING -> this.give(victim, MobEffects.POISON, 80, 0);
            case WEB -> this.leave(level, BlightKind.WEB, victim.position(), 1.7F, 100);
            case EMBER -> victim.igniteForSeconds(4);
            case AXE -> Harm.fling(victim, new Vec3(way.x, 0.3, way.z).scale(0.7));
            case BOLT -> {
                this.give(victim, MobEffects.SLOWNESS, 50, 6);
                Harm.fling(victim, new Vec3(way.x, 0.1, way.z).scale(0.3));
            }
            case EGG, LARVA -> this.hatch(level, this.position());
            case SOOT -> this.give(victim, MobEffects.WITHER, 80, 0);
            case SHELL -> this.give(victim, MobEffects.LEVITATION, 60, 0);
            case STAR, SKULL -> this.land(level, this.position());
            case MEAT -> this.give(victim, MobEffects.HUNGER, 160, 1);
            case GAS -> this.leave(level, BlightKind.GAS, victim.position(), 2.4F, 100);
            case POWDER -> this.leave(level, BlightKind.CHARGE, victim.position(), 2.6F, 24);
            default -> this.give(victim, MobEffects.SLOWNESS, 20, 0);
        }
    }

    /** It has hit a wall or the ground. */
    private void land(ServerLevel level, Vec3 at) {
        this.playSound(this.kind().sound, 1, 0.8F + this.random.nextFloat() * 0.3F);
        switch (this.kind()) {
            case SPORE -> this.leave(level, BlightKind.SPORES, at, 1.9F, 120);
            case VENOM -> {
                if (this.random.nextInt(3) == 0) {
                    this.leave(level, BlightKind.ACID, at, 1.3F, 80);
                }
            }
            case WEB -> this.leave(level, BlightKind.WEB, at, 1.7F, 140);
            case EMBER -> this.leave(level, BlightKind.FIRE, at, 1.1F, 70);
            case EGG, LARVA -> this.hatch(level, at);
            case STAR -> Harm.blast(level, this, this.owner, at, 2.6, this.damage);
            case SKULL -> Harm.blast(level, this, this.owner, at, 1.7, this.damage);
            case GAS -> this.leave(level, BlightKind.GAS, at, 2.4F, 120);
            case POWDER -> this.leave(level, BlightKind.CHARGE, at, 2.6F, 24);
            case TEAR -> {
                if (this.random.nextInt(4) == 0) {
                    this.leave(level, BlightKind.ACID, at, 1, 60);
                }
            }
            default -> {
            }
        }
        level.sendParticles(Moves.gore(), at.x, at.y, at.z, 5, 0.1, 0.1, 0.1, 0.05);
    }

    private void give(LivingEntity victim, Holder<MobEffect> effect, int ticks, int strength) {
        victim.addEffect(new MobEffectInstance(effect, ticks, strength), this.owner);
    }

    /** Charges burst when their time is up; everything else lies there for that long. */
    private void leave(ServerLevel level, BlightKind kind, Vec3 at, float radius, int ticks) {
        Blight blight = ModEntities.BLIGHT.create(level, EntitySpawnReason.MOB_SUMMONED);
        boolean charge = kind == BlightKind.CHARGE;
        blight.load(kind, this.owner, radius, charge ? ticks : 0, charge ? 10 : ticks, charge ? this.damage : this.damage * 0.4F);
        blight.setPos(at);
        blight.setYRot(this.random.nextFloat() * 360);
        level.addFreshEntity(blight);
    }

    private void hatch(ServerLevel level, Vec3 at) {
        if (this.owner == null || level.getEntitiesOfClass(Parasite.class, this.getBoundingBox().inflate(24), Infection::isLarva).size() >= 12) {
            return;
        }
        Parasite larva = ModEntities.PARASITES.get(ParasiteKind.LARVA).create(level, EntitySpawnReason.MOB_SUMMONED);
        larva.snapTo(at.x, at.y + 0.1, at.z, this.random.nextFloat() * 360, 0);
        larva.setDeltaMovement(0, 0.25, 0);
        level.addFreshEntity(larva);
        Infection.burst(larva, 12);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
