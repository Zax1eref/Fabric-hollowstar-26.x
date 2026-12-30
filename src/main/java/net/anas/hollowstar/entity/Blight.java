package net.anas.hollowstar.entity;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.BlightKind;
import net.anas.hollowstar.moves.Harm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A place that a special move has made dangerous: a puddle, a trap, or something that breaks out of the ground. */
public class Blight extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Blight.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Blight.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> STARTS_AT = SynchedEntityData.defineId(Blight.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Blight.class, EntityDataSerializers.INT);
    private static final int BEAT = 10;
    /** Infection for each breath of fog, and how much armour suffers for each beat in acid. */
    private static final float FOG = 1.1F;
    private static final int ARMOUR = 3;
    private static final Vec3 STICKY = new Vec3(0.25, 0.3, 0.25);

    private @Nullable Mob owner;
    private float damage;
    private boolean done;

    public Blight(EntityType<? extends Blight> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * @param delay ticks of warning before it does anything
     * @param life  ticks that it lasts after that
     */
    public void load(BlightKind kind, @Nullable Mob owner, float radius, int delay, int life, float damage) {
        this.entityData.set(KIND, kind.ordinal());
        this.entityData.set(RADIUS, radius);
        this.entityData.set(STARTS_AT, this.level().getGameTime() + delay);
        this.entityData.set(LIFE, life);
        this.owner = owner;
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(KIND, 0);
        data.define(RADIUS, 1F);
        data.define(STARTS_AT, 0L);
        data.define(LIFE, 20);
    }

    public BlightKind kind() {
        return BlightKind.values()[Mth.clamp(this.entityData.get(KIND), 0, BlightKind.values().length - 1)];
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    /** Ticks since it became dangerous, below 0 during the warning. */
    public float age(float partialTick) {
        return this.level().getGameTime() - this.entityData.get(STARTS_AT) + partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        int age = (int) this.age(0);
        BlightKind kind = this.kind();
        if (kind == BlightKind.WEB) {
            this.stick();
        }
        if (!(this.level() instanceof ServerLevel level)) {
            this.dust(kind, age);
            return;
        }
        if (this.tickCount == 1 && age < -4 && kind.shape != BlightKind.Shape.TRAP) {
            this.playSound(ModSounds.WARN, 0.8F, 0.85F + this.random.nextFloat() * 0.3F);
        }
        if (age > this.life()) {
            this.discard();
        } else if (age < 0) {
            return;
        }
        switch (kind.shape) {
            case POOL -> {
                if (this.tickCount % BEAT == 0) {
                    this.soak(level, kind);
                }
            }
            case TRAP -> {
                if (kind == BlightKind.CHARGE || !this.within(this.radius() * 0.7, 1.2).isEmpty()) {
                    this.burst(level, kind);
                }
            }
            default -> {
                if (!this.done) {
                    this.done = true;
                    this.erupt(level, kind);
                }
            }
        }
    }

    /** Prey whose feet are in reach. */
    private List<LivingEntity> within(double reach, double height) {
        if (this.owner == null) {
            return List.of();
        }
        AABB box = new AABB(this.position(), this.position()).inflate(reach, 0, reach).expandTowards(0, height, 0).expandTowards(0, -0.8, 0);
        return this.level().getEntitiesOfClass(LivingEntity.class, box, other -> {
            double x = Math.max(0, Math.abs(other.getX() - this.getX()) - other.getBbWidth() / 2);
            double z = Math.max(0, Math.abs(other.getZ() - this.getZ()) - other.getBbWidth() / 2);
            return x * x + z * z <= reach * reach && Infection.isPrey(this.owner, other);
        });
    }

    /** Both sides do this, because players move on their own computer. Parasites walk over their own webs. */
    private void stick() {
        AABB box = new AABB(this.position(), this.position()).inflate(this.radius(), 0, this.radius()).expandTowards(0, 1, 0).expandTowards(0, -0.5, 0);
        for (LivingEntity other : this.level().getEntitiesOfClass(LivingEntity.class, box, other -> !Infection.isParasite(other))) {
            if (other.distanceToSqr(this.getX(), other.getY(), this.getZ()) < Mth.square(this.radius() + 0.2) && !(other instanceof Player player && (player.getAbilities().flying || player.isSpectator()))) {
                other.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), STICKY);
            }
        }
    }

    /** Acid out of a stomach eats more than skin. */
    private boolean digests() {
        return this.owner instanceof Brood brood && brood.kind() == BroodKind.SPITTER;
    }

    private void soak(ServerLevel level, BlightKind kind) {
        if (kind == BlightKind.ACID && this.digests() && this.tickCount % (4 * BEAT) == 0 && Brood.dissolve(level, this.position().add(0, -0.4, 0), 2) > 0) {
            this.playSound(ModSounds.SIZZLE, 1, 0.8F);
            if (level.getBlockState(BlockPos.containing(this.position().add(0, -0.4, 0))).isAir()) {
                this.setPos(this.position().add(0, -1, 0)); // it goes down with the floor
            }
        }
        if (kind == BlightKind.SPORES) { // the brood breathes it like air
            for (Mob kin : level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(this.radius(), 1, this.radius()), Infection::isParasite)) {
                kin.heal(1);
            }
        }
        for (LivingEntity victim : this.within(this.radius(), kind == BlightKind.GAS || kind == BlightKind.FOG ? 2.5 : 0.8)) {
            switch (kind) {
                case ACID -> {
                    Harm.hurt(level, victim, this, this.owner, this.damage);
                    this.give(victim, MobEffects.SLOWNESS, 25, 0);
                    if (this.digests()) {
                        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                            ItemStack worn = victim.getItemBySlot(slot);
                            if (slot.isArmor() && worn.isDamageableItem()) {
                                worn.hurtAndBreak(ARMOUR, victim, slot);
                            }
                        }
                    }
                }
                case SPORES -> this.give(victim, MobEffects.POISON, 60, 0);
                case FOG -> {
                    this.give(victim, MobEffects.NAUSEA, 100, 0);
                    if (victim instanceof ServerPlayer player) {
                        PlayerInfection.expose(player, FOG);
                    } else if (victim instanceof Mob host && this.random.nextInt(8) == 0) {
                        Infection.infect(host);
                    }
                }
                case FIRE -> victim.igniteForSeconds(3);
                case FROST -> {
                    victim.setTicksFrozen(Math.min(victim.getTicksFrozen() + 50, 300));
                    this.give(victim, MobEffects.SLOWNESS, 30, 1);
                }
                case INK -> this.give(victim, MobEffects.BLINDNESS, 50, 0);
                case GAS -> {
                    this.give(victim, MobEffects.NAUSEA, 100, 0);
                    this.give(victim, MobEffects.POISON, 45, 0);
                }
                case SOOT -> this.give(victim, MobEffects.WITHER, 50, 0);
                case SLIME -> this.give(victim, MobEffects.SLOWNESS, 25, 3);
                case VOID -> {
                    Harm.hurt(level, victim, this, this.owner, this.damage);
                    this.give(victim, MobEffects.DARKNESS, 60, 0);
                }
                default -> {
                }
            }
        }
    }

    private void burst(ServerLevel level, BlightKind kind) {
        if (kind == BlightKind.MINE) {
            this.playSound(ModSounds.BURST, 1.2F, 0.9F);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 0.5, this.getZ(), 60, this.radius() * 0.5, 0.5, this.radius() * 0.5, 0.05);
            for (LivingEntity victim : this.within(this.radius(), 2)) {
                Harm.hurt(level, victim, this, this.owner, this.damage);
                this.give(victim, MobEffects.POISON, 100, 1);
            }
        } else {
            Harm.blast(level, this, this.owner, this.position().add(0, 0.4, 0), this.radius(), this.damage);
        }
        this.discard();
    }

    private void erupt(ServerLevel level, BlightKind kind) {
        if (kind == BlightKind.MARK) {
            return;
        }
        SoundEvent sound = switch (kind) {
            case ICE -> ModSounds.ICE;
            case ROOT -> ModSounds.ROOTS;
            case HAND -> ModSounds.HANDS;
            case STONE -> ModSounds.STONE;
            case CORAL -> ModSounds.STALKS;
            case TEETH -> ModSounds.TEETH;
            case MAW -> ModSounds.MAW;
            case WORM -> ModSounds.WORM;
            case WOUND -> ModSounds.WOUND;
            case LIMB -> ModSounds.LIMB;
            case SPEAR -> ModSounds.SPEAR;
            default -> ModSounds.ERUPT;
        };
        this.playSound(sound, 1.1F, 0.7F + this.random.nextFloat() * 0.3F);
        if (kind.shape == BlightKind.Shape.ERUPTION || kind.shape == BlightKind.Shape.DROP) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.floor()), this.getX(), this.getY() + 0.2, this.getZ(), (int) (14 * this.radius()), this.radius() * 0.4, 0.2, this.radius() * 0.4, 0.15);
        }
        for (LivingEntity victim : this.within(this.radius(), kind.shape == BlightKind.Shape.DROP ? 8 : 2.4)) {
            if (!Harm.hurt(level, victim, this, this.owner, this.damage)) {
                continue;
            }
            level.sendParticles(ModParticles.BLOOD, victim.getX(), victim.getY(0.5), victim.getZ(), 10, 0.2, 0.3, 0.2, 0.1);
            switch (kind) {
                case ICE -> {
                    victim.setTicksFrozen(Math.min(victim.getTicksFrozen() + 100, 300));
                    Harm.fling(victim, new Vec3(0, 0.5, 0));
                }
                case ROOT -> this.give(victim, MobEffects.SLOWNESS, 40, 6);
                case HAND -> this.give(victim, MobEffects.SLOWNESS, 30, 6);
                case CORAL -> this.give(victim, MobEffects.POISON, 80, 0);
                case TEETH -> this.give(victim, MobEffects.SLOWNESS, 35, 6);
                case MAW -> {
                    this.give(victim, MobEffects.WITHER, 60, 0);
                    this.give(victim, MobEffects.SLOWNESS, 30, 2);
                }
                case WORM -> {
                    this.give(victim, MobEffects.BLINDNESS, 40, 0);
                    Harm.fling(victim, new Vec3(0, 0.85, 0));
                }
                case WOUND -> this.give(victim, MobEffects.DARKNESS, 60, 0);
                case LIMB -> {
                    this.give(victim, MobEffects.DARKNESS, 60, 0);
                    Harm.fling(victim, new Vec3(0, 0.7, 0));
                }
                default -> Harm.fling(victim, new Vec3(0, 0.55, 0));
            }
        }
    }

    private void give(LivingEntity victim, Holder<MobEffect> effect, int ticks, int strength) {
        victim.addEffect(new MobEffectInstance(effect, ticks, strength), this.owner);
    }

    public BlockState floor() {
        BlockState state = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.4, this.getZ()));
        return state.isAir() || !state.getFluidState().isEmpty() ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : state;
    }

    private void dust(BlightKind kind, int age) {
        double angle = this.random.nextDouble() * Math.PI * 2;
        double r = this.radius() * Math.sqrt(this.random.nextDouble());
        double x = this.getX() + Math.cos(angle) * r;
        double z = this.getZ() + Math.sin(angle) * r;
        if (age < 0 && kind != BlightKind.CHARGE && kind != BlightKind.MINE) {
            if (kind.shape == BlightKind.Shape.DROP) { // it drips on you before it comes
                if (this.random.nextInt(3) == 0) {
                    this.level().addParticle(ModParticles.BLOOD, x, this.getY() + 6, z, 0, -0.3, 0);
                }
                return;
            }
            this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, this.floor()), x, this.getY() + 0.1, z, 0, 0.1, 0);
        } else if (kind.dust != null && this.random.nextInt(kind == BlightKind.INK || kind == BlightKind.VOID ? 5 : 2) == 0) {
            this.level().addParticle(kind.dust, x, this.getY() + 0.15 + this.random.nextDouble() * (kind == BlightKind.GAS || kind == BlightKind.FOG ? 1.8 : 0.3), z, 0, 0.02, 0);
        }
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
