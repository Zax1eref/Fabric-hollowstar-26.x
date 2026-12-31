package net.anas.hollowstar.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface ItemLayerAccessor {
    @Accessor("quads")
    ItemQuads hollowstar$quads();

    @Accessor("specialRenderer")
    @Nullable SpecialModelRenderer<Object> hollowstar$special();

    @Accessor("argumentForSpecialRendering")
    @Nullable Object hollowstar$argument();
}
