package net.anas.hollowstar.outbreak;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** How far the world has fallen. There is no way back, but it can be slowed down. */
public enum Phase {
    /** Before the first star has fallen. */
    QUIET(0, 2, 1, 0, 0, 0, 0, 20),
    VISITOR(2, 2, 1, 0, 0, 0, 0, 20),
    INCUBATION(2, 2, 1, 0.02, 3, 8, 6000, 20),
    OUTBREAK(3, 3, 1, 0.05, 4, 14, 5000, 22),
    PACKS(3, 3, 1, 0.08, 5, 18, 5000, 26),
    FALLEN_VILLAGES(3, 4, 1, 0.12, 6, 22, 4500, 28),
    MASS_MUTATION(4, 4, 2, 0.18, 6, 24, 4000, 30),
    BLOOD_SKY(4, 4, 2, 0.25, 7, 28, 3600, 32),
    HIVE_LORDS(4, 4, 2, 0.33, 8, 30, 3200, 34),
    CATACLYSM(5, 4, 3, 0.45, 9, 34, 2800, 36),
    DOOMSDAY(0, 4, 3, 0.6, 10, 38, 2400, 40);

    private static final Phase[] ALL = values();
    public static final int LAST = ALL.length - 1;

    /** How many days it lasts if nobody hurries it or holds it up. The last one never ends. */
    public final double days;
    private final int maxStage;
    private final int firstStage;
    /** The share of animals and monsters that are taken before anybody sees them. */
    public final double born;
    /** How many hunt together. */
    public final int pack;
    /** With this many parasites around a player no further pack sets out. */
    public final int crowd;
    /** The average time between two packs for each player. */
    public final int pause;
    /** How far away they notice healthy bodies. */
    public final double senses;

    Phase(double days, int maxStage, int firstStage, double born, int pack, int crowd, int pause, double senses) {
        this.days = days;
        this.maxStage = maxStage;
        this.firstStage = firstStage;
        this.born = born;
        this.pack = pack;
        this.crowd = crowd;
        this.pause = pause;
        this.senses = senses;
    }

    public static Phase of(int number) {
        return ALL[Math.clamp(number, 0, LAST)];
    }

    /** From 0 to 10. */
    public int number() {
        return this.ordinal();
    }

    public boolean reached(Phase other) {
        return this.compareTo(other) >= 0;
    }

    /** How often a pack is led by something that was several bodies once. */
    public float led() {
        return !this.reached(MASS_MUTATION) ? 0 : 0.1F + 0.06F * (this.ordinal() - MASS_MUTATION.ordinal());
    }

    /** Nothing evolves beyond this. */
    public int maxStage() {
        return this.maxStage;
    }

    /** From here on no stage is left to climb, so the last one hardens: its health goes from 6 times that of a healthy body to 10 times. */
    public double toughness() {
        return 1 + Math.clamp(this.ordinal() - FALLEN_VILLAGES.ordinal(), 0, 4) / 6.0;
    }

    /** Its blows grow less than its health, or nobody would survive the first one. */
    public double strength() {
        return 1 + 0.4 * (this.toughness() - 1);
    }

    /** What a host turns into. */
    public int firstStage() {
        return this.firstStage;
    }

    public MutableComponent title() {
        return Component.translatable("phase.hollowstar." + this.name().toLowerCase(Locale.ROOT));
    }

    public MutableComponent omen() {
        return Component.translatable("phase.hollowstar." + this.name().toLowerCase(Locale.ROOT) + ".omen");
    }
}
