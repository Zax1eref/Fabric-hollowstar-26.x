package net.anas.hollowstar.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.hollowstar.client.InfectedSkins;
import net.anas.hollowstar.client.taint.TaintView;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(SkullBlockRenderer.class)
abstract class SkullBlockRendererMixin {
    @Shadow
    @Final
    private static Map<SkullBlock.Type, Identifier> SKIN_BY_TYPE;
    @Shadow
    @Final
    private PlayerSkinRenderCache playerSkinRenderCache;

    /** A head on infected ground looks as if its owner had been taken. */
    @ModifyReturnValue(method = "resolveSkullRenderType", at = @At("RETURN"))
    private RenderType hollowstar$taint(RenderType healthy, SkullBlock.Type type, SkullBlockEntity skull) {
        int stage = TaintView.stage(skull.getBlockPos());
        if (stage == 0 || !(type instanceof SkullBlock.Types known)) {
            return healthy;
        }
        EntityType<?> mob = switch (known) {
            case SKELETON -> EntityTypes.SKELETON;
            case WITHER_SKELETON -> EntityTypes.WITHER_SKELETON;
            case PLAYER -> EntityTypes.PLAYER;
            case ZOMBIE -> EntityTypes.ZOMBIE;
            case CREEPER -> EntityTypes.CREEPER;
            case PIGLIN -> EntityTypes.PIGLIN;
            case DRAGON -> EntityTypes.ENDER_DRAGON;
        };
        Identifier texture = known == SkullBlock.Types.PLAYER && skull.getOwnerProfile() != null
                ? this.playerSkinRenderCache.getOrDefault(skull.getOwnerProfile()).playerSkin().body().texturePath() : SKIN_BY_TYPE.get(type);
        return SkullBlockRenderer.getSkullRenderType(type, InfectedSkins.dead(texture, mob, stage));
    }
}
