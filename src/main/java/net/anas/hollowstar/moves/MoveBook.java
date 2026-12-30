package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The special move of every mob. No two are the same: each one grows out of what the animal was and what the parasite
 * has made of it. {@code n(a, b, c)} is a value for stage 2, 3 and 4.
 */
public final class MoveBook {
    private static final Map<String, Move> MOVES = new TreeMap<>();
    /** For mobs that other mods add. */
    private static final Move ANY = new Move("thrash", Stance.LEAP, 14, 16).range(2, 9).does(a -> {
        if (a.t == 0) {
            a.spot = a.beside(a.target());
        }
        if (a.arc(a.spot, 1.5, 0, 10)) {
            a.slam(a.mob.position(), a.n(2, 2.4, 2.8), 0.9, 0.4);
        }
    });

    private MoveBook() {
    }

    public static Move of(EntityType<?> type) {
        return MOVES.getOrDefault(name(type), ANY);
    }

    public static boolean has(EntityType<?> type) {
        return MOVES.containsKey(name(type));
    }

    /** Every mob that has a move. */
    public static Set<String> names() {
        return Collections.unmodifiableSet(MOVES.keySet());
    }

    /** The name of a mob without the prefix of its body, so that both kinds of infected cows are cows. */
    public static String name(EntityType<?> type) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return switch (id.getNamespace()) {
            case "minecraft" -> id.getPath();
            case "hollowstar" -> id.getPath().replace("infected_", "");
            default -> id.toString();
        };
    }

    private static Move move(String mob, String name, Stance stance, int wind, int act) {
        Move move = new Move(name, stance, wind, act);
        if (MOVES.put(mob, move) != null) {
            throw new IllegalStateException(mob);
        }
        return move;
    }

    static {
        livestock();
        mounts();
        beasts();
        birdsAndBugs();
        water();
        people();
        undead();
        nether();
        oddities();
    }

    // ------------------------------------------------------------ livestock

    private static void livestock() {
        // runs everything over, doors included; a wall that holds knocks it out
        move("cow", "stampede", Stance.RAM, 22, 42).range(3, 16).does(a -> { // a large body any faster than this is a blur
            if (a.charge(0.54, 0.02, 1.2, 1.4, 0.5)) {
                a.crack(a.mouth(), 1.5);
                a.stun(40);
            }
        });

        // its belly swells up and bursts
        move("pig", "burst_belly", Stance.SWELL, 30, 12).range(0, 4).rest(13).does(a -> {
            if (a.t == 0) {
                a.slam(a.mob.position(), a.n(3, 3.5, 4), 1.1, 0.6);
                a.larvae(a.n(2, 3, 4), Act.middle(a.mob), 0.6);
                a.puff(Moves.gore(), 60);
                a.sacrifice(0.12);
            }
        });

        // the bone wool stands on end and flies off
        move("sheep", "spine_fan", Stance.AIM, 18, 16).range(2, 13).does(a -> {
            if (a.t == 0 || a.t == 8 && a.stage >= 3) {
                a.fan(ShotKind.SPINE, a.n(5, 7, 9), 56, 1.1, 0.5);
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // mushrooms rise from its back and come down as clouds of spores
        move("mooshroom", "spore_rain", Stance.PULSE, 22, 44).range(3, 16).rest(12).does(a -> {
            if (a.every(5) && a.t / 5 < a.n(4, 6, 8)) {
                a.lob(ShotKind.SPORE, a.back(), a.scatter(a.below(a.target()), a.t == 0 ? 0 : 3.5), 32, 0.5);
                a.cry(ModSounds.SPLAT);
            }
        });

        // higher than a house and down with the skull first
        move("goat", "skyfall", Stance.DIVE, 20, 30).range(4, 14).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
                a.blight(BlightKind.MARK, a.spot, 2.6, 18, 0, 0);
                a.cry(ModSounds.WHOOSH);
            }
            if (a.arc(a.spot, 6, 0, 18)) {
                a.slam(a.mob.position(), a.n(2.6, 3, 3.6), 1.4, 0.8);
                a.cry(ModSounds.SNAP);
            }
        });

        // flutters back and throws eggs that hatch
        move("chicken", "brood_toss", Stance.LASH, 10, 26).range(1, 9).rest(11).does(a -> {
            if (a.t == 0) {
                a.drift(a.away().scale(0.75).add(0, 0.5, 0));
            }
            if (a.t % 6 == 3 && a.t / 6 < a.n(1, 2, 3)) {
                a.lob(ShotKind.EGG, a.mouth(), a.scatter(a.below(a.target()), a.t / 6), 16, 0.6);
                a.cry(ModSounds.SPIT);
            }
        });

        // zigzags through its prey with blades for ears
        move("rabbit", "razor_hops", Stance.LEAP, 8, 34).range(1, 9).rest(7).does(a -> {
            int hop = a.t / 8;
            if (hop >= a.n(2, 3, 4)) {
                a.finish();
                return;
            }
            if (a.t % 8 == 0) {
                a.spot = a.ground(a.around(a.target(), 180 + (hop % 2 == 0 ? 40 : -40), 2.6));
                a.cry(ModSounds.WHOOSH);
            }
            a.arc(a.spot, 1, hop * 8, 7);
            a.trample(0.5, 0.6, 6, 0.3, 0.15, true);
        });
    }

    // ------------------------------------------------------------ mounts

    private static void mounts() {
        // passes, turns and comes again
        move("horse", "cavalry", Stance.RAM, 18, 102).range(4, 18).does(a -> {
            if (a.t % 34 == 0) {
                if (a.t / 34 >= a.n(1, 2, 3)) {
                    a.finish();
                    return;
                }
                a.again();
                a.cry(ModSounds.STEP_HEAVY);
            }
            if (a.charge(0.54, 0.01, 1, 1, 0.45)) {
                a.stun(30);
            }
        });

        // kicks backwards, and what lives under the saddle flies off
        move("donkey", "bucking_brood", Stance.LASH, 14, 18).range(0, 5).rest(11).does(a -> {
            if (a.t == 0) {
                a.slash(3.6, 170, 1.1, 1.9, 0.6);
                a.cry(ModSounds.SLAM);
            }
            if (a.t % 4 == 1 && a.t / 4 < a.n(1, 2, 3)) {
                a.lob(ShotKind.LARVA, a.back(), a.scatter(a.below(a.target()), 1.2), 20, 0.4);
            }
        });

        // breathes in with all four heads
        move("mule", "devouring_breath", Stance.GULP, 24, 44).range(1, 10).rest(12).does(a -> {
            for (LivingEntity prey : a.ahead(10, 130)) {
                a.draw(prey, a.mouth(), a.n(0.2, 0.25, 0.3));
                if (a.every(4)) {
                    a.line(ModParticles.SHADE, Act.middle(prey), a.mouth());
                }
            }
            if (a.t % 22 == 0) {
                a.cry(ModSounds.INHALE);
            }
            if (a.t % 11 == 10) {
                a.slash(1.8, 200, 0.6, 0, 0);
                a.cry(ModSounds.BITE);
            }
        });

        // lightning has always followed it; now the sky throws down bones
        move("skeleton_horse", "falling_spines", Stance.REAR, 22, 50).range(2, 20).rest(11).does(a -> {
            if (a.t % 11 == 0 && a.t / 11 < a.n(2, 3, 4)) {
                a.erupt(BlightKind.SPEAR, a.below(a.target()), 1.7, 18, 1.1);
            }
        });

        // jaws that do not open again
        move("zombie_horse", "lockjaw", Stance.GULP, 14, 66).range(1, 8).does(a -> {
            if (a.pounce(9, 0.8)) {
                if (!a.seize(a.target())) {
                    a.slash(1.4, 120, 1.1, 0.4, 0.2);
                    a.finish();
                }
            } else if (a.t > 9) {
                if (a.caught() == null) {
                    a.finish();
                } else if (a.t % 12 == 0) {
                    a.chew(0.4);
                    a.shake();
                }
                if (a.t == 64) {
                    a.hurl(a.look().scale(0.9).add(0, 0.4, 0));
                }
            }
        });

        // the craters on its humps throw small meteors
        move("camel", "meteor_humps", Stance.PULSE, 26, 40).range(4, 20).rest(13).sparks(ModParticles.SHADE).does(a -> {
            if (a.every(6) && a.t / 6 < a.n(3, 4, 6)) {
                Vec3 goal = a.scatter(a.below(a.target()), a.t == 0 ? 0 : 3);
                a.blight(BlightKind.MARK, goal, 2.4, 40, 0, 0);
                a.lob(ShotKind.STAR, a.back(), goal, 40, 1);
                a.cry(ModSounds.BURST);
            }
        });

        // the worm in its hump shoots out, bites and drags
        move("camel_husk", "hump_worm", Stance.AIM, 16, 56).range(2, 14).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.LASH);
                if (!a.lash(Tether.WORM, 15)) {
                    a.finish();
                    return;
                }
                a.hurt(a.target(), 0.6);
            }
            boolean here = a.reel(a.n(0.3, 0.36, 0.42));
            if (a.caught() == null) {
                a.finish();
            } else if (a.t % 10 == 9) {
                a.chew(here ? 0.6 : 0.3);
            }
        });

        // sweeps acid from side to side
        move("llama", "acid_sweep", Stance.AIM, 14, 42).range(2, 12).does(a -> {
            if (a.t >= 14 * a.n(1, 2, 3)) {
                a.finish();
            } else if (a.t % 2 == 1) {
                double side = 34 * Math.sin((a.t % 28 - 7) * Math.PI / 14);
                a.shoot(ShotKind.VENOM, a.mouth(), a.turned(a.prey(), side), 0.85, 0.45, 2);
                a.cry(ModSounds.SPIT);
            }
        });

        // throws whatever is in the crates
        move("trader_llama", "spoiled_goods", Stance.LASH, 14, 36).range(3, 14).does(a -> {
            if (a.every(9) && a.t / 9 < a.n(2, 3, 4)) {
                ShotKind crate = a.pick(ShotKind.POWDER, ShotKind.EMBER, ShotKind.GAS, ShotKind.EGG, ShotKind.MEAT);
                a.lob(crate, a.back(), a.scatter(a.below(a.target()), 1.5), 24, 0.9);
                a.cry(ModSounds.THROW);
            }
        });

        // stamps rings of fire into the ground
        move("strider", "fire_stomp", Stance.REAR, 18, 46).range(0, 8).does(a -> {
            int rings = a.n(1, 2, 3);
            for (int i = 0; i < rings; i++) {
                a.wave(a.spot, 1, 0.45, i * 12, 0.7, 0.4, ParticleTypes.SMALL_FLAME);
            }
            if (a.t % 12 == 0 && a.t / 12 < rings) {
                a.slam(a.mob.position(), 2, 0.8, 0.4);
                a.pool(BlightKind.FIRE, a.scatter(a.mob.position(), 4), 1.4, 5, 0.6);
            }
        });
    }

    // ------------------------------------------------------------ beasts

    private static void beasts() {
        // three heads howl, and everything that hears it comes
        move("wolf", "hunting_howl", Stance.ROAR, 24, 24).range(3, 18).rest(12).does(a -> {
            if (a.t == 0) {
                a.call(a.n(16, 24, 32));
                a.mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0));
                a.wail(a.look(), 3, 0.3);
                a.cry(ModSounds.WAIL);
            }
            if (a.t == 6) {
                a.spot = a.beside(a.target());
            }
            if (a.t >= 6 && a.arc(a.spot, 1.2, 6, 11)) {
                a.slash(1.6, 150, 1.1, 0.5, 0.25);
            }
        });

        // the tail strikes over its head
        move("cat", "scorpion_tail", Stance.LASH, 12, 16).range(0, 4).rest(7).does(a -> {
            if (a.t == 0 && a.lash(Tether.STING, 4.5) && a.hurt(a.target(), 0.9)) {
                a.effect(a.target(), MobEffects.POISON, a.n(4, 6, 8), 1);
                a.effect(a.target(), MobEffects.WEAKNESS, a.n(4, 6, 8), 0);
                a.cry(ModSounds.BONE_SHOT);
            }
            if (a.t == 5) {
                a.release();
                a.drift(a.away().scale(0.8).add(0, 0.4, 0));
            }
        });

        // a whirl of blades
        move("ocelot", "blade_whirl", Stance.SPIN, 12, 34).range(0, 7).does(a -> {
            a.press(a.n(0.34, 0.4, 0.46));
            a.trample(1, 0.45, 8, 0.35, 0.15, true);
            if (a.every(4)) {
                a.puff(ModParticles.RAKE, 2);
                a.cry(ModSounds.WHIRL);
            }
        });

        // the rest of the litter is under the ground. They close in, and there is only one way out
        move("fox", "buried_litter", Stance.PULSE, 20, 52).range(3, 16).rest(12).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
                a.count = a.random.nextInt(360);
            }
            int rings = a.n(2, 3, 4);
            if (a.t % 12 == 0 && a.t / 12 < rings) {
                double radius = 1.7 * (rings - a.t / 12) - 1.2;
                int heads = (int) Math.max(1, radius * 3.4);
                for (int i = 0; i < heads; i++) {
                    double angle = 360.0 * i / heads;
                    if (radius < 1 || Math.abs(angle - 180) < 180 - 34) { // the gap is at 0
                        a.erupt(BlightKind.MAW, a.off(a.spot, a.count + angle + a.random.nextInt(14) - 7, radius + a.random.nextDouble() * 0.5 - 0.25), 1, 20, 0.7);
                    }
                }
            }
        });

        // swallows its prey whole and spits it out
        move("panda", "swallow", Stance.GULP, 18, 84).range(0, 7).rest(14).does(a -> {
            if (a.caught() == null) {
                if (a.t > 24) {
                    a.finish();
                    return;
                }
                for (LivingEntity prey : a.ahead(8, 90)) {
                    a.draw(prey, a.mouth(), 0.34);
                    if (Act.gap(a.mob, prey) < 0.8 && a.seize(prey)) {
                        a.count = a.t;
                        a.cry(ModSounds.GULP);
                        return;
                    }
                }
            } else if (a.t - a.count >= a.n(30, 42, 54)) {
                a.cry(ModSounds.VOMIT);
                a.hurl(a.look().scale(1.5).add(0, 0.6, 0));
                a.finish();
            } else if ((a.t - a.count) % 12 == 6) {
                a.chew(0.35);
            }
        });

        // both fists, and the ground answers with ice
        move("polar_bear", "glacier_fists", Stance.REAR, 24, 24).range(1, 12).does(a -> {
            if (a.t == 0) {
                Vec3 way = Act.flat(a.aim.subtract(a.mob.position()));
                a.slam(a.mob.position().add(way.scale(1.4)), 2.8, 1.2, 0.5);
                for (int i = 1; i <= a.n(4, 6, 8); i++) {
                    a.erupt(BlightKind.ICE, a.mob.position().add(way.scale(1.2 + 1.5 * i)), 1.2, 2 + 2 * i, 0.9);
                }
            }
        });

        // roots follow the smell of its prey
        move("sniffer", "seeking_roots", Stance.PULSE, 26, 56).range(2, 18).blind().rest(12).does(a -> {
            if (a.every(9) && a.t / 9 < a.n(3, 4, 6)) {
                a.erupt(BlightKind.ROOT, a.below(a.target()), 1.4, 13, 0.75);
                a.cry(ModSounds.BURROW);
            }
        });

        // a ball of plates that bounces off walls
        move("armadillo", "pinball", Stance.ROLL, 14, 64).range(1, 12).does(a -> {
            boolean hit = a.charge(a.n(0.6, 0.7, 0.8), 0, 0.7, 0.9, 0.4);
            if (hit || a.t % 20 == 19) {
                a.again();
                a.cry(ModSounds.SNAP);
            }
        });

        // the volcano on its back breaks out
        move("turtle", "shell_volcano", Stance.SWELL, 28, 52).range(1, 15).rest(12).sparks(ParticleTypes.LAVA).does(a -> {
            if (a.t == 0) {
                a.mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2));
            }
            if (a.every(3) && a.t / 3 < a.n(8, 12, 16)) {
                a.lob(ShotKind.EMBER, a.back(), a.scatter(a.below(a.target()), 3.6), 26 + a.random.nextInt(8), 0.5);
                a.cry(ModSounds.FIRE);
            }
        });

        // a tongue with a claw at its end
        move("frog", "hook_tongue", Stance.GULP, 12, 34).range(2, 14).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.LASH);
                if (!a.lash(Tether.TONGUE, a.n(9, 12, 15))) {
                    a.finish();
                    return;
                }
            }
            if (a.reel(a.n(0.55, 0.65, 0.75))) {
                a.chew(1.2);
                a.finish();
            } else if (a.caught() == null) {
                a.finish();
            }
        });

        // grows back what it has lost, and what falls off crawls away
        move("axolotl", "regrowth", Stance.PULSE, 16, 50).range(0, 3.5).rest(14).does(a -> {
            if (a.t == 0) {
                a.slash(2.4, 360, 0.8, 1.2, 0.35);
                a.larvae(a.n(1, 2, 3), Act.middle(a.mob), 0.8);
            }
            if (a.t % 10 == 5) {
                a.heal(a.n(0.05, 0.06, 0.07));
                a.near(3).forEach(prey -> a.hurt(prey, 0.35));
            }
        });

        // nobody can look away
        move("tadpole", "stare", Stance.AIM, 18, 44).range(1, 11).does(a -> {
            LivingEntity prey = a.target();
            if (a.t == 0) {
                a.hook(prey, Tether.NERVE);
                a.cry(ModSounds.GAZE);
            }
            if (!a.isPrey(prey) || !a.sees(prey) || Act.gap(a.mob, prey) > 14) {
                a.finish();
            } else if (a.t % 10 == 4) {
                a.hurt(prey, a.n(0.3, 0.4, 0.5));
                a.root(prey, 0.8);
                a.effect(prey, MobEffects.DARKNESS, 3, 0);
                a.puff(ModParticles.BLOOD, prey.getEyePosition(), 6, 0.15, 0.02);
            }
        });

        // stampedes and does not stop for walls
        move("ravager", "siege", Stance.RAM, 24, 80).range(2, 18).rest(12).does(a -> {
            if (a.t % 26 == 25) {
                a.again();
            }
            boolean stuck = a.charge(0.54, 0.05, 1.2, 1.6, 0.6);
            if (a.t % 13 == 12) {
                a.slam(a.mob.position(), 2.6, 0.6, 0.35);
            }
            if (stuck) {
                a.stun(a.n(50, 40, 30));
            }
        });
    }

    // ------------------------------------------------------------ what flies and crawls

    private static void birdsAndBugs() {
        // stingers that turn after their prey
        move("bee", "seeker_stings", Stance.AIM, 12, 34).range(2, 14).does(a -> {
            if (a.every(4) && a.t / 4 < a.n(3, 5, 7)) {
                a.shoot(ShotKind.STING, 0.5, 0.35, 50).follow(a.target(), 0.05);
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // screams with three beaks
        move("parrot", "shriek", Stance.ROAR, 14, 32).range(0, 9).does(a -> {
            if (a.every(10) && a.t / 10 < a.n(1, 2, 3)) {
                a.face(a.prey(), 60);
                a.wail(a.look(), 5, 0.75);
                a.cry(ModSounds.WAIL);
                for (LivingEntity prey : a.ahead(9, 60)) {
                    if (a.hurt(prey, 0.6)) {
                        a.push(prey, 1, 0.3);
                        a.effect(prey, MobEffects.NAUSEA, 6, 0);
                    }
                }
            }
        });

        // darkness first, then teeth from every side
        move("bat", "night_swoops", Stance.DIVE, 12, 60).range(1, 14).rest(11).does(a -> {
            if (a.t == 0) {
                a.near(14).forEach(prey -> a.effect(prey, MobEffects.DARKNESS, a.n(4, 5, 6), 0));
            }
            int swoop = a.t / 15;
            if (swoop >= a.n(2, 3, 4)) {
                a.finish();
                return;
            }
            a.swoop(swoop * 15, 14, 4, 2);
            if (a.trample(0.5, 0.6, 10, 0.2, 0.1, true) > 0) {
                a.heal(0.08);
            }
        });

        // webs first, and then the spider
        move("spider", "web_ambush", Stance.LEAP, 14, 44).range(3, 14).does(a -> {
            if (a.every(6) && a.t / 6 < a.n(1, 2, 3)) {
                a.shoot(ShotKind.WEB, 0.95, 0.3, a.t == 0 ? 0 : 9);
                a.cry(ModSounds.SPIT);
            }
            if (a.t == 22) {
                a.spot = a.beside(a.target());
            }
            if (a.t >= 22 && a.arc(a.spot, 2, 22, 12)) {
                a.slash(1.6, 160, 1.1, 0, 0);
                a.near(1.6).forEach(prey -> a.effect(prey, MobEffects.POISON, 4, 1));
            }
        });

        // the flasks on its back burst in all directions
        move("cave_spider", "venom_burst", Stance.SPIN, 14, 26).range(0, 8).does(a -> {
            if (a.t == 0 || a.t == 12 && a.stage >= 3) {
                a.ring(ShotKind.VENOM, a.n(8, 10, 12), 0.42, 0.28, 0.6, a.t == 0 ? 0 : 18);
                a.cry(ModSounds.SPLAT);
                a.near(2).forEach(prey -> a.effect(prey, MobEffects.POISON, a.n(4, 6, 8), 1));
            }
        });

        // dives into the ground and comes up below its prey
        move("silverfish", "undermine", Stance.SINK, 14, 34).range(2, 16).blind().does(a -> {
            if (a.t == 12) {
                a.spot = a.below(a.target());
                a.erupt(BlightKind.STONE, a.spot, 1.4, 16, 1.1);
            }
            if (a.t < 12) {
                a.line(ParticleTypes.DUST_PLUME, a.mob.position(), a.mob.position().lerp(a.below(a.target()), a.t / 12.0));
            }
            if (a.t == 29) {
                a.place(a.spot);
                a.larvae(a.n(1, 2, 3), a.spot.add(0, 0.4, 0), 0.7);
                a.finish();
            }
        });

        // bites, falls through a hole in the air, bites again
        move("endermite", "phase_bites", Stance.DIVE, 10, 46).range(1, 14).sparks(ModParticles.SHADE).does(a -> {
            int bite = a.t / 11;
            if (bite >= a.n(2, 3, 4)) {
                a.finish();
            } else if (a.t % 11 == 0) {
                a.blink(a.around(a.target(), 90 + a.random.nextInt(180), 2.6), ModParticles.SHADE, ModSounds.VANISH);
                a.aim = a.prey();
            } else if (a.t % 11 == 5) {
                a.spot = a.beside(a.target());
            } else if (a.t % 11 > 5 && a.arc(a.spot, 0.5, bite * 11 + 6, 4)) {
                a.slash(1.3, 160, 0.6, 0.3, 0.1);
            }
        });

        // falls on its prey, carries it up and lets go
        move("phantom", "sky_snatch", Stance.DIVE, 14, 80).range(2, 26).rest(13).does(a -> {
            if (a.caught() == null) {
                if (a.count > 0 || a.t > 34) {
                    a.finish();
                    return;
                }
                a.drift(a.prey().subtract(Act.middle(a.mob)).normalize().scale(0.95));
                a.face(a.prey(), 30);
                if (Act.gap(a.mob, a.target()) < 0.6 && a.t > 0) {
                    a.count = a.t;
                    a.hurt(a.target(), 0.7);
                    if (!a.seize(a.target())) {
                        a.finish();
                    }
                }
            } else if (a.t - a.count < a.n(16, 20, 24) && !a.mob.verticalCollision) {
                a.drift(new Vec3(0, 0.42, 0));
            } else {
                a.hurl(new Vec3(0, -0.5, 0));
                a.finish();
            }
        });

        // the four of them carry swords that hang in the air before they fly
        move("vex", "hanging_swords", Stance.AIM, 14, 40).range(2, 16).does(a -> {
            int swords = a.n(3, 5, 7);
            if (a.every(3) && a.t / 3 < swords) {
                int i = a.t / 3;
                Vec3 side = a.look().yRot((float) (Math.PI / 2)).scale((i - (swords - 1) / 2.0) * 0.8);
                a.hang(ShotKind.SWORD, Act.middle(a.mob).add(side).add(0, 1.4, 0), 18 + 2 * i, 1.25, 0.6);
                a.cry(ModSounds.HANG);
            }
        });

        // it has called for its mother, and she has many arms
        move("allay", "mothers_arms", Stance.PULSE, 18, 48).range(2, 16).sparks(ModParticles.SHADE).does(a -> {
            if (a.every(6) && a.t / 6 < a.n(3, 5, 7)) {
                Vec3 lead = a.t == 0 ? Vec3.ZERO : Act.flat(a.target().getKnownMovement()).scale(a.target().getKnownMovement().horizontalDistance() * 12);
                a.erupt(BlightKind.LIMB, a.below(a.target()).add(lead), 1.4, 17, 0.9);
            }
        });
    }

    // ------------------------------------------------------------ water

    private static void water() {
        // the lamp draws them near, and then the jaws close
        move("cod", "lure", Stance.PULSE, 14, 36).range(0, 10).sparks(ModParticles.EYE).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.LURE);
            }
            if (a.t < 26) {
                for (LivingEntity prey : a.near(10)) {
                    a.draw(prey, a.mouth(), a.n(0.13, 0.17, 0.21));
                    a.effect(prey, MobEffects.NAUSEA, 5, 0);
                }
                if (a.every(3)) {
                    a.puff(ModParticles.EYE, a.mouth().add(a.look()), 1, 0.7, 0);
                }
            } else if (a.t == 26) {
                a.slash(2.2, 200, 1.4, 0.3, 0.1);
                a.cry(ModSounds.BITE);
            }
        });

        // shoots through its prey and loses something each time
        move("salmon", "torpedo", Stance.RAM, 10, 60).range(2, 16).does(a -> {
            if (a.t % 15 == 0) {
                if (a.t / 15 >= a.n(2, 3, 4)) {
                    a.finish();
                    return;
                }
                a.again();
                if (a.t / 15 % 2 == 0) {
                    a.larvae(1, a.mob.position(), 0.3);
                }
            }
            a.charge(0.95, 0.02, 0.7, 0.6, 0.2);
            a.puff(ParticleTypes.BUBBLE, 4);
        });

        // stalks with mouths grow where its prey is
        move("tropical_fish", "mouth_reef", Stance.SPIN, 16, 30).range(1, 14).does(a -> {
            if (a.t == 0) {
                Vec3 at = a.below(a.target());
                int around = a.n(5, 7, 9);
                for (int i = 0; i < around; i++) {
                    a.erupt(BlightKind.CORAL, a.off(at, 360.0 * i / around + a.random.nextInt(16), 2.2 + a.random.nextDouble() * 0.5), 0.9, 10, 0.7);
                }
                a.erupt(BlightKind.CORAL, at, 1.4, 24, 1.1);
            }
        });

        // every spine at once, in every direction
        move("pufferfish", "spine_globe", Stance.SWELL, 20, 16).range(0, 7).does(a -> {
            if (a.t == 0 || a.t == 9 && a.stage >= 4) {
                int spines = a.n(8, 10, 12);
                Vec3 way = a.prey().subtract(Act.middle(a.mob));
                a.ring(ShotKind.SPINE, spines, 0.8, Math.clamp(0.8 * way.y / Math.max(1, way.horizontalDistance()), -0.5, 0.5), 0.6, 0);
                for (int i = 0; i < a.n(3, 3, 4); i++) { // and some that know where you are
                    a.shoot(ShotKind.SPINE, 0.9, 0.6, i * 3);
                }
                a.ring(ShotKind.SPINE, spines - 2, 0.6, 0.45, 0.5, 20);
                a.ring(ShotKind.SPINE, spines - 2, 0.6, -0.35, 0.5, 20);
                a.near(1.6).forEach(prey -> {
                    a.hurt(prey, 0.9);
                    a.effect(prey, MobEffects.POISON, 5, 1);
                    a.push(prey, 0.8, 0.3);
                });
                a.cry(ModSounds.BURST);
            }
        });

        // pulls its prey in and crushes it in its own ink
        move("squid", "crushing_arms", Stance.GULP, 14, 76).range(1, 10).rest(12).does(a -> {
            if (a.t == 0 && !a.lash(Tether.TENTACLE, 11)) {
                a.finish();
                return;
            }
            if (a.count == 0) {
                boolean here = a.reel(0.42);
                if (here) {
                    a.count = a.t;
                    a.cry(ModSounds.SPLAT);
                    a.blight(BlightKind.INK, a.mob.position(), 2.6, 0, 6, 0.3);
                    if (!a.seize(a.target())) {
                        a.hurt(a.target(), 1.1);
                        a.finish();
                    }
                }
            } else if ((a.t - a.count) % 11 == 10) {
                a.chew(0.4);
            }
            if (a.caught() == null) {
                a.finish();
            }
        });

        // hums a lullaby, and they walk into its arms
        move("glow_squid", "lullaby", Stance.PULSE, 22, 60).range(1, 14).rest(12).sparks(ModParticles.EYE).does(a -> {
            if (a.t % 40 == 0) {
                a.cry(ModSounds.LURE);
            }
            for (LivingEntity prey : a.near(a.n(10, 12, 14))) {
                a.draw(prey, Act.middle(a.mob), 0.12);
                if (a.every(20)) {
                    a.effect(prey, MobEffects.DARKNESS, 3, 0);
                    a.effect(prey, MobEffects.WEAKNESS, 3, 1);
                }
                if (Act.gap(a.mob, prey) < 0.6 && a.hurtOnce(prey, 0.7, 14)) {
                    a.effect(prey, MobEffects.BLINDNESS, 2, 0);
                }
            }
            if (a.every(5)) {
                a.gather(ModParticles.EYE, Act.middle(a.mob), 8 - a.t % 20 * 0.35, 7);
            }
        });

        // draws a circle round its prey and cuts through the middle
        move("dolphin", "circle_and_cut", Stance.DIVE, 8, 100).range(1, 14).does(a -> {
            int round = a.t / 34;
            int i = a.t % 34;
            if (round >= a.n(1, 2, 3)) {
                a.finish();
            } else if (i < 20) {
                a.circle(4.5, 0.6);
                a.again();
            } else {
                a.charge(1, 0.02, 1.1, 0.9, 0.35);
            }
        });

        // a whirlpool with a mouth in the middle
        move("nautilus", "maelstrom", Stance.SPIN, 20, 56).range(0, 9).rest(12).does(a -> {
            for (LivingEntity prey : a.near(a.n(7, 8, 9))) {
                Vec3 in = Act.flat(a.mob.position().subtract(prey.position()));
                a.fling(prey, in.scale(0.2).add(new Vec3(-in.z, 0, in.x).scale(0.28)).add(0, (Act.middle(a.mob).y - Act.middle(prey).y) * 0.08, 0));
                if (Act.gap(a.mob, prey) < 1) {
                    a.hurtOnce(prey, 0.5, 10);
                }
            }
            a.gather(a.mob.isInWater() ? ParticleTypes.BUBBLE : ModParticles.BLOOD, Act.middle(a.mob), 6 - a.t % 12 * 0.45, 12);
            a.gather(ModParticles.SHADE, Act.middle(a.mob), 6 - a.t % 12 * 0.45, 3);
            if (a.t % 14 == 0) {
                a.cry(ModSounds.WHIRL);
            }
        });

        // a jet of rotten water, and shards of its shell where it stops
        move("zombie_nautilus", "jet_ram", Stance.RAM, 14, 24).range(3, 18).does(a -> {
            boolean wall = a.charge(1.05, 0.03, 1.1, 1.3, 0.35);
            a.puff(ParticleTypes.BUBBLE, 6);
            if (wall || a.t == 22) {
                a.ring(ShotKind.SCALE, a.n(8, 10, 12), 0.7, 0.12, 0.5, 0);
                a.cry(ModSounds.SHATTER);
                if (wall) {
                    a.stun(30);
                } else {
                    a.finish();
                }
            }
        });

        // the vessel behind its eye bursts, and the jet sweeps from one side to the other
        move("guardian", "burst_vessel", Stance.AIM, 22, 40).range(1, 14).does(a -> {
            if (a.t == 0) {
                a.heading = a.aim.subtract(a.mouth()).normalize();
                a.count = a.random.nextBoolean() ? 1 : -1;
            }
            double angle = 50 * a.count * (1 - a.t / 20.0);
            a.beam(a.heading.yRot((float) Math.toRadians(angle)), a.n(13, 15, 17), 0.9, false, ModParticles.BLOOD);
            if (a.every(6)) {
                a.cry(ModSounds.SPIT);
            }
        });

        // looks at everybody at once, and the ground bites
        move("elder_guardian", "closing_jaws", Stance.PULSE, 30, 66).range(1, 20).rest(12).does(a -> {
            if (a.t % 20 == 0 && a.t / 20 < a.n(2, 3, 4)) {
                for (LivingEntity prey : a.near(20)) {
                    a.puff(ModParticles.EYE, Act.middle(prey), 9, 1.3, 0);
                    Vec3 at = a.below(prey);
                    a.erupt(BlightKind.TEETH, at, 1.3, 14, 0.9);
                    for (int i = 0; i < 4; i++) {
                        a.erupt(BlightKind.TEETH, a.off(at, 90 * i + a.t * 2 + a.random.nextInt(30), 2.6), 1.1, 20, 0.8);
                    }
                }
                a.cry(ModSounds.GAZE);
            }
        });
    }

    // ------------------------------------------------------------ people

    private static void people() {
        // preaches, and those who listen change
        move("villager", "sermon", Stance.ROAR, 30, 40).range(0, 16).rest(16).sparks(ModParticles.FLIES).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.SERMON);
                a.call(a.n(24, 32, 40));
                List<Mob> flock = a.level.getEntitiesOfClass(Mob.class, a.mob.getBoundingBox().inflate(10, 5, 10), other -> Infection.canTake(other) && !Infection.isTurning(other));
                flock.stream().limit(a.n(1, 2, 3)).forEach(convert -> {
                    Infection.infect(convert);
                    a.line(ModParticles.FLIES, a.mouth(), Act.middle(convert));
                    a.puff(ModParticles.EYE, convert.getEyePosition(), 3, 0.4, 0);
                });
            }
            if (a.every(13)) {
                a.gather(ModParticles.EYE, a.mob.position().add(0, 1.2, 0), 4 + a.t / 13 * 2, 10);
                a.gather(ModParticles.FLIES, a.mob.position().add(0, 1, 0), 5, 14);
                for (LivingEntity prey : a.near(9)) {
                    a.hurt(prey, 0.4);
                    a.effect(prey, MobEffects.WEAKNESS, 6, 0);
                    a.effect(prey, MobEffects.NAUSEA, 6, 0);
                }
            }
        });

        // a bad bargain: your place for his, and a present is left behind
        move("wandering_trader", "bad_bargain", Stance.SPIN, 16, 14).range(3, 16).sparks(ModParticles.SHADE).does(a -> {
            if (a.t == 0) {
                if (a.dodged() || !a.swap(a.target())) {
                    a.stun(20);
                    return;
                }
                for (int i = 0; i < a.n(1, 2, 3); i++) {
                    a.blight(BlightKind.CHARGE, i == 0 ? a.below(a.target()) : a.scatter(a.below(a.target()), 3), 2.8, 20 + 4 * i, 1, 1.1);
                }
                a.effect(a.target(), MobEffects.NAUSEA, 5, 0);
            }
        });

        // rises into the air and lets hands do the work
        move("evoker", "graspers", Stance.PULSE, 22, 52).range(2, 16).does(a -> {
            if (a.every(7) && a.t / 7 < a.n(4, 5, 7)) {
                Vec3 at = a.below(a.target());
                a.erupt(BlightKind.HAND, at, 1.1, 14, 0.7);
                for (int i = 0; i < a.n(1, 2, 3); i++) {
                    a.erupt(BlightKind.HAND, a.scatter(at, 3.5), 1, 14, 0.7);
                }
            }
        });

        // splits the ground open
        move("vindicator", "earthsplitter", Stance.DIVE, 16, 26).range(2, 12).does(a -> {
            if (a.t == 0) {
                a.spot = a.beside(a.target());
            }
            if (a.arc(a.spot, 2.6, 0, 13)) {
                Vec3 way = Act.flat(a.prey().subtract(a.mob.position()));
                a.slash(2, 130, 1.4, 0.5, 0.3);
                a.crack(a.mob.position().add(way), 1.6);
                a.cry(ModSounds.SLAM);
                for (int i = 1; i <= a.n(4, 6, 8); i++) {
                    a.erupt(BlightKind.STONE, a.mob.position().add(way.scale(1.3 + 1.4 * i)), 1.1, i, 0.9);
                }
            }
        });

        // a thin line, and then a harpoon as long as a man
        move("pillager", "harpoon", Stance.AIM, 32, 8).range(4, 26).warn(a -> {
            if (a.age() % 2 == 0) {
                a.line(ModParticles.BLOOD, a.mouth(), a.aim);
            }
        }).does(a -> {
            if (a.t % 3 == 0 && a.t / 3 < a.n(1, 1, 2)) {
                a.shoot(ShotKind.BOLT, a.mouth(), a.t == 0 ? a.aim : a.prey(), 2.4, 1.5, 0);
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // never where you look
        move("illusioner", "mirror_volley", Stance.AIM, 14, 48).range(2, 18).sparks(ModParticles.SHADE).does(a -> {
            int place = a.t / 8;
            if (place >= a.n(3, 4, 6)) {
                a.finish();
            } else if (a.t % 8 == 0) {
                a.blink(a.around(a.target(), 60 + a.random.nextInt(240), 7), ModParticles.SHADE, ModSounds.LAUGH);
            } else if (a.t % 8 == 6) {
                a.face(a.prey(), 180);
                a.shoot(ShotKind.RIB, 1.5, 0.6, 1);
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // the cauldron boils over, and nobody knows with what
        move("witch", "boiling_over", Stance.LASH, 16, 40).range(1, 13).does(a -> {
            if (a.every(8) && a.t / 8 < a.n(3, 4, 5)) {
                BlightKind brew = a.t == 0 ? a.pick(BlightKind.ACID, BlightKind.FIRE) // the first one always burns
                        : a.pick(BlightKind.ACID, BlightKind.FIRE, BlightKind.FROST, BlightKind.GAS, BlightKind.SPORES, BlightKind.SLIME, BlightKind.SOOT);
                Vec3 at = a.scatter(a.below(a.target()), a.t == 0 ? 0 : 3);
                a.line(brew.dust, a.back(), at);
                a.blight(brew, at, 2, 10, 5, 0.5);
                a.cry(ModSounds.THROW);
            }
        });

        // chains with hooks, one for each of you
        move("zombie_villager", "meat_hooks", Stance.LASH, 14, 40).range(2, 13).does(a -> {
            List<LivingEntity> hooked = a.t == 0 ? a.near(13) : a.struck();
            if (a.t == 0) {
                hooked.removeIf(prey -> !a.sees(prey) || prey == a.target() && a.dodged());
                hooked.stream().limit(a.n(1, 2, 3)).forEach(prey -> a.hurtOnce(prey, 0.4, 100));
                if (!hooked.isEmpty()) {
                    a.hook(hooked.getFirst(), Tether.CHAIN);
                }
                a.cry(ModSounds.CHAIN);
                return;
            }
            boolean here = false;
            for (LivingEntity prey : hooked) {
                a.draw(prey, a.mouth(), 0.4);
                here |= Act.gap(a.mob, prey) < 0.8;
                a.line(ModParticles.BLOOD, a.mouth(), Act.middle(prey));
            }
            if (hooked.isEmpty() || here) {
                a.release();
                a.slash(2, 200, 1, 0.3, 0.2);
                a.finish();
            }
        });

        // still fights the way it did in life
        move("risen_player", "remembered_skill", Stance.LEAP, 10, 48).range(1, 14).does(a -> {
            ItemStack weapon = a.mob.getMainHandItem();
            if (weapon.getItem() instanceof ProjectileWeaponItem || weapon.getItem() instanceof TridentItem) {
                boolean bolt = weapon.getItem() instanceof CrossbowItem;
                if (a.every(bolt ? 12 : 7) && a.t / (bolt ? 12 : 7) < a.n(3, 4, 5)) {
                    a.face(a.prey(), 60);
                    a.swing();
                    a.shoot(bolt ? ShotKind.BOLT : ShotKind.RIB, bolt ? 2 : 1.6, bolt ? 0.9 : 0.6, 2);
                    a.cry(ModSounds.BONE_SHOT);
                }
                return;
            }
            int cuts = a.n(1, 2, 3);
            for (int i = 0; i < cuts; i++) {
                int start = i * 10;
                if (a.t == start) {
                    a.spot = a.beside(a.target());
                }
                if (a.t >= start && a.t <= start + 7 && a.arc(a.spot, 0.5, start, 7)) {
                    a.slash(1.8, 130, 0.65, 0.1, 0.1);
                    a.cry(ModSounds.SLASH);
                }
            }
            int last = cuts * 10;
            if (a.t == last) {
                a.spot = a.beside(a.target());
            }
            if (a.t >= last && a.arc(a.spot, 2.4, last, 12)) {
                a.slam(a.mob.position(), 2.4, 1.2, 0.6);
                a.finish();
            }
        });
    }

    // ------------------------------------------------------------ the undead

    private static void undead() {
        // holds on and coughs the infection into its prey
        move("zombie", "infectious_embrace", Stance.GULP, 12, 60).range(0, 6).does(a -> {
            if (a.pounce(8, 0.7)) {
                if (!a.seize(a.target())) {
                    a.slash(1.4, 120, 1, 0.3, 0.2);
                    a.finish();
                }
            } else if (a.t > 8) {
                LivingEntity prey = a.caught();
                if (prey == null) {
                    a.finish();
                } else if (a.t % 14 == 0) {
                    a.chew(0.3);
                    if (prey instanceof ServerPlayer player) {
                        PlayerInfection.expose(player, a.n(2, 4, 6));
                    }
                    a.puff(ParticleTypes.ITEM_SLIME, Act.middle(prey), 8, 0.3, 0.1);
                    a.puff(ModParticles.BLOOD, Act.middle(prey), 10, 0.3, 0.1);
                    a.cry(ModSounds.VOMIT);
                }
                if (a.t == 59) {
                    a.pool(BlightKind.ACID, a.mob.position(), 1.8, 5, 0.3);
                }
            }
        });

        // falls apart into a swarm and blows through its prey
        move("husk", "sand_swarm", Stance.CLOUD, 14, 46).range(1, 13).does(a -> {
            a.press(a.n(0.34, 0.4, 0.46));
            a.puff(ParticleTypes.DUST_PLUME, 6);
            a.puff(ModParticles.FLIES, 9);
            if (a.t % 16 == 0) {
                a.cry(ModSounds.SWARM);
            }
            a.trample(0.9, 0.35, 10, 0, 0, false);
            for (LivingEntity prey : a.near(0.9)) {
                a.effect(prey, MobEffects.BLINDNESS, 2, 0);
                a.effect(prey, MobEffects.HUNGER, 8, 1);
            }
        });

        // an anchor on a chain
        move("drowned", "anchor_throw", Stance.LASH, 20, 40).range(2, 13).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.CHAIN);
                if (!a.lash(Tether.CHAIN, 14)) {
                    a.crack(a.aim, 1.5);
                    a.finish();
                    return;
                }
                a.hurt(a.target(), 1);
                a.crack(a.below(a.target()), 1.4);
                a.root(a.target(), 0.6);
            }
            if (a.t > 10 && (a.reel(a.n(0.3, 0.38, 0.46)) || a.caught() == null)) {
                a.release();
                a.slash(2, 150, 0.8, 0.8, 0.3);
                a.finish();
            }
        });

        // one step, and the land moves
        move("giant", "earthquake", Stance.REAR, 34, 62).range(0, 18).rest(12).does(a -> {
            for (int i = 0; i < a.n(1, 2, 3); i++) {
                if (a.t == i * 16) {
                    a.slam(a.mob.position(), 5, 1.1, 0.8);
                }
                a.wave(a.mob.position(), 4, 0.55, i * 16, 0.8, 0.7, null);
            }
        });

        // its own ribs, straight up, and then down
        move("skeleton", "rib_storm", Stance.AIM, 20, 50).range(3, 20).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
                a.blight(BlightKind.MARK, a.spot, 3.2, 20, 1.2, 0);
                a.cry(ModSounds.BONE_SHOT);
            }
            if (a.t < 8) {
                a.puff(ModParticles.BLOOD, a.mouth().add(0, a.t * 0.8, 0), 4, 0.2, 0.1);
            }
            if (a.t >= 10 && (a.t - 10) < a.n(12, 18, 26)) {
                a.rain(ShotKind.RIB, a.spot, 3, 13, 0.55);
            }
        });

        // breathes winter
        move("stray", "frost_breath", Stance.ROAR, 16, 40).range(0, 9).sparks(ParticleTypes.SNOWFLAKE).does(a -> {
            a.face(a.prey(), 4);
            if (a.every(a.n(4, 3, 2))) {
                a.shoot(ShotKind.ICE, a.mouth(), a.mouth().add(a.look().scale(6)).add(0, a.prey().y - a.mouth().y, 0), 0.75, 0.3, 16);
                a.cry(ModSounds.SPIT);
            }
            if (a.t % 14 == 13) {
                a.pool(BlightKind.FROST, a.mob.position().add(a.look().scale(2 + a.t / 7.0)), 2, 5, 0);
            }
        });

        // sows mushrooms that wait
        move("bogged", "minefield", Stance.LASH, 16, 24).range(2, 14).rest(12).does(a -> {
            if (a.every(3) && a.t / 3 < a.n(4, 5, 7)) {
                Vec3 at = a.scatter(a.below(a.target()), a.t == 0 ? 0 : 4.5);
                a.line(ParticleTypes.CRIMSON_SPORE, a.mouth(), at);
                a.blight(BlightKind.MINE, at, 2, 18, 14, 0.9);
                a.cry(ModSounds.SPIT);
            }
        });

        // something lives in the sand, and it knows it
        move("parched", "sandworm", Stance.REAR, 20, 64).range(2, 20).blind().rest(12).does(a -> {
            if (a.every(16) && a.t / 16 < a.n(2, 3, 4)) {
                a.crack(a.mob.position(), 1.2);
                a.erupt(BlightKind.WORM, a.below(a.target()), 1.7, 15, 1.1);
                a.cry(ModSounds.BURROW);
            }
        });
    }

    // ------------------------------------------------------------ nether

    private static void nether() {
        // cries acid over everything
        move("ghast", "acid_tears", Stance.ROAR, 24, 64).range(2, 44).rest(12).does(a -> {
            for (int i = 0; i < a.n(1, 2, 3); i++) {
                a.rain(ShotKind.TEAR, a.prey().add(0, -1, 0), 5.5, 14, 0.4);
            }
            if (a.t % 30 == 0) {
                a.cry(ModSounds.SOB);
            }
        });

        // sucks the air in and gives it back burning
        move("blaze", "nova", Stance.SWELL, 28, 14).range(0, 8).sparks(ParticleTypes.FLAME).warn(a -> {
            for (LivingEntity prey : a.near(8)) {
                a.draw(prey, Act.middle(a.mob), 0.13);
            }
            a.gather(ParticleTypes.SMALL_FLAME, Act.middle(a.mob), Math.max(0.5, 5 - a.age() * 0.17), 9);
            if (a.age() == 4) {
                a.cry(ModSounds.INHALE);
            }
        }).does(a -> {
            if (a.t == 0) {
                a.explode(Act.middle(a.mob), a.n(3.6, 4.2, 4.8), 1.2);
                a.near(4).forEach(prey -> prey.igniteForSeconds(5));
                a.ring(ShotKind.EMBER, a.n(8, 12, 16), 0.5, 0.25, 0.4, 0);
            }
        });

        // gold teeth out of a hollow arm
        move("piglin", "gold_shot", Stance.AIM, 16, 22).range(1, 9).does(a -> {
            if (a.t == 0 || a.t == 12 && a.stage >= 3) {
                for (int i = 0; i < a.n(8, 10, 13); i++) {
                    a.shoot(ShotKind.GOLD, 1.2 + a.random.nextDouble() * 0.2, 0.3, 15);
                }
                a.near(2).forEach(prey -> a.hurtOnce(prey, 0.9, 5));
                a.drift(a.away().scale(0.4).add(0, 0.15, 0));
                a.cry(ModSounds.BLAST);
            }
        });

        // axes that come back
        move("piglin_brute", "returning_axes", Stance.LASH, 16, 46).range(1, 13).does(a -> {
            if (a.every(5) && a.t / 5 < a.n(1, 2, 3)) {
                int i = a.t / 5;
                a.shoot(ShotKind.AXE, a.mouth(), a.turned(a.prey(), i == 0 ? 0 : i == 1 ? 16 : -16), 0.95, 0.9, 0).returns(15);
                a.swing();
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // one remembers, and all of them do
        move("zombified_piglin", "shared_grudge", Stance.ROAR, 16, 44).range(1, 12).does(a -> {
            if (a.t == 0) {
                a.call(40);
            }
            if (a.t >= 6) {
                a.press(0.42);
                if (a.t % 9 == 0 && a.t / 9 <= a.n(2, 3, 4)) {
                    a.slash(1.9, 120, 0.6, 0.25, 0.1);
                    a.cry(ModSounds.BITE);
                }
            }
        });

        // tosses its prey up and does not let it come down
        move("hoglin", "juggle", Stance.REAR, 14, 62).range(1, 9).does(a -> {
            if (a.count == 0) {
                if (a.t > 18) {
                    a.finish();
                } else if (Act.gap(a.mob, a.target()) < 1) {
                    a.count = 1;
                    a.toss(1, 0.85);
                } else {
                    a.press(0.6);
                }
            } else {
                a.press(0.3);
                LivingEntity prey = a.target();
                if (a.count <= a.n(1, 2, 3) && prey.getDeltaMovement().y < 0 && Act.gap(a.mob, prey) < 1.8 && a.t % 6 == 0) {
                    a.count++;
                    a.toss(0.6, 0.75);
                }
            }
        });

        // everything that moves
        move("zoglin", "frenzy", Stance.LEAP, 8, 72).range(0, 10).does(a -> {
            int lunge = a.t / 10;
            if (lunge >= a.n(3, 5, 7)) {
                a.stun(24); // it has worn itself out
            } else if (a.t % 10 == 0) {
                List<LivingEntity> prey = a.near(10);
                a.spot = a.beside(prey.isEmpty() ? a.target() : prey.get(a.random.nextInt(prey.size())));
            }
            if (a.arc(a.spot, 0.8, lunge * 10, 8)) {
                a.slash(1.8, 180, 0.6, 0.6, 0.25);
                a.cry(ModSounds.BITE);
            }
        });

        // cuts the air, and the cuts fly on
        move("wither_skeleton", "soot_blades", Stance.LASH, 16, 40).range(1, 14).does(a -> {
            if (a.every(9) && a.t / 9 < a.n(2, 3, 4)) {
                a.face(a.prey(), 60);
                a.swing();
                a.fan(ShotKind.SOOT, a.t / 9 % 2 == 0 ? 3 : 2, a.t / 9 % 2 == 0 ? 36 : 18, 0.75, 0.75);
                a.cry(ModSounds.SLASH);
            }
        });

        // comes down like a piece of the ceiling
        move("magma_cube", "meltdown", Stance.LEAP, 14, 44).range(0, 12).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
                a.blight(BlightKind.MARK, a.spot, 3, 20, 0, 0);
                a.cry(ModSounds.WHOOSH);
            }
            if (a.arc(a.spot, 7, 0, 20)) {
                a.slam(a.mob.position(), a.n(3, 3.5, 4), 1.2, 0.6);
                for (int i = 0; i < a.n(3, 5, 7); i++) {
                    a.pool(BlightKind.FIRE, a.scatter(a.mob.position(), 4), 1.4, 5, 0.6);
                }
                a.ring(ShotKind.EMBER, 6, 0.35, 0.4, 0.4, 0);
            }
        });
    }

    // ------------------------------------------------------------ everything else

    private static void oddities() {
        // jumps over its prey and closes
        move("slime", "engulf", Stance.LEAP, 12, 84).range(0, 9).rest(12).does(a -> {
            if (a.pounce(12, 2.5)) {
                a.pool(BlightKind.SLIME, a.mob.position(), a.n(1.8, 2.2, 2.6), 6, 0);
                if (!a.seize(a.target())) {
                    a.slam(a.mob.position(), 2, 1, 0.3);
                    a.finish();
                }
            } else if (a.t > 12) {
                if (a.caught() == null) {
                    a.finish();
                } else if (a.t % 14 == 0) {
                    a.chew(0.3);
                } else if (a.t == 82) {
                    a.larvae(a.n(1, 2, 2), a.back(), 0.8);
                    a.hurl(a.look().scale(0.8).add(0, 0.7, 0));
                }
            }
        });

        // small suns that leave no air behind
        move("sulfur_cube", "sulfur_suns", Stance.PULSE, 20, 44).range(1, 13).rest(12).sparks(ParticleTypes.NOXIOUS_GAS).does(a -> {
            if (a.t == 0) {
                a.pool(BlightKind.GAS, a.mob.position(), a.n(2.4, 3, 3.6), 5, 0);
            }
            if (a.every(10) && a.t / 10 < a.n(2, 3, 4)) {
                a.lob(ShotKind.GAS, a.back(), a.scatter(a.below(a.target()), a.t == 0 ? 0 : 2.5), 26, 0.8);
                a.cry(ModSounds.SPIT);
            }
        });

        // cuts the air open beside you, wherever you are
        move("enderman", "open_door", Stance.ROAR, 18, 34).range(3, 32).blind().rest(14).sparks(ModParticles.SHADE).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
                a.erupt(BlightKind.WOUND, a.spot, 1.5, 16, 0.8);
            }
            if (a.t == 17) {
                a.larvae(a.n(1, 2, 3), a.spot.add(0, 0.6, 0), 0.8);
            }
            if (a.t == 22) {
                a.blink(a.around(a.target(), 180, 1.8), ModParticles.SHADE, ModSounds.VANISH);
            }
            if (a.t == 30) {
                a.face(a.prey(), 180);
                a.slash(2, 130, 1, 0.6, 0.3);
            }
        });

        // a flock of shells that never gives up, and then it closes
        move("shulker", "orbiting_shells", Stance.SWELL, 16, 40).range(1, 18).rest(11).does(a -> {
            int shells = a.n(4, 6, 8);
            if (a.every(3) && a.t / 3 < shells) {
                Vec3 out = new Vec3(0, 0, 1).yRot((float) (Math.PI * 2 * (a.t / 3) / shells));
                a.shoot(ShotKind.SHELL, a.back(), a.back().add(out).add(0, 1.5, 0), 0.45, 0.6, 0).follow(a.target(), 0.08);
                a.cry(ModSounds.SPIT);
            }
            if (a.t == 3 * shells) {
                a.mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 3));
                a.cry(ModSounds.SNAP);
            }
        });

        // calls down what brought it here
        move("ender_dragon", "falling_stars", Stance.ROAR, 24, 66).range(0, 90).blind().rest(16).sparks(ModParticles.SHADE).does(a -> {
            if (a.every(5) && a.t / 5 < a.n(7, 10, 13)) {
                Vec3 at = a.scatter(a.below(a.target()), a.t % 15 == 0 ? 0 : 7);
                a.blight(BlightKind.MARK, at, 2.6, 34, 0, 0);
                a.rain(ShotKind.STAR, at, 0, 24, 1);
            }
        });

        // turns and spits skulls in two arms, then three, then four
        move("wither", "skull_spiral", Stance.SPIN, 20, 60).range(0, 40).rest(13).sparks(ParticleTypes.SMOKE).does(a -> {
            if (a.t % 14 == 0) {
                a.cry(ModSounds.WHIRL);
            }
            if (a.every(3)) {
                double down = Math.clamp((a.prey().y - Act.middle(a.mob).y) * 0.05, -0.4, 0.1);
                a.ring(ShotKind.SKULL, a.n(2, 3, 4), 0.6, down, 0.8, a.t * 7);
                a.cry(ModSounds.SPIT);
            }
        });

        // a storm of its own bones
        move("breeze", "bone_tornado", Stance.SPIN, 18, 56).range(0, 7).does(a -> {
            for (LivingEntity prey : a.near(a.n(5, 6, 7))) {
                Vec3 out = Act.flat(prey.position().subtract(a.mob.position()));
                double off = 2.2 - Math.hypot(prey.getX() - a.mob.getX(), prey.getZ() - a.mob.getZ());
                a.fling(prey, new Vec3(-out.z, 0, out.x).scale(0.42).add(out.scale(Math.clamp(off * 0.2, -0.3, 0.3))).add(0, prey.getY() < a.mob.getY() + 1.6 ? 0.22 : 0, 0));
                a.hurtOnce(prey, 0.35, 12);
            }
            a.gather(ModParticles.SHADE, a.mob.position().add(0, a.t % 8 * 0.4, 0), 1.2 + a.t % 8 * 0.2, 4);
            a.gather(ModParticles.BLOOD, a.mob.position().add(0, a.t % 8 * 0.4, 0), 1.2 + a.t % 8 * 0.2, 3);
            if (a.t % 14 == 0) {
                a.cry(ModSounds.WHIRL);
            }
            if (a.t == 54) {
                a.near(6).forEach(prey -> a.push(prey, 1.5, 0.7));
                a.ring(ShotKind.RIB, a.n(8, 10, 12), 1, 0.15, 0.5, 0);
                a.cry(ModSounds.BURST);
            }
        });

        // looks friendly until you are close enough to see the teeth
        move("happy_ghast", "come_closer", Stance.GULP, 24, 76).range(1, 22).rest(13).does(a -> {
            LivingEntity prey = a.target();
            if (a.t == 0 && (a.dodged() || !a.sees(prey))) {
                a.finish();
                return;
            }
            if (a.t == 0) {
                a.hook(prey, Tether.NERVE);
                a.cry(ModSounds.LAUGH);
            }
            if (a.reel(a.n(0.24, 0.3, 0.36))) {
                a.chew(1.5);
                a.hurl(a.look().scale(0.9).add(0, 0.3, 0));
                a.finish();
            } else if (a.caught() == null) {
                a.finish();
            } else {
                a.caught().resetFallDistance();
            }
        });

        // the wood closes round you
        move("creaking", "closing_wood", Stance.PULSE, 22, 48).range(1, 16).rest(12).does(a -> {
            if (a.t == 0) {
                a.spot = a.below(a.target());
            }
            int rings = a.n(2, 3, 4);
            if (a.t % 11 == 0 && a.t / 11 < rings) {
                double radius = 1.8 * (rings - 1 - a.t / 11);
                int trunks = radius < 1 ? 1 : (int) (radius * 3.2);
                for (int i = 0; i < trunks; i++) {
                    a.erupt(BlightKind.ROOT, a.off(a.spot, 360.0 * i / trunks + a.t + a.random.nextInt(12), radius), 1.1, 15, 0.8);
                }
                a.cry(ModSounds.ROOTS);
            }
        });

        // sacs that stick, tick and burst
        move("creeper", "powder_sacs", Stance.SWELL, 18, 26).range(3, 14).when(mob -> !(mob instanceof Creeper creeper) || creeper.getSwellDir() <= 0 && !creeper.isIgnited()).does(a -> {
            if (a.every(3) && a.t / 3 < a.n(3, 5, 7)) {
                a.lob(ShotKind.POWDER, a.back(), a.scatter(a.below(a.target()), a.t == 0 ? 0 : 3.4), 20, 1);
                a.cry(ModSounds.SPIT);
            }
        });

        // picks you up and throws you away
        move("iron_golem", "hurl", Stance.GULP, 16, 34).range(0, 5).does(a -> {
            if (a.pounce(7, 0.3)) {
                a.hurt(a.target(), 0.5);
                if (!a.seize(a.target())) {
                    a.slash(2, 120, 0.8, 1.5, 0.7);
                    a.finish();
                }
            } else if (a.t > 7) {
                if (a.caught() == null) {
                    a.finish();
                } else if (a.t == 26) {
                    a.hurt(a.target(), 0.8);
                    a.hurl(a.look().scale(a.n(1.3, 1.6, 1.9)).add(0, 0.85, 0));
                    a.cry(ModSounds.THROW);
                    a.finish();
                }
            }
        });

        // counts down; be far away at zero
        move("copper_golem", "countdown", Stance.SWELL, 46, 10).range(0, 5).rest(11).warn(a -> {
            if (a.age() % Math.max(3, 14 - a.age() / 4) == 0) {
                a.cry(ModSounds.TICK, 0.7F + a.age() * 0.018F);
                a.gather(ModParticles.BLOOD, a.mob.position().add(0, 0.4, 0), a.n(4, 5, 6), 22);
                a.gather(ModParticles.EYE, a.mob.position().add(0, 1, 0), a.n(4, 5, 6), 5);
            }
        }).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.SPEAR);
                for (LivingEntity prey : a.near(a.n(4, 5, 6))) {
                    if (a.hurt(prey, 1.3)) {
                        a.line(ModParticles.BLOOD, Act.middle(a.mob), Act.middle(prey));
                        a.root(prey, 1.4);
                    }
                }
                a.wail(a.look(), 8, 0.5);
                a.puff(ModParticles.BLOOD, 40);
            }
        });

        // does not stop throwing
        move("snow_golem", "blizzard", Stance.AIM, 14, 56).range(2, 18).sparks(ParticleTypes.SNOWFLAKE).does(a -> {
            a.face(a.prey(), 8);
            if (a.every(a.n(4, 3, 2))) {
                a.shoot(ShotKind.ICE, 1.25, 0.25, 7);
                a.cry(ModSounds.SPIT);
            }
        });

        // a scream that walls do not stop
        move("warden", "voice_of_the_deep", Stance.ROAR, 36, 24).range(2, 20).blind().rest(11).sparks(ModParticles.SHADE).does(a -> {
            if (a.t % 11 == 0 && a.t / 11 < a.n(1, 2, 3)) {
                Vec3 way = (a.t == 0 ? a.aim : a.prey()).subtract(a.mouth()).normalize();
                a.beam(way, 22, 1.3, true, ModParticles.SHADE);
                for (int i = 1; i < 11; i++) {
                    a.puff(ModParticles.WAIL, a.mouth().add(way.scale(2 * i)), 1, 0.35, 0);
                }
                a.cry(ModSounds.WAIL);
            }
        });
    }
}
