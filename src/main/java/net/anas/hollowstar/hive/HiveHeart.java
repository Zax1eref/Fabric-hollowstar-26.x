package net.anas.hollowstar.hive;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.BlightKind;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The heart of a hive. It cannot walk. It pumps flesh into the land around it, feeds whatever lives there, and
 * calls all of it when somebody hurts it. The knots at the ends of its nerves keep it alive: cut them first.
 */
public class HiveHeart extends Monster {
    public static final int OLDEST = 4;
    /** Ticks from one beat to the next. The models and the blocks of the hive use the same time. */
    public static final int BEAT = 60;
    /** The first blow comes this long after the beat has begun. */
    private static final int BLOW = 8;
    /** Below this share of its health it races. */
    private static final float PANIC = 0.35F;

    private static final int[] HEALTH = {120, 200, 320, 480};
    private static final int[] RADIUS = {7, 12, 18, 24};
    private static final int[] KNOTS = {3, 3, 4, 5};
    private static final float[] WIDTH = {2.3F, 3F, 3.7F, 4.5F};
    private static final float[] HEIGHT = {2.8F, 3.6F, 4.5F, 5.8F};
    /** What it has to swallow before it reaches the next age: a beat counts 1, a body more. */
    private static final int[] FOOD = {600, 1700, 3400};
    /** What is left of a blow while a knot still feeds it. */
    private static final float SHIELD = 0.1F;
    private static final float FIRE = 1.5F;
    private static final double CALL = 48;

    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(HiveHeart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIED = SynchedEntityData.defineId(HiveHeart.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    /** Every block of flesh that belongs to it. */
    final List<BlockPos> flesh = new ArrayList<>();
    final List<BlockPos> knots = new ArrayList<>();
    /** It had all its knots once. */
    boolean bound;
    /** How many blocks of its ribs stand. */
    int built;
    private int food;
    private int strike;
    private int gaze = 200;
    private int call;
    private int hold;
    private static final ResourceKey<LootTable> GROWN = ResourceKey.create(Registries.LOOT_TABLE, HollowStar.id("parasite/hive_growth"));

    private boolean known;
    private float flow;
    private float oldFlow;
    private float rage;
    private float oldRage;

    public HiveHeart(EntityType<? extends HiveHeart> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.applyAge(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH[0]).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(AGE, 1);
        data.define(TIED, 0);
    }

    // ------------------------------------------------------------ what it is

    /** From 1 to 4. */
    public int age() {
        return Mth.clamp(this.entityData.get(AGE), 1, OLDEST);
    }

    public void setAge(int age) {
        this.entityData.set(AGE, Mth.clamp(age, 1, OLDEST));
        this.food = age > 1 ? FOOD[Math.min(age, OLDEST) - 2] : 0;
        this.applyAge(true);
        if (this.known && this.level() instanceof ServerLevel level) {
            Hives.remember(level, this);
        }
    }

    private void applyAge(boolean heal) {
        int i = this.age() - 1;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[i]);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5 + 2 * this.age());
        this.xpReward = 40 * this.age();
        this.refreshDimensions();
        if (heal) {
            this.setHealth(this.getMaxHealth());
        }
    }

    /** How far its flesh reaches. */
    public int reach() {
        return RADIUS[this.age() - 1];
    }

    int wantedKnots() {
        return KNOTS[this.age() - 1];
    }

    /** Knots that still feed it. */
    public int tied() {
        return this.entityData.get(TIED);
    }

    public boolean panics() {
        return this.getHealth() < this.getMaxHealth() * PANIC;
    }

    /** Where in its beat it is, in ticks, only for what players see. It goes on without a jump when the heart begins to race. */
    public float flow(float partialTick) {
        return Mth.lerp(partialTick, this.oldFlow, this.flow);
    }

    /** From 0 to 1 while it has somebody to look at. */
    public float rage(float partialTick) {
        return Mth.lerp(partialTick, this.oldRage, this.rage);
    }

    private void beat() {
        boolean races = this.panics();
        long time = this.level().getGameTime() % (400L * BEAT);
        this.oldFlow = this.flow;
        this.oldRage = this.rage;
        if (this.tickCount <= 1) {
            this.flow = this.oldFlow = time;
        }
        float late = (races ? 2 * time - BLOW : time) - this.flow;
        late -= BEAT * Math.round(late / BEAT);
        this.flow += (races ? 2 : 1) + Mth.clamp(late * 0.1F, -0.6F, 0.6F);
        this.rage += ((this.isAggressive() ? 1 : 0) - this.rage) * 0.07F;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.fixed(WIDTH[this.age() - 1], HEIGHT[this.age() - 1]);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (AGE.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    // ------------------------------------------------------------ it does not move

    @Override
    public void travel(Vec3 input) {
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isAffectedByFluids() {
        return false;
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
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() { // only its eye turns
            }
        };
    }

    @Override
    public int getMaxHeadYRot() {
        return 70;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    // ------------------------------------------------------------ living

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.beat();
        }
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
            return;
        }
        if (!this.known) {
            this.known = true;
            Hives.remember(level, this);
        }
        if (this.tickCount % 10 == 0) {
            this.look(level);
        }
        long time = level.getGameTime() % BEAT;
        if (time == BLOW || this.panics() && time == BLOW + BEAT / 2) {
            this.playSound(ModSounds.HIVE_BEAT, 0.8F + 0.3F * this.age(), 1.12F - 0.07F * this.age());
        }
        if (time == BLOW) {
            this.pump(level);
        }
        this.defend(level);
    }

    /** One beat: whatever lives in the hive is fed, and the hive grows. */
    private void pump(ServerLevel level) {
        if (this.getTarget() == null || this.tied() > 0) {
            this.heal(this.age());
        }
        for (Mob kin : level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(this.reach(), 8, this.reach()), other -> other != this && Infection.isParasite(other))) {
            kin.heal(1 + this.age() * 0.5F);
        }
        this.eat(1);
        HiveGrowth.grow(level, this);
    }

    /** Something died on its flesh, or time went by. */
    public void eat(int amount) {
        this.food += amount;
        int age = this.age();
        if (age < OLDEST && this.food >= FOOD[age - 1] * Pace.slower(this.level()) && age < Hives.oldest(Outbreak.phase(this.level())) && this.getTarget() == null) {
            this.setAge(age + 1);
            this.playSound(ModSounds.HIVE_SCREAM, 2, 0.8F);
            Infection.burst(this, 120);
        }
    }

    /** Counts its knots and looks for whoever is there. */
    private void look(ServerLevel level) {
        int before = this.knots.size();
        this.knots.removeIf(pos -> level.isLoaded(pos) && !level.getBlockState(pos).is(HiveBlocks.HIVE_KNOT));
        if (this.knots.size() < before) {
            this.cut(level);
        }
        this.entityData.set(TIED, this.knots.size());

        double sight = this.reach() + 10;
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !Infection.isPrey(this, target) || this.distanceToSqr(target) > Mth.square(sight + 8)) {
            target = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(sight, 10, sight), other -> Infection.isPrey(this, other) && (other instanceof Player || this.distanceToSqr(other) < 81))
                    .stream().min(Comparator.comparingDouble(other -> this.distanceToSqr(other) * (other instanceof Player ? 0.25 : 1))).orElse(null);
            this.setTarget(target);
            this.setAggressive(target != null);
        }

        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
            if (player.level() != level || player.distanceToSqr(this) > Mth.square(sight + 12)) {
                this.bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < Mth.square(sight + 4)) {
                this.bar.addPlayer(player);
            }
        }
        this.bar.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0, 1));
        this.bar.setName(this.tied() == 0 ? this.getDisplayName() : Component.translatable("entity.hollowstar.hive_heart.tied", this.getDisplayName(), this.tied()));
        this.bar.setColor(this.tied() == 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
    }

    /** A knot was cut. It feels that. */
    private void cut(ServerLevel level) {
        this.bound = true;
        this.playSound(ModSounds.HIVE_SCREAM, 2.5F, 1.05F);
        this.hold = 40;
        this.alarm(level, this.getTarget());
        for (ServerPlayer player : this.bar.getPlayers()) {
            player.sendOverlayMessage((this.knots.isEmpty() ? Component.translatable("message.hollowstar.hive.open") : Component.translatable("message.hollowstar.hive.knots", this.knots.size())).withStyle(ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------ fighting

    private void defend(ServerLevel level) {
        LivingEntity target = this.getTarget();
        this.strike--;
        this.gaze--;
        this.call--;
        if (this.hold > 0) { // it writhes and does nothing else
            this.hold--;
            return;
        }
        if (target == null || !target.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        this.getLookControl().setLookAt(target, 6, 6);
        int age = this.age();
        if (this.gaze <= 0 && age >= 3 && target instanceof ServerPlayer player && this.distanceTo(target) < 26 && this.hasLineOfSight(target)) {
            this.gaze = 380 - 60 * age;
            this.playSound(ModSounds.GAZE, 1.6F, 0.7F);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false, false));
            PlayerInfection.expose(player, age);
        }
        if (this.strike > 0) {
            return;
        }
        double near = this.getBbWidth() / 2 + 2.4;
        List<LivingEntity> close = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.4, 0.5, 2.4), other -> Infection.isPrey(this, other) && this.distanceToSqr(other.getX(), this.getY(), other.getZ()) < Mth.square(near + other.getBbWidth() / 2));
        if (!close.isEmpty()) { // the ribs close
            this.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
            this.playSound(ModSounds.SNAP, 1.4F, 0.6F);
            for (LivingEntity victim : close) {
                this.doHurtTarget(level, victim);
                Vec3 away = victim.position().subtract(this.position()).multiply(1, 0, 1).normalize();
                victim.push(away.x * 0.9, 0.35, away.z * 0.9);
                victim.needsSync = true;
                victim.syncVelocity = true;
            }
            this.strike = 34;
            return;
        }
        if (this.distanceTo(target) > this.reach() + 8) {
            return;
        }
        this.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
        BlightKind[] kinds = age >= 3 ? new BlightKind[]{BlightKind.ROOT, BlightKind.TEETH, BlightKind.LIMB, BlightKind.HAND, BlightKind.BONE} : new BlightKind[]{BlightKind.ROOT, BlightKind.TEETH, BlightKind.BONE};
        BlightKind kind = kinds[this.random.nextInt(kinds.length)];
        Vec3 ahead = target.position().add(target.getKnownMovement().multiply(12, 0, 12));
        for (int i = 0; i < 1 + age / 2 + (this.panics() ? 1 : 0); i++) {
            Vec3 at = i == 0 ? target.position() : i == 1 ? ahead : ahead.add((this.random.nextDouble() - 0.5) * 7, 0, (this.random.nextDouble() - 0.5) * 7);
            this.erupt(level, kind, at, 1.2F + 0.15F * age, 24 + 5 * i);
        }
        this.strike = (this.panics() ? 60 : 88) - 7 * age;
    }

    private void erupt(ServerLevel level, BlightKind kind, Vec3 at, float radius, int delay) {
        BlockPos.MutableBlockPos ground = BlockPos.containing(at.x, at.y + 1, at.z).mutable();
        for (int i = 0; i < 8 && level.getBlockState(ground).getCollisionShape(level, ground).isEmpty(); i++) {
            ground.move(Direction.DOWN);
        }
        double top = ground.getY() + Math.max(0, level.getBlockState(ground).getCollisionShape(level, ground).max(Direction.Axis.Y));
        Blight blight = ModEntities.BLIGHT.create(level, EntitySpawnReason.MOB_SUMMONED);
        blight.load(kind, this, radius, delay, 22, 3 + 1.5F * this.age());
        blight.setPos(at.x, top, at.z);
        blight.setYRot(this.random.nextFloat() * 360);
        level.addFreshEntity(blight);
    }

    /** Everything in the hive wakes up and comes. */
    void alarm(ServerLevel level, @Nullable LivingEntity enemy) {
        if (this.call > 0) {
            return;
        }
        this.call = 200;
        this.playSound(ModSounds.HIVE_CALL, 2, 1);
        if (enemy == null) {
            return;
        }
        for (Mob kin : level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(CALL, 24, CALL), other -> other != this && Infection.isParasite(other))) {
            if (kin.getTarget() == null && Infection.isPrey(kin, enemy)) {
                kin.setTarget(enemy);
            }
        }
        if (Hunts.crowd(level, this) < Outbreak.phase(level).crowd) {
            HiveGrowth.openSacs(level, this, enemy.blockPosition(), 1 + this.age());
        }
    }

    /** Somebody tears at the flesh of the hive. */
    public void disturbed(ServerLevel level, @Nullable LivingEntity by) {
        if (by != null && Infection.isPrey(this, by)) {
            this.setTarget(by);
            this.setAggressive(true);
            this.alarm(level, by);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            damage *= FIRE;
        }
        boolean whole = this.tied() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (whole) {
            damage *= SHIELD;
            if (source.getEntity() instanceof ServerPlayer player) {
                player.sendOverlayMessage(Component.translatable("message.hollowstar.hive.shielded", this.tied()).withStyle(ChatFormatting.RED));
            }
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isAlive() && source.getEntity() instanceof LivingEntity enemy) {
            this.disturbed(level, enemy);
        }
        return hurt;
    }

    // ------------------------------------------------------------ dying

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            HiveGrowth.wither(level, this);
            for (int i = 1; i < this.age(); i++) {
                this.dropFromLootTable(level, source, source.getEntity() instanceof ServerPlayer, GROWN, item -> this.spawnAtLocation(level, item));
            }
            Hives.died(level, this, source.getEntity() instanceof ServerPlayer);
        }
    }

    /** It takes its time. */
    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level) {
            if (this.deathTime % 9 == 1) {
                Infection.burst(this, 60);
                this.playSound(ModSounds.SPLAT, 1.6F, 0.6F + this.random.nextFloat() * 0.2F);
            }
            if (this.deathTime >= Hives.DEATH && !this.isRemoved()) {
                Infection.burst(this, 260);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
            Hives.forget(level, this.blockPosition());
        }
        super.remove(reason);
        this.bar.removeAllPlayers();
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        this.bar.removeAllPlayers();
    }

    // ------------------------------------------------------------ voice

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.HIVE_BREATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 180;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.HIVE_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    @Override
    public float getVoicePitch() {
        return 1.1F - 0.07F * this.age() + (this.random.nextFloat() - 0.5F) * 0.1F;
    }

    // ------------------------------------------------------------ saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Age", this.age());
        output.putInt("Food", this.food);
        output.putInt("Built", this.built);
        output.putBoolean("Bound", this.bound);
        output.putIntArray("Flesh", this.pack(this.flesh));
        output.putIntArray("Knots", this.pack(this.knots));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        float health = input.getFloatOr("Health", Float.MAX_VALUE);
        super.readAdditionalSaveData(input);
        this.entityData.set(AGE, Mth.clamp(input.getIntOr("Stage", input.getIntOr("Age", 1)), 1, OLDEST)); // a stage comes only from an egg or a command
        this.applyAge(false);
        this.setHealth(Math.min(health, this.getMaxHealth()));
        this.food = input.getIntOr("Food", this.age() > 1 ? FOOD[this.age() - 2] : 0);
        this.built = input.getIntOr("Built", 0);
        this.bound = input.getBooleanOr("Bound", false);
        this.unpack(input.getIntArray("Flesh").orElse(new int[0]), this.flesh);
        this.unpack(input.getIntArray("Knots").orElse(new int[0]), this.knots);
        this.entityData.set(TIED, this.knots.size());
    }

    /** Places as seen from the heart, one byte for each axis. */
    private int[] pack(List<BlockPos> places) {
        BlockPos at = this.blockPosition();
        return places.stream().mapToInt(pos -> pos.getX() - at.getX() + 128 | pos.getY() - at.getY() + 128 << 8 | pos.getZ() - at.getZ() + 128 << 16).toArray();
    }

    private void unpack(int[] places, List<BlockPos> into) {
        BlockPos at = this.blockPosition();
        into.clear();
        for (int place : places) {
            into.add(at.offset((place & 255) - 128, (place >> 8 & 255) - 128, (place >> 16 & 255) - 128));
        }
    }

    /** The whole of it, with the vessels. */
    public AABB outline() {
        return this.getBoundingBox().inflate(0.45 * this.getBbWidth(), 0, 0.45 * this.getBbWidth()).expandTowards(0, 0.4 * this.getBbHeight(), 0);
    }

    static boolean fits(ServerLevel level, BlockPos pos) {
        AABB room = new AABB(pos).inflate(1.6, 0, 1.6).expandTowards(0, 2.4, 0).move(0, 0.05, 0);
        return level.noCollision(room) && !level.containsAnyLiquid(room);
    }

    static @Nullable HiveHeart plant(ServerLevel level, BlockPos pos, int age) {
        HiveHeart heart = ModEntities.HIVE_HEART.create(level, EntitySpawnReason.EVENT);
        if (heart == null) {
            return null;
        }
        float turn = level.getRandom().nextInt(4) * 90;
        heart.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, turn, 0);
        heart.setYBodyRot(turn);
        heart.setYHeadRot(turn);
        heart.setAge(age);
        level.addFreshEntity(heart);
        return heart;
    }
}
