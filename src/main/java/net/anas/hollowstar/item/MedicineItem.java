package net.anas.hollowstar.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Works on whoever holds it, and also on another player it is used on. */
public class MedicineItem extends Item {
    private final Consumer<ServerPlayer> effect;

    public MedicineItem(Properties properties, Consumer<ServerPlayer> effect) {
        super(properties);
        this.effect = effect;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            this.treat(player);
        }
        return super.finishUsingItem(stack, level, user);
    }

    public void treat(ServerPlayer patient) {
        this.effect.accept(patient);
    }
}
