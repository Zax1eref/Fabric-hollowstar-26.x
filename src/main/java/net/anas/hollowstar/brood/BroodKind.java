package net.anas.hollowstar.brood;

import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The small Hollow. None of them was ever an animal: they fall from the sky, crawl out of hives and walk with the packs.
 * They do not grow and do not melt into others. The later it is, the stronger they arrive.
 */
public enum BroodKind {
    /** A face on fingers. It jumps at yours and stays there. */
    HUGGER("hugger", 40, 5, 0.34, Body.CLIMBS, 0.6, 1.4F, 1, Phase.INCUBATION, 10),
    /** Goes under the ground and comes up where you stand. */
    BURROWER("burrower", 72, 9, 0.3, Body.WALKS, 0.8, 1.3F, 1.05F, Phase.OUTBREAK, 7),
    /** A stomach on legs. What it throws up eats armour, doors and walls. */
    SPITTER("spitter", 56, 8, 0.24, Body.KEEPS_AWAY, 0.85, 1.4F, 2.4F, Phase.OUTBREAK, 7),
    /** Calls everything that lives around it. */
    SCREAMER("screamer", 56, 6, 0.26, Body.KEEPS_AWAY, 0.9, 1.3F, 2, Phase.PACKS, 4),
    /** Full of infection. It wants to burst next to you, and burns before it can. */
    BLOATER("bloater", 52, 9, 0.23, Body.WALKS, 0.95, 1.3F, 1.9F, Phase.PACKS, 6),
    /** Only nerves. Whoever looks straight at it hardly sees it. */
    STALKER("stalker", 60, 12, 0.31, Body.STALKS, 1, 0.8F, 2.5F, Phase.FALLEN_VILLAGES, 6),
    /** Three people behind a wall of bones. Nothing goes through it from the front. */
    BULWARK("bulwark", 150, 12, 0.2, Body.WALKS, 1.15, 1.9F, 2, Phase.FALLEN_VILLAGES, 4),
    /** Gives the blood in its bags to the others. */
    HEALER("healer", 64, 6, 0.27, Body.KEEPS_AWAY, 0.9, 1.1F, 2.6F, Phase.MASS_MUTATION, 4),
    /** A chest that flies with its ribs, and drops what is still inside. */
    FLYER("flyer", 52, 9, 0.5, Body.FLIES, 0.8, 1.5F, 1.8F, Phase.BLOOD_SKY, 9),
    /** The mother of all of these. There is one at a time. */
    QUEEN("queen", 230, 14, 0.2, Body.WALKS, 1.1, 2.2F, 3.2F, Phase.HIVE_LORDS, 0),
    /** An arm of the hive itself. It grows out of old hives and nowhere else. */
    TENDRIL("tendril", 120, 12, 0, Body.STANDS, 0.75, 1, 6, Phase.OUTBREAK, 0),
    /** A flower with a face that turns to whoever comes, and spits its teeth. Like the next two it only grows round a hive. */
    SUNFACE("sunface", 46, 8, 0, Body.STANDS, 0.95, 0.9F, 3.2F, Phase.OUTBREAK, 0),
    /** A rib cage that lies open on the ground. It shuts on those who step into it. */
    RIBTRAP("ribtrap", 60, 7, 0, Body.STANDS, 1.1, 1.6F, 0.7F, Phase.OUTBREAK, 0),
    /** Breathes in, and pulls you closer. Then it breathes out. */
    LUNGBLOOM("lungbloom", 50, 6, 0, Body.STANDS, 1, 1.2F, 2.6F, Phase.OUTBREAK, 0);

    public enum Body {
        WALKS, CLIMBS, KEEPS_AWAY, STALKS, FLIES, STANDS
    }

    /** Compared to the numbers above, for the strengths 2, 3 and 4. This is how the taken bodies grow too, so these stay ahead of them. */
    private static final double[] HEALTH = {1, 1.6, 2.6};
    private static final double[] DAMAGE = {1, 1.6, 2.4};

    public final String id;
    private final double health;
    private final double damage;
    public final double speed;
    public final Body body;
    /** How much larger than its model it is. Width and height are those of the hitbox before that. */
    public final double size;
    public final float width;
    public final float height;
    /** From here on it can appear. */
    public final Phase first;
    /** How common it is. 0 for those that only come when somebody calls them. */
    private final int weight;

    BroodKind(String id, double health, double damage, double speed, Body body, double size, float width, float height, Phase first, int weight) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.body = body;
        this.size = size;
        this.width = width;
        this.height = height;
        this.first = first;
        this.weight = weight;
    }

    public double health(int strength) {
        return this.health * HEALTH[strength - Brood.WEAKEST];
    }

    public double damage(int strength) {
        return this.damage * DAMAGE[strength - Brood.WEAKEST];
    }

    /** Too small, too thin or too rooted to break down a wall. */
    public boolean breaksWalls() {
        return this == BURROWER || this == BULWARK || this == QUEEN;
    }

    /** Falls apart so completely that nothing is left to eat. */
    public boolean leavesBody() {
        return this != BLOATER && this.body != Body.STANDS;
    }

    /** One of those that guard a hive and never leave their place. */
    public boolean isPlant() {
        return this.body == Body.STANDS && this != TENDRIL;
    }

    /** One that can appear in this phase, or null if it is too early for all of them. */
    public static @Nullable BroodKind any(Phase phase, RandomSource random, Predicate<BroodKind> wanted) {
        List<BroodKind> fit = new ArrayList<>();
        int sum = 0;
        for (BroodKind kind : values()) {
            if (kind.weight > 0 && phase.reached(kind.first) && wanted.test(kind)) {
                fit.add(kind);
                sum += kind.weight;
            }
        }
        int i = sum == 0 ? 0 : random.nextInt(sum);
        for (BroodKind kind : fit) {
            i -= kind.weight;
            if (i < 0) {
                return kind;
            }
        }
        return null;
    }
}
