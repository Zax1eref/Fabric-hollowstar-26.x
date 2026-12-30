package net.anas.hollowstar.fire;

import net.anas.hollowstar.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PurgeGrenadeItem extends Item {
    private static final int COOLDOWN = 20;

    public PurgeGrenadeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.GRENADE_THROW, SoundSource.PLAYERS, 0.8F, 0.95F + 0.1F * level.getRandom().nextFloat());
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation(PurgeGrenade::new, server, stack, player, -8, 1.05F, 0.6F);
        }
        player.getCooldowns().addCooldown(stack, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
