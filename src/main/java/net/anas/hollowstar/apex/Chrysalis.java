package net.anas.hollowstar.apex;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Three bodies that melt into one. Whoever breaks it open in time only has to deal with the three. */
public class Chrysalis extends Monster {
    public static final int TIME = 300;
    private static final float FIRE = 1.5F;
    /** What is left of the bodies that are torn out of it. */
    private static final float TORN = 0.6F;

    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(Chrysalis.class, EntityDataSerializers.INT);

    private final List<CompoundTag> bodies = new ArrayList<>();
    private ApexKind kind = ApexKind.THINGS;
    /** Of the strongest one. */
    private double flesh;
    private double might;

    public Chrysalis(EntityType<? extends Chrysalis> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    /** Takes these bodies out of the world and into one skin. */
    static @Nullable Chrysalis melt(ServerLevel level, ApexKind kind, List<Mob> mobs) {
        Chrysalis chrysalis = ModEntities.CHRYSALIS.create(level, EntitySpawnReason.CONVERSION);
        if (chrysalis == null) {
            return null;
        }
        Vec3 middle = Vec3.ZERO;
        for (Mob mob : mobs) {
            middle = middle.add(mob.position().scale(1.0 / mobs.size()));
        }
        chrysalis.kind = kind;
        chrysalis.snapTo(middle.x, mobs.getFirst().getY() + 0.1, middle.z, level.getRandom().nextFloat() * 360, 0);
        for (Mob mob : mobs) {
            chrysalis.flesh = Math.max(chrysalis.flesh, mob.getMaxHealth());
            chrysalis.might = Math.max(chrysalis.might, Infection.strength(mob));
            mob.stopRiding();
            mob.ejectPassengers();
            Infection.burst(mob, 40);
            TagValueOutput body = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            if (mob.saveAsPassenger(body)) {
                chrysalis.bodies.add(body.buildResult());
            }
            mob.discard();
        }
        level.addFreshEntity(chrysalis);
        chrysalis.playSound(ModSounds.MELT, 2, 1);
        return chrysalis;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(AGE, 0);
    }

    /** From 0 to 1. */
    public float ripe(float partialTick) {
        return Mth.clamp((this.entityData.get(AGE) + partialTick) / TIME, 0, 1);
    }

    public ApexKind kind() {
        return this.kind;
    }

    public int bodies() {
        return this.bodies.size();
    }

    // ------------------------------------------------------------ it only waits

    @Override
    protected void registerGoals() {
    }

    @Override
    public void travel(Vec3 input) {
        super.travel(Vec3.ZERO);
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return this.isAlive();
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int supply) {
        return supply;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
            return;
        }
        int age = this.entityData.get(AGE) + 1;
        this.entityData.set(AGE, age);
        int left = TIME - age;
        if (age % (left < 80 ? 14 : 30) == 0) {
            this.playSound(ModSounds.COCOON_BEAT, 1.5F, 0.7F + 0.3F * age / TIME);
            Infection.particles(this, Infection.crumbs(), 6);
        }
        if (age % 45 == 20) {
            this.playSound(ModSounds.STRUGGLE, 1.3F, 0.7F + this.random.nextFloat() * 0.2F);
        }
        if (left <= 0) {
            Infection.burst(this, 220);
            this.playSound(ModSounds.HATCH, 2, 0.7F);
            this.discard();
            Apex apex = Ascent.stand(level, this.kind, Ascent.outcome(level, this.position()), this.position(), this.getYRot());
            if (apex != null) {
                apex.inherit(this.flesh, this.might);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, source.is(DamageTypeTags.IS_FIRE) ? damage * FIRE : damage);
    }

    /** They were not one yet. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            Infection.burst(this, 160);
            for (int i = 0; i < this.bodies.size(); i++) {
                Vec3 at = this.position().add(new Vec3(1.4, 0.2, 0).yRot(i * Mth.TWO_PI / this.bodies.size()));
                Entity body = EntityType.loadEntityRecursive(this.bodies.get(i), level, new EntitySpawnRequest(EntitySpawnReason.CONVERSION, false), entity -> {
                    entity.snapTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
                    return entity;
                });
                if (body instanceof LivingEntity living && level.tryAddFreshEntityWithPassengers(body)) {
                    living.setHealth(Math.max(1, Math.min(living.getHealth(), living.getMaxHealth() * TORN)));
                    living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2, false, false, false));
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, false, false));
                    living.removeAttached(ModAttachments.BIOMASS); // they have to start again
                }
            }
            this.bodies.clear();
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SPLAT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TEAR;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Ripe", this.entityData.get(AGE));
        output.putString("Kin", this.kind.name());
        output.putDouble("Flesh", this.flesh);
        output.putDouble("Might", this.might);
        output.store("Bodies", CompoundTag.CODEC.listOf(), this.bodies);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(AGE, input.getIntOr("Ripe", 0));
        String name = input.getStringOr("Kin", ApexKind.THINGS.name());
        for (ApexKind each : ApexKind.values()) {
            if (each.name().equals(name)) {
                this.kind = each;
            }
        }
        this.flesh = input.getDoubleOr("Flesh", 0);
        this.might = input.getDoubleOr("Might", 0);
        this.bodies.clear();
        input.read("Bodies", CompoundTag.CODEC.listOf()).ifPresent(this.bodies::addAll);
    }
}
