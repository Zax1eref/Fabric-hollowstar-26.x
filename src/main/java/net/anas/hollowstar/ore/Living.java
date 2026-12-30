package net.anas.hollowstar.ore;

import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.moves.Moves;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;

/** Things that are made of parts which used to be ore. None of them is quite dead, and that is what makes them useful. */
public final class Living {
    private Living() {
    }

    private static void sound(Entity at, SoundEvent sound, float pitch) {
        Infection.sound(at, sound, pitch);
    }

    /** An item whose components change while it is held. That is no reason to take it out of the pocket again. */
    private abstract static class Restless extends Item {
        Restless(Properties properties) {
            super(properties);
        }

        @Override
        public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
            return false;
        }
    }

    // ------------------------------------------------------------ tools and weapons

    /** A pickaxe that eats. Whatever is infected fills it up again. */
    public static final class Gnawer extends Restless {
        private static final int MEAL = 4;

        public Gnawer(Properties properties) {
            super(properties);
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
            boolean used = super.mineBlock(stack, level, state, pos, miner);
            if (level instanceof ServerLevel server && Taint.stageOfDrops(server, pos) > 0) {
                if (stack.isDamaged()) {
                    stack.setDamageValue(stack.getDamageValue() - MEAL);
                }
                sound(miner, ModSounds.GNAW, 0.9F + miner.getRandom().nextFloat() * 0.2F);
            }
            return used;
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.postHurtEnemy(stack, victim, attacker);
            sound(victim, ModSounds.GNAW, 1.1F);
        }
    }

    /** A whip of nerves. Whatever it touches forgets for a moment what it was about to do. */
    public static final class Lash extends Item {
        public Lash(Properties properties) {
            super(properties);
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.postHurtEnemy(stack, victim, attacker);
            if (attacker instanceof Player player && player.getCooldowns().isOnCooldown(stack)) {
                return;
            }
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), attacker);
            sound(victim, ModSounds.LASH, 1.2F);
            if (victim instanceof Mob mob && Infection.isParasite(mob) && !Infection.isBoss(mob) && Moves.isBusy(mob) && !Moves.isGone(mob)) {
                Moves.stop(mob);
                sound(victim, ModSounds.STUN, 1);
                if (attacker instanceof Player player) {
                    player.getCooldowns().addCooldown(stack, 60); // a nerve needs its rest
                }
            }
        }
    }

    /** It burns what it cuts, and drinks what comes out. */
    public static final class Spine extends Item {
        public Spine(Properties properties) {
            super(properties);
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.postHurtEnemy(stack, victim, attacker);
            if (Infection.isParasite(victim)) {
                victim.igniteForSeconds(4);
                attacker.heal(1.5F);
                if (attacker.level() instanceof ServerLevel level) {
                    level.sendParticles(ModParticles.BLOOD, victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
                }
            }
        }
    }

    // ------------------------------------------------------------ things that watch over somebody

    /** Closed as long as nothing is near. When it opens, it looks at the closest one. */
    public static final class Eye extends Restless {
        private static final double SEES = 40;

        public Eye(Properties properties) {
            super(properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
            if ((level.getGameTime() + holder.getId()) % 5 != 0) {
                return;
            }
            Mob near = level.getEntitiesOfClass(Mob.class, holder.getBoundingBox().inflate(SEES), mob -> mob.isAlive() && Infection.isParasite(mob)).stream().min(Comparator.comparingDouble(holder::distanceToSqr)).orElse(null);
            LodestoneTracker sees = stack.get(DataComponents.LODESTONE_TRACKER);
            if (near == null) {
                if (sees != null) {
                    stack.remove(DataComponents.LODESTONE_TRACKER);
                }
                return;
            }
            if (sees == null) {
                sound(holder, ModSounds.EYE_OPEN, 1);
            }
            LodestoneTracker now = new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), near.blockPosition())), false);
            if (!now.equals(sees)) {
                stack.set(DataComponents.LODESTONE_TRACKER, now);
            }
        }
    }

    /** It gets sick instead of whoever carries it. What grows in it comes out when it is full. */
    public static final class Surrogate extends Restless {
        /** Percent of an infection it takes every second, and for how many of these seconds. */
        private static final float TAKES = 0.5F;
        public static final int LASTS = 120;

        public Surrogate(Properties properties) {
            super(properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
            if (!(holder instanceof ServerPlayer player) || player.tickCount % 20 != 0 || player.isCreative() || player.isSpectator() || !player.isAlive() || PlayerInfection.get(player) <= 0 || !first(player, stack)) {
                return;
            }
            PlayerInfection.set(player, PlayerInfection.get(player) - TAKES);
            if (stack.getDamageValue() + 1 < stack.getMaxDamage()) {
                stack.setDamageValue(stack.getDamageValue() + 1);
                if (stack.getDamageValue() % 15 == 0) {
                    sound(player, ModSounds.HEART, 1.5F);
                }
                return;
            }
            stack.shrink(1);
            sound(player, ModSounds.EGG_HATCH, 0.8F);
            Infection.burst(player, 20);
            player.sendOverlayMessage(Component.translatable("message.hollowstar.surrogate"));
            player.handleExtraItemsCreatedOnUse(new ItemStack(ModItems.UNBORN_DIAMOND));
            ParasiteEggBlock.release(level, player.blockPosition(), 2);
        }

        /** Two of them do not help twice as much. */
        private static boolean first(Player player, ItemStack stack) {
            for (ItemStack other : player.getInventory()) {
                if (other.is(stack.getItem())) {
                    return other == stack;
                }
            }
            return player.getOffhandItem() == stack;
        }
    }

    /** When the first one is about to give up, this one beats for both. */
    public static final class Heart extends Restless {
        private static final float DYING = 7;
        private static final int REST = 60 * 20;

        public Heart(Properties properties) {
            super(properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
            if (!(holder instanceof ServerPlayer player) || !player.isAlive() || player.isCreative() || player.getHealth() > DYING || player.getCooldowns().isOnCooldown(stack)) {
                return;
            }
            player.getCooldowns().addCooldown(stack, REST);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0));
            player.causeFoodExhaustion(12);
            sound(player, ModSounds.HIVE_BEAT, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.hollowstar.second_heart"));
            stack.hurtAndBreak(1, level, player, broken -> sound(player, ModSounds.SPLAT, 1));
        }
    }

    // ------------------------------------------------------------ things to use

    /** One breath out of it is enough for half a minute under water. */
    public static final class Lung extends Restless {
        private static final int BREATH = 40 * 20;
        private static final int REST = 30 * 20;

        public Lung(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer diver) {
                ItemStack lung = player.getItemInHand(hand);
                player.setAirSupply(player.getMaxAirSupply());
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, BREATH, 0));
                sound(player, ModSounds.LUNG, 1);
                player.getCooldowns().addCooldown(lung, REST);
                lung.hurtAndBreak(1, diver, hand);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** It tells them in their own words that nobody is here. */
    public static final class Tongue extends Restless {
        private static final int QUIET = 20 * 20;
        private static final int REST = 90 * 20;
        private static final double HEARD = 40;

        public Tongue(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer speaker) {
                ItemStack tongue = player.getItemInHand(hand);
                player.addEffect(new MobEffectInstance(ModEffects.KIN, QUIET, 0, false, false, true));
                sound(player, ModSounds.TONGUE, 1);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(HEARD), mob -> mob.getTarget() == player && Infection.isParasite(mob))) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
                player.getCooldowns().addCooldown(tongue, REST);
                tongue.hurtAndBreak(1, speaker, hand);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
