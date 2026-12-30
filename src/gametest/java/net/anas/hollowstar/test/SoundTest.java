package net.anas.hollowstar.test;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.infection.Infection;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import static net.anas.hollowstar.test.InfectionTest.*;

/** Every sound of the mod is there, and nothing that has been taken still makes a sound of the game. */
public class SoundTest implements FabricClientGameTest {
    private static final int APART = 9;
    private static final Set<String> HARMLESS = Set.of("splash", "swim", "fall", "big_fall", "small_fall", "explode", "flap", "extinguish_fire", "break", "high_speed");

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.equals("sounds")) {
            return;
        }
        NormalView.apply(context);
        FAILURES.clear();
        context.runOnClient(client -> files(client.getSoundManager(), client.getResourceManager()));
        Map<Identifier, Vec3> heard = new ConcurrentHashMap<>();
        Map<String, Set<String>> wrong = new TreeMap<>();
        Map<String, Set<String>> own = new TreeMap<>();
        SoundEventListener ear = (sound, event, range) -> heard.put(sound.getIdentifier(), new Vec3(sound.getX(), sound.getY(), sound.getZ()));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule hollowstar:meteors false", "difficulty normal", "time set 18000")) {
                world.getServer().runCommand(command);
            }
            onLevel(world, level -> player(level).setGameMode(GameType.SPECTATOR));
            context.runOnClient(client -> client.getSoundManager().addListener(ear));
            List<EntityType<? extends Mob>> all = new ArrayList<>();
            onLevel(world, level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                    level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                }
                all.addAll(hosts(level));
                all.add(ModEntities.RISEN_PLAYER);
            });
            int noises = 0;
            for (int first = 0; first < all.size(); first += 9) {
                List<EntityType<? extends Mob>> some = all.subList(first, Math.min(all.size(), first + 9));
                List<Mob> mobs = new ArrayList<>();
                onLevel(world, level -> {
                    clear(level);
                    for (int i = 0; i < some.size(); i++) {
                        Mob mob = some.get(i).create(level, EntitySpawnReason.COMMAND);
                        mob.setPersistenceRequired();
                        place(mob, 0.5 + (i % 3 - 1) * APART, 0.5 + (i / 3 - 1) * APART, 0);
                        level.addFreshEntity(mob);
                        if (mob instanceof Parasite || mob.getType() == ModEntities.RISEN_PLAYER) {
                            Infection.setStage(mob, 2);
                        } else {
                            mob = Infection.turn(mob, 2);
                        }
                        mobs.add(mob);
                    }
                });
                world.getServer().runCommand("tp @p 0.5 " + (FLOOR + 6) + " 0.5 180 90");
                context.waitTicks(12);
                heard.clear();
                for (int act = 0; act < 4; act++) {
                    int now = act;
                    onLevel(world, level -> mobs.forEach(mob -> {
                        switch (now) {
                            case 0 -> mob.ambientSoundTime = 1000; // it speaks in this very tick
                            case 1 -> {
                                mob.setDeltaMovement(0.3, 0.2, 0);
                                if (mob instanceof Enderman enderman) { // it leaves a sound behind where it stood
                                    check(enderman.teleport(mob.getX(), mob.getY(), mob.getZ() + 1), "the enderman cannot vanish");
                                }
                            }
                            case 2 -> mob.hurtServer(level, mob instanceof EnderDragon ? level.damageSources().explosion(null, null) : level.damageSources().magic(), 1);
                            default -> {
                                // an enderman that was hit is somewhere else by now
                                int i = mobs.indexOf(mob);
                                place(mob, 0.5 + (i % 3 - 1) * APART, 0.5 + (i / 3 - 1) * APART, 0);
                                if (mob instanceof EnderDragon) {
                                    mob.setHealth(0); // it does not die like the others
                                } else {
                                    mob.kill(level);
                                }
                            }
                        }
                    }));
                    context.waitTicks(act == 0 ? 8 : 14); // whoever was hit just now dies in silence
                }
                context.waitTicks(10);
                noises += heard.size();
                for (Mob mob : mobs) {
                    ModSounds.Voice voice = ModSounds.voice(mob.getType());
                    for (SoundEvent mood : List.of(voice.idle(), voice.hurt(), voice.death())) {
                        check(heard.containsKey(mood.location()), mood.location().getPath() + " was not heard");
                    }
                }
                heard.forEach((id, at) -> {
                    String path = id.getPath();
                    Mob from = mobs.stream().min((a, b) -> Double.compare(a.position().distanceToSqr(at), b.position().distanceToSqr(at))).orElseThrow();
                    String name = BuiltInRegistries.ENTITY_TYPE.getKey(from.getType()).getPath();
                    if (id.getNamespace().equals(HollowStar.MOD_ID)) {
                        own.computeIfAbsent(name, n -> new TreeSet<>()).add(path);
                    } else if ((path.startsWith("entity.") || path.endsWith(".step")) && !HARMLESS.contains(path.substring(path.lastIndexOf('.') + 1))) {
                        wrong.computeIfAbsent(name, n -> new TreeSet<>()).add(path);
                    }
                });
            }
            System.out.println("[sounds] heard " + noises + " different sounds from " + all.size() + " mobs, " + own.size() + " of them with sounds of the mod");
            check(noises > 0, "the sound engine is off, so nothing could be heard");
            wrong.forEach((name, sounds) -> check(false, name + " still sounds like the game: " + sounds));
            onLevel(world, level -> {
                Set<ModSounds.Voice> voices = new HashSet<>();
                for (EntityType<? extends Mob> type : all) {
                    ModSounds.Voice voice = ModSounds.voice(type);
                    check(!voice.idle().location().getPath().startsWith("voice.any."), type + " has no voice of its own");
                    voices.add(voice);
                }
                System.out.println("[sounds] " + voices.size() + " different voices");
                clear(level);
            });
            context.runOnClient(client -> client.getSoundManager().removeListener(ear));
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    /** Every sound event of the mod has files, and the files exist. */
    private static void files(SoundManager sounds, net.minecraft.server.packs.resources.ResourceManager resources) {
        RandomSource random = RandomSource.create(1);
        Set<Identifier> files = new HashSet<>();
        int events = 0;
        for (Identifier id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!id.getNamespace().equals(HollowStar.MOD_ID)) {
                continue;
            }
            events++;
            WeighedSoundEvents event = sounds.getSoundEvent(id);
            if (event == null) {
                check(false, id + " is not in sounds.json");
                continue;
            }
            check(event.getSubtitle() != null && !event.getSubtitle().getString().startsWith("subtitles."), id + " has no subtitle");
            float reach = event.getSound(random).getAttenuationDistance(1);
            check(BuiltInRegistries.SOUND_EVENT.getValue(id).getRange(1) == reach, id + " carries " + reach + " blocks, but the server stops at " + BuiltInRegistries.SOUND_EVENT.getValue(id).getRange(1));
            for (int i = 0; i < 30; i++) {
                Sound sound = event.getSound(random);
                check(sound != SoundManager.EMPTY_SOUND && resources.getResource(sound.getPath()).isPresent(), id + " has no file " + sound.getPath());
                files.add(sound.getPath());
            }
        }
        System.out.println("[sounds] " + events + " sound events, " + files.size() + " files");
    }
}
