package net.anas.hollowstar.fire;

import net.anas.hollowstar.ModComponents;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Burns as long as it is held and has something in its tank. An empty one takes the next fuel tank from the inventory. */
public class FlamethrowerItem extends Item {
    /** Ticks of fire in a full tank. */
    public static final int FULL = 400;
    private static final int RELOAD_TICKS = 30;
    private static final int SIP = 5;
    private static final int LOOP = 16;
    private static final int FOREVER = 72000;

    public FlamethrowerItem(Properties properties) {
        super(properties);
    }

    public static int fuel(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(ModComponents.FUEL, 0), 0, FULL);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int fuel = fuel(stack);
        if (fuel <= 0 || player.isShiftKeyDown() && fuel < FULL) {
            return this.reload(level, player, stack);
        }
        if (player.isUnderWater()) {
            level.playSound(player, player.blockPosition(), ModSounds.FLAME_EMPTY, SoundSource.PLAYERS, 0.8F, 0.8F);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        level.playSound(player, player.blockPosition(), ModSounds.FLAME_START, SoundSource.PLAYERS, 1, 0.95F + 0.1F * level.getRandom().nextFloat());
        return InteractionResult.CONSUME;
    }

    private InteractionResult reload(Level level, Player player, ItemStack stack) {
        ItemStack tank = tank(player);
        if (tank.isEmpty() && !player.hasInfiniteMaterials()) {
            level.playSound(player, player.blockPosition(), ModSounds.FLAME_EMPTY, SoundSource.PLAYERS, 0.8F, 1);
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.hollowstar.no_fuel").withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            tank.consume(1, player);
            stack.set(ModComponents.FUEL, FULL);
        }
        level.playSound(player, player.blockPosition(), ModSounds.RELOAD, SoundSource.PLAYERS, 1, 1);
        player.getCooldowns().addCooldown(stack, RELOAD_TICKS);
        return InteractionResult.SUCCESS;
    }

    private static ItemStack tank(Player player) {
        if (player.getOffhandItem().is(ModItems.FUEL_TANK)) {
            return player.getOffhandItem();
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(ModItems.FUEL_TANK)) {
                return inventory.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        int time = this.getUseDuration(stack, user) - left;
        if (level.isClientSide()) {
            boolean mainHand = user.getUsedItemHand() == InteractionHand.MAIN_HAND;
            Flames.show(level, user, (user.getMainArm() == HumanoidArm.LEFT) == mainHand);
            return;
        }
        if (time % LOOP == 4) {
            level.playSound(null, user.getX(), user.getEyeY(), user.getZ(), ModSounds.FLAME, SoundSource.PLAYERS, 1, 0.95F + 0.1F * level.getRandom().nextFloat());
        }
        if (time % 2 == 1) {
            Flames.spray((ServerLevel) level, user);
        }
        if (user.isUnderWater()) {
            user.releaseUsingItem();
        } else if (time % SIP == SIP - 1 && !(user instanceof Player player && player.hasInfiniteMaterials())) {
            int fuel = Math.max(0, fuel(stack) - SIP);
            stack.set(ModComponents.FUEL, fuel);
            if (fuel == 0) {
                level.playSound(null, user.getX(), user.getEyeY(), user.getZ(), ModSounds.FLAME_EMPTY, SoundSource.PLAYERS, 1, 0.9F);
                user.releaseUsingItem();
            }
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!level.isClientSide()) {
            level.playSound(null, user.getX(), user.getEyeY(), user.getZ(), ModSounds.FLAME_STOP, SoundSource.PLAYERS, 0.9F, 1);
            if (user instanceof Player player) {
                player.awardStat(Stats.ITEM_USED.get(this));
            }
        }
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return FOREVER;
    }

    // ------------------------------------------------------------ the gauge

    /** Burning fuel is no reason to take it out of the pocket again. */
    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fuel(stack) < FULL;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * fuel(stack) / FULL);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.02F + 0.1F * fuel(stack) / FULL, 1, 1);
    }
}
