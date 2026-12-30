package net.anas.hollowstar.moves;

import net.anas.hollowstar.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Mob;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** One special move: when it is used, how it announces itself and what happens. {@link MoveBook} has one for every mob. */
public final class Move {
    final String name;
    final Stance stance;
    /** Ticks of warning, ticks of action. */
    final int wind;
    final int act;
    double near = 0;
    double far = 14;
    /** Seconds between two uses on stage 2. Later stages rest less. */
    double rest = 9;
    /** Needs to see its prey. */
    boolean sees = true;
    Predicate<Mob> fit = mob -> true;
    ParticleOptions sparks = ModParticles.BLOOD;
    Consumer<Act> warning = a -> {
    };
    Consumer<Act> action = a -> {
    };

    Move(String name, Stance stance, int wind, int act) {
        this.name = name;
        this.stance = stance;
        this.wind = wind;
        this.act = act;
    }

    /** Distance in blocks between the two bodies. */
    Move range(double near, double far) {
        this.near = near;
        this.far = far;
        return this;
    }

    Move rest(double seconds) {
        this.rest = seconds;
        return this;
    }

    /** Works through walls. */
    Move blind() {
        this.sees = false;
        return this;
    }

    /** Another condition for using it. */
    Move when(Predicate<Mob> fit) {
        this.fit = fit;
        return this;
    }

    /** What rises from the body during the warning. */
    Move sparks(ParticleOptions particle) {
        this.sparks = particle;
        return this;
    }

    /** Called on every tick of the warning. */
    Move warn(Consumer<Act> warning) {
        this.warning = warning;
        return this;
    }

    /** Called on every tick of the action. */
    Move does(Consumer<Act> action) {
        this.action = action;
        return this;
    }

    public String name() {
        return this.name;
    }

    /** Shortest and longest distance at which it is used. */
    public double near() {
        return this.near;
    }

    public double far() {
        return this.far;
    }

    /** Ticks of warning. */
    public int warning() {
        return this.wind;
    }

    /** Longest time from the start of the warning to the end. */
    public int length() {
        return this.wind + this.act;
    }
}
