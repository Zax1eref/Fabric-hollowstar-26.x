package net.anas.hollowstar.outbreak;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.ModAttachments;
import net.anas.hollowstar.meteor.Meteors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.anas.hollowstar.mind.Descent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;

import java.util.List;

/** Many small stars at once. They keep the same distance from beds and buildings as the big ones. */
public final class Shower {
    private static final int LOOK = 20;
    private static final int SOONEST = 40;
    private static final int LATEST = 160;

    private static int left;
    private static int pause;

    private Shower() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() == Level.OVERWORLD) {
                if (left > 0) {
                    fall(level);
                } else if (level.getGameTime() % LOOK == 3) {
                    look(level);
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> left = 0);
    }

    public static boolean isFalling() {
        return left > 0;
    }

    private static void look(ServerLevel level) {
        Phase phase = Outbreak.phase(level);
        if (Descent.isHere(level) || !phase.reached(Phase.BLOOD_SKY) || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(Meteors.RULE) || players(level).isEmpty()) {
            return;
        }
        long next = level.globalAttachments().getAttachedOrElse(ModAttachments.NEXT_SHOWER, (long) Outbreak.DAY / 4) - LOOK;
        if (next <= 0 && level.isDarkOutside()) { // they look best at night
            begin(level, phase);
            next = pause(phase, level.getRandom());
        }
        level.globalAttachments().setAttached(ModAttachments.NEXT_SHOWER, Math.max(0, next));
    }

    /** From three days down to one. */
    private static long pause(Phase phase, RandomSource random) {
        double days = Mth.clampedMap(phase.number(), Phase.BLOOD_SKY.number(), Phase.LAST, 3.0, 1.0);
        return (long) (Outbreak.DAY * days * (0.75 + 0.5 * random.nextDouble()));
    }

    public static void begin(ServerLevel level, Phase phase) {
        left = 6 + level.getRandom().nextInt(3) + Math.max(0, phase.number() - Phase.BLOOD_SKY.number());
        pause = SOONEST;
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.translatable("message.hollowstar.shower").withStyle(ChatFormatting.DARK_RED));
            Outbreak.hear(player, ModSounds.STAR_CALL, 1);
        }
    }

    private static void fall(ServerLevel level) {
        if (--pause > 0) {
            return;
        }
        List<ServerPlayer> players = players(level);
        left--;
        pause = level.getRandom().nextIntBetweenInclusive(SOONEST, LATEST);
        if (players.isEmpty()) {
            return;
        }
        BlockPos site = Meteors.site(level, players.get(level.getRandom().nextInt(players.size())));
        if (site != null) {
            int size = level.getRandom().nextInt(4) == 0 ? 2 : 1;
            Meteors.launch(level, site, size, size, size);
        }
    }

    private static List<ServerPlayer> players(ServerLevel level) {
        return level.players().stream().filter(player -> !player.isSpectator() && player.isAlive()).toList();
    }
}
