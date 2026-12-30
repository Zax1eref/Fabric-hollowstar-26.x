package net.anas.hollowstar.taint;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/** How far every block of one chunk is taken: two bits for each block, and nothing for sections that are healthy. */
public final class TaintMap {
    public static final int BYTES = 1024;
    public static final Codec<TaintMap> CODEC = Codec.unboundedMap(Codec.STRING, Codec.BYTE_BUFFER).xmap(TaintMap::new, TaintMap::save);

    private final Int2ObjectMap<byte[]> sections = new Int2ObjectOpenHashMap<>();
    private int count;

    public TaintMap() {
    }

    private TaintMap(Map<String, ByteBuffer> saved) {
        saved.forEach((y, buffer) -> {
            byte[] bits = new byte[BYTES];
            buffer.slice().get(bits, 0, Math.min(BYTES, buffer.remaining()));
            sections.put(Integer.parseInt(y), bits);
            for (byte four : bits) {
                for (int i = 0; i < 8; i += 2) {
                    count += (four >> i & 3) == 0 ? 0 : 1;
                }
            }
        });
    }

    private Map<String, ByteBuffer> save() {
        Map<String, ByteBuffer> out = new HashMap<>();
        sections.forEach((y, bits) -> out.put(Integer.toString(y), ByteBuffer.wrap(bits.clone())));
        return out;
    }

    public static int index(int x, int y, int z) {
        return (y & 15) << 8 | (z & 15) << 4 | x & 15;
    }

    public static int read(byte[] bits, int index) {
        return bits[index >> 2] >> ((index & 3) << 1) & 3;
    }

    public static void write(byte[] bits, int index, int stage) {
        int shift = (index & 3) << 1;
        bits[index >> 2] = (byte) (bits[index >> 2] & ~(3 << shift) | stage << shift);
    }

    public int get(int x, int y, int z) {
        byte[] bits = sections.get(y >> 4);
        return bits == null ? 0 : read(bits, index(x, y, z));
    }

    /** Returns what it was before. */
    int set(int x, int y, int z, int stage) {
        byte[] bits = sections.get(y >> 4);
        int index = index(x, y, z);
        int old = bits == null ? 0 : read(bits, index);
        if (old != stage) {
            if (bits == null) {
                sections.put(y >> 4, bits = new byte[BYTES]);
            }
            write(bits, index, stage);
            count += (stage > 0 ? 1 : 0) - (old > 0 ? 1 : 0);
        }
        return old;
    }

    /** How many blocks are taken. */
    public int count() {
        return count;
    }

    public Int2ObjectMap<byte[]> sections() {
        return sections;
    }
}
