package net.anas.hollowstar.client;

import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.infection.PlayerInfection;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HoldingEntityRenderState;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.MushroomCowRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * How far the infection of a mob is, for drawing it.
 *
 * @param stage   0 while the host has not turned
 * @param turning from 0 to 1 while a larva is taking over, otherwise -1
 * @param cocoon  from 0 to 1 inside a cocoon, otherwise -1
 * @param next    the stage of the body that is growing out of a host while it turns. 0 for players, who stay themselves
 */
public record InfectedLook(int stage, float turning, float cocoon, float time, int seed, int next) {
    /** When the first thing breaks out of a host, and when all of it is there. In ticks since the larva got in. */
    private static final int SPROUTS = Infection.PUSHES[0] - 8;
    private static final int GROWN = Infection.RISES + 22;

    public static final RenderStateDataKey<InfectedLook> KEY = RenderStateDataKey.create(() -> "hollowstar:infection");

    /** How the body of a taken mob and its growths move. Not there for healthy mobs, and for players only once something grows out of them. */
    public static final RenderStateDataKey<ParasiteRenderState> MOTION = RenderStateDataKey.create(() -> "hollowstar:motion");

    /** Notes everything about the mob that moves its body and its growths. */
    public static void extract(LivingEntity entity, LivingEntityRenderState state, ModelPart root, float partialTick) {
        state.setData(Stances.KEY, Stances.of(entity, partialTick));
        InfectedLook look = of(entity, partialTick);
        state.setData(KEY, look);
        if (look != null && look.moves()) {
            resize(entity, state);
            look.move(entity, state, root, partialTick);
        }
    }

    private void move(LivingEntity entity, LivingEntityRenderState state, ModelPart root, float partialTick) {
        ParasiteRenderState motion = state instanceof ParasiteRenderState own ? own : new ParasiteRenderState();
        motion.time = this.time;
        motion.seed = this.seed;
        motion.walkAnimationPos = state.walkAnimationPos;
        motion.walkAnimationSpeed = state.walkAnimationSpeed;
        motion.xRot = state.xRot;
        motion.yRot = state.yRot;
        Momentum.extract(entity, motion, Gait.leg(entity, state, motion, root), partialTick);
        if (!(entity instanceof Player)) {
            state.walkAnimationPos = motion.walkAnimationPos = motion.gait / Gait.rate(entity.getType());
            state.walkAnimationSpeed = motion.walkAnimationSpeed = motion.step / 1.4F;
        }
        if (this.isTurning()) {
            Turning.extract(this, state, motion);
        }
        state.setData(MOTION, motion);
    }

    /** The dragon has no limbs that swing and no walk. */
    public void extractDragon(EnderDragon dragon, EntityRenderState state, float partialTick) {
        ParasiteRenderState motion = new ParasiteRenderState();
        motion.time = this.time;
        motion.seed = this.seed;
        Momentum.extract(dragon, motion, 1, partialTick);
        motion.pitch = motion.roll = motion.yaw = 0; // its trunk flies as the game wants it to
        state.setData(MOTION, motion);
    }

    /** Makes the body as large as its look was made for. The hitbox grows less evenly, by {@link Infection#size}. */
    private static void resize(LivingEntity entity, LivingEntityRenderState state) {
        Sculpt sculpt = Sculpt.of(state);
        if (sculpt != null) {
            state.scale = entity.getScale() * Mth.lerp(look(state).grown(), 1, sculpt.size / (float) (entity instanceof Mob mob ? Infection.size(mob) : 1));
        }
    }

    /** Without hands nothing is held, and without a head nothing is worn on it. */
    public static void drop(LivingEntityRenderState state) {
        Sculpt sculpt = Sculpt.of(state);
        if (sculpt == null || !look(state).isTorn()) {
            return;
        }
        if (sculpt.lost("head")) {
            state.headItem.clear();
            state.wornHeadType = null;
        }
        switch (state) {
            case EndermanRenderState enderman when sculpt.lost("right_arm") -> enderman.carriedBlock.clear();
            case CopperGolemRenderState golem when sculpt.lost("head") -> golem.blockOnAntenna.clear();
            case IronGolemRenderState golem when sculpt.lost("head") -> golem.flowerBlock.clear();
            case MushroomCowRenderState cow when sculpt.lost("head") -> cow.mushroomModel.clear();
            case HoldingEntityRenderState holding when sculpt.lost("head") || sculpt.lost("arms") -> holding.heldItem.clear();
            default -> {
            }
        }
        if (state instanceof ArmedEntityRenderState armed) {
            if (sculpt.lost("right_arm")) {
                armed.rightHandItemState.clear();
            }
            if (sculpt.lost("left_arm")) {
                armed.leftHandItemState.clear();
            }
        }
    }

    public static @Nullable InfectedLook of(LivingEntity entity, float partialTick) {
        int stage = Infection.stage(entity);
        Long turnsAt = entity.getAttached(ModAttachments.TURNS_AT);
        Long hatchesAt = entity.getAttached(ModAttachments.HATCHES_AT);
        if (entity instanceof Player player) {
            return of(player, partialTick);
        }
        float now = entity.level().getGameTime() + partialTick;
        if (stage == 0 && (turnsAt == null || turnsAt - now > Infection.TURNING_TICKS)) {
            return null; // healthy, or what is in it still sleeps
        }
        return new InfectedLook(stage, progress(turnsAt, now, Infection.TURNING_TICKS), progress(hatchesAt, now, Infection.COCOON_TICKS),
                entity.tickCount + partialTick + Math.floorMod(entity.getId() * 37, 400), entity.getId(), stage == 0 ? Outbreak.phase(entity.level()).firstStage() : 0);
    }

    private static InfectedLook look(EntityRenderState state) {
        return Objects.requireNonNull(state.getData(KEY));
    }

    /** Veins first, and near the end something already grows out of the living player. */
    private static @Nullable InfectedLook of(Player player, float partialTick) {
        float infection = PlayerInfection.get(player);
        if (infection < PlayerInfection.TAKES_HOLD) {
            return null;
        }
        return new InfectedLook(infection >= 75 ? 1 : 0, (infection - PlayerInfection.TAKES_HOLD) / 65, -1, player.tickCount + partialTick, player.getId(), 0);
    }

    private static float progress(@Nullable Long end, float now, int length) {
        return end == null ? -1 : Math.clamp(1 - (end - now) / length, 0, 1);
    }

    /** A mob that a larva is taking over right now. */
    public boolean isTurning() {
        return this.next > 0;
    }

    /** Whether the body moves in a way of its own. */
    public boolean moves() {
        return this.stage > 0 || this.next > 0;
    }

    /** Ticks since the larva got in. */
    float age() {
        return this.turning * Infection.TURNING_TICKS;
    }

    /** How much of the new body is there, from 0 to 1. */
    float grown() {
        return this.stage > 0 ? 1 : this.next == 0 ? 0 : ParasiteRenderState.smooth((this.age() - SPROUTS) / (GROWN - SPROUTS));
    }

    /** Whether what the new body has no use for is gone. */
    boolean isTorn() {
        return this.grown() > 0.55F;
    }

    /** 1 to 3 for players, 4 to 7 for stages 1 to 4. */
    int skin() {
        return this.stage > 0 ? 3 + this.stage : 1 + Math.min(2, (int) (this.turning * 3));
    }
}
