package net.anas.hollowstar.taint;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.anas.hollowstar.HollowStar;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What players are told about taken blocks. */
public final class TaintPayload {
    private TaintPayload() {
    }

    /** Everything in a chunk that has just been sent. */
    public record Chunk(int x, int z, Int2ObjectMap<byte[]> sections) implements CustomPacketPayload {
        public static final Type<Chunk> TYPE = new Type<>(HollowStar.id("taint_chunk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Chunk> CODEC = StreamCodec.of(Chunk::write, Chunk::read);

        private static void write(RegistryFriendlyByteBuf buf, Chunk chunk) {
            buf.writeVarInt(chunk.x);
            buf.writeVarInt(chunk.z);
            buf.writeVarInt(chunk.sections.size());
            chunk.sections.forEach((y, bits) -> {
                buf.writeVarInt(y);
                buf.writeBytes(bits);
            });
        }

        private static Chunk read(RegistryFriendlyByteBuf buf) {
            int x = buf.readVarInt();
            int z = buf.readVarInt();
            int n = buf.readVarInt();
            Int2ObjectMap<byte[]> sections = new Int2ObjectOpenHashMap<>();
            for (int i = 0; i < n; i++) {
                int y = buf.readVarInt();
                byte[] bits = new byte[TaintMap.BYTES];
                buf.readBytes(bits);
                sections.put(y, bits);
            }
            return new Chunk(x, z, sections);
        }

        @Override
        public Type<Chunk> type() {
            return TYPE;
        }
    }

    /** Single blocks of a chunk that players already see. */
    public record Change(int x, int z, Int2IntMap blocks) implements CustomPacketPayload {
        private static final int LOWEST = 2048;
        public static final Type<Change> TYPE = new Type<>(HollowStar.id("taint_change"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Change> CODEC = StreamCodec.of(Change::write, Change::read);

        static int pack(BlockPos pos) {
            return pos.getY() + LOWEST << 8 | (pos.getX() & 15) << 4 | pos.getZ() & 15;
        }

        public static int blockX(int packed) {
            return packed >> 4 & 15;
        }

        public static int blockY(int packed) {
            return (packed >> 8) - LOWEST;
        }

        public static int blockZ(int packed) {
            return packed & 15;
        }

        private static void write(RegistryFriendlyByteBuf buf, Change change) {
            buf.writeVarInt(change.x);
            buf.writeVarInt(change.z);
            buf.writeVarInt(change.blocks.size());
            change.blocks.forEach((pos, stage) -> buf.writeVarInt(pos << 2 | stage));
        }

        private static Change read(RegistryFriendlyByteBuf buf) {
            int x = buf.readVarInt();
            int z = buf.readVarInt();
            int n = buf.readVarInt();
            Int2IntMap blocks = new Int2IntOpenHashMap();
            for (int i = 0; i < n; i++) {
                int one = buf.readVarInt();
                blocks.put(one >> 2, one & 3);
            }
            return new Change(x, z, blocks);
        }

        @Override
        public Type<Change> type() {
            return TYPE;
        }
    }
}
