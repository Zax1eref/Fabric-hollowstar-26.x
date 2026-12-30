package net.anas.hollowstar.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;

/** What one player has found out about the parasites. It stays theirs when they die. */
public record Journal(Map<String, Entry> entries) {
    public static final Journal EMPTY = new Journal(Map.of());
    public static final Codec<Journal> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC).xmap(Journal::new, Journal::entries);
    public static final StreamCodec<ByteBuf, Journal> STREAM_CODEC = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, Entry.STREAM_CODEC)
            .map(Journal::new, journal -> new HashMap<>(journal.entries));

    /**
     * @param seen   one bit for every stage that was seen
     * @param known  its habits are known, and how to survive them
     * @param killed how many of them this player has killed
     */
    public record Entry(int seen, boolean known, int killed) {
        public static final Entry NONE = new Entry(0, false, 0);
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("seen").forGetter(Entry::seen),
                Codec.BOOL.fieldOf("known").forGetter(Entry::known),
                Codec.INT.fieldOf("killed").forGetter(Entry::killed)).apply(i, Entry::new));
        static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Entry::seen, ByteBufCodecs.BOOL, Entry::known, ByteBufCodecs.VAR_INT, Entry::killed, Entry::new);

        public boolean hasSeen(int stage) {
            return (this.seen & 1 << stage) != 0;
        }

        Entry with(int stage) {
            return new Entry(this.seen | 1 << stage, this.known, this.killed);
        }
    }

    public Entry of(String name) {
        return this.entries.getOrDefault(name, Entry.NONE);
    }

    Journal with(String name, Entry entry) {
        Map<String, Entry> changed = new HashMap<>(this.entries);
        changed.put(name, entry);
        return new Journal(Map.copyOf(changed));
    }
}
