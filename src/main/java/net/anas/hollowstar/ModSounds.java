package net.anas.hollowstar;

import com.google.gson.JsonParser;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.MoveBook;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Everything that can be heard. Not one of these is a sound of the game: tools/sounds/build.py makes them all. Every mob
 * has a voice of its own, and there is somebody in it.
 */
public final class ModSounds {
    // jaws, claws and feet
    public static final SoundEvent EAT = sound("eat");
    public static final SoundEvent BITE = sound("bite");
    public static final SoundEvent GULP = sound("gulp");
    public static final SoundEvent VOMIT = sound("vomit");
    public static final SoundEvent TEAR = sound("tear");
    public static final SoundEvent SNAP = sound("snap");
    public static final SoundEvent SLASH = sound("slash");
    public static final SoundEvent STEP_FLESH = sound("step_flesh");
    public static final SoundEvent STEP_BONE = sound("step_bone");
    public static final SoundEvent STEP_HEAVY = sound("step_heavy");

    // moves
    public static final SoundEvent GRAB = sound("grab");
    public static final SoundEvent STRUGGLE = sound("struggle");
    public static final SoundEvent SLAM = sound("slam");
    public static final SoundEvent WHOOSH = sound("whoosh");
    public static final SoundEvent LASH = sound("lash");
    public static final SoundEvent REEL = sound("reel");
    public static final SoundEvent CHAIN = sound("chain");
    public static final SoundEvent SPIT = sound("spit");
    public static final SoundEvent THROW = sound("throw");
    public static final SoundEvent BONE_SHOT = sound("bone_shot");
    public static final SoundEvent SPLAT = sound("splat");
    public static final SoundEvent BONE_HIT = sound("bone_hit");
    public static final SoundEvent RUST_HIT = sound("rust_hit");
    public static final SoundEvent SHATTER = sound("shatter");
    public static final SoundEvent BURST = sound("burst");
    public static final SoundEvent BLAST = sound("blast");
    public static final SoundEvent FIRE = sound("fire");
    public static final SoundEvent WHIRL = sound("whirl");
    public static final SoundEvent SWARM = sound("swarm");
    public static final SoundEvent BURROW = sound("burrow");
    public static final SoundEvent HANG = sound("hang");
    public static final SoundEvent WAIL = sound("wail");
    public static final SoundEvent GAZE = sound("gaze");
    public static final SoundEvent LURE = sound("lure");
    public static final SoundEvent SERMON = sound("sermon");
    public static final SoundEvent VANISH = sound("vanish");
    public static final SoundEvent LAUGH = sound("laugh");
    public static final SoundEvent SOB = sound("sob");
    public static final SoundEvent TICK = sound("tick");
    public static final SoundEvent TOLL = sound("toll");
    public static final SoundEvent STUN = sound("stun");
    public static final SoundEvent INHALE = sound("inhale");

    // out of the ground and out of the sky
    public static final SoundEvent WARN = sound("warn");
    public static final SoundEvent ERUPT = sound("erupt");
    public static final SoundEvent LIMB = sound("limb");
    public static final SoundEvent MAW = sound("maw");
    public static final SoundEvent SPEAR = sound("spear");
    public static final SoundEvent TEETH = sound("teeth");
    public static final SoundEvent WOUND = sound("wound");
    public static final SoundEvent ROOTS = sound("roots");
    public static final SoundEvent HANDS = sound("hands");
    public static final SoundEvent STONE = sound("stone");
    public static final SoundEvent STALKS = sound("stalks");
    public static final SoundEvent WORM = sound("worm");
    public static final SoundEvent ICE = sound("ice");

    // how it begins
    public static final SoundEvent BURROW_IN = sound("burrow_in");
    public static final SoundEvent CRAWL = sound("crawl");
    public static final SoundEvent SPROUT = sound("sprout");
    public static final SoundEvent PULLED_UP = sound("pulled_up");
    public static final SoundEvent TURN = sound("turn");
    public static final SoundEvent COCOON = sound("cocoon");
    public static final SoundEvent COCOON_BEAT = sound("cocoon_beat");
    public static final SoundEvent HATCH = sound("hatch");
    public static final SoundEvent CURED = sound("cured");
    public static final SoundEvent CARVE = sound("carve");
    public static final SoundEvent BURN = sound("burn");
    public static final SoundEvent EGG_CRACK = sound("egg_crack");
    public static final SoundEvent EGG_HATCH = sound("egg_hatch");

    // inside your own head
    public static final SoundEvent HEART = sound("heart");
    public static final SoundEvent COUGH = sound("cough");
    public static final SoundEvent WHISPER = sound("whisper");
    public static final SoundEvent BEHIND = sound("behind");
    public static final SoundEvent FAR = sound("far");
    public static final SoundEvent TRANSFORM = sound("transform");
    public static final SoundEvent RISE = sound("rise");
    /** Somewhere out there, when the brood is near. */
    public static final SoundEvent DREAD = sound("dread");

    // the world
    public static final SoundEvent STAR_CALL = sound("star_call");
    public static final SoundEvent STAR_SCREAM = sound("star_scream");
    public static final SoundEvent PACK = sound("pack");
    public static final SoundEvent DOOR = sound("door");

    // the hive
    public static final SoundEvent HIVE_BEAT = sound("hive_beat");
    public static final SoundEvent HIVE_BREATH = sound("hive_breath");
    public static final SoundEvent HIVE_HURT = sound("hive_hurt");
    public static final SoundEvent HIVE_SCREAM = sound("hive_scream");
    public static final SoundEvent HIVE_CALL = sound("hive_call");
    public static final SoundEvent HIVE_DEATH = sound("hive_death");
    public static final SoundEvent HIVE_ROOT = sound("hive_root");
    public static final SoundEvent KNOT_WAKE = sound("knot_wake");
    public static final SoundEvent KNOT_BREAK = sound("knot_break");

    // many in one
    public static final SoundEvent MELT = sound("melt");
    public static final SoundEvent APEX_RISE = sound("apex_rise");
    public static final SoundEvent LORD = sound("lord");
    public static final SoundEvent CATACLYSM = sound("cataclysm");
    /** The star lets go of the sky, arrives, loses an arm, opens its eye and goes out. */
    public static final SoundEvent MIND_FALL = sound("mind_fall");
    public static final SoundEvent MIND_LAND = sound("mind_land");
    public static final SoundEvent MIND_GAZE = sound("mind_gaze");
    public static final SoundEvent MIND_END = sound("mind_end");
    public static final SoundEvent MIND_BURSTS = sound("mind_bursts");
    public static final SoundEvent MIND_SWALLOWS = sound("mind_swallows");
    public static final SoundEvent ARM_TORN = sound("arm_torn");
    public static final SoundEvent STEP_GIANT = sound("step_giant");
    public static final SoundEvent HYMN = sound("hymn");
    public static final SoundEvent MARCH = sound("march");
    public static final SoundEvent WHALE = sound("whale");
    public static final SoundEvent FURNACE = sound("furnace");
    public static final SoundEvent TIMBER = sound("timber");
    public static final SoundEvent HERD = sound("herd");
    public static final SoundEvent WINGS = sound("wings");
    public static final SoundEvent PEARL = sound("pearl");

    // from the sky
    public static final SoundEvent METEOR_FALL = sound("meteor_fall");
    public static final SoundEvent METEOR_ROAR = sound("meteor_roar");
    public static final SoundEvent METEOR_IMPACT = sound("meteor_impact");
    public static final SoundEvent CORE_HUM = sound("core_hum");
    public static final SoundEvent SIZZLE = sound("sizzle");
    public static final SoundEvent ROCK_BREAK = sound("rock_break");
    public static final SoundEvent ROCK_STEP = sound("rock_step");
    public static final SoundEvent ASH_STEP = sound("ash_step");

    // fire
    public static final SoundEvent FLAME_START = sound("flame_start");
    public static final SoundEvent FLAME = sound("flame");
    public static final SoundEvent FLAME_STOP = sound("flame_stop");
    public static final SoundEvent FLAME_EMPTY = sound("flame_empty");
    public static final SoundEvent RELOAD = sound("reload");
    public static final SoundEvent GRENADE_THROW = sound("grenade_throw");
    public static final SoundEvent GRENADE_BURST = sound("grenade_burst");
    public static final SoundEvent INFERNO = sound("inferno");

    // tools
    public static final SoundEvent SCAN = sound("scan");
    public static final SoundEvent INJECT = sound("inject");
    public static final SoundEvent DRINK = sound("drink");
    public static final SoundEvent PAGE = sound("page");
    public static final SoundEvent WRITE = sound("write");
    public static final SoundEvent SYRINGE = sound("syringe");
    public static final SoundEvent WEAR = sound("wear");

    // infected food, and things made of infected ore
    public static final SoundEvent ROT_EAT = sound("rot_eat");
    public static final SoundEvent GNAW = sound("gnaw");
    public static final SoundEvent LUNG = sound("lung");
    public static final SoundEvent TONGUE = sound("tongue");
    public static final SoundEvent EYE_OPEN = sound("eye_open");

    /** What a mob sounds like once it has been taken. The cry comes before its special move. */
    public record Voice(SoundEvent idle, SoundEvent hurt, SoundEvent death, SoundEvent cry) {
    }

    private static final String ANY = "any";
    private static final Map<String, Voice> VOICES = new HashMap<>();
    private static final Set<String> BONY = Set.of("skeleton", "stray", "bogged", "parched", "wither_skeleton", "skeleton_horse", "spider", "cave_spider", "silverfish",
            "endermite", "armadillo", "goat", "sheep", "turtle", "creaking", "iron_golem", "copper_golem", "shulker", "chicken", "larva", "hugger", "burrower", "stalker", "healer", "flyer", "tendril", "ribtrap");

    private ModSounds() {
    }

    static void register() {
        for (String mob : MoveBook.names()) {
            if (!mob.contains(":")) {
                voice(mob);
            }
        }
        voice("larva");
        for (ApexKind kind : ApexKind.values()) {
            voice(kind.id);
        }
        for (BroodKind kind : BroodKind.values()) {
            voice(kind.id);
        }
        VOICES.put("chrysalis", new Voice(COCOON_BEAT, SPLAT, TEAR, STRUGGLE));
        VOICES.put("hive_heart", new Voice(HIVE_BREATH, HIVE_HURT, HIVE_DEATH, HIVE_SCREAM));
        voice(ANY);
    }

    private static void voice(String mob) {
        String path = "voice." + mob + ".";
        VOICES.put(mob, new Voice(sound(path + "idle"), sound(path + "hurt"), sound(path + "death"), sound(path + "cry")));
    }

    private static SoundEvent sound(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, HollowStar.id(name), SoundEvent.createVariableRangeEvent(HollowStar.id(name)));
    }

    /** How far each sound carries, from sounds.json. */
    private static final Map<String, Float> REACH = new HashMap<>();
    /** Nothing is heard farther than this, however loud it is. */
    private static final float FARTHEST = 256;

    static {
        try (Reader reader = new InputStreamReader(ModSounds.class.getResourceAsStream("/assets/" + HollowStar.MOD_ID + "/sounds.json"), StandardCharsets.UTF_8)) {
            JsonParser.parseReader(reader).getAsJsonObject().asMap().forEach((name, sound) ->
                    REACH.put(name, sound.getAsJsonObject().getAsJsonArray("sounds").get(0).getAsJsonObject().get("attenuation_distance").getAsFloat()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The server only tells players within 16 blocks of a sound, although many of these carry much farther. */
    public static float range(SoundEvent sound, float volume, float usual) {
        Float reach = sound.location().getNamespace().equals(HollowStar.MOD_ID) ? REACH.get(sound.location().getPath()) : null;
        return reach == null ? usual : Math.min(FARTHEST, reach * Math.max(1, volume));
    }

    public static Holder<SoundEvent> holder(SoundEvent sound) {
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound);
    }

    public static Voice voice(EntityType<?> type) {
        Voice voice = VOICES.get(MoveBook.name(type));
        return voice == null ? VOICES.get(ANY) : voice;
    }

    public static SoundEvent step(Entity mob) {
        return mob.getBbWidth() > 1.6F ? STEP_HEAVY : BONY.contains(MoveBook.name(mob.getType())) ? STEP_BONE : STEP_FLESH;
    }

    /** The further it has come, the deeper it sounds. */
    public static float depth(Entity mob, RandomSource random) {
        float size = mob instanceof LivingEntity living && living.isBaby() ? 1.3F : 1;
        return size * (1.08F - 0.06F * Math.max(1, Infection.stage(mob)) + (random.nextFloat() - 0.5F) * 0.14F);
    }

    /** What a taken body makes of a sound that its host would have made. */
    public static SoundEvent warp(Entity mob, SoundEvent sound) {
        String path = sound.location().getPath();
        if (sound.location().getNamespace().equals(HollowStar.MOD_ID) || !path.startsWith("entity.") && !path.endsWith(".step")) {
            return sound;
        }
        String last = path.substring(path.lastIndexOf('.') + 1);
        Voice voice = voice(mob.getType());
        if (last.contains("step") || last.contains("gallop") || last.equals("land") || last.equals("jump")) {
            return step(mob);
        } else if (last.contains("hurt") || last.contains("damage")) {
            return voice.hurt;
        } else if (last.contains("death")) {
            return voice.death;
        } else if (last.contains("eat") || last.contains("drink") || last.contains("burp")) {
            return EAT;
        } else if (last.contains("attack") || last.contains("bite") || last.contains("sting")) {
            return BITE;
        } else if (last.contains("shoot") || last.contains("spit") || last.contains("throw")) {
            return SPIT;
        } else if (last.contains("teleport") || last.contains("mirror")) {
            return VANISH;
        } else if (last.contains("swim") || last.contains("splash") || last.contains("flap") || last.contains("fall") || last.contains("explode")) {
            return sound;
        } else if (last.contains("roar") || last.contains("scream") || last.contains("warn") || last.contains("angry") || last.contains("prepare") || last.contains("primed")) {
            return voice.cry;
        }
        return voice.idle;
    }
}
