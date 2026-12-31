package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** What parasites shoot and throw. Each has a model of its own, made by tools/mob_models/arms.py. */
public enum ShotKind {
    SPINE(0.015, 0.3F, ModParticles.BLOOD, ModSounds.BONE_HIT),
    RIB(0.03, 0.35F, ModParticles.BLOOD, ModSounds.BONE_HIT),
    ICE(0.02, 0.35F, ParticleTypes.SNOWFLAKE, ModSounds.ICE),
    SPORE(0.05, 0.5F, ParticleTypes.CRIMSON_SPORE, ModSounds.SPLAT),
    VENOM(0.045, 0.4F, ParticleTypes.ITEM_SLIME, ModSounds.SPLAT),
    WEB(0.03, 0.5F, ParticleTypes.ITEM_COBWEB, ModSounds.SPLAT),
    EMBER(0.045, 0.4F, ParticleTypes.FLAME, ModSounds.FIRE),
    GOLD(0.03, 0.3F, null, ModSounds.RUST_HIT),
    AXE(0, 0.7F, ModParticles.BLOOD, ModSounds.RUST_HIT),
    BOLT(0.008, 0.5F, ModParticles.BLOOD, ModSounds.BONE_HIT),
    EGG(0.05, 0.4F, null, ModSounds.EGG_CRACK),
    LARVA(0.05, 0.4F, ModParticles.BLOOD, ModSounds.SPLAT),
    SOOT(0, 0.5F, ModParticles.SHADE, ModSounds.SLASH),
    SWORD(0, 0.4F, ModParticles.BLOOD, ModSounds.RUST_HIT),
    SHELL(0, 0.35F, ModParticles.BLOOD, ModSounds.BITE),
    STAR(0.0, 0.6F, ModParticles.SHADE, ModSounds.STONE),
    STING(0, 0.25F, null, ModSounds.BONE_HIT),
    MEAT(0.05, 0.5F, ModParticles.FLIES, ModSounds.SPLAT),
    GAS(0.05, 0.45F, ParticleTypes.NOXIOUS_GAS, ModSounds.BURST),
    POWDER(0.05, 0.45F, ParticleTypes.SMOKE, ModSounds.SPLAT),
    TEAR(0.01, 0.35F, null, ModSounds.SPLAT),
    SKULL(0, 0.45F, ModParticles.SHADE, ModSounds.SHATTER),
    SCALE(0.015, 0.35F, null, ModSounds.SHATTER),
    PEARL(0.045, 0.8F, ModParticles.BLOOD, ModSounds.PEARL),
    TIMBER(0.045, 0.7F, null, ModSounds.TIMBER),
    TOOTH(0.012, 0.3F, ModParticles.BLOOD, ModSounds.BONE_HIT);

    /** Blocks per tick and tick. */
    public final double gravity;
    public final float size;
    public final @Nullable ParticleOptions trail;
    public final SoundEvent sound;

    ShotKind(double gravity, float size, @Nullable ParticleOptions trail, SoundEvent sound) {
        this.gravity = gravity;
        this.size = size;
        this.trail = trail;
        this.sound = sound;
    }

    public String look() {
        return "shot_" + this.name().toLowerCase(Locale.ROOT);
    }
}
