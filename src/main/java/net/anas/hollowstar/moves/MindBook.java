package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.mind.HiveMind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** What the star does. One move for each of its arms, which goes with the arm, and a few that belong to the eye. */
public final class MindBook {
    /** Whoever looks at it within this angle has met its eye. */
    private static final double MEETS = Math.cos(Math.toRadians(24));
    /** For every look, five times a second. */
    private static final float SEES = 0.9F;
    private static final double HOME = 34;
    private static final int GUESTS = 4;

    private static final List<Move> MOVES = new ArrayList<>();
    private static final Map<String, Predicate<HiveMind>> CAN = new HashMap<>();

    private MindBook() {
    }

    public static List<Move> all() {
        return MOVES;
    }

    /** What it does next: anything its arms can still do that fits, but not the same twice in a row. */
    static Move of(HiveMind mind) {
        LivingEntity prey = mind.getTarget();
        List<Move> can = new ArrayList<>(MOVES);
        can.removeIf(move -> !can(mind, move));
        List<Move> fit = new ArrayList<>(can);
        if (prey != null) {
            double gap = Act.gap(mind, prey);
            fit.removeIf(move -> gap < move.near || gap > move.far);
        }
        if (fit.size() > 1) {
            fit.removeIf(move -> move.name.equals(mind.lastMove));
        }
        return fit.isEmpty() ? can.getFirst() : fit.get(mind.getRandom().nextInt(fit.size()));
    }

    public static boolean can(HiveMind mind, Move move) {
        return CAN.get(move.name).test(mind);
    }

    private static Move move(String name, Stance stance, int wind, int act, Predicate<HiveMind> can) {
        Move move = new Move(name, stance, wind, act);
        MOVES.add(move);
        CAN.put(name, can);
        return move;
    }

    private static Vec3 eye(Act a) {
        return ((HiveMind) a.mob).eye();
    }

    static {
        // ------------------------------------------------------------ the eye

        // it only wants you to look at it
        move("look_at_me", Stance.PULSE, 36, 90, mind -> true).range(3, 48).rest(7).blind().sparks(ModParticles.EYE).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.MIND_GAZE, 5, 1);
                for (LivingEntity prey : a.near(48)) {
                    if (prey instanceof ServerPlayer player) {
                        player.sendOverlayMessage(Component.translatable("message.hollowstar.mind.gaze").withStyle(ChatFormatting.DARK_RED));
                    }
                }
            }
            if (!a.every(4)) {
                return;
            }
            Vec3 eye = eye(a);
            for (LivingEntity prey : a.near(48)) {
                Vec3 way = eye.subtract(prey.getEyePosition()).normalize();
                if (!a.sees(prey) || prey.getLookAngle().dot(way) < MEETS) {
                    continue;
                }
                a.seen.merge(prey, 1, Integer::sum);
                a.effect(prey, MobEffects.DARKNESS, 2.5, 0);
                a.effect(prey, MobEffects.SLOWNESS, 0.6, 1);
                if (prey instanceof ServerPlayer player) {
                    PlayerInfection.expose(player, SEES);
                } else if (a.t % 16 == 0) {
                    a.hurt(prey, 0.2);
                }
            }
            if (a.t >= 88) { // now it knows what you look like
                a.seen.forEach((prey, looks) -> {
                    if (looks >= 10 && prey instanceof ServerPlayer player && player.isAlive()) {
                        Vec3 at = a.scatter(a.below(prey).add(a.away().scale(-3)), 2);
                        RisenPlayer copy = RisenPlayer.copy(player, at);
                        if (copy != null) {
                            a.puff(ModParticles.SHADE, at.add(0, 1, 0), 40, 0.5, 0.05);
                            a.cry(ModSounds.WHISPER, 3, 0.8F);
                        }
                    }
                });
            }
        });

        // what hangs from it reaches the ground
        move("roots", Stance.LASH, 16, 46, mind -> true).range(0, 9).rest(4).does(a -> {
            if (a.every(6) && a.t < 36) {
                for (LivingEntity prey : a.near(12)) {
                    a.erupt(BlightKind.ROOT, a.below(prey), 1.5, 14, 0.6);
                }
                for (int i = 0; i < 3; i++) {
                    a.erupt(BlightKind.WORM, a.off(a.mob.position(), a.t * 23 + i * 120, 5 + a.t * 0.12), 1.4, 12, 0.6);
                }
                a.cry(ModSounds.ROOTS, 2, 0.8F);
            }
        });

        // everything that belongs to it comes back to it, and it is hungry
        move("come_home", Stance.GULP, 26, 90, mind -> mind.getHealth() < mind.getMaxHealth() * 0.95F && guests(mind) >= GUESTS).range(0, 60).rest(8).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.INHALE, 5, 0.55F);
            }
            for (Mob kin : a.level.getEntitiesOfClass(Mob.class, a.mob.getBoundingBox().inflate(HOME), other -> isGuest(a.mob, other))) {
                Vec3 way = eye(a).subtract(0, a.height() * 0.35, 0).subtract(kin.position());
                if (Act.gap(a.mob, kin) < 0.6) {
                    a.heal(0.018);
                    Infection.burst(kin, 60);
                    a.cry(ModSounds.GULP, 2.5F, 0.6F);
                    kin.discard();
                } else {
                    kin.setDeltaMovement(way.normalize().scale(0.34));
                    kin.needsSync = true;
                }
            }
            for (LivingEntity prey : a.near(20)) {
                a.draw(prey, a.mob.position().add(0, 2, 0), 0.12);
            }
        });

        // when it has no arms left it uses its voice and its backbones
        move("last_word", Stance.ROAR, 24, 80, mind -> mind.arms() == 0).range(0, 48).rest(5).blind().does(a -> {
            for (int cry = 0; cry < 3; cry++) {
                int start = cry * 20;
                if (a.t == start) {
                    a.cry(cry == 0 ? ModSounds.STAR_SCREAM : ModSounds.WAIL, 4, 0.8F);
                }
                if (a.t >= start && a.t < start + 34) {
                    a.wave(a.mob.position(), 3, 0.8, start, 0.55, 0.5, cry == 1 ? ModParticles.SHADE : ModParticles.BLOOD);
                }
            }
            if (a.every(8) && a.t < 64) {
                for (LivingEntity prey : a.near(44)) {
                    a.blight(BlightKind.SPEAR, a.t % 16 == 0 ? a.below(prey) : a.scatter(a.below(prey), 3.5), 1.7, 18, 0.9, 0.75);
                }
                a.cry(ModSounds.SPEAR);
            }
        });

        // ------------------------------------------------------------ people

        // one hand as large as a house, and all the others
        move("every_hand", Stance.REAR, 22, 72, mind -> mind.has(ApexKind.PEOPLE)).range(0, 40).rest(5).does(a -> {
            if (a.t % 20 == 0 && a.t < 60) {
                a.blight(BlightKind.LIMB, a.below(a.target()), 4.6, 20, 0.9, 1);
                a.cry(ModSounds.LIMB, 3, 0.6F);
                a.swing();
            } else if (a.t % 5 == 0 && a.t < 62) {
                a.erupt(BlightKind.HAND, a.scatter(a.below(a.target()), 7), 1.5, 14, 0.6);
            }
        });

        // ------------------------------------------------------------ beasts

        // the herd runs below the ground, in every direction at once
        move("herd_without_end", Stance.RAM, 24, 60, mind -> mind.has(ApexKind.BEASTS)).range(0, 40).rest(5).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.HERD, 4, 0.75F);
                a.heading = Act.flat(a.aim.subtract(a.mob.position()));
            }
            if (a.every(3) && a.t < 48) {
                double far = 4 + a.t * 0.75;
                for (int lane = 0; lane < 7; lane++) {
                    if ((lane + a.t / 3) % 2 == 0) {
                        Vec3 way = a.heading.yRot((float) Math.toRadians(lane * 360 / 7.0 + a.t * 0.8));
                        a.erupt(lane % 3 == 0 ? BlightKind.MAW : BlightKind.BONE, a.ground(a.mob.position().add(way.scale(far))), 1.6, 9, 0.7);
                    }
                }
            }
        });

        // ------------------------------------------------------------ wings

        // three beats, and what falls out of them
        move("black_wind", Stance.ROAR, 20, 66, mind -> mind.has(ApexKind.WINGS)).range(0, 30).rest(5).does(a -> {
            if (a.t % 18 == 0 && a.t < 54) {
                a.cry(ModSounds.WINGS, 4, 0.6F);
                a.puff(ModParticles.SHADE, 50);
                for (LivingEntity prey : a.near(24)) {
                    if (a.sees(prey)) {
                        a.push(prey, 1.7, 0.6);
                        a.hurt(prey, 0.25);
                    }
                }
            }
            if (a.every(2) && a.t > 8) {
                a.near(36).forEach(prey -> a.rain(ShotKind.SPINE, a.below(prey), a.t % 6 == 0 ? 0.6 : 5, 15, 0.3));
            }
        });

        // ------------------------------------------------------------ water

        // the sea goes out, and takes you along
        move("undertow", Stance.GULP, 24, 84, mind -> mind.has(ApexKind.WATER)).range(4, 34).rest(5).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.WHALE, 4, 0.7F);
                a.pool(BlightKind.INK, a.ground(a.mob.position()), 7, 5, 0.3);
            }
            for (LivingEntity prey : a.near(34)) {
                a.draw(prey, a.mob.position().add(0, 1.5, 0), 0.17);
            }
            if (a.every(7) && a.t > 12) {
                for (int i = 0; i < 4; i++) {
                    a.erupt(i == 0 ? BlightKind.TEETH : BlightKind.CORAL, a.off(a.mob.position(), a.t * 17 + i * 90, 4.5 + 1.5 * (a.t / 7 % 3)), 1.6, 12, 0.65);
                }
            }
        });

        // ------------------------------------------------------------ fire

        // the sky burns, and pieces of it come down
        move("burning_sky", Stance.AIM, 22, 70, mind -> mind.has(ApexKind.NETHER)).range(5, 44).rest(5).sparks(net.minecraft.core.particles.ParticleTypes.LAVA).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.FURNACE, 4, 0.7F);
            }
            if (a.every(3) && a.t < 60) {
                a.near(44).forEach(prey -> a.rain(ShotKind.EMBER, a.below(prey), a.t % 12 == 0 ? 0.5 : 7, 18, 0.5));
            }
            if (a.t % 15 == 10) {
                a.pool(BlightKind.FIRE, a.scatter(a.below(a.target()), 5), 2.6, 7, 0.3);
                a.cry(ModSounds.FIRE, 2.5F, 0.7F);
            }
        });

        // ------------------------------------------------------------ houses

        // it swings a house on a chain, and lets everything in it fly
        move("swing_the_house", Stance.LASH, 24, 62, mind -> mind.has(ApexKind.THINGS)).range(0, 40).rest(5).does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.CHAIN, 4, 0.6F);
                a.spot = a.below(a.target());
                a.blight(BlightKind.MARK, a.spot, 5, 22, 0.5, 0);
            }
            if (a.t == 22) {
                a.slam(a.spot, 6, 1.1, 1);
                a.cry(ModSounds.TIMBER, 4, 0.5F);
                a.erupt(BlightKind.STONE, a.spot, 2.4, 2, 0.5);
            }
            if (a.t > 22 && a.every(3) && a.t < 54) {
                a.lob(ShotKind.TIMBER, a.spot.add(0, 2, 0), a.t % 9 == 0 ? a.below(a.target()) : a.scatter(a.below(a.target()), 6), 26, 0.6);
            }
        });
    }

    private static boolean isGuest(Mob mind, Mob other) {
        return other != mind && other.isAlive() && Infection.isParasite(other) && !(other instanceof HiveMind) && !(other instanceof net.anas.hollowstar.hive.HiveHeart)
                && !(other instanceof net.anas.hollowstar.apex.Apex) && !Infection.isBoss(other) && !(other instanceof RisenPlayer risen && !risen.isCopy());
    }

    private static int guests(HiveMind mind) {
        return mind.level().getEntitiesOfClass(Mob.class, mind.getBoundingBox().inflate(HOME), other -> isGuest(mind, other)).size();
    }
}
