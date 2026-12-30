package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
abstract class FishingHookMixin {
    /** What lives in infected water is infected. */
    @ModifyExpressionValue(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> hollowstar$caught(ObjectArrayList<ItemStack> caught) {
        FishingHook hook = (FishingHook) (Object) this;
        if (hook.level() instanceof ServerLevel level && (Taint.stage(level, hook.blockPosition()) > 0 || Taint.stage(level, hook.blockPosition().below()) > 0)) {
            caught.forEach(Rot::infect);
        }
        return caught;
    }
}
