package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What the small Hollow do in a fight. */
public final class BroodBook {
    private static final Map<BroodKind, List<Move>> MOVES = new EnumMap<>(BroodKind.class);

    /** The one move that is not for an enemy. */
    public static final Move TRANSFUSION = new Move("transfusion", Stance.PULSE, 12, 70).range(0, 14).blind().does(a -> {
        if (!(a.target() instanceof Mob kin) || !kin.isAlive() || Act.gap(a.mob, kin) > 15 || kin.getHealth() >= kin.getMaxHealth()) {
            a.finish();
            return;
        }
        a.face(Act.middle(kin), 12);
        if (a.t == 0) {
            a.tie(kin, Tether.TENTACLE);
            a.cry(ModSounds.REEL);
        }
        if (a.every(10)) {
            kin.heal((float) Math.min(kin.getMaxHealth() * a.n(0.04, 0.05, 0.06), a.n(5, 8, 12)));
            a.puff(ModParticles.BLOOD, Act.middle(kin), 6, 0.3, 0.03);
            a.cry(ModSounds.COCOON_BEAT);
        }
    });

    private BroodBook() {
    }

    /** Everything this kind can do. */
    public static List<Move> of(BroodKind kind) {
        return MOVES.get(kind);
    }

    /** What it does next. */
    static Move of(Brood brood) {
        List<Move> all = of(brood.kind());
        LivingEntity prey = brood.getTarget();
        List<Move> fit = new ArrayList<>(all);
        if (prey != null) {
            double gap = Act.gap(brood, prey);
            fit.removeIf(move -> gap < move.near || gap > move.far || !move.fit.test(brood));
        }
        if (fit.size() > 1) {
            fit.removeIf(move -> move.name.equals(brood.lastMove));
        }
        return fit.isEmpty() ? all.getFirst() : fit.get(brood.getRandom().nextInt(fit.size()));
    }

    private static Move move(BroodKind kind, String name, Stance stance, int wind, int act) {
        Move move = new Move(name, stance, wind, act);
        MOVES.computeIfAbsent(kind, k -> new ArrayList<>()).add(move);
        return move;
    }

    static {
        // your face is not yours any more
        move(BroodKind.HUGGER, "second_face", Stance.LEAP, 12, 12).range(0.5, 7).rest(4).when(mob -> mob instanceof Brood brood && brood.isReady()).does(a -> {
            if (a.pounce(9, 1.1) && !(a.mob instanceof Brood brood && brood.putOn(a.target()))) {
                a.hurt(a.target(), 0.8);
                a.finish();
            } else if (a.t >= 9) {
                a.finish();
            }
        });

        // the grass moves, and it does not stop where you stand
        move(BroodKind.BURROWER, "from_below", Stance.SINK, 14, 40).range(3, 24).rest(8).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.BURROW);
            }
            if (a.t < 12) {
                Vec3 way = a.mob.position().lerp(a.below(a.target()), a.t / 12.0);
                a.line(ParticleTypes.DUST_PLUME, a.ground(way), a.ground(way).add(0, 0.2, 0));
                a.puff(Moves.gore(), a.ground(way), 6, 0.4, 0.05);
            } else if (a.t == 12) {
                a.spot = a.below(a.target());
                for (int i = 0; i < a.n(1, 3, 4); i++) { // the hands come first
                    a.erupt(BlightKind.HAND, i == 0 ? a.spot : a.off(a.spot, 120 * i + a.random.nextInt(50), 2.4), 1.5, 14 + 2 * i, 0.5);
                }
            } else if (a.t == 34) {
                a.place(a.spot.add(0, 0.05, 0));
                a.slash(2.2, 360, 0.7, 0.3, 0.45);
                a.crack(a.spot, 2);
                a.finish();
            }
        });

        // too many arms for one shield
        move(BroodKind.BURROWER, "all_hands", Stance.LASH, 12, 34).range(0, 3).rest(7).does(a -> {
            if (a.every(8) && a.t / 8 < a.n(3, 4, 4)) {
                a.face(a.prey(), 45);
                a.slash(2.4, 150, 0.45, 0.15, 0.05);
            }
        });

        // everything it ate, all over the floor, and then the floor is gone
        move(BroodKind.SPITTER, "bring_up", Stance.AIM, 18, 40).range(2, 15).rest(7).blind().sparks(ParticleTypes.ITEM_SLIME).does(a -> {
            int shot = a.t / 9;
            if (shot >= a.n(3, 3, 4)) {
                a.finish();
                return;
            }
            boolean open = a.sees(a.target());
            if (a.t % 9 == 0) {
                a.face(a.prey(), 60);
                a.spot = open ? a.scatter(a.below(a.target()), shot == 0 ? 0 : 2.8)
                        : a.level.clip(new ClipContext(a.mouth(), a.prey(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, a.mob)).getLocation();
                if (open) {
                    a.lob(ShotKind.VENOM, a.mouth(), a.spot, 16, 0.6);
                    a.blight(BlightKind.ACID, a.spot, 1.6, 16, 6, 0.3);
                } else {
                    a.shoot(ShotKind.VENOM, a.mouth(), a.spot, 1.1, 0.6, 0);
                }
                a.cry(ModSounds.SPIT);
            } else if (a.t % 9 == 8 && !open) {
                Brood.dissolve(a.level, a.spot.add(a.prey().subtract(a.spot).normalize().scale(0.4)), 3);
                a.puff(ParticleTypes.ITEM_SLIME, a.spot, 20, 0.5, 0.05);
                a.cry(ModSounds.SIZZLE);
            }
        });

        // everybody hears where you are
        move(BroodKind.SCREAMER, "here", Stance.ROAR, 20, 44).range(0, 28).rest(15).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.WAIL, 5, 0.8F);
                a.call(a.n(40, 52, 64));
            }
            if (a.every(11)) {
                a.face(a.prey(), 40);
                a.wail(a.look(), 7, 0.9);
                for (LivingEntity prey : a.ahead(11, 80)) {
                    a.effect(prey, MobEffects.NAUSEA, 6, 0);
                    a.effect(prey, MobEffects.SLOWNESS, 2, 1);
                    if (a.hurtOnce(prey, 0.5, 20)) {
                        a.push(prey, 0.7, 0.2);
                    }
                }
            }
        });

        // it only wants to be near you
        move(BroodKind.BLOATER, "let_go", Stance.SWELL, 30, 4).range(0, 2.4).rest(30).does(a -> {
            a.explode(Act.middle(a.mob), a.n(3, 3.5, 4), 2.4);
            a.finish();
            a.mob.kill(a.level);
        });

        // pulls out one of yours and holds on to it
        move(BroodKind.STALKER, "find_the_nerve", Stance.DIVE, 12, 56).range(0, 6).rest(9).does(a -> {
            if (a.t == 0) {
                if (!a.lash(Tether.NERVE, 7)) {
                    a.finish();
                    return;
                }
                a.root(a.target(), a.n(2, 2.4, 2.8));
                a.effect(a.target(), MobEffects.DARKNESS, 4, 0);
            }
            LivingEntity prey = a.caught();
            if (prey == null || Act.gap(a.mob, prey) > 9) {
                a.finish();
            } else if (a.every(12)) {
                a.hurt(prey, 0.3);
                if (prey instanceof ServerPlayer player) {
                    PlayerInfection.expose(player, 1);
                }
                a.cry(ModSounds.STRUGGLE);
            }
        });

        // the wall comes to you
        move(BroodKind.BULWARK, "shut_in", Stance.RAM, 18, 36).range(1.5, 11).rest(9).does(a -> {
            if (a.charge(a.n(0.34, 0.38, 0.42), 0.02, 0.8, 1.7, 0.4)) {
                a.crack(a.mouth(), 2);
                a.stun(30);
            }
        });

        // and falls on you
        move(BroodKind.BULWARK, "let_fall", Stance.REAR, 20, 14).range(0, 3).rest(8).does(a -> {
            if (a.t == 0) {
                a.slam(a.ground(a.mob.position().add(a.look().scale(2.2))), 2.8, 1.1, 0.5);
            }
        });

        // sharp things that somebody left in it
        move(BroodKind.HEALER, "needles", Stance.AIM, 14, 24).range(2, 14).rest(7).does(a -> {
            if (a.every(8) && a.t / 8 < a.n(1, 2, 3)) {
                a.face(a.prey(), 60);
                a.fan(ShotKind.STING, a.n(3, 3, 5), 22, 1.2, 0.45);
                a.cry(ModSounds.THROW);
            }
        });

        // through you and up again, and something stays behind
        move(BroodKind.FLYER, "fly_through", Stance.DIVE, 12, 62).range(1, 18).rest(8).does(a -> {
            int swoop = a.t / 20;
            if (swoop >= a.n(1, 2, 3)) {
                a.finish();
                return;
            }
            a.swoop(swoop * 20, 18, 5, 4);
            if (a.trample(0.5, 0.8, 15, 0.5, 0.35, true) > 0) {
                a.cry(ModSounds.SNAP);
                a.bear(BroodKind.HUGGER, 1, 4, a.back(), 0.3);
            }
        });

        // it has more of them than it needs
        move(BroodKind.FLYER, "ribs", Stance.AIM, 14, 26).range(4, 20).rest(8).does(a -> {
            if (a.every(8) && a.t / 8 < a.n(2, 3, 3)) {
                a.face(a.prey(), 60);
                a.fan(ShotKind.RIB, a.n(3, 3, 5), 22, 1.1, 0.55);
                a.cry(ModSounds.SPIT);
            }
        });

        // one after the other, and all of them are hungry
        move(BroodKind.QUEEN, "labour", Stance.PULSE, 24, 60).range(0, 30).rest(14).blind().does(a -> {
            if (a.every(14) && a.t / 14 < a.n(3, 3, 4)) {
                Phase phase = Outbreak.phase(a.level);
                BroodKind born = a.random.nextInt(3) > 0 ? BroodKind.HUGGER : BroodKind.any(phase, a.random, kind -> kind.body != BroodKind.Body.FLIES);
                Vec3 behind = a.mob.position().add(a.look().scale(-0.5 * a.mob.getBbWidth() - 1.4)).add(0, 0.6, 0);
                a.bear(born == null ? BroodKind.HUGGER : born, 1, 9, behind, 0.25);
                a.puff(ParticleTypes.ITEM_SLIME, behind, 14, 0.4, 0.04);
                a.cry(ModSounds.TEAR);
            }
        });

        // everything behind her comes round
        move(BroodKind.QUEEN, "after_birth", Stance.SPIN, 18, 22).range(0, 4).rest(8).does(a -> {
            if (a.trample(2.4, 0.9, 30, 1.3, 0.5, true) > 0) {
                a.cry(ModSounds.SNAP);
            }
            if (a.every(5)) {
                a.crack(a.mob.position(), 2.6);
            }
        });

        // ten hands, and you are in the last one
        move(BroodKind.TENDRIL, "hold", Stance.GULP, 16, 50).range(0, 4.5).rest(8).when(mob -> !(mob instanceof Brood brood && brood.isBuried())).does(a -> {
            if (a.t == 0) {
                a.swing();
                if (a.dodged() || !a.seize(a.target())) {
                    a.slam(a.below(a.target()), 1.8, 0.7, 0.4);
                    a.finish();
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.t >= 40) {
                a.hurt(a.caught(), 0.6);
                a.hurl(a.look().yRot((float) (a.random.nextDouble() * 6.28)).scale(a.n(0.9, 1.1, 1.3)).add(0, 0.7, 0));
                a.cry(ModSounds.THROW);
                a.finish();
            } else {
                a.shake();
                if (a.every(12)) {
                    a.chew(0.35);
                }
            }
        });

        move(BroodKind.TENDRIL, "come_down", Stance.REAR, 18, 14).range(0, 6).rest(6).when(mob -> !(mob instanceof Brood brood && brood.isBuried())).does(a -> {
            if (a.t == 0) {
                a.slam(a.ground(a.aim), 2.2, 1, 0.6);
            }
        });

        // a flower throws its seeds, and these are its teeth
        move(BroodKind.SUNFACE, "seeds", Stance.AIM, 24, 32).range(0, 24).rest(6).does(a -> {
            if (a.every(10) && a.t / 10 < a.n(2, 2, 3)) {
                a.face(a.prey(), 60);
                a.fan(ShotKind.TOOTH, 3, 16, 1.1, 0.3);
                a.cry(ModSounds.SPIT, 0.7F);
            }
        });

        // whoever steps on the heart is inside
        move(BroodKind.RIBTRAP, "shut", Stance.GULP, 6, 80).range(0, 0.3).rest(6).blind().does(a -> {
            if (a.t == 0) {
                a.cry(ModSounds.SNAP, 0.7F);
                if (Act.gap(a.mob, a.target()) > 0.5) {
                    a.finish();
                } else if (!a.hurt(a.target(), 0.5) || !a.seize(a.target())) {
                    a.finish();
                }
            } else if (a.caught() == null) {
                a.finish();
            } else if (a.every(18)) {
                a.chew(0.3);
            }
        });

        // first all the air goes in, and you with it
        move(BroodKind.LUNGBLOOM, "one_breath", Stance.PULSE, 16, 50).range(0, 9).rest(10).does(a -> {
            Vec3 from = a.mob.position().add(a.look().scale(2));
            if (a.t < 36) {
                a.face(a.prey(), 6);
                a.gather(BlightKind.FOG.dust, a.mouth(), 3.5, 2);
                for (LivingEntity prey : a.near(9)) {
                    if (a.sees(prey) && Act.gap(a.mob, prey) > 1) { // slower than a walk, so that nobody has to stay
                        prey.addDeltaMovement(Act.flat(a.mob.position().subtract(prey.position())).scale(0.035));
                        prey.syncVelocity = prey.needsSync = true;
                    }
                }
                if (a.t == 0) {
                    a.cry(ModSounds.INHALE, 1.5F, 0.5F);
                }
            } else if (a.t == 36) {
                a.pool(BlightKind.FOG, from, a.n(2.8, 3.2, 3.6), 7, 0);
                a.puff(BlightKind.FOG.dust, a.mouth(), 50, 0.6, 0.12);
                a.near(4).forEach(prey -> a.hurt(prey, 0.5));
                a.cry(ModSounds.BURST, 0.6F);
            }
        });
    }
}
