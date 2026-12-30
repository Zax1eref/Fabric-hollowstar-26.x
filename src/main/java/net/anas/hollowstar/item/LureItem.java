package net.anas.hollowstar.item;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.mind.Descent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Cores of everything the parasites ever made, tied together until they call for the one they came from. */
public class LureItem extends Item {
    private static final int COOLDOWN = 60;

    public LureItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer caller)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack lure = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(lure, COOLDOWN);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LURE, SoundSource.PLAYERS, 2, 0.8F);
        Descent.Answer answer = Descent.call(server, caller);
        caller.sendOverlayMessage(answer.text());
        if (answer == Descent.Answer.COMES) {
            server.sendParticles(ModParticles.BLOOD, player.getX(), player.getY(0.7), player.getZ(), 40, 0.4, 0.4, 0.4, 0.1);
            lure.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
