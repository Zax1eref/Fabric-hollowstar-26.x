package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.client.taint.TaintClient;
import net.anas.hollowstar.client.taint.TaintView;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SkullBlockRenderer.class)
abstract class SkullBlockRendererMixin {
    @Shadow
    @Final
    private PlayerSkinRenderCache playerSkinRenderCache;

    /** A head on infected ground looks as if its owner had been taken. */
    @ModifyReturnValue(method = "resolveSkullRenderType", at = @At("RETURN"))
    private RenderType hollowstar$taint(RenderType healthy, SkullBlock.Type type, SkullBlockEntity skull) {
        RenderType taken = TaintClient.skull(type, skull.getOwnerProfile() == null ? null : this.playerSkinRenderCache.getOrDefault(skull.getOwnerProfile()), TaintView.stage(skull.getBlockPos()));
        return taken == null ? healthy : taken;
    }

    /** So does one that is carried around. */
    @ModifyVariable(method = "submitSkull", at = @At("HEAD"), argsOnly = true)
    private static RenderType hollowstar$item(RenderType healthy) {
        return TaintClient.skull(healthy);
    }
}
