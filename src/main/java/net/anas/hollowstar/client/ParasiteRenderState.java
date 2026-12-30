package net.anas.hollowstar.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

/** Everything that moves the body of a parasite and what grows on it. {@link Momentum} fills most of it in. */
public class ParasiteRenderState extends LivingEntityRenderState {
    public int stage = 1;
    /** Age in ticks, shifted per mob so that a group does not move in step. */
    public float time;
    /** Like time, but it runs faster while the mob is excited. Everything that writhes follows it. */
    public float flow;
    public float attack;
    public float rage;
    public int seed;
    /** How deep a larva has dug into its host. */
    public float depth;
    /** How much of it can be seen, and how much of it is still in the ground. */
    public float alpha = 1;
    public float sunk;
    /** It sits on a face, which looks down by so many degrees. */
    public boolean worn;
    public float nod;
    /** Drawn in the world and seen by the player, not in a menu. */
    public boolean fromCamera;

    /** From 0 to 1: how much of its own weight the body feels. Living players keep control over theirs. */
    public float loose = 1;
    /** Where in its step the mob is, in radians, and how much it walks from 0 to 1. The right leg goes with the cosine. */
    public float gait;
    public float stride;
    /** How far the legs swing to the front and to the back, in radians. */
    public float step;
    /** From 0 to 1: how much it runs instead of walking, and how much of that is a gallop on four legs. */
    public float run;
    public float gallop;
    /** Below 1 for bodies that reach far, see {@link Sculpt#ease}. */
    public float ease = 1;
    /** Several bodies in one: its arms do not swing with the steps, and the trunk takes one step for `tread` rounds of the gait. */
    public boolean huge;
    public float tread = 1;
    /** How far it has come, in blocks of its model. */
    public float rolled;
    /** From 0 to 1 while such a body breaks down. */
    public float fall;
    /** Ticks since each arm of the star came off, or below 0 while it is there. */
    public float @Nullable [] torn;

    /** From 0 to 1 while it bends over a meal, and how many bites it has taken. */
    public float eat;
    public float bites;

    // What hangs on a body stays behind when it moves, and swings on when it stops. In radians.
    /** Backwards. */
    public float trail;
    /** Round the body. */
    public float swing;
    /** Down when the body goes up. */
    public float heave;

    // What the limbs do in a fight. 1 is about as far as they go. The late ones arrive a moment later, for the far ends.
    public float fore;
    public float foreLate;
    public float lift;
    public float liftLate;
    public float sweep;
    public float sweepLate;
    public float fold;
    public float bite;
    /** The head goes back. */
    public float crane;

    // How the trunk leans over the legs, in radians and as seen by the model: forward, to its left and round.
    public float pitch;
    public float roll;
    public float yaw;

    /** How wide the mouth is while it eats: open on the way down, shut in the meat, and then it chews. */
    static float gape(float bites) {
        float c = bites - (float) Math.floor(bites);
        if (c < 0.08F) {
            return 0;
        }
        if (c < 0.5F) {
            return 0.22F * (float) Math.abs(Math.sin((c - 0.08F) / 0.42F * Math.PI * 2));
        }
        return c < 0.86F ? smooth((c - 0.5F) / 0.36F) : 1 - smooth((c - 0.86F) / 0.14F);
    }

    /** 1 with the mouth in the meat, -1 when it has torn a piece out. It tears fast and goes back slowly. */
    static float nod(float bites) {
        float c = bites - (float) Math.floor(bites);
        return (float) Math.cos(Math.PI * (c < 0.32F ? c / 0.32F : 1 + (c - 0.32F) / 0.68F));
    }

    static float smooth(float x) {
        float c = Math.clamp(x, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
