package net.anas.hollowstar.moves;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * What everybody can see of a special move.
 *
 * @param start  the game time at which it began
 * @param wind   ticks of warning before it happens
 * @param act    ticks that it lasts after that
 * @param victim id of the entity it has caught, or -1
 * @param held   the victim is stuck in its jaws or arms, not only on a line
 */
public record Performance(long start, int wind, int act, Stance stance, int victim, Tether tether, boolean held) {
    public static final StreamCodec<FriendlyByteBuf, Performance> CODEC = StreamCodec.of((buffer, p) -> {
        buffer.writeVarLong(p.start);
        buffer.writeVarInt(p.wind);
        buffer.writeVarInt(p.act);
        buffer.writeEnum(p.stance);
        buffer.writeVarInt(p.victim + 1);
        buffer.writeEnum(p.tether);
        buffer.writeBoolean(p.held);
    }, buffer -> new Performance(buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(), buffer.readEnum(Stance.class),
            buffer.readVarInt() - 1, buffer.readEnum(Tether.class), buffer.readBoolean()));

    /** From 0 to 1 while it winds up, then 1. */
    public float windUp(float now) {
        return this.wind == 0 ? 1 : Math.clamp((now - this.start) / this.wind, 0, 1);
    }

    /** Ticks since it began in earnest. Below 0 while it winds up. */
    public float acting(float now) {
        return now - this.start - this.wind;
    }

    /** The body is out of reach right now. */
    public boolean isGone(long now) {
        float acting = this.acting(now);
        return this.stance.gone && acting >= 0 && acting <= this.act;
    }

    Performance with(int victim, Tether tether, boolean held) {
        return new Performance(this.start, this.wind, this.act, this.stance, victim, tether, held);
    }
}
