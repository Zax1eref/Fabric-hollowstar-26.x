package net.anas.hollowstar.item;

import net.anas.hollowstar.ModSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Opens the book. Only the client knows how. */
public class JournalItem extends Item {
    public static Runnable opener = () -> {
    };

    public JournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            player.playSound(ModSounds.PAGE, 0.8F, 0.85F);
            opener.run();
        }
        return InteractionResult.SUCCESS;
    }
}
