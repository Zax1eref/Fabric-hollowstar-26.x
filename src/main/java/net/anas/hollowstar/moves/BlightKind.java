package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** What a special move leaves on the ground, or calls out of it. */
public enum BlightKind {
    // puddles and clouds that hurt whoever stands in them
    ACID(Shape.POOL, ParticleTypes.ITEM_SLIME),
    WEB(Shape.POOL, null),
    SPORES(Shape.POOL, ParticleTypes.CRIMSON_SPORE),
    FIRE(Shape.POOL, ParticleTypes.FLAME),
    FROST(Shape.POOL, ParticleTypes.SNOWFLAKE),
    INK(Shape.POOL, ParticleTypes.SQUID_INK),
    GAS(Shape.POOL, ParticleTypes.NOXIOUS_GAS_CLOUD),
    SOOT(Shape.POOL, ModParticles.SHADE),
    SLIME(Shape.POOL, ParticleTypes.ITEM_SLIME),
    VOID(Shape.POOL, ModParticles.EYE),
    /** What was in a bag that burst. Whoever breathes it falls ill. */
    FOG(Shape.POOL, ParticleTypes.CRIMSON_SPORE),

    // wait for somebody or for their time, and burst
    MINE(Shape.TRAP, ParticleTypes.CRIMSON_SPORE),
    CHARGE(Shape.TRAP, ParticleTypes.SMOKE),

    // a warning on the ground, and then something breaks out of it
    BONE(Shape.ERUPTION, ModParticles.BLOOD),
    ICE(Shape.ERUPTION, ParticleTypes.SNOWFLAKE),
    ROOT(Shape.ERUPTION, null),
    HAND(Shape.ERUPTION, ModParticles.BLOOD),
    STONE(Shape.ERUPTION, null),
    CORAL(Shape.ERUPTION, ModParticles.BLOOD),
    /** A jaw that closes round whoever stands there. */
    TEETH(Shape.ERUPTION, ModParticles.BLOOD),
    /** The head of something that was buried. */
    MAW(Shape.ERUPTION, ModParticles.BLOOD),
    WORM(Shape.ERUPTION, ParticleTypes.WHITE_ASH),
    /** A cut in the air with hands in it. */
    WOUND(Shape.ERUPTION, ModParticles.SHADE),

    // a shadow on the ground, and then something comes down on it
    /** An arm that has no end. */
    LIMB(Shape.DROP, ModParticles.BLOOD),
    /** A backbone. */
    SPEAR(Shape.DROP, ModParticles.BLOOD),
    /** Only the shadow. Whatever falls brings its own damage. */
    MARK(Shape.DROP, null);

    public enum Shape {
        POOL, TRAP, ERUPTION, DROP
    }

    public final Shape shape;
    public final @Nullable ParticleOptions dust;

    BlightKind(Shape shape, @Nullable ParticleOptions dust) {
        this.shape = shape;
        this.dust = dust;
    }

    /** Name of the model, if there is one. */
    public @Nullable String look() {
        return this.shape != Shape.POOL && this != MARK ? "blight_" + this.name().toLowerCase(Locale.ROOT) : null;
    }

    /** The picture of a puddle. */
    public String texture() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
