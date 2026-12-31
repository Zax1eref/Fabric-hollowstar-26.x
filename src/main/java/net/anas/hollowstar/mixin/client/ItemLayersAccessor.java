package net.anas.hollowstar.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemLayersAccessor {
    @Accessor("activeLayerCount")
    int hollowstar$count();

    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] hollowstar$layers();
}
