package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The small Hollow. */
public class BroodRenderer extends WholeRenderer<Brood> {
    /** Whoever looks straight at a stalker sees this much of it, and closer than this it cannot hide. */
    private static final float FAINT = 0.05F;
    private static final double NEAR = 3.5;
    /** Large enough to cover a face, and how high the middle of its own is above its feet, in blocks of the model. */
    private static final float WORN = 1.3F;
    private static final float MIDDLE = 0.59F;

    private final BroodKind kind;

    public BroodRenderer(EntityRendererProvider.Context context, BroodKind kind) {
        super(context, kind.id, 1, 1);
        this.kind = kind;
    }

    /** From the inside it is a picture in front of the eyes, see {@link SecondFace}. */
    @Override
    public boolean shouldRender(Brood brood, Frustum frustum, double x, double y, double z, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        return super.shouldRender(brood, frustum, x, y, z, partialTick) && !(mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() != null && brood.wearer() == mc.getCameraEntity());
    }

    @Override
    public void extractRenderState(Brood brood, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(brood, state, partialTick);
        state.stage = 1;
        state.alpha = this.kind == BroodKind.STALKER ? seen(brood, partialTick) : 1;
        state.sunk = 1 - ParasiteRenderState.smooth(brood.risen(partialTick));
        if (this.kind.isPlant()) {
            state.sunk = Math.max(state.sunk, 0.03F); // a plant that heaves does not leave the ground
        }
        LivingEntity wearer = brood.wearer();
        state.worn = wearer != null;
        if (wearer != null) {
            Vec3 at = wearer.getPosition(partialTick).add(Brood.face(wearer, partialTick));
            float turn = wearer.getViewYRot(partialTick);
            state.x = at.x;
            state.y = wearer.getPosition(partialTick).y + wearer.getEyeHeight() - MIDDLE * state.scale;
            state.z = at.z;
            state.bodyRot = turn;
            state.yRot = 0;
            state.xRot = 0;
            state.nod = wearer.getViewXRot(partialTick);
        }
    }

    /** It is only where nobody looks. */
    private static float seen(Brood brood, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == null || mc.level != brood.level()) {
            return 1;
        }
        Vec3 way = brood.getPosition(partialTick).add(0, brood.getBbHeight() * 0.5, 0).subtract(mc.getCameraEntity().getEyePosition(partialTick));
        double far = way.length();
        double angle = Math.toDegrees(Math.acos(Mth.clamp(way.normalize().dot(mc.getCameraEntity().getViewVector(partialTick)), -1, 1)));
        float side = ParasiteRenderState.smooth((float) ((angle - 9) / 24)); // clear only from the corner of an eye
        float close = ParasiteRenderState.smooth((float) ((NEAR + 2.5 - far) / 2.5));
        float hurt = brood.hurtTime > 0 || !brood.isAlive() ? 1 : 0;
        return Math.max(Math.max(FAINT, hurt), Math.max(side, close));
    }

    @Override
    protected void scale(ParasiteRenderState state, PoseStack pose) {
        super.scale(state, pose);
        if (state.worn) {
            pose.translate(0, -MIDDLE, 0);
            pose.rotateDegrees(Axis.XP, state.nod);
            pose.scale(WORN, WORN, WORN);
            pose.translate(0, MIDDLE, 0);
        } else if (state.sunk > 0) {
            pose.translate(0, state.sunk * (this.kind.height + 0.6F), 0); // down is up here
        }
        if (state.deathTime > 0) { // it sinks into itself
            float gone = ParasiteRenderState.smooth(state.deathTime / 20);
            pose.scale(1 + 0.25F * gone, 1 - 0.75F * gone, 1 + 0.25F * gone);
        }
    }

    @Override
    protected @Nullable RenderType getRenderType(ParasiteRenderState state, boolean visible, boolean transparent, boolean glowing) {
        return state.alpha < 0.99F && visible ? RenderTypes.entityTranslucent(this.getTextureLocation(state)) : super.getRenderType(state, visible, transparent, glowing);
    }

    @Override
    protected int getModelTint(ParasiteRenderState state) {
        return state.alpha < 0.99F ? ARGB.white(state.alpha) : super.getModelTint(state);
    }
}
