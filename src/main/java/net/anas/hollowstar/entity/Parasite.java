package net.anas.hollowstar.entity;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.ai.EatCarcassGoal;
import net.anas.hollowstar.entity.ai.MarchGoal;
import net.anas.hollowstar.entity.ai.TakeHostGoal;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A larva or a mob that a larva has taken over. The stage decides its look, size, health and damage.
 * {@link Infection} decides when it takes a host and when it evolves.
 */
public class Parasite extends Monster {
    public static final int STRIKE_TICKS = 11;
    /** Longer than a vanilla swing, so that jaws and claws can be seen opening. */
    public static final SwingAnimation STRIKE = new SwingAnimation(SwingAnimationType.WHACK, STRIKE_TICKS);

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(Parasite.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(Parasite.class, EntityDataSerializers.BOOLEAN);

    private static final int BURROW_TICKS = 60;

    private final ParasiteKind kind;
    private int burrowed;

    public Parasite(ParasiteKind kind, EntityType<? extends Parasite> type, Level level) {
        this.kind = kind; // the parent constructor already asks for goals and navigation
        super(type, level);
        this.applyStage();
        if (kind == ParasiteKind.LARVA) { // hatches among the fires of its crater
            this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16);
            this.setPathfindingMalus(PathType.FIRE, -1);
            this.setPathfindingMalus(PathType.WATER, 0);
            this.moveControl = new Swimming(this);
        }
    }

    public static AttributeSupplier.Builder createAttributes(ParasiteKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.maxHealth(1))
                .add(Attributes.ATTACK_DAMAGE, kind.attackDamage(1))
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void registerGoals() {
        if (this.kind != ParasiteKind.LARVA) { // it swims below the surface
            this.goalSelector.addGoal(1, new FloatGoal(this));
        }
        if (this.kind.leaps) {
            this.goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
        }
        if (this.kind == ParasiteKind.LARVA) {
            this.goalSelector.addGoal(2, new TakeHostGoal(this));
        } else {
            this.goalSelector.addGoal(4, new EatCarcassGoal(this));
        }
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(5, new MarchGoal(this, 1.05));
        this.goalSelector.addGoal(6, this.kind == ParasiteKind.LARVA ? new RandomStrollGoal(this, 0.8, 40) : new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Parasite.class));
        this.targetSelector.addGoal(2, this.kind == ParasiteKind.LARVA
                ? new NearestAttackableTargetGoal<>(this, Player.class, true)
                : new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (other, level) -> Infection.isPrey(this, other)));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return this.kind.climbs ? new WallClimberNavigation(this, level) : this.kind == ParasiteKind.LARVA ? new AmphibiousPathNavigation(this, level) : super.createNavigation(level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STAGE, 1);
        data.define(CLIMBING, false);
    }

    public ParasiteKind kind() {
        return this.kind;
    }

    public int stage() {
        return Mth.clamp(this.entityData.get(STAGE), 1, this.kind.stages());
    }

    public void setStage(int stage) {
        this.entityData.set(STAGE, Mth.clamp(stage, 1, this.kind.stages()));
        this.applyStage();
    }

    /** Sets size, health and damage for the current stage. A parasite that changed stage is fully healed. */
    private void applyStage() {
        int stage = this.stage();
        boolean changed = this.getAttributeBaseValue(Attributes.MAX_HEALTH) != this.kind.maxHealth(stage);
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.kind.maxHealth(stage));
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.kind.attackDamage(stage));
        this.getAttribute(Attributes.SCALE).setBaseValue(this.kind.form(stage).size());
        this.refreshDimensions();
        this.xpReward = this.kind == ParasiteKind.LARVA ? 2 : 3 + 4 * stage;
        if (changed) {
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        ParasiteKind.Form form = this.kind.form(this.stage());
        return EntityDimensions.scalable(form.width(), form.height());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (STAGE.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Stage", this.stage());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setStage(input.getIntOr("Stage", 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.kind.climbs && !this.level().isClientSide()) {
            this.entityData.set(CLIMBING, this.horizontalCollision);
        }
        if (this.kind == ParasiteKind.LARVA) {
            this.burrow();
        }
    }

    /** Holds on to a host and starts digging. Hosts that nothing can sit on are entered at once. */
    public void latchOnto(Mob host) {
        this.getNavigation().stop();
        this.playSound(ModSounds.voice(this.getType()).cry(), 1, 1.1F);
        if (!this.startRiding(host, true, true)) {
            this.enter(host);
        }
    }

    /** Runs on both sides, because the renderer shows how deep the larva is. */
    private void burrow() {
        if (!(this.getVehicle() instanceof Mob host)) {
            this.burrowed = 0;
            return;
        }
        this.burrowed++;
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
            return;
        }
        if (!Infection.canTake(host)) {
            this.stopRiding();
        } else if (this.burrowed >= BURROW_TICKS) {
            this.enter(host);
        } else if (this.burrowed % 15 == 0) {
            Infection.burst(this, 8);
            this.playSound(ModSounds.BURROW_IN, 1, 1);
        }
    }

    /** Nothing gets hold of it while it digs. Commands and the void still do. */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return super.isInvulnerableTo(level, source) || this.burrowed > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** A larva never bites what it could live in. {@link TakeHostGoal} finds those. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(this.kind == ParasiteKind.LARVA && Infection.canTake(target) ? null : target);
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return !(this.kind == ParasiteKind.LARVA && this.getVehicle() instanceof Mob) && super.isWithinMeleeAttackRange(target); // its head is inside of somebody
    }

    private void enter(Mob host) {
        this.stopRiding();
        Infection.burst(this, 20);
        Infection.infect(host);
        this.discard();
    }

    /** How deep a larva has dug into its host, from 0 to 1. */
    public float depth(float partialTick) {
        return this.burrowed == 0 ? 0 : Math.min(1, (this.burrowed + partialTick) / BURROW_TICKS);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return this.stage() < 3 || this.stage() <= Outbreak.phase(this.level()).firstStage(); // those that had time to grow stay in the world
    }

    @Override
    public boolean onClimbable() {
        return this.kind.climbs ? this.entityData.get(CLIMBING) : super.onClimbable();
    }

    @Override
    public void swingForAttack(InteractionHand hand) {
        this.swing(hand, STRIKE, false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.voice(this.getType()).idle();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.voice(this.getType()).hurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.voice(this.getType()).death();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        this.playSound(ModSounds.step(this), 0.3F, this.getVoicePitch());
    }

    @Override
    public float getVoicePitch() {
        return ModSounds.depth(this, this.random);
    }

    /** Crawls on land, and goes straight up, down and forward in water. */
    private static final class Swimming extends MoveControl<Parasite> {
        private Swimming(Parasite larva) {
            super(larva);
        }

        @Override
        public void tick() {
            if (this.operation != Operation.MOVE_TO || !this.mob.isInWater()) {
                super.tick();
                return;
            }
            this.operation = Operation.WAIT;
            Vec3 way = new Vec3(this.wantedX - this.mob.getX(), this.wantedY - this.mob.getY(), this.wantedZ - this.mob.getZ());
            this.mob.setYRot(this.rotlerp(this.mob.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 20));
            this.mob.yBodyRot = this.mob.getYRot();
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.8).add(way.normalize().scale(0.05 * this.speedModifier)));
        }
    }
}
