package net.anas.hollowstar.outbreak;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** How much time the world has. Chosen when it is created, and a game rule after that. */
public enum Pace {
    EASY(7 * Outbreak.DAY, 15 * Outbreak.DAY / 2, 6 * Outbreak.DAY, 3),
    MEDIUM(3 * Outbreak.DAY, 7 * Outbreak.DAY / 2, 2 * Outbreak.DAY, 1.5),
    HARD(Outbreak.DAY / 2, 3 * Outbreak.DAY / 2, 0, 1);

    /** When the first star falls, in ticks. */
    public final int earliest;
    public final int latest;
    /** How long a larva lies in a body before that body starts to turn, in ticks. */
    public final int sleeps;
    /**
     * How much longer the phases of the world and the breaks between the stars are, how much more a parasite has to eat before it
     * grows or melts together with others, and how much rarer the strong ones are.
     */
    public final double slower;

    Pace(int earliest, int latest, int sleeps, double slower) {
        this.earliest = earliest;
        this.latest = latest;
        this.sleeps = sleeps;
        this.slower = slower;
    }

    public static double slower(Level level) {
        return level instanceof ServerLevel server ? server.getGameRules().get(Outbreak.PACE).slower : 1;
    }

    public Component title() {
        return Component.translatable(Outbreak.PACE.getDescriptionId() + "." + this.name().toLowerCase(Locale.ROOT));
    }

    public Component about() {
        return Component.translatable(Outbreak.PACE.getDescriptionId() + "." + this.name().toLowerCase(Locale.ROOT) + ".about");
    }
}
