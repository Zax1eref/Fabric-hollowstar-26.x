package net.anas.hollowstar.apex;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.StagePowers;
import net.anas.hollowstar.moves.Act;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.outbreak.March;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * One of the Hollow: many bodies that have become one, and none of them is left. It is too large for paths: it goes straight at its prey, through
 * houses and woods and over hills. {@link Ascent} decides when there is one.
 */
public class Apex extends Monster {
    public static final int FIRST = 5;
    public static final int LAST = 7;

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(Apex.class, EntityDataSerializers.INT);

    /** The game allows no more health than this. Whatever goes beyond it makes every blow weaker instead. */
    private static final double LIMIT = 1024;
    private static final double MOST = 1400;
    /** It has to be more than the strongest of those it is made of. */
    private static final double MORE = 1.25;
    /** What closes again in every second of a fight. */
    private static final double MENDS = 0.003;

    private static final double[] ARMOUR = {6, 9, 12};
    private static final double[] STEP = {1.6, 2.1, 3.2};
    private static final int[] DEATH = {50, 70, 110};
    private static final int[] XP = {80, 180, 500};
    private static final int[] SEEN = {40, 56, 96};
    /** Ticks between two blows, and from the start of a blow until it lands. */
    private static final int[] REST = {28, 34, 46};
    private static final int[] LANDS = {8, 9, 14};
    private static final float FIRE = 1.3F;
    private static final double MEAL = 16;
    private static final int STROLL = 24;

    private final ApexKind kind;
    private final Hide hide = new Hide();
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    /** It does not do the same twice in a row. */
    public String lastMove = "";
    private int rest;
    private int lands;
    private int told;
    /** Health and damage of the strongest body in it. */
    private double flesh;
    private double might;
    /** The later the world, the harder it is. */
    private double hard = 1;
    private double thick = 1;
    private @Nullable Vec3 stroll;
    private @Nullable Carcass meal;
    /** Ticks until this lord builds another hive. */
    public int builds = 1200;

    public Apex(ApexKind kind, EntityType<? extends Apex> type, Level level) {
        this.kind = kind; // the parent constructor already asks for the size
        super(type, level);
        this.moveControl = new Weight(this);
        this.setNoGravity(kind.flies());
        this.setPersistenceRequired();
        this.applyStage();
    }

    public static AttributeSupplier.Builder createAttributes(ApexKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health(FIRST)).add(Attributes.ATTACK_DAMAGE, kind.damage(FIRST))
                .add(Attributes.MOVEMENT_SPEED, kind.speed(FIRST)).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ARMOR, ARMOUR[0]).add(Attributes.STEP_HEIGHT, STEP[0])
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (other, level) -> Infection.isPrey(this, other)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, (other, level) -> Infection.isPrey(this, other)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STAGE, FIRST);
    }

    // ------------------------------------------------------------ what it is

    public ApexKind kind() {
        return this.kind;
    }

    /** Which of the three of its kin it is, from 5 to 7. It never becomes one of the others. */
    public int stage() {
        return Mth.clamp(this.entityData.get(STAGE), FIRST, LAST);
    }

    public void setStage(int stage) {
        this.entityData.set(STAGE, Mth.clamp(stage, FIRST, LAST));
        this.applyStage();
        this.setHealth(this.getMaxHealth());
    }

    /** Whether a hive beats inside it. */
    public boolean isLord() {
        return this.stage() > FIRST;
    }

    public boolean isLast() {
        return this.stage() == LAST;
    }

    /** One of three values, for the three of each kin. */
    private double by(double[] values) {
        return values[this.stage() - FIRST];
    }

    private int by(int[] values) {
        return values[this.stage() - FIRST];
    }

    /** Nothing of what the bodies had is lost. */
    void inherit(double health, double damage) {
        this.flesh = health;
        this.might = damage;
        this.applyStage();
        this.setHealth(this.getMaxHealth());
    }

    /** It hardens with the world, as the bodies of stage 4 do. A wounded one stays as wounded as it was. */
    public void harden(double factor) {
        if (Math.abs(factor - this.hard) > 0.001) {
            float share = this.getHealth() / this.getMaxHealth();
            this.hard = factor;
            this.applyStage();
            this.setHealth(share * this.getMaxHealth());
        }
    }

    /** All the health that has to be taken from it, also what the game does not show. */
    public double toughness() {
        return Math.min(MOST, Math.max(this.kind.health(this.stage()) * this.hard, this.flesh * MORE));
    }

    private void applyStage() {
        int stage = this.stage();
        double health = Math.min(LIMIT, this.toughness());
        this.thick = health / this.toughness();
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(this.kind.damage(stage) * this.hard, this.might));
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(this.kind.speed(stage));
        this.getAttribute(Attributes.SCALE).setBaseValue(this.kind.form(stage).size());
        this.getAttribute(Attributes.ARMOR).setBaseValue(this.by(ARMOUR));
        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(this.by(STEP));
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(this.isLord() ? 1 : 0.8);
        this.xpReward = this.by(XP);
        this.refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        ApexKind.Form form = this.kind.form(this.stage());
        return EntityDimensions.scalable(form.width(), form.height()).withEyeHeight(form.height() * 0.8F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (STAGE.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    /** Each has a name of its own. */
    @Override
    protected Component getTypeName() {
        return Component.translatable(this.getType().getDescriptionId() + "." + this.stage());
    }

    // ------------------------------------------------------------ its weight

    /** Turns slowly and does not run off before it has turned. */
    private static final class Weight extends MoveControl<Apex> {
        private Weight(Apex apex) {
            super(apex);
        }

        @Override
        public void tick() {
            if (this.operation == Operation.WAIT) {
                this.mob.setZza(0);
                return;
            }
            this.operation = Operation.WAIT;
            double off = Math.abs(this.mob.face(new Vec3(this.wantedX - this.mob.getX(), 0, this.wantedZ - this.mob.getZ())));
            this.mob.setSpeed((float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * (off > 60 ? 0.25 : 1)));
        }
    }

    /** Turns towards something and returns how many degrees are left. */
    private float face(Vec3 way) {
        if (way.horizontalDistanceSqr() < 0.01) {
            return 0;
        }
        float goal = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        this.setYRot(Mth.approachDegrees(this.getYRot(), goal, 9 - this.stage()));
        this.yBodyRot = this.getYRot();
        return Mth.wrapDegrees(goal - this.getYRot());
    }

    @Override
    public void travel(Vec3 input) {
        if (!this.kind.flies()) {
            super.travel(input);
        } else {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
        }
    }

    @Override
    protected boolean omnidirectionalAirMover() {
        return this.kind.flies();
    }

    @Override
    public boolean isPushable() {
        return !this.isLord() && !this.kind.lies(this.stage()) && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isLord()) {
            super.doPush(entity);
        }
    }

    /** It walks on the bottom of the sea. */
    @Override
    public boolean isAffectedByFluids() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int supply) {
        return supply;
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
    public int getMaxHeadYRot() {
        return 50;
    }

    @Override
    protected float nextStep() {
        return this.moveDist + 1.4F * this.getBbWidth() * 0.5F;
    }

    // ------------------------------------------------------------ hunting

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity prey = this.getTarget();
        this.setAggressive(prey != null);
        this.rest--;
        if (this.lands > 0 && --this.lands == 0) {
            this.land(level);
        }
        if (prey != null) {
            this.dine(null);
            this.hunt(level, prey);
            return;
        }
        if (this.tickCount % 20 == 0 && this.meal == null) {
            this.dine(level.getEntitiesOfClass(Carcass.class, this.getBoundingBox().inflate(MEAL, 6, MEAL), food -> !food.isOnFire()).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null));
        }
        if (this.meal != null) {
            this.eat(level, this.meal);
            return;
        }
        March.Goal goal = March.goal(this);
        if (goal != null && this.position().subtract(goal.point()).horizontalDistance() > goal.near() + this.getBbWidth() * 0.5) {
            this.go(level, goal.point(), 1);
            return;
        }
        if (this.stroll == null && this.random.nextInt(160) == 0) {
            this.stroll = this.position().add(this.random.nextInt(2 * STROLL + 1) - STROLL, 0, this.random.nextInt(2 * STROLL + 1) - STROLL);
        }
        if (this.stroll != null) {
            this.go(level, this.stroll, 0.55);
            if (this.position().subtract(this.stroll).horizontalDistance() < this.getBbWidth() || this.random.nextInt(200) == 0) {
                this.stroll = null;
            }
        } else if (this.kind.flies()) {
            this.hover(level, this.position(), 0);
        }
    }

    /** How far its limbs reach. */
    private double reach() {
        return 1 + 0.35 * this.getBbWidth();
    }

    private void hunt(ServerLevel level, LivingEntity prey) {
        this.getLookControl().setLookAt(prey, 8, 20);
        double gap = Act.gap(this, prey);
        if (gap > this.reach() * 0.6) {
            this.go(level, prey.position(), 1.15);
        } else {
            this.face(prey.position().subtract(this.position()));
        }
        if (gap <= this.reach() && this.rest <= 0) {
            this.rest = this.by(REST);
            this.lands = this.by(LANDS);
            this.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
            this.playSound(ModSounds.WHOOSH, 1 + 0.4F * (this.stage() - FIRST), 0.8F - 0.1F * (this.stage() - FIRST));
        }
    }

    /** A blow of this size does not only hit one. */
    private void land(ServerLevel level) {
        Vec3 look = Act.flat(Vec3.directionFromRotation(0, this.getYRot()));
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(this.reach()), other -> Infection.isPrey(this, other) && Act.gap(this, other) <= this.reach())) {
            if (Act.gap(this, victim) < 0.5 || Act.flat(victim.position().subtract(this.position())).dot(look) > 0.2) {
                this.doHurtTarget(level, victim);
            }
        }
    }

    private void dine(@Nullable Carcass food) {
        if (food == null && this.meal != null) {
            this.removeAttached(ModAttachments.EATING);
        }
        this.meal = food;
    }

    private void eat(ServerLevel level, Carcass food) {
        if (food.isRemoved() || food.isOnFire()) {
            this.dine(null);
        } else if (!this.getBoundingBox().inflate(1).intersects(food.getBoundingBox())) {
            if (this.kind.lies(this.stage())) {
                this.dine(null); // it waits for what comes by itself
            } else {
                this.go(level, food.position(), 0.8);
            }
        } else {
            if (!this.hasAttached(ModAttachments.EATING)) {
                this.setAttached(ModAttachments.EATING, level.getGameTime() + Carcass.BITE);
            }
            food.eat(this);
        }
    }

    // ------------------------------------------------------------ getting there

    /** Straight on. Called on every tick of the way. */
    void go(ServerLevel level, Vec3 to, double speed) {
        if (this.kind.lies(this.stage())) {
            this.face(to.subtract(this.position()));
            return;
        }
        if (this.kind.flies()) {
            this.hover(level, to, speed);
        } else {
            this.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        }
        this.clear(level, Act.flat(to.subtract(this.position())));
        Vec3 now = this.getDeltaMovement();
        boolean over = !this.kind.flies() && this.horizontalCollision;
        boolean up = !this.kind.flies() && this.isInWater() && to.y > this.getY() + 2;
        if (over || up) { // what does not give way it climbs
            this.setDeltaMovement(now.x, Math.max(now.y, over ? 0.24 + 0.05 * (this.stage() - FIRST) : 0.12), now.z);
        }
    }

    /** Hangs in the air above the place and comes down to whoever it hunts. */
    private void hover(ServerLevel level, Vec3 to, double speed) {
        double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(this.getX()), Mth.floor(this.getZ()));
        boolean roof = ground > this.getY() + this.getBbHeight();
        double far = to.subtract(this.position()).horizontalDistance();
        double high = this.getTarget() != null && far < 10 ? this.getTarget().getY() + (this.isLast() ? 3.5 : 0.4) : (roof ? this.getY() : ground) + this.kind.height(this.stage());
        double rise = Math.clamp((high - this.getY()) * 0.02, -0.035, 0.035);
        Vec3 way = speed > 0 && far > 0.5 ? Act.flat(to.subtract(this.position())).scale(this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.1 * speed) : Vec3.ZERO;
        this.setDeltaMovement(this.getDeltaMovement().add(way.x, rise, way.z));
        if (speed > 0) {
            this.face(to.subtract(this.position()));
        }
    }

    /** Breaks what people have built and what has grown, but not the ground itself. Obsidian and iron hold. */
    public void clear(ServerLevel level, Vec3 way) {
        if (this.tickCount % 4 != 0 || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        AABB body = this.getBoundingBox();
        AABB front = new AABB(body.minX, body.minY + (this.kind.flies() ? 0 : 0.1), body.minZ, body.maxX, body.maxY, body.maxZ).expandTowards(way.x * 1.6, 0, way.z * 1.6);
        int most = 16 * (this.stage() - FIRST + 1);
        int heard = 0;
        for (BlockPos pos : BlockPos.betweenClosed(front)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !StagePowers.givesWay(level, state, pos)) {
                continue;
            }
            if (heard++ < 5) {
                level.destroyBlock(pos, this.random.nextInt(4) == 0, this);
            } else {
                if (this.random.nextInt(8) == 0) {
                    Block.dropResources(state, level, pos);
                }
                level.removeBlock(pos, false);
            }
            if (--most <= 0) {
                return;
            }
        }
    }

    // ------------------------------------------------------------ being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || this.kind == ApexKind.NETHER && source.is(DamageTypeTags.IS_FIRE) && source.getEntity() == null) {
            return false;
        }
        float blow = damage * (float) this.thick;
        float left = source.is(DamageTypeTags.IS_FIRE) ? this.kind == ApexKind.NETHER ? blow : blow * FIRE : this.hide.soften(source, blow);
        if (this.hide.knows(source) && source.getEntity() instanceof ServerPlayer player && this.tickCount - this.told > 200) {
            this.told = this.tickCount;
            player.sendOverlayMessage(Component.translatable("message.hollowstar.apex.used_to_it").withStyle(ChatFormatting.RED));
        }
        boolean hurt = super.hurtServer(level, source, left);
        if (hurt) {
            this.hide.learn(source, left, this.getMaxHealth());
        }
        return hurt;
    }

    /** No poison and no spell takes hold of it. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL && super.canBeAffected(effect);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level && this.isAlive() && this.tickCount % 10 == 0) {
            this.tell(level);
            if (this.tickCount % 20 == 0) { // also in the middle of a move, when it does not think
                this.heal(this.hide.mend(this.getMaxHealth(), this.getTarget() == null ? 2 * MENDS : MENDS));
            }
        }
    }

    private void tell(ServerLevel level) {
        double seen = Mth.square(this.by(SEEN));
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
            if (player.level() != level || player.distanceToSqr(this) > seen * 1.3) {
                this.bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < seen) {
                this.bar.addPlayer(player);
            }
        }
        this.bar.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0, 1));
        this.bar.setName(this.getDisplayName());
        this.bar.setColor(this.isLast() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
    }

    /** Ticks from its death until nothing is left standing. */
    public int collapse() {
        return this.by(DEATH);
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !this.dead;
        super.die(source);
        if (first && this.level() instanceof ServerLevel level) {
            Moves.stop(this);
            Ascent.fallen(level, this, source.getEntity() instanceof ServerPlayer);
        }
    }

    /** It takes its time, and it comes apart. */
    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level) {
            if (this.kind.flies() && !this.onGround()) { // nothing holds it up any more
                this.setDeltaMovement(this.getDeltaMovement().x, Math.max(-1.4, this.getDeltaMovement().y - 0.07), this.getDeltaMovement().z);
            }
            if (this.deathTime % 8 == 1) {
                Infection.burst(this, 50 + 20 * this.stage());
                this.playSound(ModSounds.SPLAT, 1.6F, 0.5F + this.random.nextFloat() * 0.2F);
            }
            if (this.deathTime >= this.collapse() && !this.isRemoved()) {
                Infection.burst(this, 300);
                this.playSound(ModSounds.SLAM, 3, 0.7F);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        this.bar.removeAllPlayers();
        if (reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
            Ascent.gone(level, this);
        }
    }

    // ------------------------------------------------------------ voice

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.voice(this.getType()).idle();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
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
        if (!this.kind.flies()) {
            this.playSound(this.isLast() ? ModSounds.STEP_GIANT : ModSounds.STEP_HEAVY, 0.8F + 0.5F * (this.stage() - FIRST), 0.95F - 0.08F * (this.stage() - FIRST) + this.random.nextFloat() * 0.1F);
        }
    }

    @Override
    public float getSoundVolume() {
        return 1.3F + 0.7F * (this.stage() - FIRST);
    }

    @Override
    public float getVoicePitch() {
        return 1.02F - 0.13F * (this.stage() - FIRST) + (this.random.nextFloat() - 0.5F) * 0.1F;
    }

    // ------------------------------------------------------------ saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Stage", this.stage());
        output.putInt("Builds", this.builds);
        output.putDouble("Flesh", this.flesh);
        output.putDouble("Might", this.might);
        output.putDouble("Hard", this.hard);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        float health = input.getFloatOr("Health", Float.MAX_VALUE);
        super.readAdditionalSaveData(input);
        this.entityData.set(STAGE, Mth.clamp(input.getIntOr("Stage", FIRST), FIRST, LAST));
        this.flesh = input.getDoubleOr("Flesh", 0);
        this.might = input.getDoubleOr("Might", 0);
        this.hard = input.getDoubleOr("Hard", 1);
        this.applyStage();
        this.setHealth(Math.min(health, this.getMaxHealth()));
        this.builds = input.getIntOr("Builds", 1200);
    }
}
