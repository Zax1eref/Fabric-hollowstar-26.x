package net.anas.hollowstar.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jspecify.annotations.Nullable;

/** The parasites that exist so far. Every kind has one look per stage in assets/hollowstar/mob_models. */
public enum ParasiteKind {
    LARVA("larva", 6, 2, 0.33, false, true,
            new Form(1, 0.6F, 0.45F)),
    COW("infected_cow", 10, 3, 0.24, false, false,
            new Form(1, 0.9F, 1.4F), new Form(1.14, 0.9F, 1.4F), new Form(1.3, 1, 1.5F), new Form(1.55, 1.1F, 1.8F)),
    PIG("infected_pig", 10, 2.5, 0.25, false, false,
            new Form(1, 0.9F, 0.9F), new Form(1.16, 0.9F, 0.95F), new Form(1.35, 1.1F, 1.3F), new Form(1.6, 1.2F, 1.6F)),
    ZOMBIE("infected_zombie", 20, 3, 0.26, false, false,
            new Form(1, 0.6F, 1.95F), new Form(1.12, 0.6F, 1.95F), new Form(1.28, 0.7F, 1.8F), new Form(1.6, 0.9F, 1.95F)),
    SPIDER("infected_spider", 16, 2, 0.31, true, true,
            new Form(1, 1.4F, 0.9F), new Form(1.16, 1.4F, 0.9F), new Form(1.32, 1.4F, 1), new Form(1.6, 1.4F, 2.2F));

    /** How big a stage is. Width and height are the hitbox before the size is applied. */
    public record Form(double size, float width, float height) {
    }

    /** Health and damage of an infected host compared to the healthy mob, for stages 1 to 4. */
    private static final double[] POWER = {1.5, 2.5, 4, 6};

    public final String id;
    public final double speed;
    public final boolean climbs;
    public final boolean leaps;
    private final double health;
    private final double damage;
    private final Form[] forms;

    ParasiteKind(String id, double health, double damage, double speed, boolean climbs, boolean leaps, Form... forms) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.climbs = climbs;
        this.leaps = leaps;
        this.forms = forms;
    }

    public int stages() {
        return this.forms.length;
    }

    public Form form(int stage) {
        return this.forms[stage - 1];
    }

    public double maxHealth(int stage) {
        return this.health * this.scaled(stage);
    }

    public double attackDamage(int stage) {
        return this.damage * this.scaled(stage);
    }

    private double scaled(int stage) {
        return this.stages() == 1 ? 1 : power(stage);
    }

    public static double power(int stage) {
        return POWER[stage - 1];
    }

    /** What a host of this type becomes, or null if it keeps its own body. */
    public static @Nullable ParasiteKind of(EntityType<?> host) {
        if (host == EntityTypes.COW) {
            return COW;
        } else if (host == EntityTypes.PIG) {
            return PIG;
        } else if (host == EntityTypes.ZOMBIE) {
            return ZOMBIE;
        }
        return host == EntityTypes.SPIDER ? SPIDER : null;
    }
}
