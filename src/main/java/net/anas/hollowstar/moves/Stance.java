package net.anas.hollowstar.moves;

/** What the whole body does during a special move. The client moves the model, see {@link net.anas.hollowstar.client.Stances}. */
public enum Stance {
    /** Leans back and scrapes, then runs with its head down. */
    RAM,
    /** Rises on its hind legs and comes down hard. */
    REAR,
    /** Squats and stretches out for a leap. */
    LEAP,
    /** Winds up and turns round and round. */
    SPIN,
    /** Curls up and rolls. */
    ROLL,
    /** Swells and bursts. */
    SWELL,
    /** Takes a deep breath and leans into a scream. */
    ROAR,
    /** Leans back slowly and gives a kick with every shot. */
    AIM,
    /** Rises and falls on its prey head first. */
    DIVE,
    /** Sinks into the ground. Nothing is left to hit. */
    SINK(true),
    /** Falls apart into a cloud. */
    CLOUD(true),
    /** Turns away and lashes round to the other side. */
    LASH,
    /** Opens up and holds on to something. */
    GULP,
    /** Swells and shrinks in a slow beat. */
    PULSE,
    /** Missed or was hit too hard: it hangs there and can be hurt. */
    STUNNED;

    /** The body can neither be seen nor hit while the move lasts. */
    public final boolean gone;

    Stance() {
        this(false);
    }

    Stance(boolean gone) {
        this.gone = gone;
    }
}
