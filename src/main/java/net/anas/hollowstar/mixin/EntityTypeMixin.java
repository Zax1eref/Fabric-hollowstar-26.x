package net.anas.hollowstar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.anas.hollowstar.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.TypedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityType.class)
abstract class EntityTypeMixin {
    /** An egg only tells its stage to the type that it is for, and an infected creeper is still a creeper. */
    @ModifyExpressionValue(method = "updateCustomEntityTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getType()Lnet/minecraft/world/entity/EntityType;", ordinal = 0))
    private static EntityType<?> hollowstar$taken(EntityType<?> type, @Local(argsOnly = true) TypedEntityData<EntityType<?>> data) {
        return ModEntities.TAKEN.get(data.type()) == type ? data.type() : type;
    }
}
