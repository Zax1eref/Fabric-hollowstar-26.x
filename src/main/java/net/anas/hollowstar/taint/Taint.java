package net.anas.hollowstar.taint;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.infection.ModAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Blocks that are taken. They stay what they are, with their shape and everything they do, but something grows in them.
 * The stage of a block goes from 1 (it has begun) to 3 (nothing healthy is left).
 */
public final class Taint {
    public static final int WHOLE = 3;
    /** Blocks that nothing can grow in. */
    public static final TagKey<Block> NEVER = TagKey.create(Registries.BLOCK, HollowStar.id("never_infected"));

    /** What players have not been told yet. */
    private static final Map<ServerLevel, Long2ObjectMap<Int2IntMap>> NEWS = new WeakHashMap<>();

    /** How far blocks were taken that broke in this tick. Their drops come when the block is already gone. */
    private static final Map<ServerLevel, Long2ByteMap> BROKEN = new WeakHashMap<>();

    private Taint() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().registerLarge(TaintPayload.Chunk.TYPE, TaintPayload.Chunk.CODEC, 1 << 20);
        PayloadTypeRegistry.clientboundPlay().registerLarge(TaintPayload.Change.TYPE, TaintPayload.Change.CODEC, 1 << 20);
        Creep.register();
        ServerTickEvents.END_LEVEL_TICK.register(Taint::tell);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            NEWS.clear();
            BROKEN.clear();
        });
    }

    /** Whether something can grow in this block at all. */
    public static boolean canTake(BlockState state) {
        return !state.isAir() && !state.is(NEVER) && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft");
    }

    /** How far this block is taken, 0 if it is healthy or not loaded. */
    public static int stage(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        TaintMap map = chunk == null ? null : chunk.getAttached(ModAttachments.TAINT);
        return map == null ? 0 : map.get(pos.getX(), pos.getY(), pos.getZ());
    }

    /** The taken block closest to a place that is as it should be, no further away than this. */
    public static @Nullable BlockPos closest(ServerLevel level, BlockPos from, int reach, int up, Predicate<BlockPos> suits) {
        // most land is healthy, and there is no block to look at then
        if (ChunkPos.rangeClosed(ChunkPos.containing(from.offset(-reach, 0, -reach)), ChunkPos.containing(from.offset(reach, 0, reach)))
                .map(at -> level.getChunkSource().getChunkNow(at.x(), at.z())).noneMatch(chunk -> chunk != null && chunk.hasAttached(ModAttachments.TAINT))) {
            return null;
        }
        for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(from, reach, up, reach)) {
            if (stage(level, pos) > 0 && suits.test(pos)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** The same for a block that may just have been broken. */
    public static int stageOfDrops(ServerLevel level, BlockPos pos) {
        Long2ByteMap broken = BROKEN.get(level);
        return Math.max(stage(level, pos), broken == null ? 0 : broken.get(pos.asLong()));
    }

    public static void set(ServerLevel level, BlockPos pos, int stage) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null && !level.isOutsideBuildHeight(pos)) {
            set(level, chunk, pos, stage);
        }
    }

    private static void set(ServerLevel level, LevelChunk chunk, BlockPos pos, int stage) {
        TaintMap map = chunk.getAttached(ModAttachments.TAINT);
        if (map == null) {
            if (stage == 0) {
                return;
            }
            map = new TaintMap();
            chunk.setAttached(ModAttachments.TAINT, map);
        }
        int old = map.set(pos.getX(), pos.getY(), pos.getZ(), stage);
        if (old == stage) {
            return;
        }
        if (old == 0) {
            Creep.wake(level, chunk, pos.getX(), pos.getY(), pos.getZ());
        }
        if (map.count() == 0) {
            chunk.removeAttached(ModAttachments.TAINT);
        }
        if (stage == WHOLE) {
            Rot.digest(level, pos, null);
        }
        chunk.markUnsaved();
        NEWS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>()).computeIfAbsent(chunk.getPos().pack(), c -> new Int2IntOpenHashMap())
                .put(TaintPayload.Change.pack(pos), stage);
    }

    /** A block became another one. What grew in it stays if there is still something to grow in: grass that turns to dirt does not get well. */
    public static void changed(LevelChunk chunk, BlockPos pos, BlockState old, BlockState now) {
        if (old.getBlock() == now.getBlock() || !(chunk.getLevel() instanceof ServerLevel level)) {
            return;
        }
        TaintMap map = chunk.getAttached(ModAttachments.TAINT);
        int before = map == null ? 0 : map.get(pos.getX(), pos.getY(), pos.getZ());
        if (before > 0) {
            BROKEN.computeIfAbsent(level, l -> new Long2ByteOpenHashMap()).put(pos.asLong(), (byte) before);
        } else if (!BROKEN.isEmpty() && BROKEN.get(level) instanceof Long2ByteMap broken) {
            broken.remove(pos.asLong()); // something healthy took the place
        }
        if (map == null) {
            return;
        }
        if (!canTake(now) || !canTake(old) || old.getBlock() instanceof LiquidBlock || now.getBlock() instanceof LiquidBlock || old.canBeReplaced()) {
            set(level, chunk, pos, 0);
        }
        Creep.wakeAround(level, chunk, map, pos);
        if (now.is(BlockTags.FIRE)) { // whatever it touches is clean
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                set(level, next, 0);
            }
        }
    }

    /** Fire that somebody aims at it. Returns whether there was something to burn. The block itself stays as it was before. */
    public static boolean burn(ServerLevel level, BlockPos pos, boolean loud) {
        if (stage(level, pos) == 0) {
            return false;
        }
        set(level, pos, 0);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 2, 0.35, 0.35, 0.35, 0.02);
        level.sendParticles(ModParticles.SHADE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0.02);
        if (loud) {
            level.playSound(null, pos, ModSounds.BURN, SoundSource.BLOCKS, 0.5F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        }
        return true;
    }

    /** A player gets to see a chunk. */
    public static void sent(ServerPlayer player, LevelChunk chunk) {
        TaintMap map = chunk.getAttached(ModAttachments.TAINT);
        if (map != null && ServerPlayNetworking.canSend(player, TaintPayload.Chunk.TYPE)) {
            ServerPlayNetworking.send(player, new TaintPayload.Chunk(chunk.getPos().x(), chunk.getPos().z(), map.sections()));
        }
    }

    private static void tell(ServerLevel level) {
        BROKEN.remove(level);
        Long2ObjectMap<Int2IntMap> news = NEWS.remove(level);
        if (news == null) {
            return;
        }
        news.forEach((packed, changes) -> {
            ChunkPos chunk = ChunkPos.unpack(packed);
            TaintPayload.Change change = null;
            for (ServerPlayer player : PlayerLookup.tracking(level, chunk)) {
                if (ServerPlayNetworking.canSend(player, TaintPayload.Change.TYPE)) {
                    change = change == null ? new TaintPayload.Change(chunk.x(), chunk.z(), changes) : change;
                    ServerPlayNetworking.send(player, change);
                }
            }
        });
    }
}
