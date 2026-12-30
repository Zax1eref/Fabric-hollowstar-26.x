package net.anas.hollowstar.infection;

import net.anas.hollowstar.mind.HiveMind;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.item.MindHeartItem;
import net.anas.hollowstar.mind.Descent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The infection inside a player, from 0 to 100. Hits from parasites and larvae that dig in raise it. A little of it is
 * fought off by the body, more than that keeps growing until it is treated or the player dies of it.
 */
public final class PlayerInfection {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, HollowStar.id("infection"));

    public static final float DEADLY = 100;
    /** Below this the body still wins. */
    public static final float TAKES_HOLD = 10;
    /** Where symptoms get worse: veins, blurred sight, weakness, whispers, dying. */
    private static final float[] LEVELS = {TAKES_HOLD, 25, 50, 75, 90};
    /** From this value on, a body that a parasite kills gets up again. */
    public static final float RISES = 50;

    /** For every second. From 10 to 100 it takes 15 minutes on normal difficulty. */
    private static final float GROWTH = 0.1F;
    private static final float HEALING = 0.15F;
    private static final float SUPPRESSED_GROWTH = 0.2F;

    private static final float HIT = 4;
    private static final float HIT_PER_STAGE = 1.5F;
    private static final float HIT_SPREADS_FAST = 1.5F;
    private static final float LARVA_BITE = 3;
    private static final float LARVA_DIGS_IN = 20;
    private static final float LARVA_CHANCE = 0.35F;

    public static final float MASK = 0.5F;
    public static final float CHITIN_PIECE = 0.1F;
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static final int SUPPRESSED_TICKS = 5 * 60 * 20;
    public static final int VACCINATED_TICKS = 10 * 60 * 20;

    private PlayerInfection() {
    }

    // ------------------------------------------------------------ questions

    public static float get(Player player) {
        return player.getAttachedOrElse(ModAttachments.PLAYER_INFECTION, 0F);
    }

    /** How bad it is, from 0 for no symptoms to 5 for dying. */
    public static int level(float infection) {
        int level = 0;
        while (level < LEVELS.length && infection >= LEVELS[level]) {
            level++;
        }
        return level;
    }

    /** What the player feels: medicine takes one step away. */
    public static int symptoms(Player player) {
        int level = level(get(player));
        return level > 0 && player.hasEffect(ModEffects.SUPPRESSED) ? level - 1 : level;
    }

    /** How much of a new infection is kept out, from 0 to 1. */
    public static float protection(Player player) {
        if (player.hasEffect(ModEffects.VACCINATED) || MindHeartItem.isHeld(player)) {
            return 1;
        }
        float protection = 0;
        for (EquipmentSlot slot : ARMOUR) {
            protection += player.getItemBySlot(slot).is(ModItems.INFECTION_MASK) ? MASK : player.getItemBySlot(slot).is(ModTags.CHITIN_ARMOR) ? CHITIN_PIECE : 0;
        }
        return Math.min(protection, 0.8F);
    }

    /** Percent for every second, below 0 while the body is winning. */
    public static float growth(Player player) {
        Difficulty difficulty = player.level().getDifficulty();
        if (MindHeartItem.isHeld(player)) {
            return -5 * HEALING;
        }
        if (difficulty == Difficulty.PEACEFUL || get(player) < TAKES_HOLD || Descent.isOver(player.level())) {
            return -HEALING;
        }
        float growth = GROWTH * (difficulty == Difficulty.EASY ? 0.7F : difficulty == Difficulty.HARD ? 1.3F : 1);
        return player.hasEffect(ModEffects.SUPPRESSED) ? growth * SUPPRESSED_GROWTH : growth;
    }

    private static boolean immune(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    // ------------------------------------------------------------ getting in and out

    public static void set(ServerPlayer player, float infection) {
        float before = get(player);
        float after = Mth.clamp(infection, 0, DEADLY);
        if (after == before) {
            return;
        }
        if (after == 0) {
            player.removeAttached(ModAttachments.PLAYER_INFECTION);
        } else {
            player.setAttached(ModAttachments.PLAYER_INFECTION, after);
        }
        int level = level(after);
        if (level > level(before)) {
            player.sendOverlayMessage(Component.translatable("message.hollowstar.symptoms." + level));
        } else if (before == 0) {
            player.sendOverlayMessage(Component.translatable("message.hollowstar.symptoms.0"));
        }
    }

    /** A new infection from outside, which masks, armour and vaccines keep out. */
    public static void expose(ServerPlayer player, float amount) {
        if (!immune(player) && player.isAlive()) {
            set(player, get(player) + amount * (1 - protection(player)));
        }
    }

    /** It is already inside. No mask and no armour helps against that. */
    public static void swallow(ServerPlayer player, float amount) {
        if (!immune(player) && player.isAlive() && !player.hasEffect(ModEffects.VACCINATED) && !MindHeartItem.isHeld(player)) {
            set(player, get(player) + amount);
        }
    }

    /** So little at a time that nobody notices before it is too late for the body to win. */
    public static void seep(ServerPlayer player, float amount) {
        if (!immune(player) && player.isAlive() && player.level().getDifficulty() != Difficulty.PEACEFUL) {
            float before = get(player);
            float after = before + amount * (1 - protection(player));
            if (level(after) > level(before)) {
                set(player, after);
            } else if (after > before) {
                player.setAttached(ModAttachments.PLAYER_INFECTION, after);
            }
        }
    }

    /** A parasite broke the skin. `share` is how much of a full hit this was. */
    static void bitten(ServerPlayer player, Entity attacker, float share) {
        if (immune(player) || player.level().getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        if (attacker instanceof Parasite larva && Infection.isLarva(larva)) {
            if (player.isAlive() && player.getRandom().nextFloat() < LARVA_CHANCE * (1 - protection(player))) {
                digIn(player, larva);
            } else {
                expose(player, LARVA_BITE);
            }
            return;
        }
        float amount = share * (HIT + HIT_PER_STAGE * (Infection.stage(attacker) - 1));
        boolean pure = attacker instanceof Apex || attacker instanceof Brood || attacker instanceof HiveMind; // nothing in its blood ever was anything else
        expose(player, pure || attacker.is(ModTags.SPREADS_FAST) ? amount * HIT_SPREADS_FAST : amount);
    }

    /** The larva is gone. It is not dead. */
    public static void digIn(ServerPlayer player, Parasite larva) {
        Infection.burst(larva, 25);
        Infection.sound(player, ModSounds.BURROW_IN, 1);
        larva.discard();
        int before = level(get(player));
        set(player, get(player) + LARVA_DIGS_IN);
        if (level(get(player)) == before) {
            player.sendOverlayMessage(Component.translatable("message.hollowstar.dug_in"));
        }
    }

    /** Everything is gone, and so are the symptoms. */
    public static boolean cure(ServerPlayer player) {
        boolean sick = get(player) > 0;
        player.removeAttached(ModAttachments.PLAYER_INFECTION);
        for (Holder<MobEffect> symptom : List.of(MobEffects.WEAKNESS, MobEffects.SLOWNESS)) {
            MobEffectInstance effect = player.getEffect(symptom);
            if (effect != null && effect.isAmbient() && !effect.isVisible()) {
                player.removeEffect(symptom);
            }
        }
        return sick;
    }

    // ------------------------------------------------------------ every tick

    static void tick(ServerPlayer player) {
        float infection = get(player);
        if (infection <= 0 || !player.isAlive() || immune(player)) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            infection += growth(player);
            set(player, infection);
            if (infection >= DEADLY) {
                succumb(player);
                return;
            }
        }
        symptoms(player, symptoms(player));
    }

    private static void symptoms(ServerPlayer player, int level) {
        int time = player.tickCount;
        if (level >= 2 && player.getRandom().nextInt(level >= 4 ? 260 : 500) == 0) {
            cough(player);
        }
        if (level >= 3) {
            if (time % 20 == 0) {
                feel(player, MobEffects.WEAKNESS);
                player.causeFoodExhaustion(0.12F);
            }
            int beat = level >= 5 ? 16 : level == 4 ? 26 : 40;
            if (time % beat == 0) {
                hear(player, ModSounds.HEART, Vec3.ZERO, 0.45F + 0.2F * (level - 3), 0.85F + 0.08F * (level - 3));
            }
        }
        if (level >= 4) {
            if (time % 20 == 0) {
                feel(player, MobEffects.SLOWNESS);
            }
            if (player.getRandom().nextInt(400) == 0) {
                whisper(player);
            }
        }
        if (level >= 5 && time % 80 == 0) {
            player.hurtServer(player.level(), damage(player), 1);
        }
    }

    /** No swirls around the player, only the icon. */
    private static void feel(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 50, 0, true, false, true));
    }

    private static void cough(ServerPlayer player) {
        Infection.sound(player, ModSounds.COUGH, 0.92F + player.getRandom().nextFloat() * 0.16F);
        Vec3 mouth = player.getEyePosition().add(player.getLookAngle().scale(0.45)).subtract(0, 0.15, 0);
        player.level().sendParticles(Infection.crumbs(), mouth.x, mouth.y, mouth.z, 8, 0.05, 0.05, 0.05, 0.04);
        player.level().sendParticles(ModParticles.BLOOD, mouth.x, mouth.y, mouth.z, 10, 0.2, 0.1, 0.2, 0.02);
    }

    /** Something calls from behind. Nobody else hears it. */
    private static void whisper(ServerPlayer player) {
        Vec3 behind = player.getLookAngle().multiply(1, 0, 1).normalize().scale(-6);
        switch (player.getRandom().nextInt(3)) {
            case 0 -> hear(player, ModSounds.BEHIND, behind.scale(0.4), 0.9F, 1);
            case 1 -> hear(player, ModSounds.FAR, behind.scale(1.6), 0.8F, 1);
            default -> hear(player, ModSounds.WHISPER, behind.scale(0.15), 0.8F, 1); // right in your ear
        }
    }

    /** Only the feeling that somebody stands there. */
    public static void behind(ServerPlayer player) {
        hear(player, ModSounds.BEHIND, player.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.4), 1, 1);
    }

    /** Only this player hears it. */
    static void hear(ServerPlayer player, SoundEvent sound, Vec3 from, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.AMBIENT, player.getX() + from.x, player.getEyeY() + from.y, player.getZ() + from.z,
                volume, pitch, player.getRandom().nextLong()));
    }

    // ------------------------------------------------------------ the end

    public static DamageSource damage(LivingEntity body) {
        return body.damageSources().source(DAMAGE);
    }

    /** The parasite wins, unless something keeps the player from dying. */
    public static void succumb(ServerPlayer player) {
        Infection.burst(player, 60);
        Infection.sound(player, ModSounds.TRANSFORM, 1);
        player.hurtServer(player.level(), damage(player), Float.MAX_VALUE);
        if (player.isAlive()) {
            set(player, RISES); // a totem pushes it back
        }
    }
}
