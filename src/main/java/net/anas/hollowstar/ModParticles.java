package net.anas.hollowstar;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** What hangs in the air around parasites. The pictures come from tools/mob_models/motes.py. */
public final class ModParticles {
    /** Falls, and leaves a spot where it lands. */
    public static final SimpleParticleType BLOOD = particle("blood");
    public static final SimpleParticleType FLIES = particle("flies");
    /** Breath without light. */
    public static final SimpleParticleType SHADE = particle("shade");
    /** Opens in the air, looks around and closes again. */
    public static final SimpleParticleType EYE = particle("eye");
    /** A face that screams itself to pieces. */
    public static final SimpleParticleType WAIL = particle("wail");
    /** The marks of four claws. */
    public static final SimpleParticleType RAKE = particle("rake");

    /** A piece of skin that comes down from the sky and turns in the wind. */
    public static final SimpleParticleType FLAKE = particle("flake");

    /** A lump of burning fuel. Bright at first, and soot in the end. */
    public static final SimpleParticleType FLAME = particle("flame");

    private ModParticles() {
    }

    static void register() {
        // Loading the class registers everything above.
    }

    private static SimpleParticleType particle(String name) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, HollowStar.id(name), FabricParticleTypes.simple());
    }
}
