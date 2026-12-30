package net.anas.hollowstar.mind;

import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.apex.Hide;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.StagePowers;
import net.anas.hollowstar.moves.Act;
import net.anas.hollowstar.moves.Moves;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The star that has hung over the world since the first day. It has six arms, one made of each kin, and it can do with every
 * arm what that kin can do. Every sixth part of its health costs it one of them, the one that is nearest to whoever struck,
 * and what was in that arm goes on living. In the end there is only the eye.
 */
public class HiveMind extends Monster {
    /** Counts like a stage for everything that goes by strength. */
    public static final int STRENGTH = 8;
    public static final int ARMS = ApexKind.values().length;
    private static final int ALL = (1 << ARMS) - 1;
    public static final int COLLAPSE = 372;
    /** On the way there: nothing holds it in the air any more, it hits the ground, its eye gives way, and it begins to swallow itself. */
    public static final int LETS_GO = 74;
    public static final int LANDS = 98;
    public static final int BURSTS = 240;
    public static final int SWALLOWS = 304;
    /** The spikes round its eye that are still up when it has landed. */
    private static final int CROWN = 12;
    /** The middle of the eye, as a share of its height. */
    public static final double EYE = 0.77;

    /** Where the arms are, seen from behind it, in degrees to its left from the top. In the order of {@link ApexKind}, as in tools/mob_models/hivemind.py. */
    private static final double[] SIDE = {84, -128, -38, 140, 34, -84};

    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(HiveMind.class, EntityDataSerializers.INT);

    private static final float HARD = 0.6F;
    private static final float DOWN = 1.6F;
    private static final int KNEES = 90;
    private static final double SEEN = 110;
    /** It goes back up after nobody was there for so long. */
    private static final int BORED = 1200;
    private static final int CROWD = 24;

    private static final Map<ApexKind, List<EntityType<? extends Mob>>> INSIDE = new EnumMap<>(Map.of(
            ApexKind.PEOPLE, List.of(EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.SKELETON),
            ApexKind.BEASTS, List.of(EntityTypes.WOLF, EntityTypes.PIG, EntityTypes.COW),
            ApexKind.WINGS, List.of(EntityTypes.PARROT, EntityTypes.BEE, EntityTypes.PARROT),
            ApexKind.WATER, List.of(EntityTypes.DROWNED, EntityTypes.FROG, EntityTypes.DROWNED),
            ApexKind.NETHER, List.of(EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.WITHER_SKELETON, EntityTypes.MAGMA_CUBE),
            ApexKind.THINGS, List.of(EntityTypes.VILLAGER, EntityTypes.CREEPER, EntityTypes.SPIDER)));

    private final Hide hide = new Hide();
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
    public String lastMove = "";
    private int rest;
    private int lands;
    private int told;
    private int alone;
    /** Ticks for which it lies on its roots and can be hurt. */
    private int down;
    private boolean falling;
    private double floor;
    private @Nullable Vec3 stroll;

    /** On the client: the age at which each arm came off, or 0. */
    private final int[] torn = new int[ARMS];
    private int shown = ALL;
    private boolean seen;

    public HiveMind(EntityType<? extends HiveMind> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.xpReward = 1500;
        this.bar.setDarkenScreen(true);
        this.refreshDimensions(); // its size is there from the start, so nothing else would do it
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, 44).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 72)
                .add(Attributes.ARMOR, 14).add(Attributes.SCALE, 2).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_KNOCKBACK, 1.6);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (other, level) -> Infection.isPrey(this, other)));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, (other, level) -> Infection.isPrey(this, other)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LEFT, ALL);
    }

    // ------------------------------------------------------------ its arms

    public boolean has(ApexKind kin) {
        return (this.entityData.get(LEFT) & 1 << kin.ordinal()) != 0;
    }

    public int arms() {
        return Integer.bitCount(this.entityData.get(LEFT) & ALL);
    }

    public Vec3 eye() {
        return new Vec3(this.getX(), this.getY(EYE), this.getZ());
    }

    /** How long ago this arm came off, or below 0 while it is there. For the client. */
    public float torn(int arm, float partialTick) {
        return (this.shown & 1 << arm) != 0 ? -1 : this.torn[arm] == 0 ? 1000 : this.tickCount - this.torn[arm] + partialTick;
    }

    /** Where an arm begins, around the eye. */
    private Vec3 root(ApexKind kin, double far) {
        double side = Math.toRadians(SIDE[kin.ordinal()]);
        Vec3 look = Vec3.directionFromRotation(0, this.yBodyRot);
        Vec3 left = new Vec3(look.z, 0, -look.x);
        return this.eye().add(left.scale(Math.sin(side) * far)).add(0, Math.cos(side) * far, 0);
    }

    /** With so much health it keeps so many arms. The last two go together. */
    private int keeps() {
        int part = Mth.ceil(this.getHealth() / this.getMaxHealth() * ARMS - 0.001F);
        return part <= 1 ? 0 : Math.min(ARMS, part);
    }

    /** Tears one off, and those who were in it are free. */
    public void tear(ServerLevel level, ApexKind kin) {
        if (!this.has(kin)) {
            return;
        }
        this.entityData.set(LEFT, this.entityData.get(LEFT) & ~(1 << kin.ordinal()));
        Vec3 at = this.root(kin, 6);
        level.sendParticles(ModParticles.BLOOD, at.x, at.y, at.z, 120, 1.4, 1.4, 1.4, 0.3);
        level.sendParticles(Infection.crumbs(), at.x, at.y, at.z, 160, 1.6, 1.6, 1.6, 0.2);
        level.playSound(null, at.x, at.y, at.z, ModSounds.ARM_TORN, this.getSoundSource(), 4, 0.95F + this.random.nextFloat() * 0.1F);
        Vec3 out = Act.flat(at.subtract(this.position()));
        for (int i = 0; i < 6; i++) {
            this.spawnAtLocation(level, new ItemStack(i < 3 ? ModItems.INFECTED_TISSUE : i < 5 ? ModItems.MUTATED_BONE : ModItems.CHITIN_PLATE));
        }
        int crowd = level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(48), Infection::isParasite).size();
        for (EntityType<? extends Mob> type : INSIDE.get(kin)) {
            if (crowd++ >= CROWD) {
                break;
            }
            Mob body = type.create(level, EntitySpawnReason.EVENT);
            if (body != null) {
                body.snapTo(at.x + (this.random.nextDouble() - 0.5) * 3, this.getY() + 1.5, at.z + (this.random.nextDouble() - 0.5) * 3, this.random.nextFloat() * 360, 0);
                level.addFreshEntity(body);
                Mob taken = Infection.take(body, 3);
                taken.setDeltaMovement(out.x * 0.5, 0.35, out.z * 0.5);
                if (this.getTarget() != null) {
                    taken.setTarget(this.getTarget());
                }
            }
        }
    }

    /** Takes away what its health no longer pays for. The attacker decides which one. */
    private void lose(ServerLevel level, @Nullable Entity attacker) {
        boolean lost = false;
        while (this.arms() > this.keeps()) {
            Vec3 from = attacker == null ? this.position().add(Vec3.directionFromRotation(0, this.random.nextFloat() * 360).scale(8)) : attacker.position();
            ApexKind nearest = null;
            for (ApexKind kin : ApexKind.values()) {
                if (this.has(kin) && (nearest == null || this.root(kin, 9).multiply(1, 0, 1).distanceToSqr(from.multiply(1, 0, 1)) < this.root(nearest, 9).multiply(1, 0, 1).distanceToSqr(from.multiply(1, 0, 1)))) {
                    nearest = kin;
                }
            }
            this.tear(level, nearest);
            lost = true;
        }
        if (lost) {
            this.down = KNEES;
            this.lands = 0;
            Moves.stop(this);
            this.playSound(ModSounds.voice(this.getType()).cry(), 5, this.arms() == 0 ? 1.15F : 0.9F);
            if (this.arms() == 0) {
                this.tellAll("message.hollowstar.mind.eye");
            }
        }
    }

    public boolean isDown() {
        return this.down > 0;
    }

    private void tellAll(String key) {
        this.bar.getPlayers().forEach(player -> player.sendOverlayMessage(Component.translatable(key).withStyle(ChatFormatting.RED)));
    }

    // ------------------------------------------------------------ how it hangs there

    /** It begins high up and comes down to this height. */
    void fall(double floor) {
        this.falling = true;
        this.floor = floor;
    }

    public boolean isFalling() {
        return this.falling;
    }

    @Override
    public void travel(Vec3 input) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.88));
    }

    @Override
    protected boolean omnidirectionalAirMover() {
        return true;
    }

    /** Turns towards something, slowly. */
    private void face(Vec3 way) {
        if (way.horizontalDistanceSqr() > 0.01) {
            this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, this.arms() == 0 ? 5 : 2.6F));
            this.yBodyRot = this.getYRot();
        }
    }

    private void drift(ServerLevel level, @Nullable Vec3 to, double speed) {
        int x = Mth.floor(this.getX()), z = Mth.floor(this.getZ());
        double ground = this.getY() - 40;
        for (int i = 0; i < 5; i++) {
            ground = Math.max(ground, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + (i == 1 ? 2 : i == 2 ? -2 : 0), z + (i == 3 ? 2 : i == 4 ? -2 : 0)));
        }
        double high = ground + (this.isDown() ? -1.6 : 0.3 + 0.25 * Math.sin(this.tickCount * 0.05));
        double rise = Math.clamp((high - this.getY()) * 0.03, -0.05, 0.05);
        Vec3 way = to == null ? Vec3.ZERO : Act.flat(to.subtract(this.position())).scale(this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.1 * speed);
        this.setDeltaMovement(this.getDeltaMovement().add(way.x, rise, way.z));
        if (to != null) {
            this.face(to.subtract(this.position()));
            this.clear(level, way.normalize());
        }
    }

    /** What stands in its way was only built. */
    private void clear(ServerLevel level, Vec3 way) {
        if (this.tickCount % 4 != 0 || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        AABB body = this.getBoundingBox();
        int most = 40;
        for (BlockPos pos : BlockPos.betweenClosed(new AABB(body.minX, body.minY + 0.1, body.minZ, body.maxX, body.maxY, body.maxZ).expandTowards(way.x * 1.5, 0, way.z * 1.5))) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && StagePowers.givesWay(level, state, pos)) {
                if (most > 36) {
                    level.destroyBlock(pos, false, this);
                } else {
                    level.removeBlock(pos, false);
                }
                if (--most <= 0) {
                    return;
                }
            }
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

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
    public boolean startRiding(Entity vehicle, boolean force, boolean event) {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    // ------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int left = this.entityData.get(LEFT);
            for (int i = 0; i < ARMS; i++) {
                if (this.seen && (this.shown & ~left & 1 << i) != 0) {
                    this.torn[i] = Math.max(1, this.tickCount);
                }
            }
            this.shown = left;
            this.seen = true;
            return;
        }
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
            return;
        }
        if (this.tickCount % 10 == 1) {
            if (Descent.isAnother(level, this)) {
                this.discard();
                return;
            }
            Descent.here(level, this);
            this.tell(level);
            this.alone = this.anybody(level) ? 0 : this.alone + 10;
            if (this.alone > BORED) {
                Infection.burst(this, 200);
                this.discard();
                Descent.leave(level);
            }
        }
    }

    private boolean anybody(ServerLevel level) {
        return level.players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < SEEN * SEEN);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.falling) {
            this.descend(level);
            return;
        }
        LivingEntity prey = this.getTarget();
        this.setAggressive(prey != null);
        this.rest--;
        if (this.down > 0) {
            this.down--;
            this.drift(level, null, 0);
            if (this.down % 7 == 0) {
                Infection.particles(this, ModParticles.BLOOD, 14);
            }
            return;
        }
        if (this.lands > 0 && --this.lands == 0) {
            this.land(level);
        }
        if (prey != null) {
            this.getLookControl().setLookAt(prey, 6, 20);
            double gap = Act.gap(this, prey);
            this.drift(level, gap > 3 ? prey.position() : null, this.arms() == 0 ? 1.7 : 1);
            this.face(prey.position().subtract(this.position()));
            if (gap <= 3.5 && this.rest <= 0) {
                this.rest = 34;
                this.lands = 8;
                this.swing(InteractionHand.MAIN_HAND, Parasite.STRIKE, false);
                this.playSound(ModSounds.WHOOSH, 2, 0.6F);
            }
            return;
        }
        if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(this.getMaxHealth() * 0.01F);
        }
        if (this.stroll == null && this.random.nextInt(200) == 0) {
            this.stroll = this.position().add(this.random.nextInt(33) - 16, 0, this.random.nextInt(33) - 16);
        }
        this.drift(level, this.stroll, 0.5);
        if (this.stroll != null && this.position().subtract(this.stroll).horizontalDistance() < 3) {
            this.stroll = null;
        }
    }

    /** Fast at first, and then as if something let it down on a thread. */
    private void descend(ServerLevel level) {
        double left = this.getY() - this.floor;
        this.setDeltaMovement(0, -Math.clamp(left * 0.035, 0.12, 1.1), 0);
        if (this.tickCount % 4 == 0) {
            level.sendParticles(ModParticles.SHADE, this.getX(), this.getY(0.6), this.getZ(), 30, 4, 4, 4, 0.02);
            level.sendParticles(ModParticles.BLOOD, this.getX(), this.getY(), this.getZ(), 12, 3, 1, 3, 0.02);
        }
        ServerPlayer near = level.players().stream().filter(player -> !player.isSpectator()).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (near != null) {
            this.face(near.position().subtract(this.position()));
            this.getLookControl().setLookAt(near, 8, 40);
        }
        if (left < 0.6 || this.verticalCollisionBelow || this.tickCount > 600) {
            this.falling = false;
            this.rest = 40;
            this.setAttached(ModAttachments.NEXT_MOVE, level.getGameTime() + 50);
            BlockState ground = level.getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.8, this.getZ()));
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : ground);
            for (int i = 0; i < 160; i++) {
                double angle = Math.PI * 2 * i / 160, r = 3 + this.random.nextDouble() * 9;
                level.sendParticles(dust, this.getX() + Math.cos(angle) * r, this.getY() + 0.3, this.getZ() + Math.sin(angle) * r, 3, 0.3, 0.2, 0.3, 0.25);
            }
            this.playSound(ModSounds.MIND_LAND, 6, 1);
            Descent.shove(level, this, 7);
        }
    }

    /** Whatever hangs from it lashes out at everybody around. */
    private void land(ServerLevel level) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4), other -> Infection.isPrey(this, other) && Act.gap(this, other) <= 4)) {
            this.doHurtTarget(level, victim);
        }
    }

    // ------------------------------------------------------------ being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(level, source, damage);
        }
        if (this.falling || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.getEntity() != null && Infection.isParasite(source.getEntity())) {
            return false;
        }
        int players = Math.max(1, this.bar.getPlayers().size());
        float left = this.hide.soften(source, damage) * HARD * (this.isDown() ? DOWN : 1) / (1 + 0.35F * (players - 1));
        // no blow is so hard that it takes two arms
        float part = this.getMaxHealth() / ARMS;
        float floor = part * Math.max(0, Mth.ceil(this.getHealth() / part - 0.001F) - 1);
        left = Math.min(left, (this.getHealth() - floor) * 3 + 2);
        if (this.hide.knows(source) && source.getEntity() instanceof ServerPlayer player && this.tickCount - this.told > 200) {
            this.told = this.tickCount;
            player.sendOverlayMessage(Component.translatable("message.hollowstar.apex.used_to_it").withStyle(ChatFormatting.RED));
        }
        float before = this.getHealth();
        boolean hurt = super.hurtServer(level, source, left);
        if (hurt && this.isAlive()) {
            if (floor > 0 && this.getHealth() < floor) {
                this.setHealth(floor);
            }
            this.hide.learn(source, before - this.getHealth(), this.getMaxHealth());
            this.lose(level, source.getEntity());
        }
        return hurt;
    }

    /** What is torn off does not grow again. */
    @Override
    public void heal(float amount) {
        int arms = this.arms();
        float most = this.getMaxHealth() * (arms == 0 ? 1 : arms) / ARMS;
        super.heal(Math.max(0, Math.min(amount, most - this.getHealth())));
    }

    private void tell(ServerLevel level) {
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
            if (player.level() != level || player.distanceToSqr(this) > SEEN * SEEN * 1.2) {
                this.bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < SEEN * SEEN) {
                this.bar.addPlayer(player);
            }
        }
        this.bar.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0, 1));
        this.bar.setName(this.getDisplayName());
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !this.dead;
        super.die(source);
        if (first && this.level() instanceof ServerLevel level) {
            Moves.stop(this);
            for (ApexKind kin : ApexKind.values()) {
                this.entityData.set(LEFT, this.entityData.get(LEFT) & ~(1 << kin.ordinal()));
            }
            this.bar.setProgress(0);
            this.playSound(ModSounds.MIND_END, 8, 1);
        }
    }

    /** The eye goes out first. */
    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level) {
            double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.getBlockX(), this.getBlockZ());
            this.setDeltaMovement(0, Math.clamp((ground - 0.2 - this.getY()) * 0.05, -0.3, 0.1), 0);
            this.fallApart(level, this.deathTime);
            if (this.deathTime >= COLLAPSE && !this.isRemoved()) {
                Infection.burst(this, 600);
                this.playSound(ModSounds.SLAM, 5, 0.5F);
                Descent.fallen(level, this);
                level.broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    /** When a spike of its crown comes off. */
    public static int crownFalls(int spike) {
        return LANDS + 14 + spike * 5 % CROWN * 9;
    }

    /** What can be heard and what runs out of it. How it moves is in StarDeath, on the client. */
    private void fallApart(ServerLevel level, int t) {
        double middle = this.getY() + (t < LANDS ? 9 : 3);
        if (t == 1) {
            Infection.burst(this, 160);
            this.playSound(ModSounds.SPLAT, 3, 0.5F);
        }
        if (t < SWALLOWS && t % 3 == 0) { // it weeps
            level.sendParticles(ModParticles.BLOOD, this.getX(), middle - 1.5, this.getZ(), t < BURSTS ? 7 : 22, 1.8, 0.6, 1.8, 0.05);
        }
        if (t == LETS_GO - 12 || t == LETS_GO - 5 || t == LETS_GO) {
            this.playSound(ModSounds.SNAP, 5, 0.4F);
            this.playSound(ModSounds.TEAR, 4, 0.5F);
        } else if (t == LANDS) {
            this.playSound(ModSounds.MIND_LAND, 8, 0.8F);
            BlockState ground = level.getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.8, this.getZ()));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.5, this.getZ(), 500, 4.5, 0.3, 4.5, 0.25);
            level.sendParticles(ModParticles.BLOOD, this.getX(), this.getY() + 2, this.getZ(), 260, 3.5, 1, 3.5, 0.35);
        } else if (t == BURSTS) {
            this.playSound(ModSounds.MIND_BURSTS, 7, 1);
        } else if (t == SWALLOWS - 4) {
            this.playSound(ModSounds.MIND_SWALLOWS, 7, 1);
        }
        if (t >= BURSTS && t < BURSTS + 24) { // out of the pupil, and less and less far
            Vec3 ahead = Vec3.directionFromRotation(0, this.yBodyRot);
            Vec3 pupil = this.position().add(ahead.scale(3.4));
            double hard = 0.55 * (1 - (t - BURSTS) / 30.0);
            for (int drop = 0; drop < 34; drop++) {
                Vec3 way = ahead.scale(hard * (0.5 + this.random.nextFloat())).add(this.random.nextGaussian() * 0.09, hard * 0.4 * this.random.nextFloat(), this.random.nextGaussian() * 0.09);
                level.sendParticles(drop % 4 == 0 ? Infection.crumbs() : ModParticles.BLOOD, pupil.x + this.random.nextGaussian() * 0.5, pupil.y + 2.6 + this.random.nextGaussian() * 0.5, pupil.z + this.random.nextGaussian() * 0.5, 0, way.x, way.y, way.z, 1);
            }
        }
        for (int spike = 0; spike < CROWN; spike++) {
            if (spike % 9 < 3 && t == crownFalls(spike) + 15) { // the lower ones broke when it landed
                this.playSound(ModSounds.BONE_HIT, 3, 0.45F + 0.02F * spike);
            }
        }
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        this.bar.removeAllPlayers();
    }

    // ------------------------------------------------------------ voice

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.voice(this.getType()).idle();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 150;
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
    public float getSoundVolume() {
        return 4;
    }

    @Override
    public float getVoicePitch() {
        return 0.95F + this.random.nextFloat() * 0.1F;
    }

    // ------------------------------------------------------------ saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Arms", this.entityData.get(LEFT));
        output.putBoolean("Falling", this.falling);
        output.putDouble("Floor", this.floor);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(LEFT, input.getIntOr("Arms", ALL) & ALL);
        this.falling = input.getBooleanOr("Falling", false);
        this.floor = input.getDoubleOr("Floor", this.getY());
    }
}
