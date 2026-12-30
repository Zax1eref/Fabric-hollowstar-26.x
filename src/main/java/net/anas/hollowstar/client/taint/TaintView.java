package net.anas.hollowstar.client.taint;

import net.anas.hollowstar.taint.TaintMap;
import net.anas.hollowstar.taint.TaintPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Which blocks around the player are taken. The threads that build the picture of the world read it. */
public final class TaintView {
    private static final Map<Long, byte[]> SECTIONS = new ConcurrentHashMap<>();

    private TaintView() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(TaintPayload.Chunk.TYPE, (chunk, context) -> {
            ClientLevel level = context.client().level;
            forget(chunk.x(), chunk.z());
            chunk.sections().forEach((y, bits) -> {
                SECTIONS.put(SectionPos.asLong(chunk.x(), y, chunk.z()), bits);
                redraw(level, chunk.x(), y, chunk.z());
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(TaintPayload.Change.TYPE, (change, context) -> {
            Set<Integer> sections = new HashSet<>();
            change.blocks().forEach((packed, stage) -> {
                int y = TaintPayload.Change.blockY(packed);
                byte[] bits = SECTIONS.computeIfAbsent(SectionPos.asLong(change.x(), y >> 4, change.z()), key -> new byte[TaintMap.BYTES]);
                TaintMap.write(bits, TaintMap.index(TaintPayload.Change.blockX(packed), y, TaintPayload.Change.blockZ(packed)), stage);
                sections.add(y >> 4);
                sections.add(y + 1 >> 4); // tall plants are drawn by their lower half
                sections.add(y - 1 >> 4);
            });
            sections.forEach(y -> redraw(context.client().level, change.x(), y, change.z()));
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> forget(chunk.getPos().x(), chunk.getPos().z()));
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> SECTIONS.clear());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> SECTIONS.clear());
    }

    private static void redraw(ClientLevel level, int x, int y, int z) {
        if (level != null) {
            level.setSectionRangeDirty(x, y, z, x, y, z);
        }
    }

    private static void forget(int x, int z) {
        SECTIONS.keySet().removeIf(key -> SectionPos.x(key) == x && SectionPos.z(key) == z);
    }

    /** How far this block is taken, from 0 to 3. */
    public static int stage(BlockPos pos) {
        if (SECTIONS.isEmpty()) {
            return 0;
        }
        byte[] bits = SECTIONS.get(SectionPos.asLong(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4));
        return bits == null ? 0 : TaintMap.read(bits, TaintMap.index(pos.getX(), pos.getY(), pos.getZ()));
    }
}
