package net.anas.hollowstar.entity;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.infection.PlayerInfection;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The body of a player whom the infection has killed. It wears and wields what the player had and carries the rest
 * around until somebody takes it back. It evolves like every other host that keeps its own body.
 */
public class RisenPlayer extends Monster {
    private static final EntityDataAccessor<ResolvableProfile> PROFILE = SynchedEntityData.defineId(RisenPlayer.class, EntityDataSerializers.RESOLVABLE_PROFILE);
    private static final EntityDataAccessor<Long> STANDS_AT = SynchedEntityData.defineId(RisenPlayer.class, EntityDataSerializers.LONG);

    /** The dead player falls over and is gone after 20 ticks. Then the body lies there for a moment and gets up. */
    public static final int RISING_TICKS = 90;
    public static final int FALLING_TICKS = 20;
    private static final int LYING_TICKS = 45;
    private static final int COPY_LASTS = 45 * 20;

    /** Everything that is neither worn nor held. */
    private final List<ItemStack> belongings = new ArrayList<>();
    /** Ticks until this one is gone again, if it was never anybody. */
    private int fades;
    private float hunting;
    private float oldHunting;

    public RisenPlayer(EntityType<? extends RisenPlayer> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.setPersistenceRequired();
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            this.setDropChance(slot, 0); // see dropEquipment
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    // ------------------------------------------------------------ getting up

    /** Called while a player dies, before anything is dropped. Whatever the body takes is no longer dropped. */
    public static @Nullable RisenPlayer rise(ServerPlayer player, DamageSource cause) {
        ServerLevel level = player.level();
        boolean taken = cause.is(PlayerInfection.DAMAGE)
                || cause.getEntity() != null && Infection.isParasite(cause.getEntity()) && PlayerInfection.get(player) >= PlayerInfection.RISES;
        RisenPlayer risen = taken ? ModEntities.RISEN_PLAYER.create(level, EntitySpawnReason.CONVERSION) : null;
        if (risen == null) {
            return null;
        }
        risen.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        risen.setYHeadRot(player.getYHeadRot());
        risen.setYBodyRot(player.yBodyRot);
        risen.entityData.set(PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        risen.entityData.set(STANDS_AT, level.getGameTime() + RISING_TICKS);
        risen.setCustomName(Component.translatable("entity.hollowstar.risen_player.of", player.getGameProfile().name()));
        risen.setLeftHanded(player.getMainArm() == HumanoidArm.LEFT);
        if (!level.addFreshEntity(risen)) {
            return null; // then the player drops everything as usual
        }
        Infection.setStage(risen, 1);
        if (!level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            risen.take(player.getInventory());
        }
        player.setAttached(ModAttachments.ROSE, true);
        return risen;
    }

    /** Not a body, only what the star remembers of somebody. It looks and strikes like them, leaves nothing and does not last. */
    public static @Nullable RisenPlayer copy(ServerPlayer player, Vec3 at) {
        RisenPlayer copy = ModEntities.RISEN_PLAYER.create(player.level(), EntitySpawnReason.EVENT);
        if (copy == null) {
            return null;
        }
        copy.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        copy.entityData.set(PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        copy.setCustomName(Component.translatable("entity.hollowstar.risen_player.of", player.getGameProfile().name()));
        copy.setLeftHanded(player.getMainArm() == HumanoidArm.LEFT);
        copy.fades = COPY_LASTS;
        copy.xpReward = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) {
                copy.setItemSlot(slot, player.getItemBySlot(slot).copy());
            }
        }
        if (!player.level().addFreshEntity(copy)) {
            return null;
        }
        Infection.setStage(copy, 2);
        copy.setTarget(player);
        return copy;
    }

    public boolean isCopy() {
        return this.fades > 0;
    }

    /** Moves everything over. Cursed items vanish, as they do when a player dies. */
    private void take(Inventory inventory) {
        int weapon = weapon(inventory);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack item = inventory.removeItemNoUpdate(i);
            if (item.isEmpty() || EnchantmentHelper.has(item, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                continue;
            }
            EquipmentSlot slot = i == weapon ? EquipmentSlot.MAINHAND : Inventory.EQUIPMENT_SLOT_MAPPING.get(i);
            if (slot != null && slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) {
                this.setItemSlot(slot, item);
            } else {
                this.belongings.add(item);
            }
        }
        inventory.setChanged();
    }

    /** What the player held, or the best weapon if that was none. */
    private static int weapon(Inventory inventory) {
        int best = inventory.getSelectedSlot();
        double most = damage(inventory.getItem(best));
        for (int i = 0; i < Inventory.INVENTORY_SIZE && damage(inventory.getItem(inventory.getSelectedSlot())) <= 0; i++) {
            if (damage(inventory.getItem(i)) > most) {
                best = i;
                most = damage(inventory.getItem(i));
            }
        }
        return best;
    }

    private static double damage(ItemStack item) {
        return item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(Attributes.ATTACK_DAMAGE, 0, EquipmentSlot.MAINHAND);
    }

    public ResolvableProfile profile() {
        return this.entityData.get(PROFILE);
    }

    public List<ItemStack> belongings() {
        return List.copyOf(this.belongings);
    }

    /** Ticks until it stands. */
    public float ticksToStand(float partialTick) {
        return Math.max(0, this.entityData.get(STANDS_AT) - this.level().getGameTime() - partialTick);
    }

    public boolean isRising() {
        return this.ticksToStand(0) > 0;
    }

    /** 1 while it lies on the ground, 0 when it stands. */
    public float lying(float partialTick) {
        return Math.min(1, this.ticksToStand(partialTick) / LYING_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.oldHunting = this.hunting;
            this.hunting = Mth.approach(this.hunting, this.isAggressive() ? 1 : 0, 0.12F);
        } else if (!this.hasAttached(ModAttachments.STAGE)) {
            Infection.setStage(this, 1); // nobody died for this one
        } else if (this.fades > 0) {
            if (--this.fades == 1) {
                Infection.burst(this, 60);
                this.discard();
            }
        } else if (this.isRising()) {
            int left = (int) this.ticksToStand(0);
            if (left == LYING_TICKS) {
                Infection.burst(this, 40);
                this.playSound(ModSounds.RISE, 1.4F, 1);
            } else if (left % 9 == 0 && left < RISING_TICKS - FALLING_TICKS) {
                Infection.burst(this, 6);
                this.playSound(ModSounds.SNAP, 0.6F, 0.9F + this.random.nextFloat() * 0.2F);
            }
        }
    }

    /** How far the arms are raised for a fight, from 0 to 1. Only runs on the client. */
    public float hunting(float partialTick) {
        return Mth.lerp(partialTick, this.oldHunting, this.hunting);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.isRising();
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return super.isInvulnerableTo(level, source) || this.isRising() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ------------------------------------------------------------ living on

    /** The infection adds targets and carcasses to this, as for every other monster it has taken. */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PROFILE, ResolvableProfile.Static.EMPTY);
        data.define(STANDS_AT, 0L);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("profile", ResolvableProfile.CODEC, this.profile());
        output.putInt("fades", this.fades);
        output.putLong("stands_at", this.entityData.get(STANDS_AT));
        ValueOutput.TypedOutputList<ItemStack> list = output.list("belongings", ItemStack.CODEC);
        this.belongings.forEach(list::add);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("profile", ResolvableProfile.CODEC).ifPresent(profile -> this.entityData.set(PROFILE, profile));
        this.entityData.set(STANDS_AT, input.getLongOr("stands_at", 0));
        this.fades = input.getIntOr("fades", 0);
        this.belongings.clear();
        input.listOrEmpty("belongings", ItemStack.CODEC).forEach(this.belongings::add);
        input.getInt("Stage").ifPresent(stage -> Infection.setStage(this, stage)); // only from an egg or a command
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** All of it, whatever the game rules for mob loot say, because it belongs to somebody. */
    @Override
    protected void dropEquipment(ServerLevel level) {
        if (this.isCopy()) {
            return;
        }
        super.dropEquipment(level);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            this.spawnAtLocation(level, this.getItemBySlot(slot));
            this.setItemSlot(slot, ItemStack.EMPTY);
        }
        this.belongings.forEach(item -> this.spawnAtLocation(level, item));
        this.belongings.clear();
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
    public float getVoicePitch() {
        return 1 + (this.random.nextFloat() - this.random.nextFloat()) * 0.08F;
    }
}
