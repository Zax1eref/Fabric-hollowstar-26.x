package net.anas.hollowstar.outbreak;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.ModAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Parasites come for a village in waves. There is one siege at a time, always where a player is. */
public final class Siege {
    private static final int LOOK = 20;
    private static final int VILLAGE = 64;
    private static final int SEEN = 96;
    private static final int LEFT_ALONE = 144;
    private static final int FEWEST = 3;
    /** The time between the warning and the first wave, and between two waves. */
    private static final int WARNING = 300;
    private static final int BREATH = 160;
    /** The next wave does not wait for the last one forever. */
    private static final int LONGEST_WAVE = 2400;
    private static final int DEFENDED = -Outbreak.DAY / 2;
    private static final int LOST = Outbreak.DAY / 2;
    private static final int HERO = 48000;

    private static @Nullable Siege current;

    private final ServerLevel level;
    private final BlockPos center;
    private final Phase phase;
    private final int waves;
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("siege.hollowstar"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Mob> attackers = new ArrayList<>();
    private int wave;
    private int came;
    private int pause = WARNING;
    private int lasted;

    private Siege(ServerLevel level, BlockPos center, Phase phase) {
        this.level = level;
        this.center = center;
        this.phase = phase;
        this.waves = 3 + Math.min(2, Math.max(0, phase.number() - Phase.FALLEN_VILLAGES.number()) / 2);
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() == Level.OVERWORLD && level.getGameTime() % LOOK == 13) {
                look(level);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> current = null);
    }

    public static @Nullable Siege current() {
        return current;
    }

    public BlockPos center() {
        return this.center;
    }

    public int wave() {
        return this.wave;
    }

    public int waves() {
        return this.waves;
    }

    public List<Mob> attackers() {
        return this.attackers;
    }

    // ------------------------------------------------------------ when and where

    private static void look(ServerLevel level) {
        if (current != null) {
            if (current.goesOn()) {
                return;
            }
            current.bar.removeAllPlayers();
            current = null;
        }
        Phase phase = Outbreak.phase(level);
        if (!phase.reached(Phase.FALLEN_VILLAGES) || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
            return;
        }
        long left = level.globalAttachments().getAttachedOrElse(ModAttachments.NEXT_SIEGE, (long) Outbreak.DAY / 4) - LOOK;
        if (left <= 0) {
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && !player.isCreative() && begin(level, player.blockPosition(), phase)) {
                    left = pause(phase, level.getRandom());
                    break;
                }
            }
        }
        level.globalAttachments().setAttached(ModAttachments.NEXT_SIEGE, Math.max(0, left));
    }

    /** From two days down to one. */
    private static long pause(Phase phase, RandomSource random) {
        double days = Mth.clampedMap(phase.number(), Phase.FALLEN_VILLAGES.number(), Phase.LAST, 2.0, 1.0);
        return (long) (Outbreak.DAY * days * (0.75 + 0.5 * random.nextDouble()));
    }

    /** False if there is no village with people in it. */
    public static boolean begin(ServerLevel level, BlockPos near, Phase phase) {
        BlockPos center = village(level, near);
        if (current != null || center == null || people(level, center) < FEWEST || level.isRaided(center)) {
            return false;
        }
        current = new Siege(level, center, phase);
        current.tell(Component.translatable("message.hollowstar.siege.warning").withStyle(ChatFormatting.DARK_PURPLE));
        level.playSound(null, center, ModSounds.TOLL, SoundSource.HOSTILE, 5, 0.7F);
        return true;
    }

    /** The middle of everything that villagers use. */
    private static @Nullable BlockPos village(ServerLevel level, BlockPos near) {
        if (!level.isCloseToVillage(near, 2)) {
            return null;
        }
        List<PoiRecord> places = level.getPoiManager().getInRange(type -> type.is(PoiTypeTags.VILLAGE), near, VILLAGE, PoiManager.Occupancy.IS_OCCUPIED).toList();
        if (places.isEmpty()) {
            return null;
        }
        double x = places.stream().mapToInt(poi -> poi.getPos().getX()).average().orElseThrow();
        double z = places.stream().mapToInt(poi -> poi.getPos().getZ()).average().orElseThrow();
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
    }

    private static int people(ServerLevel level, BlockPos center) {
        return level.getEntitiesOfClass(AbstractVillager.class, new AABB(center).inflate(VILLAGE + 16), villager -> villager.isAlive() && !Infection.isParasite(villager) && !Infection.isTurning(villager)).size();
    }

    // ------------------------------------------------------------ the fight

    private boolean goesOn() {
        List<ServerPlayer> near = this.level.players().stream().filter(player -> player.blockPosition().closerThan(this.center, SEEN)).toList();
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
            if (!near.contains(player)) {
                this.bar.removePlayer(player);
            }
        }
        near.forEach(this.bar::addPlayer);
        if (this.level.getDifficulty() == Difficulty.PEACEFUL || this.level.players().stream().noneMatch(player -> player.blockPosition().closerThan(this.center, LEFT_ALONE))) {
            return false; // nobody is there to see how it ends
        }
        if (people(this.level, this.center) == 0) {
            this.tell(Component.translatable("message.hollowstar.siege.lost").withStyle(ChatFormatting.DARK_RED));
            this.level.playSound(null, this.center, ModSounds.TOLL, SoundSource.HOSTILE, 5, 0.5F);
            Outbreak.push(this.level, LOST);
            BlockPos nest = Hunts.place(this.level, this.center, 0, 24, pos -> Hives.isRoom(this.level, pos));
            if (nest != null) {
                Hives.found(this.level, nest, 2); // nobody lives there any more, but it is not empty
            }
            return false;
        }
        this.attackers.removeIf(mob -> !mob.isAlive());
        if (this.pause > 0) {
            this.pause -= LOOK;
            this.bar.setProgress(this.wave == 0 ? 1 - (float) Math.max(0, this.pause) / WARNING : 0);
            if (this.pause <= 0) {
                this.send();
            }
            return true;
        }
        this.lasted += LOOK;
        this.bar.setProgress(Mth.clamp((float) this.attackers.size() / Math.max(1, this.came), 0, 1));
        boolean beaten = this.attackers.isEmpty();
        if (beaten && this.wave >= this.waves) {
            this.won(near);
            return false;
        }
        if (beaten || this.wave < this.waves && this.lasted >= LONGEST_WAVE) {
            this.pause = BREATH;
        }
        return this.lasted < LONGEST_WAVE * 3;
    }

    private void send() {
        this.wave++;
        this.lasted = 0;
        int size = 5 + this.wave + (this.phase.number() - Phase.FALLEN_VILLAGES.number());
        BlockPos place = Hunts.place(this.level, this.center, 40, 60, pos -> this.level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false) == null);
        if (place == null) {
            this.pause = LOOK; // no room this time
            this.wave--;
            return;
        }
        List<Mob> pack = Hunts.gather(this.level, place, this.phase, size, March.at(this.center));
        this.attackers.addAll(pack);
        this.came = this.attackers.size();
        this.bar.setName(Component.translatable("siege.hollowstar.wave", this.wave, this.waves));
        this.level.playSound(null, place, ModSounds.PACK, SoundSource.HOSTILE, 3, 0.9F);
    }

    private void won(List<ServerPlayer> near) {
        this.tell(Component.translatable("message.hollowstar.siege.won").withStyle(ChatFormatting.GREEN));
        near.stream().filter(player -> !player.isSpectator()).forEach(player -> player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, HERO, 0, false, false, true)));
        Outbreak.push(this.level, DEFENDED);
    }

    private void tell(Component text) {
        for (ServerPlayer player : this.level.players()) {
            if (player.blockPosition().closerThan(this.center, LEFT_ALONE)) {
                player.sendSystemMessage(text);
            }
        }
    }
}
