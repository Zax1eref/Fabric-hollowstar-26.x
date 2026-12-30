package net.anas.hollowstar.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A model whose parts carry their own movements. {@link Limb} adds what follows from the shape of a part. preview.py only knows
 * the movements in the files.
 */
public class RigModel extends EntityModel<ParasiteRenderState> {
    /** Everything that sways does so a little further than the files say, and never fast enough to look like a tremor. */
    private static final float SWAYS = 1;
    private static final float MOST_SWAY = 0.2F;

    private final List<Bone> bones;
    private final GrowthCube.View view;
    /** What a renderer does to single parts after everything has moved. */
    @Nullable Consumer<ParasiteRenderState> after;
    final List<Joint> joints = new ArrayList<>();
    final List<Joint.Carried> carried = new ArrayList<>();

    RigModel(ModelPart root, List<Bone> bones, GrowthCube.View view) {
        super(root);
        this.bones = bones;
        this.view = view;
    }

    @Override
    public void setupAnim(ParasiteRenderState state) {
        super.setupAnim(state);
        this.view.fromCamera = state.fromCamera;
        move(this.bones, state);
        this.joints.forEach(joint -> joint.move(state, 1));
        this.carried.forEach(Joint.Carried::follow);
        if (this.after != null) {
            this.after.accept(state);
        }
    }

    static void move(List<Bone> bones, ParasiteRenderState state) {
        float away = 1 - state.attack;
        float strike = Mth.sin((1 - away * away) * Mth.PI);
        for (Bone bone : bones) {
            if (bone.held != null) {
                bone.held.follow();
                continue;
            }
            float out = strike;
            float open = state.rage;
            if (bone.grip > 0) {
                out = Limb.gripped(bone.grip, state, strike, bone.phase);
                open = Math.max(open, bone.grip == 1 ? 0.8F * Math.max(state.bite, state.eat) : 0.5F * state.eat);
            }
            for (Motion motion : bone.motions) {
                motion.apply(bone.part, state, out, open);
            }
            if (bone.limb != null) {
                bone.limb.apply(bone.part, state);
            }
        }
    }

    /**
     * @param limb what the part does as a leg, an arm and so on, or null
     * @param grip 1 for a part of a mouth, 2 for one of a hand, otherwise 0
     * @param held set if this only takes the part along with the limb it sits on
     */
    public record Bone(ModelPart part, List<Motion> motions, @Nullable Limb limb, int grip, float phase, @Nullable Held held) {
        Bone(ModelPart part, List<Motion> motions) {
            this(part, motions, null, 0, 0, null);
        }
    }

    public enum Kind {
        /** Swings back and forth all the time. */
        SWAY,
        /** Swells and shrinks all the time. */
        PULSE,
        /** Swings with the steps. */
        WALK,
        /** Lifts with the steps. */
        STEP,
        /** Out and back during an attack. */
        ATTACK,
        /** Stays out while the mob has a target. */
        AGGRO,
        /** Follows the head. */
        LOOK,
        /** Turns to one side, stays there, and turns to another. */
        TWITCH,
        /** Turns round and round. */
        SPIN,
        /** Rolls over the ground as far as the body has gone. */
        ROLL,
        /** Two blows and a pause, like a heart. On the first axis it swells instead of turning. */
        BEAT
    }

    public enum Axis {
        X, Y, Z, PX, PY, PZ
    }

    public record Motion(Kind kind, Axis axis, float amount, float speed, float phase) {
        void apply(ModelPart part, ParasiteRenderState state, float strike, float open) {
            switch (this.kind) {
                case LOOK -> {
                    part.xRot += state.xRot * Mth.DEG_TO_RAD * this.amount;
                    part.yRot += state.yRot * Mth.DEG_TO_RAD * this.amount;
                }
                case PULSE -> {
                    float size = 1 + 1.3F * this.amount * Mth.sin(state.flow * this.speed + this.phase);
                    part.xScale *= size;
                    part.yScale *= size;
                    part.zScale *= size;
                }
                case SWAY -> this.move(part, SWAYS * Mth.sin(state.flow * Math.min(this.speed, MOST_SWAY) + this.phase));
                case WALK -> this.move(part, Mth.cos(state.walkAnimationPos * this.speed + this.phase) * state.walkAnimationSpeed);
                case STEP -> this.move(part, Mth.abs(Mth.sin(state.walkAnimationPos * this.speed + this.phase)) * state.walkAnimationSpeed);
                case ATTACK -> this.move(part, strike);
                case AGGRO -> this.move(part, open);
                case TWITCH -> this.move(part, this.cock(state));
                case SPIN -> this.move(part, (0.5F * state.time * this.speed + this.phase) % Mth.TWO_PI);
                case ROLL -> this.move(part, (state.rolled * this.speed + this.phase) % Mth.TWO_PI);
                case BEAT -> {
                    float blow = blow(state.flow * this.speed + this.phase);
                    if (this.axis == Axis.X) {
                        float size = 1 + this.amount * blow;
                        part.xScale *= size;
                        part.yScale *= size;
                        part.zScale *= size;
                    } else {
                        this.move(part, blow);
                    }
                }
            }
        }

        /** How far the heart is drawn together, from 0 to 1. One round is one beat. */
        static float blow(float angle) {
            float c = angle / Mth.TWO_PI;
            c -= (float) Math.floor(c);
            float first = (c - 0.14F) / 0.055F;
            float second = (c - 0.36F) / 0.07F;
            return (float) (Math.exp(-first * first) + 0.6 * Math.exp(-second * second));
        }

        /** From one side to another, slowly enough to be watched, and then it holds still. */
        private float cock(ParasiteRenderState state) {
            float beat = state.time * 0.014F + this.phase;
            int cell = Mth.floor(beat);
            return Mth.lerp(ParasiteRenderState.smooth((beat - cell) * 2.4F), this.side(cell - 1, state.seed), this.side(cell, state.seed));
        }

        private float side(int cell, int seed) {
            int hash = Mth.murmurHash3Mixer(cell * 31 + seed * 7919 + Float.floatToIntBits(this.phase));
            return (hash & 0xFF) / 127.5F - 1;
        }

        private void move(ModelPart part, float value) {
            float by = value * this.amount;
            switch (this.axis) {
                case X -> part.xRot += by;
                case Y -> part.yRot += by;
                case Z -> part.zRot += by;
                case PX -> part.x += by;
                case PY -> part.y += by;
                case PZ -> part.z += by;
            }
        }
    }
}
