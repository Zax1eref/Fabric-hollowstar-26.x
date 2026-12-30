package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What the Hollow can do. Each of them has more than one move and picks what fits the distance, but not
 * the same twice in a row if there is a choice.
 */
public final class ApexBook {
    /** With so many around it nothing more climbs out of it. */
    private static final int CROWD = 26;

    private static final Map<ApexKind, List<List<Move>>> MOVES = new EnumMap<>(ApexKind.class);

    private ApexBook() {
    }

    /** Everything this body can do. */
    public static List<Move> of(ApexKind kind, int stage) {
        return MOVES.get(kind).get(stage - Apex.FIRST);
    }

    /** What it does next. */
    static Move of(Apex apex) {
        List<Move> all = of(apex.kind(), apex.stage());
        LivingEntity prey = apex.getTarget();
        List<Move> fit = new ArrayList<>(all);
        if (prey != null) {
            double gap = Act.gap(apex, prey);
            fit.removeIf(move -> gap < move.near || gap > move.far);
        }
        if (fit.size() > 1) {
            fit.removeIf(move -> move.name.equals(apex.lastMove));
        }
        return fit.isEmpty() ? all.getFirst() : fit.get(apex.getRandom().nextInt(fit.size()));
    }

    private static Move move(ApexKind kind, int stage, String name, Stance stance, int wind, int act) {
        Move move = new Move(name, stance, wind, act);
        List<List<Move>> stages = MOVES.computeIfAbsent(kind, k -> List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>()));
        stages.get(stage - Apex.FIRST).add(move);
        return move;
    }

    static {
        people();
        beasts();
        wings();
        water();
        nether();
        things();
    }

    // ------------------------------------------------------------ people

    private static void people() {
        // all of them sing, and whoever listens comes closer
        move(ApexKind.PEOPLE, 5, "hymn", Stance.ROAR, 34, 66).range(2, 20).rest(12).blind().sparks(ModParticles.WAIL).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.HYMN, 2.4F, 1);
            }
            for (LivingEntity prey : a.near(16)) {
                a.draw(prey, a.mouth(), 0.17);
                if (a.t == 0) {
                    a.effect(prey, MobEffects.NAUSEA, 6, 0);
                }
                if (a.t % 14 == 6) {
                    a.hurt(prey, Act.gap(a.mob, prey) < 3 ? 0.4 : 0.16);
                }
            }
            if (a.every(4)) {
                a.wail(a.look(), 5, 0.5);
            }
        });

        // they fold their hands, and hands come out of the ground
        move(ApexKind.PEOPLE, 5, "praying_hands", Stance.PULSE, 22, 44).range(3, 22).rest(9).does(a -> {
            if (a.every(5) && a.t < 40) {
                a.erupt(BlightKind.HAND, a.t % 15 == 0 ? a.below(a.target()) : a.scatter(a.below(a.target()), 4.5), 1.5, 14, 0.75);
                a.cry(ModSounds.HANDS);
            }
        });

        // three beats of the heart that they carry
        move(ApexKind.PEOPLE, 6, "offering", Stance.SWELL, 26, 58).range(0, 14).rest(11).does(a -> {
            for (int beat = 0; beat < 3; beat++) {
                if (a.t == beat * 14) {
                    a.cry(ModSounds.HIVE_BEAT, 2.6F, 0.8F);
                    a.heal(0.02);
                }
                if (a.t >= beat * 14 && a.t < beat * 14 + 26) {
                    a.wave(a.mob.position(), 2.5, 0.62, beat * 14, 0.65, 0.5, beat == 1 ? ModParticles.BLOOD : null);
                }
            }
        });

        // a slow march that nobody stands in the way of
        move(ApexKind.PEOPLE, 6, "funeral_march", Stance.RAM, 24, 80).range(5, 26).rest(13).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.MARCH, 2.6F, 1);
                a.call(40);
            }
            a.stride(0.36, 0.14);
            a.trample(0.9, 0.8, 16, 1.1, 0.5, true);
            if (a.every(13)) {
                a.crack(a.mob.position(), 3);
            }
        });

        // a hand as large as a room comes down, three times
        move(ApexKind.PEOPLE, 7, "palm", Stance.REAR, 24, 62).range(0, 30).rest(8).does(a -> {
            if (a.t % 18 == 0 && a.t < 54) {
                a.blight(BlightKind.LIMB, a.below(a.target()), 4.2, 20, 0.9, 1);
                a.cry(ModSounds.LIMB, 2.4F, 0.7F);
            }
        });

        // it pulls itself forward over everything
        move(ApexKind.PEOPLE, 7, "crawl_over", Stance.RAM, 28, 46).range(8, 34).rest(11).does(a -> {
            if (a.charge(0.72, 0.03, 1, 1.8, 0.8)) {
                a.slam(a.mouth(), 5, 0.8, 0.8);
                a.finish();
            }
            if (a.every(8)) {
                a.crack(a.mob.position(), 5);
                a.cry(ModSounds.SLAM, 2, 0.6F);
            }
        });

        // some of those it is made of let go
        move(ApexKind.PEOPLE, 7, "shed", Stance.SWELL, 26, 40).range(0, 40).rest(24).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.TEAR, 2.4F, 0.6F);
                a.shed(4, 2, CROWD, a.back(), 0.9, EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.HUSK);
            }
            if (a.every(5)) {
                a.lob(ShotKind.MEAT, a.back(), a.scatter(a.below(a.target()), 6), 34, 0.4);
            }
        });
    }

    // ------------------------------------------------------------ beasts

    private static void beasts() {
        // it only knows one direction; a wall that holds stops it
        move(ApexKind.BEASTS, 5, "roll_over", Stance.RAM, 24, 44).range(5, 28).rest(8).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.HERD, 2, 1.15F);
            }
            if (a.charge(0.95, 0.012, 1.15, 1.7, 0.6)) {
                a.crack(a.mouth(), 3);
                a.stun(50);
            }
        });

        // the ribs of the wheel come loose
        move(ApexKind.BEASTS, 5, "spit_bones", Stance.AIM, 18, 30).range(2, 20).rest(9).does(a -> {
            if (a.t % 10 == 0 && a.t < 30) {
                a.fan(ShotKind.RIB, 7, 64, 1.05, 0.45);
                a.cry(ModSounds.BONE_SHOT);
            }
        });

        // not all of them were born yet
        move(ApexKind.BEASTS, 6, "birth", Stance.SWELL, 34, 24).range(0, 26).rest(22).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.VOMIT, 2.4F, 0.6F);
                if (a.shed(3, 2, CROWD, a.mouth(), 0.5, EntityTypes.WOLF, EntityTypes.PIG, EntityTypes.COW, EntityTypes.SHEEP) == 0) {
                    a.larvae(5, a.mouth(), 0.8);
                }
                a.puff(ModParticles.BLOOD, 80);
            }
        });

        // every horn of the herd at once
        move(ApexKind.BEASTS, 6, "gore", Stance.LASH, 14, 22).range(0, 6).rest(7).does(a -> {
            if (a.t == 3) {
                a.slash(4.5, 170, 1.15, 0.6, 1.05);
                a.cry(ModSounds.SNAP);
            }
        });

        move(ApexKind.BEASTS, 6, "drive", Stance.RAM, 22, 30).range(6, 24).rest(10).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.HERD, 2.2F, 1);
            }
            if (a.charge(0.78, 0.03, 1, 1.5, 0.7)) {
                a.stun(35);
            }
        });

        // the wave rises, and then it breaks
        move(ApexKind.BEASTS, 7, "breaker", Stance.REAR, 30, 40).range(0, 11).rest(9).does(a -> {
            if (a.t == 4) {
                a.slam(a.ground(a.mob.position().add(a.look().scale(4))), 8, 1.1, 1);
                a.cry(ModSounds.SLAM, 3, 0.55F);
            }
            if (a.t >= 4 && a.t < 34) {
                a.wave(a.mob.position(), 5, 0.7, 4, 0.6, 0.6, null);
            }
        });

        // the herd runs on below the ground
        move(ApexKind.BEASTS, 7, "stampede", Stance.RAM, 28, 52).range(6, 38).rest(11).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.HERD, 3, 0.85F);
                a.heading = Act.flat(a.aim.subtract(a.mob.position()));
            }
            if (a.every(3) && a.t < 45) {
                double far = 5 + a.t * 0.85;
                for (int lane = -2; lane <= 2; lane++) {
                    Vec3 way = a.heading.yRot((float) Math.toRadians(lane * 13));
                    if ((lane + a.t / 3) % 2 == 0) {
                        a.erupt(lane == 0 ? BlightKind.MAW : BlightKind.BONE, a.mob.position().add(way.scale(far)), 1.5, 9, 0.7);
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------ wings

    private static void wings() {
        // comes down on somebody and wraps itself round them
        move(ApexKind.WINGS, 5, "cover", Stance.DIVE, 18, 76).range(0, 16).rest(10).does(a -> {
            if (a.t <= 14) {
                if (a.t == 0) {
                    a.cry(ModSounds.WINGS, 2, 1);
                }
                if (a.pounce(14, 2.5)) {
                    a.hurt(a.target(), 0.4);
                    if (!a.seize(a.target())) {
                        a.slash(2, 360, 0.7, 0.5, 0.4);
                        a.finish();
                    }
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.every(13)) {
                a.chew(0.3);
            }
        });

        // everything it has not used for a skin yet
        move(ApexKind.WINGS, 5, "feather_rain", Stance.PULSE, 20, 46).range(3, 24).rest(9).does(a -> {
            if (a.every(2)) {
                a.rain(ShotKind.SPINE, a.below(a.target()), 4.5, 14, 0.32);
            }
            if (a.every(5)) { // some of them come down right where you are, so nobody can just stand there
                a.rain(ShotKind.SPINE, a.below(a.target()), 0.5, 14, 0.32);
            }
            if (a.every(8)) {
                a.cry(ModSounds.WINGS, 1.6F, 1.3F);
            }
        });

        // the nest has always been full
        move(ApexKind.WINGS, 6, "fledge", Stance.SWELL, 28, 30).range(0, 34).rest(22).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.SWARM, 2.4F, 0.9F);
                a.shed(3, 2, CROWD, a.mouth(), 0.4, EntityTypes.PARROT, EntityTypes.BEE, EntityTypes.BAT);
            }
            if (a.every(6)) {
                a.lob(ShotKind.EGG, a.mouth(), a.scatter(a.below(a.target()), 5), 28, 0.5);
            }
        });

        // three beats of its wings, and nobody stands any more
        move(ApexKind.WINGS, 6, "gust", Stance.ROAR, 18, 40).range(0, 15).rest(8).does(a -> {
            if (a.t % 12 == 0 && a.t < 36) {
                a.cry(ModSounds.WINGS, 2.8F, 0.75F);
                a.puff(ModParticles.SHADE, 30);
                for (LivingEntity prey : a.near(16)) {
                    if (a.sees(prey)) {
                        a.push(prey, 1.5, 0.55);
                        a.hurt(prey, 0.3);
                    }
                }
            }
        });

        // something reaches down from the sky and takes somebody along
        move(ApexKind.WINGS, 7, "drag_up", Stance.AIM, 26, 74).range(2, 34).rest(10).does(a -> {
            if (a.t == 0) {
                if (!a.lash(Tether.TENTACLE, 36)) {
                    a.finish();
                    return;
                }
                a.hurt(a.target(), 0.35);
            }
            LivingEntity prey = a.caught();
            if (prey == null || prey.getY() > a.mob.getY(1) || a.t > 60) {
                if (prey != null) {
                    a.hurt(prey, 0.5);
                }
                a.release(); // it is a long way down
                a.finish();
            } else {
                a.draw(prey, a.back().add(0, 5, 0), 0.55);
            }
        });

        // it closes, and there is no sky any more
        move(ApexKind.WINGS, 7, "night", Stance.SWELL, 34, 90).range(0, 48).rest(16).blind().sparks(ModParticles.SHADE).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.STAR_SCREAM, 1.4F, 0.6F);
                a.near(48).forEach(prey -> a.effect(prey, MobEffects.DARKNESS, 7, 0));
            }
            if (a.every(9) && a.t > 10) {
                for (LivingEntity prey : a.near(40)) {
                    a.blight(BlightKind.SPEAR, a.scatter(a.below(prey), 2.4), 1.6, 18, 0.9, 0.8);
                }
                a.cry(ModSounds.SPEAR);
            }
        });
    }

    // ------------------------------------------------------------ water

    private static void water() {
        // whoever has come this close is inside
        move(ApexKind.WATER, 5, "close", Stance.GULP, 10, 84).range(0, 3.5).rest(7).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.TEETH, 2, 0.8F);
                a.slash(3.5, 360, 0.6, -0.4, 0.2);
                if (!a.isPrey(a.target()) || Act.gap(a.mob, a.target()) > 3.5 || !a.seize(a.target())) {
                    a.finish();
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.t % 14 == 0) {
                a.chew(0.35);
            }
        });

        // it is gone, and then the ground opens somewhere else
        move(ApexKind.WATER, 5, "beneath", Stance.SINK, 20, 46).range(5, 34).rest(9).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.BURROW, 2, 0.8F);
            } else if (a.t == 14) {
                a.spot = a.below(a.target());
                a.erupt(BlightKind.TEETH, a.spot, 2.6, 24, 1);
                a.cry(ModSounds.WARN, 2, 0.8F);
            } else if (a.t == 38) {
                if (!a.place(a.spot.add(0, 0.05, 0))) {
                    a.blink(a.around(a.target(), 180, 5), ModParticles.SHADE, ModSounds.BURROW);
                }
                a.finish();
            }
        });

        // somebody down there needs help
        move(ApexKind.WATER, 5, "helpless", Stance.PULSE, 24, 80).range(4, 22).rest(12).blind().does(a -> {
            if (a.t % 26 == 0) {
                a.cry(ModSounds.LURE, 2, 0.95F);
            }
            for (LivingEntity prey : a.near(22)) {
                a.draw(prey, a.mouth(), 0.12);
                if (a.t == 0) {
                    a.effect(prey, MobEffects.SLOWNESS, 4, 1);
                }
            }
        });

        // two halves of a shell as large as a gate
        move(ApexKind.WATER, 6, "clap", Stance.SWELL, 24, 34).range(0, 10).rest(8).does(a -> {
            if (a.t == 0) {
                a.slam(a.mob.position(), 5.5, 1.1, 0.9);
                a.cry(ModSounds.PEARL, 2.6F, 0.6F);
            }
            a.wave(a.mob.position(), 3.5, 0.55, 0, 0.6, 0.5, ParticleTypes.SPLASH);
            a.wave(a.mob.position(), 3.5, 0.55, 12, 0.6, 0.5, ParticleTypes.SPLASH);
        });

        // each of them has grown round somebody
        move(ApexKind.WATER, 6, "pearls", Stance.AIM, 20, 50).range(4, 28).rest(10).does(a -> {
            if (a.every(7) && a.t < 45) {
                a.lob(ShotKind.PEARL, a.mouth(), a.t == 0 ? a.below(a.target()) : a.scatter(a.below(a.target()), 4), 26, 0.95);
                a.cry(ModSounds.PEARL, 1.8F, 1.1F);
            }
        });

        // up into the air and down again, with everything that hangs on it
        move(ApexKind.WATER, 7, "breach", Stance.DIVE, 30, 46).range(5, 28).rest(11).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.WHALE, 3, 1);
                a.spot = a.below(a.target());
                a.blight(BlightKind.MARK, a.spot, 6, 26, 0, 0);
            }
            if (a.arc(a.spot, 9, 0, 26)) {
                a.slam(a.mob.position(), 8, 1.2, 1.1);
                a.cry(ModSounds.SLAM, 3, 0.5F);
            }
            if (a.t >= 26) {
                a.wave(a.mob.position(), 5, 0.6, 26, 0.5, 0.5, ParticleTypes.SPLASH);
            }
        });

        // for a while it is quiet and warm
        move(ApexKind.WATER, 7, "swallow", Stance.GULP, 20, 96).range(0, 9).rest(12).does(a -> {
            if (a.t <= 12) {
                if (a.t == 0) {
                    a.cry(ModSounds.INHALE, 2.6F, 0.6F);
                }
                a.near(9).forEach(prey -> a.draw(prey, a.mouth(), 0.6));
                if (Act.gap(a.mob, a.target()) < 1 && a.isPrey(a.target())) {
                    if (a.seize(a.target())) {
                        a.cry(ModSounds.GULP, 2.6F, 0.5F);
                        a.t = 12;
                    }
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.t == 90) {
                a.hurl(a.look().scale(1.8).add(0, 0.8, 0));
                a.cry(ModSounds.VOMIT, 2.4F, 0.6F);
                a.finish();
            } else if (a.t % 16 == 0) {
                a.chew(0.32);
            }
        });

        // the crew of the wreck is still at its post
        move(ApexKind.WATER, 7, "harpoons", Stance.AIM, 22, 66).range(8, 34).rest(9).does(a -> {
            if (a.t < 20 && a.every(5)) {
                a.shoot(ShotKind.BOLT, a.back(), a.prey(), 1.9, 0.5, 3);
                a.cry(ModSounds.BONE_SHOT);
            } else if (a.t == 24) {
                a.aim = a.prey();
                if (!a.lash(Tether.CHAIN, 36)) {
                    a.finish();
                } else {
                    a.hurt(a.target(), 0.5);
                    a.cry(ModSounds.CHAIN, 2, 0.8F);
                }
            } else if (a.t > 24 && (a.caught() == null || a.reel(0.75))) {
                a.slash(3, 140, 0.7, 0.8, 0.5);
                a.finish();
            }
        });
    }

    // ------------------------------------------------------------ nether

    private static void nether() {
        // the doors of the furnace open
        move(ApexKind.NETHER, 5, "stoke", Stance.AIM, 22, 48).range(1, 20).rest(9).sparks(ParticleTypes.FLAME).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.FURNACE, 2.2F, 1);
            }
            a.face(a.prey(), 3);
            if (a.every(3) && a.t < 42) {
                a.shoot(ShotKind.EMBER, 0.95, 0.28, 16);
            }
            if (a.t % 14 == 10) {
                a.pool(BlightKind.FIRE, a.scatter(a.below(a.target()), 3), 2, 5, 0.25);
            }
        });

        // whatever does not burn is spat out again
        move(ApexKind.NETHER, 5, "feed_skulls", Stance.SWELL, 24, 46).range(4, 28).rest(11).does(a -> {
            if (a.every(6) && a.t < 36) {
                Vec3 at = a.back().add(new Vec3(0, 0.8, 2.6).yRot(a.t * 0.55F));
                a.hang(ShotKind.SKULL, at, 26 + a.t / 3, 0.95, 0.55);
                a.cry(ModSounds.HANG);
            }
        });

        // he points, and it comes down
        move(ApexKind.NETHER, 6, "judgement", Stance.PULSE, 24, 62).range(3, 32).rest(9).does(a -> {
            if (a.t % 9 == 0 && a.t < 54) {
                a.blight(BlightKind.SPEAR, a.below(a.target()), 1.9, 16, 0.9, 0.9);
                a.cry(ModSounds.SPEAR, 2, 0.8F);
            }
        });

        // everybody bows, whether they want to or not
        move(ApexKind.NETHER, 6, "kneel", Stance.ROAR, 26, 44).range(0, 18).rest(12).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.SERMON, 2.6F, 0.6F);
                a.near(18).forEach(prey -> a.root(prey, 2));
            }
            if (a.t == 26) {
                a.slam(a.ground(a.mob.position().add(a.look().scale(3))), 7, 1.1, 0.8);
            }
            if (a.t < 24 && a.every(4)) {
                a.gather(ModParticles.EYE, a.prey(), 1.4, 3);
            }
        });

        // the mountain opens
        move(ApexKind.NETHER, 7, "eruption", Stance.SWELL, 36, 70).range(0, 36).rest(13).blind().sparks(ParticleTypes.LAVA).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.BLAST, 3, 0.5F);
                a.cry(ModSounds.FURNACE, 3, 0.7F);
            }
            if (a.every(2) && a.t < 60) {
                a.lob(ShotKind.EMBER, a.back().add(0, 1, 0), a.scatter(a.below(a.target()), 9), 44, 0.5);
            }
            if (a.t % 12 == 6 && a.t < 60) {
                a.pool(BlightKind.FIRE, a.scatter(a.below(a.target()), 7), 2.6, 7, 0.3);
            }
        });

        // where it has been nothing grows
        move(ApexKind.NETHER, 7, "lava_run", Stance.RAM, 28, 48).range(6, 32).rest(11).does(a -> {
            if (a.charge(0.62, 0.035, 1, 1.6, 0.7)) {
                a.slam(a.mouth(), 5, 0.7, 0.8);
                a.finish();
            }
            if (a.every(6)) {
                a.pool(BlightKind.FIRE, a.mob.position(), 2.8, 6, 0.3);
                a.crack(a.mob.position(), 4);
            }
        });
    }

    // ------------------------------------------------------------ things

    private static void things() {
        // come in
        move(ApexKind.THINGS, 5, "open_door", Stance.GULP, 22, 96).range(1, 16).rest(10).does(a -> {
            if (a.t <= 32) {
                if (a.t == 0) {
                    a.cry(ModSounds.DOOR, 2.4F, 0.6F);
                    a.cry(ModSounds.INHALE, 2.2F, 0.8F);
                }
                a.ahead(16, 80).forEach(prey -> a.draw(prey, a.mouth(), 0.3));
                if (Act.gap(a.mob, a.target()) < 0.9 && a.isPrey(a.target())) {
                    if (a.seize(a.target())) {
                        a.cry(ModSounds.DOOR, 2.4F, 0.5F);
                        a.t = 32;
                    }
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.t % 15 == 0) {
                a.chew(0.35);
            }
        });

        // whoever lived there does not need it any more
        move(ApexKind.THINGS, 5, "furniture", Stance.AIM, 18, 48).range(4, 26).rest(9).does(a -> {
            if (a.every(6) && a.t < 42) {
                a.lob(ShotKind.TIMBER, a.back(), a.t == 0 ? a.below(a.target()) : a.scatter(a.below(a.target()), 3.6), 24, 0.7);
                a.cry(ModSounds.TIMBER, 1.8F, 1);
            }
        });

        // for whom it tolls
        move(ApexKind.THINGS, 6, "toll", Stance.PULSE, 26, 78).range(0, 26).rest(12).blind().does(a -> {
            for (int stroke = 0; stroke < 3; stroke++) {
                int start = stroke * 22;
                if (a.t == start) {
                    a.cry(ModSounds.TOLL, 4, 0.55F);
                    a.near(28).forEach(prey -> {
                        a.effect(prey, MobEffects.NAUSEA, 5, 0);
                        a.effect(prey, MobEffects.WEAKNESS, 4, 1);
                    });
                }
                if (a.t >= start && a.t < start + 32) {
                    a.wave(a.mob.position(), 3, 0.75, start, 0.6, 0.45, ModParticles.SHADE);
                }
            }
        });

        // the bell swings out once
        move(ApexKind.THINGS, 6, "swing", Stance.LASH, 14, 20).range(0, 7).rest(6).does(a -> {
            if (a.t == 4) {
                a.slash(5.5, 200, 1.15, 2.2, 0.7);
                a.cry(ModSounds.TOLL, 2.4F, 0.9F);
            }
        });

        // the doors fly open, and they come out
        move(ApexKind.THINGS, 7, "eviction", Stance.SWELL, 30, 34).range(0, 40).rest(24).blind().does(a -> {
            if (a.t % 10 == 0 && a.t < 30) {
                a.cry(ModSounds.DOOR, 3, 0.6F);
                a.shed(2, 2, CROWD, a.mouth().subtract(0, a.height() * 0.5, 0), 0.7, EntityTypes.VILLAGER, EntityTypes.ZOMBIE_VILLAGER);
            }
        });

        // two rows of houses, and no way out between them
        move(ApexKind.THINGS, 7, "main_street", Stance.RAM, 34, 56).range(8, 34).rest(12).does(a -> {
            if (a.t == 0) {
                a.heading = Act.flat(a.aim.subtract(a.mob.position()));
                a.spot = a.mob.position();
                a.cry(ModSounds.TIMBER, 3, 0.6F);
            }
            if (a.t < 14) {
                Vec3 side = new Vec3(-a.heading.z, 0, a.heading.x).scale(5.5);
                Vec3 along = a.spot.add(a.heading.scale(5 + a.t * 2.2));
                a.erupt(BlightKind.STONE, along.add(side), 1.7, 6, 0.7);
                a.erupt(BlightKind.STONE, along.subtract(side), 1.7, 6, 0.7);
            } else if (a.t == 14) {
                a.again();
            } else if (a.charge(0.7, 0.02, 1.1, 1.8, 0.8)) {
                a.slam(a.mouth(), 5, 0.8, 0.8);
                a.finish();
            }
        });

        // smoke, and then what makes the smoke
        move(ApexKind.THINGS, 7, "chimneys", Stance.AIM, 22, 54).range(6, 38).rest(9).sparks(ParticleTypes.LARGE_SMOKE).does(a -> {
            if (a.every(5) && a.t < 45) {
                a.lob(a.t % 15 == 0 ? ShotKind.TIMBER : ShotKind.POWDER, a.back(), a.scatter(a.below(a.target()), a.t == 0 ? 0 : 5.5), 30, 0.75);
                a.cry(ModSounds.THROW, 2, 0.7F);
            }
        });
    }
}
