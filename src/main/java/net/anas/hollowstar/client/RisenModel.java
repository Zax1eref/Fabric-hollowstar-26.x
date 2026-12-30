package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * A player whose body is moved by something that has never had one: a crooked neck and
 * arms that hang and grope. {@link Limb.Host} and {@link Gait} make it sway.
 */
final class RisenModel extends HumanoidModel<RisenRenderState> {
    private final float grip;

    RisenModel(ModelPart root, boolean slim) {
        super(root);
        this.grip = slim ? 0.5F : 0;
    }

    /** Thin arms hold things a little further in. */
    @Override
    public void translateToHand(RisenRenderState state, HumanoidArm arm, PoseStack pose) {
        ModelPart part = this.getArm(arm);
        float offset = arm == HumanoidArm.RIGHT ? this.grip : -this.grip;
        this.root().translateAndRotate(pose);
        part.x += offset;
        part.translateAndRotate(pose);
        part.x -= offset;
    }

    @Override
    public void setupAnim(RisenRenderState state) {
        super.setupAnim(state);
        float time = state.ageInTicks + Math.floorMod(state.seed * 37, 400);
        float hunting = state.hunting;
        float lying = state.lying;
        float awake = 1 - lying;
        float grope = Mth.sin(time * 0.083F) * Mth.sin(time * 0.031F + 1);

        this.head.zRot += awake * (0.38F + 0.16F * Mth.sin(time * 0.037F));
        this.head.xRot += awake * (0.12F - 0.3F * hunting);
        this.body.xRot += 0.2F * awake;
        this.rightLeg.z += 2.4F * awake; // the legs stay below the hips of the bent body
        this.leftLeg.z += 2.4F * awake;
        this.leftLeg.zRot -= 0.08F * awake;

        boolean rightHanded = state.mainArm == HumanoidArm.RIGHT;
        ModelPart weapon = rightHanded ? this.rightArm : this.leftArm;
        ModelPart claw = rightHanded ? this.leftArm : this.rightArm;
        float side = rightHanded ? 1 : -1;
        claw.xRot = Mth.lerp(hunting, claw.xRot * 0.7F - 0.35F, -1.75F + 0.32F * Mth.sin(time * 0.13F)) * awake;
        claw.zRot += side * -(0.12F - 0.2F * grope) * awake;
        claw.yRot += side * 0.22F * Mth.sin(time * 0.071F) * hunting * awake;
        weapon.xRot -= (0.15F + 0.75F * hunting) * awake;
        weapon.zRot += side * 0.1F * awake;

        // Getting up: first the limbs search for a hold, then the arms push.
        float push = lying > 0 && lying < 1 ? Mth.sin(lying * Mth.PI) : 0;
        float search = lying * Mth.sin(time * 0.17F);
        this.rightArm.xRot -= push * 1.1F + 0.35F * lying + search * 0.5F;
        this.leftArm.xRot -= push * 0.7F + 0.2F * lying + lying * Mth.sin(time * 0.13F + 2) * 0.4F;
        this.rightLeg.xRot -= push * 0.9F;
        this.leftLeg.xRot += push * 0.3F - search * 0.25F;
        this.head.xRot -= push * 0.5F;
    }
}
