package net.anas.hollowstar.mixin.client;

import net.anas.hollowstar.client.taint.Infectable;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TextureAtlasSprite.class)
abstract class TextureAtlasSpriteMixin implements Infectable {
    @Unique
    private volatile Taken hollowstar$taken;

    @Override
    public Taken hollowstar$taken() {
        Taken taken = this.hollowstar$taken;
        if (taken == null) {
            this.hollowstar$taken = taken = Infectable.find((TextureAtlasSprite) (Object) this);
        }
        return taken;
    }
}
