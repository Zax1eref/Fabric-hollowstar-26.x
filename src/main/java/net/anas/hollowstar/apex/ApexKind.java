package net.anas.hollowstar.apex;

import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.moves.MoveBook;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * What bodies that belong together become when they melt into one. There are three Hollow of each kin. They are numbered
 * 5 to 7, after the stages of the bodies they are made of, so that everything that counts by strength can go on counting.
 */
public enum ApexKind {
    /** A choir on its hands, the bearers of a heart, and a giant made of people. */
    PEOPLE("apex_people", 22, 3, 0.25, Gait.WALKS,
            "zombie husk villager zombie_villager wandering_trader evoker vindicator pillager illusioner witch skeleton stray bogged parched enderman giant",
            new Form(1, 2.4F, 5.2F), new Form(1.05, 3, 6.4F), new Form(1.8, 4, 5)),
    /** A wheel of carcasses, the mother of the herd, and the herd itself as a wave. */
    BEASTS("apex_beasts", 26, 3.2, 0.32, Gait.WALKS,
            "cow mooshroom pig sheep goat rabbit horse donkey mule skeleton_horse zombie_horse camel camel_husk llama trader_llama wolf cat ocelot fox panda polar_bear"
                    + " sniffer armadillo ravager",
            new Form(1, 2.6F, 5), new Form(1.05, 3.2F, 4.8F), new Form(1.8, 4.6F, 5)),
    /** A shroud that comes down on people, a nest that flies, and a piece of the sky. */
    WINGS("apex_wings", 17, 2.6, 0.3, Gait.FLIES,
            "chicken parrot bat bee allay vex phantom happy_ghast breeze",
            new Form(1, 3.6F, 3), new Form(1.05, 3, 5.2F), new Form(1.8, 6.5F, 5)),
    /** A trap in the ground, a clam on hands, and a whale with a wreck on its back. */
    WATER("apex_water", 23, 3.2, 0.21, Gait.LIES,
            "drowned cod salmon tropical_fish pufferfish squid glow_squid dolphin nautilus zombie_nautilus guardian elder_guardian turtle axolotl tadpole frog",
            new Form(1, 3.4F, 1.9F), new Form(1.05, 4.2F, 3.4F), new Form(1.8, 4.6F, 4)),
    /** A furnace on fists, a king on his throne, and a mountain that crawls. */
    NETHER("apex_nether", 26, 3.4, 0.22, Gait.WALKS,
            "strider piglin piglin_brute zombified_piglin wither_skeleton hoglin zoglin ghast blaze magma_cube",
            new Form(1, 2.6F, 5.3F), new Form(1.05, 3.4F, 6.3F), new Form(1.8, 5.4F, 5.2F)),
    /** A house on legs, a belfry, and a whole village. Everything that was never quite alive. */
    THINGS("apex_things", 28, 3.4, 0.24, Gait.WALKS,
            "iron_golem copper_golem snow_golem creaking warden shulker slime sulfur_cube creeper spider cave_spider silverfish endermite",
            new Form(1, 5, 6), new Form(1.05, 4.2F, 7), new Form(1.7, 5.6F, 6));

    /** @param size how much larger than its model it is; width and height are the hitbox before that */
    public record Form(double size, float width, float height) {
    }

    public enum Gait {
        WALKS, FLIES,
        /** The first of the three lies still in the ground. */
        LIES
    }

    /** Health and damage compared to one healthy body. A taken body never gets further than 10 times its health and 7.6 times its damage. */
    private static final double[] HEALTH = {24, 32, 44};
    private static final double[] DAMAGE = {8, 10, 11.5};
    private static final double[] HASTE = {1, 0.92, 1.1};

    private static final Map<String, ApexKind> OF = new HashMap<>();

    static {
        for (ApexKind kind : values()) {
            for (String host : kind.hosts.split(" ")) {
                OF.put(host, kind);
            }
        }
    }

    public final String id;
    private final double health;
    private final double damage;
    private final double speed;
    private final Gait gait;
    private final String hosts;
    private final Form[] forms;

    ApexKind(String id, double health, double damage, double speed, Gait gait, String hosts, Form... forms) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.gait = gait;
        this.hosts = hosts;
        this.forms = forms;
    }

    /** What a body would become a part of. Those that carry the belongings of a player stay alone. */
    public static @Nullable ApexKind of(Mob host) {
        return host instanceof RisenPlayer || host instanceof Apex || host instanceof Brood || Infection.isLarva(host) || Infection.isBoss(host) ? null : of(host.getType());
    }

    public static ApexKind of(EntityType<?> type) {
        ApexKind kind = OF.get(MoveBook.name(type));
        return kind != null ? kind : switch (type.getCategory()) {
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> WATER;
            case CREATURE -> BEASTS;
            case AMBIENT -> WINGS;
            default -> type.getCategory() == MobCategory.MONSTER ? THINGS : PEOPLE;
        };
    }

    /** The names of the mobs that belong to it. */
    public String[] hosts() {
        return this.hosts.split(" ");
    }

    public Form form(int stage) {
        return this.forms[stage - Apex.FIRST];
    }

    double health(int stage) {
        return this.health * HEALTH[stage - Apex.FIRST];
    }

    double damage(int stage) {
        return this.damage * DAMAGE[stage - Apex.FIRST];
    }

    double speed(int stage) {
        return this.lies(stage) ? 0 : this.speed * HASTE[stage - Apex.FIRST];
    }

    public boolean flies() {
        return this.gait == Gait.FLIES;
    }

    public boolean lies(int stage) {
        return this.gait == Gait.LIES && stage == Apex.FIRST;
    }

    /** How high above the ground it hangs when nobody is there. */
    double height(int stage) {
        return !this.flies() ? 0 : stage == Apex.FIRST ? 3 : stage == Apex.LAST ? 9 : 5;
    }
}
