package net.anas.hollowstar.outbreak;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.mind.Descent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** The clock of the end of the world. All dimensions share it. */
public final class Outbreak {
    /**
     * @param spent    ticks that this phase has lasted, as the parasites count them
     * @param pressure ticks that they are ahead (or behind, if negative) because of what they and the players did
     * @param seen     world clock at the last look
     */
    public record Clock(long spent, long pressure, long seen) {
        public static final Codec<Clock> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("spent").forGetter(Clock::spent),
                Codec.LONG.fieldOf("pressure").forGetter(Clock::pressure),
                Codec.LONG.fieldOf("seen").forGetter(Clock::seen)).apply(i, Clock::new));
    }

    /** In percent. 0 stops the clock. */
    public static final GameRule<Integer> SPEED = GameRuleBuilder.forInteger(100).range(0, 10000).category(GameRuleCategory.SPAWNING).buildAndRegister(HollowStar.id("outbreak_speed"));
    /** What is chosen when a world is created. */
    public static final GameRule<Pace> PACE = GameRuleBuilder.forEnum(Pace.MEDIUM).category(GameRuleCategory.SPAWNING).buildAndRegister(HollowStar.id("difficulty"));

    public static final int DAY = 24000;
    static final int LOOK = 20;
    /** One look in so many brings a call from above, which is about every five minutes. */
    private static final int CALLS = 300;

    // what everybody does to the clock, in ticks
    public static final int HOST_TAKEN = 300;
    public static final int PERSON_KILLED = 1200;
    public static final int ANIMAL_KILLED = 120;
    public static final int PARASITE_KILLED = -90;
    public static final int EGG_DESTROYED = -240;
    public static final int CORE_DESTROYED = -1200;

    /** Between the first impact and the first phase. */
    private static final int AFTERMATH = 200;
    /** The game time at which the first phase begins, or 0 if no star has fallen. */
    private static long arrival;

    private Outbreak() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.overworld().getGameTime() % LOOK == 0) {
                look(server);
            }
        });
        Hunts.register();
        Siege.register();
        Shower.register();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> arrival = 0);
    }

    // ------------------------------------------------------------ questions

    /** The same on the server and on every client. */
    public static Phase phase(Level level) {
        return Phase.of(level.globalAttachments().getAttachedOrElse(ModAttachments.PHASE, 0));
    }

    public static Clock clock(MinecraftServer server) {
        return server.globalAttachments().getAttachedOrElse(ModAttachments.OUTBREAK_CLOCK, new Clock(0, 0, server.overworld().getOverworldClockTime()));
    }

    /** Days until the next phase if nothing gets in the way. */
    public static double daysLeft(MinecraftServer server) {
        return Math.max(0, phase(server.overworld()).days - (double) clock(server).spent() / DAY) * server.overworld().getGameRules().get(PACE).slower;
    }

    /** How much of the world clock went by. A night slept through counts as a night. */
    public static long passed(long now, long seen) {
        long passed = now - seen;
        return passed < LOOK || passed > DAY ? LOOK : passed; // otherwise the clock stands still or was changed by hand
    }

    // ------------------------------------------------------------ the clock

    private static void look(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (server.getPlayerList().getPlayers().stream().allMatch(ServerPlayer::isSpectator) || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Phase phase = phase(level);
        if (phase == Phase.QUIET) {
            if (Descent.isOver(level)) {
                return; // it does not begin again on its own
            }
            long time = level.getGameTime();
            if (arrival == 0 && Meteors.clock(level).fallen() > 0) { // a world from before the phases, or the first star is still in the air
                arrival = time + 2 * AFTERMATH;
            }
            if (arrival != 0 && time >= arrival) {
                enter(server, Phase.VISITOR);
            }
            return;
        }
        Clock clock = clock(server);
        long now = level.getOverworldClockTime();
        long moved = Math.round(passed(now, clock.seen()) * level.getGameRules().get(SPEED) / 100.0 * (100 + Hives.haste(server)) / 100 / level.getGameRules().get(PACE).slower);
        // whatever anybody does, it never runs faster than twice and never slower than half its speed
        long share = Mth.clamp(clock.pressure(), -moved / 2, moved);
        long spent = clock.spent() + moved + share;
        if (phase.number() < Phase.LAST && spent >= phase.days * DAY) {
            enter(server, Phase.of(phase.number() + 1));
            return;
        }
        server.globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Clock(spent, clock.pressure() - share, now));
        if (phase.reached(Phase.PACKS)) {
            for (ServerPlayer player : level.players()) { // it calls, and sometimes it seems to mean you
                if (player.getRandom().nextInt(CALLS) == 0 && level.canSeeSky(player.blockPosition().above())) {
                    hear(player, ModSounds.STAR_CALL, 0.45F);
                }
            }
        }
    }

    /** Somebody helped the parasites (more than 0) or hurt them (less than 0). */
    public static void press(ServerLevel level, int ticks) {
        MinecraftServer server = level.getServer();
        if (phase(level) != Phase.QUIET) {
            Clock clock = clock(server);
            server.globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Clock(clock.spent(), Mth.clamp(clock.pressure() + ticks, -DAY / 2, DAY), clock.seen()));
        }
    }

    /** Throws the clock forward or back at once, but never out of its phase. */
    public static void push(ServerLevel level, int ticks) {
        MinecraftServer server = level.getServer();
        Clock clock = clock(server);
        server.globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Clock(Math.max(0, clock.spent() + ticks), clock.pressure(), clock.seen()));
    }

    /** The first star has come down. */
    public static void arrived(ServerLevel level) {
        if (phase(level) == Phase.QUIET && level.getDifficulty() != Difficulty.PEACEFUL) {
            Descent.again(level.getServer());
            arrival = level.getGameTime() + AFTERMATH; // first everybody hears the rock
        }
    }

    /** Starts a phase and tells everybody. */
    public static void enter(MinecraftServer server, Phase phase) {
        set(server, phase);
        if (phase != Phase.QUIET) {
            server.getPlayerList().getPlayers().forEach(player -> announce(player, phase));
        }
    }

    /** Starts a phase without a word. */
    public static void set(MinecraftServer server, Phase phase) {
        arrival = 0;
        Descent.again(server);
        server.globalAttachments().setAttached(ModAttachments.PHASE, phase.number());
        server.globalAttachments().setAttached(ModAttachments.OUTBREAK_CLOCK, new Clock(0, 0, server.overworld().getOverworldClockTime()));
    }

    private static void announce(ServerPlayer player, Phase phase) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(30, 90, 50));
        player.connection.send(new ClientboundSetSubtitleTextPacket(phase.omen().withStyle(ChatFormatting.GRAY)));
        player.connection.send(new ClientboundSetTitleTextPacket(phase.title().withStyle(phase.reached(Phase.BLOOD_SKY) ? ChatFormatting.DARK_RED : ChatFormatting.DARK_PURPLE)));
        player.sendSystemMessage(Component.translatable("message.hollowstar.phase", phase.number(), phase.title()).withStyle(ChatFormatting.DARK_PURPLE));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0, false, false, false));
        hear(player, phase.reached(Phase.BLOOD_SKY) ? ModSounds.STAR_SCREAM : ModSounds.STAR_CALL, 1);
    }

    /** From everywhere at once. */
    public static void hear(ServerPlayer player, SoundEvent sound, float volume) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.AMBIENT, player.getX(), player.getEyeY() + 4, player.getZ(), volume, 1, player.getRandom().nextLong()));
    }
}
