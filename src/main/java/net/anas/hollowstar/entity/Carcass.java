package net.anas.hollowstar.entity;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.taint.Creep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What is left of a mob that died near parasites. They eat it unless somebody burns it or cuts it up first. */
public class Carcass extends Entity {
    public static final int BIOMASS = 5;
    private static final int LIFETIME = 20 * 120;
    /** Ticks from one bite to the next. */
    public static final int BITE = 15;
    private static final int MEAL = 60;
    private static final int BURNS_FOR = 50;
    /** Ticks after which a block below it gets worse. */
    private static final int ROTS = 20;
    /** Without a parasite this close nothing is left behind, so normal play is not littered with bodies. */
    private static final double RANGE = 32;

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Carcass.class, EntityDataSerializers.FLOAT);

    private int age;
    private int eaten;
    private int burnt;
    private float health = 6;
    private boolean infected;
    private List<ItemStack> remains = List.of();

    public Carcass(EntityType<? extends Carcass> type, Level level) {
        super(type, level);
    }

    /** What remains comes out when somebody cuts the carcass up. */
    public static void leave(ServerLevel level, Mob dead, DamageSource cause, List<ItemStack> remains) {
        if (cause.is(DamageTypeTags.IS_FIRE) || cause.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || dead.isOnFire() || Infection.isLarva(dead)) {
            return;
        }
        boolean near = Infection.isParasite(dead) || !level.getEntitiesOfClass(Mob.class, dead.getBoundingBox().inflate(RANGE), Infection::isParasite).isEmpty();
        Carcass carcass = near ? ModEntities.CARCASS.create(level, EntitySpawnReason.TRIGGERED) : null;
        if (carcass != null) {
            carcass.entityData.set(SIZE, Mth.clamp((float) Math.sqrt(dead.getBbWidth() * dead.getBbHeight()), 0.4F, 2.2F));
            carcass.infected = Infection.isParasite(dead);
            carcass.remains = remains.stream().filter(item -> !item.isEmpty()).toList(); // an empty one cannot be saved
            carcass.snapTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0);
            level.addFreshEntity(carcass);
        }
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    /** Whether something lived in it. Then it is good for a sample. */
    public boolean isInfected() {
        return this.infected;
    }

    private void cutUp(ServerLevel level) {
        this.remains.forEach(item -> this.spawnAtLocation(level, item.copy()));
        this.remains = List.of();
        Infection.burst(this, 24);
        Infection.sound(this, ModSounds.CARVE, 1);
        this.discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(SIZE, 1F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SIZE.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(this.size());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public void tick() {
        super.tick();
        this.applyGravity();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().multiply(this.onGround() ? 0.5 : 0.95, 0.98, this.onGround() ? 0.5 : 0.95));
        if (this.level() instanceof ServerLevel level) {
            if (this.isOnFire() && ++this.burnt > BURNS_FOR) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.5), this.getZ(), 14, 0.3 * this.size(), 0.1, 0.3 * this.size(), 0.02);
                Infection.sound(this, ModSounds.BURN, 1);
                this.discard();
            } else if (++this.age > LIFETIME) {
                this.discard();
            } else if (this.infected && this.onGround() && this.age % ROTS == 0) {
                Creep.rot(level, BlockPos.containing(this.getRandomX(0.6), this.getY() - 0.2, this.getRandomZ(0.6)));
            }
        }
    }

    /** One tick of a meal. The one that takes the last bite gets the biomass. */
    public void eat(Mob eater) {
        if (this.isRemoved()) {
            return; // goals can tick once more before they notice
        }
        if (++this.eaten % BITE == 0) {
            Infection.burst(this, 6);
            Infection.sound(this, ModSounds.EAT, 0.95F);
        }
        if (this.eaten >= MEAL) {
            this.discard();
            Infection.feed(eater, BIOMASS);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FIRE) || this.isRemoved()) {
            return false; // fire works through the burning time in tick
        }
        if (source.getDirectEntity() != null && source.getDirectEntity().isOnFire()) {
            this.igniteForSeconds(5);
        }
        this.health -= damage;
        Infection.burst(this, 8);
        if (this.health <= 0 && source.getWeaponItem() != null && source.getWeaponItem().is(ModItems.DISSECTION_KNIFE)) {
            this.cutUp(level);
        } else if (this.health <= 0) {
            Infection.sound(this, ModSounds.SPLAT, 0.9F);
            this.discard();
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack item = player.getItemInHand(hand);
        if (item.is(ModItems.DISSECTION_KNIFE)) {
            if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
                this.cutUp(level);
                item.hurtAndBreak(1, player, hand);
            }
            return InteractionResult.SUCCESS;
        }
        boolean flint = item.is(Items.FLINT_AND_STEEL);
        if (!flint && !item.is(Items.FIRE_CHARGE)) {
            return super.interact(player, hand, location);
        }
        if (this.level() instanceof ServerLevel) {
            this.igniteForSeconds(8);
            Infection.sound(this, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE, 1);
            if (flint) {
                item.hurtAndBreak(1, player, hand);
            } else {
                item.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.age = input.getIntOr("Age", 0);
        this.entityData.set(SIZE, input.getFloatOr("Size", 1));
        this.infected = input.getBooleanOr("Infected", false);
        this.remains = input.listOrEmpty("Remains", ItemStack.CODEC).stream().toList();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Age", this.age);
        output.putFloat("Size", this.size());
        output.putBoolean("Infected", this.infected);
        ValueOutput.TypedOutputList<ItemStack> list = output.list("Remains", ItemStack.CODEC);
        this.remains.forEach(list::add);
    }
}
