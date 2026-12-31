package net.anas.hollowstar.brood;

import net.anas.hollowstar.apex.Hide;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ai.EatCarcassGoal;
import net.anas.hollowstar.entity.ai.HuntGoal;
import net.anas.hollowstar.entity.ai.MarchGoal;
import net.anas.hollowstar.hive.HiveBlocks;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.Act;
import net.anas.hollowstar.moves.BlightKind;
import net.anas.hollowstar.moves.BroodBook;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/** One of the small Hollow. What it can do in a fight is in {@link BroodBook}, everything else it does is here. */
public class Brood extends Monster {
    public static final int WEAKEST = 2;
    public static final int STRONGEST = 4;

    private static final EntityDataAccessor<Integer> STRENGTH = SynchedEntityData.defineId(Brood.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(Brood.class, EntityDataSerializers.BOOLEAN);
    /** The number of the one whose face it sits on, or -1. */
    private static final EntityDataAccessor<Integer> WORN_BY = SynchedEntityData.defineId(Brood.class, EntityDataSerializers.INT);
    /** An arm of the hive that waits below the ground. */
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(Brood.class, EntityDataSerializers.BOOLEAN);

    /** How long it stays on a face, and how often somebody has to pull before it comes off. */
    public static final int CLINGS = 200;
    public static final int PULLS = 6;
    /** After this long an animal with a second face has only that one. */
    private static final int TAKES = 70;
    private static final int BITES = 20;
    private static final float PER_BITE = 2.2F;

    private static final float FOG_RADIUS = 4.5F;
    private static final double FOG_SECONDS = 14;
    /** From this far away a healer smells blood. */
    private static final double SMELLS = 12;
    private static final int TRANSFUSES = 80;
    /** As far as an arm of the hive feels steps, and how long it waits before it goes back. */
    public static final double FEELS = 9;
    private static final int WAITS = 160;
    private static final int RISES = 14;
    private static final int GROWS = 50;
    /** Planks are 3 and stone is 6. */
    private static final float SOFT = 3.5F;

    /** What closes again in every second. */
    private static final double MENDS = 0.012;
    /** A bite into a face, compared to a blow. */
    private static final float BITE = 0.25F;

    private final BroodKind kind;
    private final Hide hide = new Hide();
    /** It does not do the same twice in a row. */
    public String lastMove = "";
    private int clung;
    private int pulls;
    private boolean pulled;
    private int rests;
    private int calm;
    /** How far it stands out of the ground, from 0 to 1. Only for those who look at it. */
    private float up = 1;
    private float oldUp = 1;

    public Brood(BroodKind kind, EntityType<? extends Brood> type, Level level) {
        this.kind = kind; // the parent constructor already asks for goals and navigation
        super(type, level);
        this.applyStrength();
        if (kind.body == BroodKind.Body.FLIES) {
            this.moveControl = new FlyingMoveControl<>(this, 12, true);
            this.setNoGravity(true);
        }
        this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16); // many of them are born in a crater
        this.setPathfindingMalus(PathType.FIRE, -1);
    }

    public static AttributeSupplier.Builder createAttributes(BroodKind kind) {
        boolean heavy = kind == BroodKind.BULWARK || kind == BroodKind.QUEEN;
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health(WEAKEST)).add(Attributes.ATTACK_DAMAGE, kind.damage(WEAKEST))
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.FLYING_SPEED, kind.speed).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, heavy ? 1.1 : 0.6).add(Attributes.ARMOR, heavy ? 10 : 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.body == BroodKind.Body.STANDS ? 1 : heavy ? 0.8 : 0);
    }

    @Override
    protected void registerGoals() {
        BroodKind.Body body = this.kind.body;
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (other, level) -> Infection.isPrey(this, other)));
        if (this.kind == BroodKind.RIBTRAP) {
            return; // it lies there and does not move
        }
        this.goalSelector.addGoal(7, this.kind == BroodKind.SUNFACE ? new LookAtPlayerGoal(this, Player.class, 32, 1) : new LookAtPlayerGoal(this, Player.class, 12));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        if (body == BroodKind.Body.STANDS) {
            return;
        }
        this.goalSelector.addGoal(5, new MarchGoal(this, 1.05));
        if (body == BroodKind.Body.FLIES) {
            this.goalSelector.addGoal(3, new HuntGoal(this, 1.2));
            this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1));
            return;
        }
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(4, new EatCarcassGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        switch (body) {
            case KEEPS_AWAY -> this.goalSelector.addGoal(3, this.kind == BroodKind.HEALER ? new StandOffGoal(this, 7, 14) : new StandOffGoal(this, 5, this.kind == BroodKind.SPITTER ? 13 : 18));
            case STALKS -> this.goalSelector.addGoal(3, new StalkGoal(this));
            default -> {
                if (body == BroodKind.Body.CLIMBS) {
                    this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.42F));
                }
                this.goalSelector.addGoal(3, new MeleeAttackGoal(this, this.kind == BroodKind.BLOATER ? 1.35 : 1.15, true));
            }
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return switch (this.kind.body) {
            case CLIMBS -> new WallClimberNavigation(this, level);
            case FLIES -> new FlyingPathNavigation(this, level);
            default -> super.createNavigation(level);
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STRENGTH, WEAKEST);
        data.define(CLIMBING, false);
        data.define(WORN_BY, -1);
        data.define(BURIED, false);
    }

    // ------------------------------------------------------------ what it is

    public BroodKind kind() {
        return this.kind;
    }

    /** From 2 to 4, counted like the stages of those that were taken. */
    public int strength() {
        return Mth.clamp(this.entityData.get(STRENGTH), WEAKEST, STRONGEST);
    }

    /** What the sky sends in this phase. */
    public static int strength(Phase phase) {
        return phase.reached(Phase.HIVE_LORDS) ? 4 : phase.reached(Phase.FALLEN_VILLAGES) ? 3 : 2;
    }

    public void setStrength(int strength) {
        int now = Mth.clamp(strength, WEAKEST, STRONGEST);
        float share = this.getHealth() / this.getMaxHealth();
        this.entityData.set(STRENGTH, now);
        this.applyStrength();
        this.setHealth(this.getMaxHealth() * share);
    }

    private void applyStrength() {
        int strength = this.strength();
        boolean fresh = this.tickCount == 0;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.kind.health(strength));
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.kind.damage(strength));
        this.getAttribute(Attributes.SCALE).setBaseValue(this.kind.size);
        this.xpReward = this.kind == BroodKind.QUEEN ? 60 : 2 + 3 * strength;
        this.refreshDimensions();
        if (fresh) {
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.scalable(this.kind.width, this.isBuried() ? 0.5F : this.kind.height).withEyeHeight(this.isBuried() ? 0.4F : this.kind.height * 0.82F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (STRENGTH.equals(accessor) || BURIED.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        this.setStrength(strength(Outbreak.phase(level.getLevel())));
        this.setHealth(this.getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Stage", this.strength());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(STRENGTH, Mth.clamp(input.getIntOr("Stage", WEAKEST), WEAKEST, STRONGEST));
        float health = input.getFloatOr("Health", this.getMaxHealth());
        this.applyStrength();
        this.setHealth(health);
    }

    // ------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            LivingEntity wearer = this.wearer();
            if (wearer != null) {
                this.setPos(wearer.position().add(face(wearer, 1))); // its own place always comes too late
            }
            this.oldUp = this.up;
            this.up = Mth.approach(this.up, this.isBuried() ? 0 : 1, this.tickCount <= 1 ? 1 : 1F / (this.kind.isPlant() ? GROWS : RISES));
            return;
        }
        if (this.tickCount % 20 == 0 && this.isAlive()) { // also in the middle of a move, when it does not think
            this.heal(this.hide.mend(this.getMaxHealth(), MENDS));
        }
        if (this.kind.isPlant()) {
            this.setAggressive(this.kind == BroodKind.RIBTRAP ? Moves.isBusy(this) : this.getTarget() != null); // the trap is shut as long as this is true
        }
        if (this.kind.body == BroodKind.Body.CLIMBS) {
            this.entityData.set(CLIMBING, this.horizontalCollision && this.wearer() == null);
            this.cling((ServerLevel) this.level());
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount % 200 == 0 && strength(Outbreak.phase(level)) > this.strength()) {
            this.setStrength(strength(Outbreak.phase(level)));
        }
        switch (this.kind) {
            case HEALER -> this.smell(level);
            case TENDRIL -> this.feel(level);
            default -> {
                if (this.isBuried() && this.tickCount > RISES) {
                    this.bury(false);
                    this.playSound(ModSounds.BURROW, 0.8F, 0.6F);
                    level.sendParticles(Infection.crumbs(), this.getX(), this.getY() + 0.2, this.getZ(), 30, 0.5, 0.1, 0.5, 0.06);
                }
            }
        }
    }

    /** A blow with whatever it has. */
    void blow(ServerLevel level, LivingEntity prey) {
        this.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
        this.doHurtTarget(level, prey);
    }

    @Override
    public void swingForAttack(InteractionHand hand) {
        this.swing(hand, Parasite.STRIKE, false);
    }

    // ------------------------------------------------------------ on somebody's face

    /** Whoever wears it right now. */
    public @Nullable LivingEntity wearer() {
        int id = this.entityData.get(WORN_BY);
        return id >= 0 && this.level().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /** Whether somebody has one of these on their face. */
    public static @Nullable Brood on(LivingEntity face) {
        return face.level().getEntitiesOfClass(Brood.class, face.getBoundingBox().inflate(3), brood -> brood.entityData.get(WORN_BY) == face.getId()).stream().findAny().orElse(null);
    }

    /** Where it has to be so that its back lies on the face. */
    public static Vec3 face(LivingEntity wearer, float partialTick) {
        float yaw = wearer.getViewYRot(partialTick);
        Vec3 look = Vec3.directionFromRotation(0, yaw);
        return new Vec3(0, wearer.getEyeHeight() - 0.56, 0).add(look.scale(Math.min(wearer.getBbWidth() * 0.5, 0.42) + 0.06));
    }

    /** False if there is another one already. */
    public boolean putOn(LivingEntity prey) {
        if (this.wearer() != null || on(prey) != null || !this.isAlive()) {
            return false;
        }
        this.entityData.set(WORN_BY, prey.getId());
        this.clung = this.pulls = 0;
        this.pulled = true;
        this.setNoGravity(true);
        this.playSound(ModSounds.GRAB, 1, 1);
        if (prey instanceof ServerPlayer player) {
            Infection.sound(player, ModSounds.voice(this.getType()).cry(), 1.2F);
        }
        return true;
    }

    private void letGo(boolean hurt) {
        LivingEntity wearer = this.wearer();
        this.entityData.set(WORN_BY, -1);
        this.setNoGravity(false);
        this.rests = hurt ? 60 : 100;
        Vec3 away = wearer == null ? Vec3.ZERO : Act.flat(wearer.getLookAngle()).scale(0.45);
        this.setDeltaMovement(away.x, 0.3, away.z);
        this.needsSync = true;
        this.playSound(ModSounds.TEAR, 1, 1);
    }

    /** It breathes for you. */
    private void cling(ServerLevel level) {
        this.rests--;
        if (this.entityData.get(WORN_BY) < 0) {
            return;
        }
        LivingEntity wearer = this.wearer();
        if (wearer == null || !this.isAlive() || !Infection.isPrey(this, wearer)) {
            this.letGo(false);
            return;
        }
        Vec3 at = wearer.position().add(face(wearer, 1));
        this.setPos(at);
        this.setDeltaMovement(Vec3.ZERO);
        this.getNavigation().stop();
        this.setYRot(wearer.getYHeadRot());
        this.setYBodyRot(wearer.getYHeadRot());
        this.setYHeadRot(wearer.getYHeadRot());
        this.clung++;
        if (this.clung % BITES == 0) {
            wearer.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * BITE);
            Infection.particles(this, ModParticles.BLOOD, 5);
            this.playSound(ModSounds.EAT, 0.8F, 1.2F);
        }
        if (wearer instanceof ServerPlayer player) {
            if (this.clung % BITES == 0) {
                PlayerInfection.expose(player, PER_BITE);
            }
            boolean pull = player.isShiftKeyDown();
            if (pull && !this.pulled) {
                this.pulls++;
                this.playSound(ModSounds.STRUGGLE, 1, 1.2F);
                Infection.particles(this, ModParticles.BLOOD, 4);
            }
            this.pulled = pull;
            if (this.clung % 5 == 0) {
                player.sendOverlayMessage(Component.translatable("message.hollowstar.struggle", this.pulls, PULLS));
            }
            if (this.pulls >= PULLS) {
                this.hurtServer(level, this.damageSources().playerAttack(player), 4);
                this.letGo(true);
            }
        } else if (this.clung >= TAKES) {
            if (wearer instanceof Mob host && Infection.canTake(host)) {
                Infection.infect(host);
            }
            this.letGo(false);
        }
        if (this.clung >= CLINGS && this.wearer() != null) {
            this.letGo(false);
        }
    }

    /** Whether it wants to jump at a face now. */
    public boolean isReady() {
        return this.rests <= 0 && this.wearer() == null;
    }

    // ------------------------------------------------------------ the one with the bags

    private void smell(ServerLevel level) {
        if (--this.rests > 0 || this.tickCount % 10 != 0 || Moves.isBusy(this) || this.isNoAi()) {
            return;
        }
        Mob wounded = wounded(level, this);
        if (wounded != null) {
            this.rests = TRANSFUSES;
            Moves.begin(level, this, BroodBook.TRANSFUSION, wounded);
        }
    }

    /** The one that needs it most. Its own kind of healer comes last, and hives look after themselves. */
    public static @Nullable Mob wounded(ServerLevel level, Mob healer) {
        return level.getEntitiesOfClass(Mob.class, healer.getBoundingBox().inflate(SMELLS, 6, SMELLS), other -> other != healer && other.isAlive() && Infection.isParasite(other) && !(other instanceof HiveHeart)
                        && !Infection.isLarva(other) && !Infection.isCocoon(other) && other.getHealth() < other.getMaxHealth() * 0.85F && healer.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(other -> other.getHealth() / other.getMaxHealth() + (other instanceof Brood brood && brood.kind == BroodKind.HEALER ? 1 : 0))).orElse(null);
    }

    // ------------------------------------------------------------ the arm of a hive

    public boolean isBuried() {
        return this.entityData.get(BURIED);
    }

    /** How far it stands out of the ground, from 0 to 1. */
    public float risen(float partialTick) {
        return Mth.lerp(partialTick, this.oldUp, this.up);
    }

    /** Waits for steps above it, and dies with its hive. */
    private void feel(ServerLevel level) {
        if (this.tickCount % 10 != 0) {
            return;
        }
        if (this.getTarget() == null || !this.getTarget().isAlive() || Act.gap(this, this.getTarget()) >= FEELS) { // it has no eyes, so nothing that stands in between helps
            this.setTarget(level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(FEELS), other -> Infection.isPrey(this, other)).stream()
                    .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null));
        }
        LivingEntity prey = this.getTarget();
        boolean near = prey != null && Act.gap(this, prey) < FEELS || this.hurtTime > 0;
        this.setAggressive(near);
        this.calm = near ? 0 : this.calm + 10;
        if (this.isBuried() && near) {
            this.bury(false);
            this.playSound(ModSounds.ERUPT, 1.4F, 0.7F);
            level.sendParticles(Infection.crumbs(), this.getX(), this.getY() + 0.3, this.getZ(), 60, 0.6, 0.3, 0.6, 0.15);
        } else if (!this.isBuried() && this.calm > WAITS && !Moves.isBusy(this)) {
            this.bury(true);
            this.playSound(ModSounds.BURROW, 1, 0.7F);
        }
    }

    public void bury(boolean down) {
        this.entityData.set(BURIED, down);
        this.refreshDimensions();
    }

    @Override
    public void travel(Vec3 input) {
        if (this.kind.body == BroodKind.Body.STANDS) {
            this.setDeltaMovement(0, this.onGround() ? 0 : -0.2, 0);
            this.move(MoverType.SELF, this.getDeltaMovement());
        } else if (this.kind.body == BroodKind.Body.FLIES) {
            this.travelFlying(input, this.getSpeed() * 0.25F); // air hardly slows it down
        } else if (this.wearer() == null) {
            super.travel(input);
        }
    }

    @Override
    public boolean isPushable() {
        return this.kind.body != BroodKind.Body.STANDS && this.wearer() == null && super.isPushable();
    }

    // ------------------------------------------------------------ being hurt

    /** Whether something comes from the side that the wall covers. */
    private boolean isCovered(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        return this.kind == BroodKind.BULWARK && from != null && !source.is(DamageTypeTags.BYPASSES_ARMOR)
                && Act.flat(from.subtract(this.position())).dot(Act.flat(Vec3.directionFromRotation(0, this.yBodyRot))) > 0.35;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isCovered(source)) {
            this.playSound(ModSounds.BONE_HIT, 1.2F, 0.7F + this.random.nextFloat() * 0.2F);
            if (source.getDirectEntity() instanceof Projectile || source.is(DamageTypeTags.IS_EXPLOSION)) {
                return false;
            }
            damage *= 0.25F;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            damage *= this.kind == BroodKind.BLOATER || this.kind.isPlant() ? 2.5F : 1.5F; // what is in the bag burns well
        }
        float left = this.hide.soften(source, damage);
        boolean hurt = super.hurtServer(level, source, left);
        if (hurt) {
            this.hide.learn(source, left, this.getMaxHealth());
        }
        if (hurt && this.wearer() != null && source.getEntity() != this.wearer()) {
            this.letGo(true); // somebody else pulls it off
        }
        return hurt;
    }

    /** No poison and no spell takes hold of it. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL && super.canBeAffected(effect);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.kind == BroodKind.BLOATER && this.level() instanceof ServerLevel level && !source.is(DamageTypeTags.IS_FIRE) && !this.isOnFire()) {
            this.leak(level);
        }
    }

    /** Everything that was in the bag hangs in the air for a while. */
    public void leak(ServerLevel level) {
        Blight fog = ModEntities.BLIGHT.create(level, EntitySpawnReason.MOB_SUMMONED);
        fog.load(BlightKind.FOG, this, FOG_RADIUS, 0, (int) (FOG_SECONDS * 20), 0);
        fog.setPos(this.position());
        level.addFreshEntity(fog);
        this.playSound(ModSounds.BURST, 1.6F, 0.6F);
        Infection.burst(this, 90);
    }

    /** What it throws up goes through wood, earth and glass, but not through stone bricks and not through what somebody keeps things in. */
    public static int dissolve(ServerLevel level, Vec3 at, int most) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return 0;
        }
        int gone = 0;
        BlockPos middle = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.withinManhattan(middle, 1)) {
            BlockState state = level.getBlockState(pos);
            if (gone >= most) {
                break;
            }
            if (!state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0 && state.getBlock().getExplosionResistance() <= SOFT && !HiveBlocks.isHive(state) && !state.is(ModTags.HOLDS_APEX)) {
                level.sendParticles(ParticleTypes.ITEM_SLIME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
                level.destroyBlock(pos.immutable(), false);
                gone++;
            }
        }
        return gone;
    }

    // ------------------------------------------------------------ staying and leaving

    @Override
    public boolean removeWhenFarAway(double distance) {
        return this.kind.body != BroodKind.Body.STANDS && this.kind != BroodKind.QUEEN;
    }

    /** While it sits on somebody it only bites with what is inside. */
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity prey) {
        return this.wearer() == null && super.isWithinMeleeAttackRange(prey);
    }

    @Override
    public boolean onClimbable() {
        return this.kind.body == BroodKind.Body.CLIMBS ? this.entityData.get(CLIMBING) : super.onClimbable();
    }

    @Override
    protected void checkFallDamage(double y, boolean ground, BlockState block, BlockPos pos) {
        if (this.kind.body != BroodKind.Body.FLIES && this.kind != BroodKind.HUGGER) {
            super.checkFallDamage(y, ground, block, pos);
        }
    }

    @Override
    protected int decreaseAirSupply(int supply) {
        return supply; // it does not need any
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return this.kind.body != BroodKind.Body.STANDS && super.canUsePortal(ignorePassenger);
    }

    // ------------------------------------------------------------ what it sounds like

    @Override
    public int getAmbientSoundInterval() {
        return this.kind.isPlant() ? 300 : super.getAmbientSoundInterval(); // there are many of them in one place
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
        this.playSound(ModSounds.step(this), this.kind == BroodKind.STALKER ? 0.08F : 0.3F, this.getVoicePitch());
    }

    @Override
    public float getVoicePitch() {
        return ModSounds.depth(this, this.random);
    }

    @Override
    protected void doPush(Entity entity) {
        if (this.wearer() == null && this.kind.body != BroodKind.Body.STANDS) {
            super.doPush(entity);
        }
    }
}
