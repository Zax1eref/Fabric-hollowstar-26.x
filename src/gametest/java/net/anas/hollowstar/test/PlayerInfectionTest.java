package net.anas.hollowstar.test;

import net.anas.hollowstar.ModEffects;
import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.client.SickSight;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import static net.anas.hollowstar.test.InfectionTest.*;

/** Players that get infected, treat it, die of it and meet themselves again. */
public class PlayerInfectionTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("SHOWCASE");
        if (only != null && !only.startsWith("player")) {
            return;
        }
        NormalView.apply(context);
        FAILURES.clear();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule immediate_respawn true",
                    "gamerule hollowstar:meteors false", "difficulty normal", "time set 5000")) {
                world.getServer().runCommand(command);
            }
            if (runs(only, "player-rules") || runs(only, "player-death")) {
                world.getServer().runCommand("gamerule hollowstar:outbreak_speed 0");
                onLevel(world, level -> {
                    Outbreak.set(level.getServer(), Phase.FALLEN_VILLAGES); // where everything may grow
                    for (BlockPos pos : BlockPos.betweenClosed(-20, FLOOR, -20, 20, FLOOR, 20)) {
                        level.setBlock(pos, GROUND, Block.UPDATE_CLIENTS);
                    }
                });
            }
            if (runs(only, "player-rules")) {
                hits(world);
                larvae(world);
                growing(context, world);
                symptoms(context, world);
                medicine(context, world);
                scanner(context, world);
                commands(world);
            }
            if (runs(only, "player-death")) {
                dying(context, world);
                deaths(context, world);
                living(context, world);
            }
            if (runs(only, "player-looks")) {
                looks(context, world);
            }
        }
        if (!FAILURES.isEmpty()) {
            throw new AssertionError(FAILURES.size() + " problems:\n" + String.join("\n", FAILURES));
        }
    }

    private static boolean runs(String only, String part) {
        return only == null || only.equals("player") || only.equals(part);
    }

    // ------------------------------------------------------------ helpers

    /** A healthy player with nothing in the pockets, on the platform. */
    private static ServerPlayer fresh(ServerLevel level) {
        ServerPlayer player = player(level);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();
        PlayerInfection.set(player, 0);
        player.getInventory().clearContent();
        player.setHealth(20);
        player.getFoodData().setFoodLevel(20);
        player.teleportTo(level, 0.5, FLOOR + 1, 0.5, java.util.Set.of(), 180, 5, true);
        clear(level);
        return player;
    }

    private static float bite(ServerLevel level, ServerPlayer player, Mob attacker) {
        PlayerInfection.set(player, 0);
        hurt(level, player, level.damageSources().mobAttack(attacker), 1);
        return PlayerInfection.get(player);
    }

    /** Without the short time after a hit in which nothing else hurts. */
    private static void hurt(ServerLevel level, ServerPlayer player, DamageSource source, float damage) {
        ready(player);
        player.setHealth(20);
        player.hurtServer(level, source, damage);
    }

    private static void ready(ServerPlayer player) {
        player.setInvulnerableTime(0);
        player.damageCooldownTime = 0;
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.02F;
    }

    private static void wear(ServerPlayer player, Item head, boolean chitin) {
        player.setItemSlot(EquipmentSlot.HEAD, head == null ? ItemStack.EMPTY : new ItemStack(head));
        player.setItemSlot(EquipmentSlot.CHEST, chitin ? new ItemStack(ModItems.CHITIN_CHESTPLATE) : ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, chitin ? new ItemStack(ModItems.CHITIN_LEGGINGS) : ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, chitin ? new ItemStack(ModItems.CHITIN_BOOTS) : ItemStack.EMPTY);
    }

    // ------------------------------------------------------------ getting infected

    private static void hits(TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            Mob sheep = Infection.turn(spawn(level, EntityTypes.SHEEP, 6, 6, 0), 1);
            Mob goat = Infection.turn(spawn(level, EntityTypes.GOAT, 8, 6, 0), 3);
            Mob zombie = Infection.turn(spawn(level, EntityTypes.ZOMBIE, 10, 6, 0), 1);
            Mob healthy = spawn(level, EntityTypes.HUSK, 12, 6, 0);
            for (Mob mob : List.of(sheep, goat, zombie, healthy)) {
                mob.setNoAi(true);
            }
            check(near(bite(level, player, sheep), 4), "a hit by a stage 1 sheep infects " + bite(level, player, sheep));
            check(near(bite(level, player, goat), 7), "a hit by a stage 3 goat infects " + bite(level, player, goat));
            check(near(bite(level, player, zombie), 6), "a hit by an infected zombie infects " + bite(level, player, zombie));
            check(bite(level, player, healthy) == 0, "a healthy husk infects");
            wear(player, ModItems.INFECTION_MASK, false);
            check(near(bite(level, player, sheep), 2), "with a mask a hit infects " + bite(level, player, sheep));
            wear(player, ModItems.INFECTION_MASK, true);
            check(near(bite(level, player, sheep), 0.8F), "with mask and chitin a hit infects " + bite(level, player, sheep));
            wear(player, ModItems.CHITIN_HELMET, true);
            check(near(bite(level, player, sheep), 2.4F), "in chitin a hit infects " + bite(level, player, sheep));
            wear(player, null, false);
            player.addEffect(new MobEffectInstance(ModEffects.VACCINATED, 200));
            check(bite(level, player, sheep) == 0, "a vaccinated player is infected");
            player.removeAllEffects();
            player.setGameMode(GameType.CREATIVE);
            check(bite(level, player, sheep) == 0, "a creative player is infected");
            player.setGameMode(GameType.SURVIVAL);
        });
    }

    private static void larvae(TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            int in = 0;
            int protectedIn = 0;
            for (int i = 0; i < 600; i++) {
                if (i == 300) {
                    wear(player, ModItems.INFECTION_MASK, true);
                }
                Parasite larva = spawn(level, ModEntities.PARASITES.get(ParasiteKind.LARVA), 1, 0, 0);
                float infection = bite(level, player, larva);
                boolean gone = larva.isRemoved();
                check(gone ? near(infection, 20) : near(infection, i < 300 ? 3 : 0.6F), "a larva that is " + (gone ? "in" : "out") + " infects " + infection);
                if (gone) {
                    in += i < 300 ? 1 : 0;
                    protectedIn += i < 300 ? 0 : 1;
                }
                larva.discard();
            }
            System.out.println("[infection] of 300 larvae each, " + in + " dug into the player and " + protectedIn + " through mask and chitin");
            check(Math.abs(in - 105) < 32 && Math.abs(protectedIn - 21) < 17, "larvae dig in at the wrong rate");
        });
    }

    private static float change(ClientGameTestContext context, TestSingleplayerContext world, float start) {
        float[] value = new float[1];
        onLevel(world, level -> PlayerInfection.set(player(level), start));
        context.waitTicks(100);
        onLevel(world, level -> value[0] = (PlayerInfection.get(player(level)) - start) / 5);
        return value[0];
    }

    private static void growing(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, InfectionTestFresh::run);
        float small = change(context, world, 5);
        float normal = change(context, world, 40);
        onLevel(world, level -> player(level).addEffect(new MobEffectInstance(ModEffects.SUPPRESSED, 2000)));
        float slow = change(context, world, 40);
        onLevel(world, level -> player(level).removeAllEffects());
        world.getServer().runCommand("difficulty hard");
        float hard = change(context, world, 40);
        world.getServer().runCommand("difficulty peaceful");
        float peaceful = change(context, world, 40);
        world.getServer().runCommand("difficulty normal");
        System.out.printf("[infection] percent for every second: small %.3f, normal %.3f, suppressed %.3f, hard %.3f, peaceful %.3f%n", small, normal, slow, hard, peaceful);
        check(Math.abs(small + 0.15) < 0.04 && Math.abs(normal - 0.1) < 0.03 && Math.abs(slow - 0.02) < 0.01 && Math.abs(hard - 0.13) < 0.035 && Math.abs(peaceful + 0.15) < 0.04,
                "the infection grows at the wrong speed: " + List.of(small, normal, slow, hard, peaceful));
        float synced = context.computeOnClient(mc -> PlayerInfection.get(mc.player));
        float[] real = new float[1];
        onLevel(world, level -> real[0] = PlayerInfection.get(player(level)));
        check(Math.abs(synced - real[0]) < 0.3F, "the client shows " + synced + " instead of " + real[0]);
    }

    private static final class InfectionTestFresh {
        static void run(ServerLevel level) {
            fresh(level);
        }
    }

    private static void symptoms(ClientGameTestContext context, TestSingleplayerContext world) {
        record Step(float infection, boolean suppressed, boolean weak, boolean slow, boolean hurts) {
        }
        for (Step step : List.of(new Step(30, false, false, false, false), new Step(55, false, true, false, false), new Step(55, true, false, false, false),
                new Step(80, false, true, true, false), new Step(92, false, true, true, true), new Step(92, true, true, true, false))) {
            onLevel(world, level -> {
                ServerPlayer player = fresh(level);
                if (step.suppressed) {
                    player.addEffect(new MobEffectInstance(ModEffects.SUPPRESSED, 2000));
                }
                player.getFoodData().setFoodLevel(10); // does not heal
                PlayerInfection.set(player, step.infection);
            });
            context.waitTicks(100);
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                check(player.hasEffect(MobEffects.WEAKNESS) == step.weak && player.hasEffect(MobEffects.SLOWNESS) == step.slow && player.getHealth() < 20 == step.hurts,
                        step + " gives " + player.getActiveEffects() + " and " + player.getHealth() + " health");
                PlayerInfection.cure(player);
                check(!player.hasEffect(MobEffects.WEAKNESS) && !player.hasEffect(MobEffects.SLOWNESS), "a cure leaves " + player.getActiveEffects());
            });
        }
    }

    // ------------------------------------------------------------ treatment

    /** Uses the item in the hand by holding down the real key. */
    private static void use(ClientGameTestContext context, TestSingleplayerContext world, Item item) {
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
            player.setXRot(-80);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, -80);
        });
        context.waitTicks(5);
        context.getInput().holdKeyFor(options -> options.keyUse, 34);
        context.waitTicks(6);
    }

    private static void medicine(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> PlayerInfection.set(fresh(level), 60));
        use(context, world, ModItems.SUPPRESSANT);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(player.hasEffect(ModEffects.SUPPRESSED) && player.getMainHandItem().getCount() == 1 && PlayerInfection.get(player) > 55, "suppressant: " + player.getActiveEffects() + ", " + player.getMainHandItem());
        });
        use(context, world, ModItems.CURATIVE_SERUM);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(PlayerInfection.get(player) == 0 && player.getMainHandItem().getCount() == 1 && player.getInventory().contains(new ItemStack(ModItems.EMPTY_SYRINGE)),
                    "serum: " + PlayerInfection.get(player) + ", " + player.getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty()).toList());
        });
        use(context, world, ModItems.VACCINE);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(player.hasEffect(ModEffects.VACCINATED) && player.getMainHandItem().getCount() == 1, "vaccine: " + player.getActiveEffects() + ", " + player.getMainHandItem());
            player.getInventory().clearContent();
        });
    }

    private static String overlay(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            try {
                var field = mc.gui.hud.getClass().getDeclaredField("overlayMessageString");
                field.setAccessible(true);
                return field.get(mc.gui.hud) instanceof net.minecraft.network.chat.Component text ? text.getString() : "";
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static void scanner(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            for (int i = 0; i < 3; i++) {
                Infection.turn(spawn(level, EntityTypes.SHEEP, 12 + i, 12, 0), 1).setNoAi(true);
            }
            PlayerInfection.set(player, 40);
        });
        use(context, world, ModItems.INFECTION_SCANNER);
        String self = overlay(context);
        check(self.contains("41%") && self.contains("10 min") && self.contains("32 blocks: 3"), "scanner on oneself says: " + self);
        record Target(Function<ServerLevel, Mob> make, String says) {
        }
        for (Target target : List.of(new Target(level -> spawn(level, EntityTypes.PIG, 0, -1.8, 0), "No infection found"),
                new Target(level -> {
                    Mob pig = spawn(level, EntityTypes.PIG, 0, -1.8, 0);
                    Infection.infect(pig);
                    return pig;
                }, "turns in"), new Target(level -> Infection.turn(spawn(level, EntityTypes.SHEEP, 0, -1.8, 0), 2), "stage 2"))) {
            onLevel(world, level -> {
                ServerPlayer player = fresh(level);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INFECTION_SCANNER));
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, 35);
                target.make.apply(level).setNoAi(true);
            });
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(4);
            check(overlay(context).contains(target.says), "scanner says '" + overlay(context) + "' instead of '" + target.says + "'");
        }
    }

    // ------------------------------------------------------------ dying of it

    private static Map<String, Integer> pack(ServerPlayer player, ServerLevel level) {
        ItemStack sword = new ItemStack(ModItems.MUTATED_BONE_SWORD);
        sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
        player.getInventory().setItem(3, sword);
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, new ItemStack(Items.TORCH, 40));
        player.getInventory().setItem(8, new ItemStack(Items.COOKED_BEEF, 12));
        player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 64));
        player.getInventory().setItem(21, new ItemStack(Items.DIAMOND, 7));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CHITIN_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        Map<String, Integer> things = new TreeMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            tally(things, player.getInventory().getItem(i));
        }
        ItemStack cursed = new ItemStack(Items.GOLDEN_SWORD);
        cursed.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        player.getInventory().setItem(30, cursed);
        return things;
    }

    private static void tally(Map<String, Integer> things, ItemStack item) {
        if (!item.isEmpty()) {
            things.merge(item.getItem() + (item.isEnchanted() ? "*" : ""), item.getCount(), Integer::sum);
        }
    }

    private static Map<String, Integer> lying(ServerLevel level) {
        Map<String, Integer> things = new TreeMap<>();
        all(level, ItemEntity.class).forEach(e -> tally(things, e.getItem()));
        return things;
    }

    private static Map<String, Integer> carried(RisenPlayer body) {
        Map<String, Integer> things = new TreeMap<>();
        body.belongings().forEach(item -> tally(things, item));
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            tally(things, body.getItemBySlot(slot));
        }
        return things;
    }

    private static void dying(ClientGameTestContext context, TestSingleplayerContext world) {
        Map<String, Integer> things = new TreeMap<>();
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            things.putAll(pack(player, level));
            PlayerInfection.set(player, 99.95F);
        });
        check(until(context, world, 60, level -> count(level, RisenPlayer.class) == 1), "nobody rose after 100 percent");
        onLevel(world, level -> {
            check(lying(level).isEmpty(), "things were dropped: " + lying(level));
            RisenPlayer body = first(level, RisenPlayer.class);
            check(carried(body).equals(things), "the body carries " + carried(body) + " instead of " + things);
            check(body.getMainHandItem().is(ModItems.MUTATED_BONE_SWORD) && body.getOffhandItem().is(Items.SHIELD) && body.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE),
                    "the body holds " + body.getMainHandItem() + " and " + body.getOffhandItem());
            check(Infection.stage(body) == 1 && body.isRising() && body.profile().name().isPresent(), "the body is not a parasite that gets up: " + body);
            body.hurtServer(level, level.damageSources().generic(), 5);
            check(body.getHealth() == body.getMaxHealth(), "the body can be hurt before it stands");
        });
        context.waitFor(mc -> mc.player != null && mc.player.isAlive());
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            check(PlayerInfection.get(player) == 0 && player.getInventory().isEmpty(), "the new life starts with " + PlayerInfection.get(player) + " percent");
            player.setGameMode(GameType.SPECTATOR); // or the body comes for the player, who wakes up beside it
        });
        context.waitTicks(100);
        onLevel(world, level -> {
            RisenPlayer body = first(level, RisenPlayer.class);
            check(!body.isRising(), "the body does not get up");

            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            body.saveWithoutId(output);
            body.discard();
            RisenPlayer loaded = ModEntities.RISEN_PLAYER.create(level, EntitySpawnReason.LOAD);
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
            level.addFreshEntity(loaded);
            check(carried(loaded).equals(things) && loaded.profile().equals(body.profile()) && Infection.stage(loaded) == 1 && loaded.isPersistenceRequired(), "a saved body comes back with " + carried(loaded));
            Infection.spin(loaded);
        });
        check(until(context, world, Infection.COCOON_TICKS + 40, level -> Infection.stage(first(level, RisenPlayer.class)) == 2), "the body does not evolve");
        world.getServer().runCommand("gamerule mob_drops false");
        onLevel(world, level -> {
            RisenPlayer body = first(level, RisenPlayer.class);
            check(carried(body).equals(things), "a body that evolved carries " + carried(body));
            body.hurtServer(level, level.damageSources().generic(), 10000);
            check(lying(level).equals(things), "a killed body drops " + lying(level) + " instead of " + things);
        });
        world.getServer().runCommand("gamerule mob_drops true");
    }

    /** Who gets up and who does not. */
    private static void deaths(ClientGameTestContext context, TestSingleplayerContext world) {
        record Death(String how, float infection, boolean keep, Function<ServerLevel, DamageSource> source, boolean rises, boolean drops) {
        }
        for (Death death : List.of(
                new Death("infection, keeping the inventory", 95, true, level -> PlayerInfection.damage(player(level)), true, false),
                new Death("fall at 80 percent", 80, false, level -> level.damageSources().fall(), false, true),
                new Death("infected sheep at 60 percent", 60, false, level -> level.damageSources().mobAttack(first(level, Mob.class)), true, false),
                new Death("infected sheep at 30 percent", 30, false, level -> level.damageSources().mobAttack(first(level, Mob.class)), false, true),
                new Death("/kill at 99 percent", 99, false, level -> level.damageSources().genericKill(), false, true))) {
            world.getServer().runCommand("gamerule keep_inventory " + death.keep);
            onLevel(world, level -> {
                ServerPlayer player = fresh(level);
                Infection.turn(spawn(level, EntityTypes.SHEEP, 5, 5, 0), 1).setNoAi(true);
                pack(player, level);
                PlayerInfection.set(player, death.infection);
                ready(player);
                player.hurtServer(level, death.source.apply(level), 10000);
                check(!player.isAlive(), death.how + " does not kill");
                List<RisenPlayer> bodies = all(level, RisenPlayer.class);
                check(bodies.isEmpty() != death.rises, death.how + ": " + bodies.size() + " bodies");
                check(lying(level).isEmpty() != death.drops, death.how + " drops " + lying(level));
                check(!death.keep || carried(bodies.getFirst()).isEmpty() && !player.getInventory().isEmpty(), death.how + " copies items");
            });
            context.waitTicks(10);
            context.waitFor(mc -> mc.player != null && mc.player.isAlive());
            context.waitTicks(10);
        }
        world.getServer().runCommand("gamerule keep_inventory false");
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            PlayerInfection.set(player, 99);
            ready(player);
            PlayerInfection.succumb(player);
            check(player.isAlive() && PlayerInfection.get(player) == PlayerInfection.RISES && count(level, RisenPlayer.class) == 0, "a totem leaves " + PlayerInfection.get(player) + " percent");
        });
    }

    /** The body hunts with the weapon in its hand. */
    private static void living(ClientGameTestContext context, TestSingleplayerContext world) {
        onLevel(world, level -> {
            ServerPlayer player = fresh(level);
            pack(player, level);
            ready(player);
            PlayerInfection.set(player, 99);
            PlayerInfection.succumb(player);
        });
        context.waitTicks(10);
        context.waitFor(mc -> mc.player != null && mc.player.isAlive());
        float[] health = new float[1];
        onLevel(world, level -> {
            player(level).setGameMode(GameType.SPECTATOR);
            Mob cow = spawn(level, EntityTypes.IRON_GOLEM, 7, 0, 90);
            cow.setNoAi(true);
            health[0] = cow.getHealth();
        });
        check(until(context, world, 400, level -> all(level, net.minecraft.world.entity.animal.golem.IronGolem.class).stream().anyMatch(g -> g.getHealth() < health[0])), "the body does not hunt");
        onLevel(world, level -> {
            float lost = health[0] - first(level, net.minecraft.world.entity.animal.golem.IronGolem.class).getHealth();
            System.out.println("[infection] a body with a mutated bone sword hits for " + lost);
            RisenPlayer body = first(level, RisenPlayer.class);
            check(lost > 8, "the body hits for only " + lost + ": " + body + ", target " + body.getTarget() + ", rising " + body.isRising() + ", on ground " + body.onGround() + ", prey "
                    + Infection.isPrey(body, first(level, net.minecraft.world.entity.animal.golem.IronGolem.class)) + ", goals "
                    + body.getGoalSelector().getAvailableGoals().stream().map(g -> g.getGoal().getClass().getSimpleName() + (g.isRunning() ? "!" : "")).toList());
        });
    }

    private static void commands(TestSingleplayerContext world) {
        onLevel(world, PlayerInfectionTest::fresh);
        for (Map.Entry<String, Float> step : Map.of("infect @p 70", 70F).entrySet()) {
            world.getServer().runCommand("hollowstar " + step.getKey());
            onLevel(world, level -> check(Math.abs(PlayerInfection.get(player(level)) - step.getValue()) < 0.5F, "/hollowstar " + step.getKey() + " gives " + PlayerInfection.get(player(level))));
        }
        world.getServer().runCommand("hollowstar cure @p");
        onLevel(world, level -> check(PlayerInfection.get(player(level)) == 0, "/hollowstar cure does nothing for players"));
    }

    // ------------------------------------------------------------ pictures

    private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(mc -> mc.options.renderDistance().set(8));
        BlockPos[] place = new BlockPos[1];
        onLevel(world, level -> {
            clear(level);
            player(level).setGameMode(GameType.CREATIVE);
            place[0] = meadow(level);
        });
        Vec3 stand = Vec3.atBottomCenterOf(place[0]);
        onLevel(world, level -> {
            ServerPlayer player = player(level);
            player.setGameMode(GameType.SURVIVAL);
            player.teleportTo(level, stand.x, stand.y, stand.z, java.util.Set.of(), 180, 6, true);
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(ModItems.MUTATED_BONE_SWORD));
            player.getInventory().setItem(1, new ItemStack(ModItems.SUPPRESSANT, 3));
            player.getInventory().setItem(2, new ItemStack(ModItems.CURATIVE_SERUM));
            player.getInventory().setItem(3, new ItemStack(ModItems.VACCINE));
            player.getInventory().setItem(4, new ItemStack(ModItems.INFECTION_SCANNER));
            player.getInventory().setSelectedSlot(8);
            for (int i = 0; i < 3; i++) {
                Mob mob = Infection.turn(spawn(level, List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.ZOMBIE).get(i), 0, 0, 0), 2 + i % 2);
                double x = stand.x - 4 + i * 4;
                double z = stand.z - 8 - i % 2 * 3;
                mob.setNoAi(true);
                mob.snapTo(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)), z, 0, 0);
            }
        });
        context.waitTicks(100);
        for (int infection : new int[]{15, 45, 70, 96}) {
            onLevel(world, level -> {
                ServerPlayer player = player(level);
                player.setHealth(infection > 90 ? 7 : 20);
                PlayerInfection.set(player, infection);
            });
            context.waitTicks(30);
            float wanted = infection < 25 ? 0 : infection < 50 ? 3 : infection < 75 ? 6 : 10;
            for (int i = 0; i < 300; i++) {
                String blur = context.computeOnClient(mc -> String.valueOf(SickSight.blur(0)));
                if (wanted == 0 || !blur.equals("null") && Integer.parseInt(blur.substring(blur.lastIndexOf('_') + 1)) >= wanted) {
                    break;
                }
                context.waitTick();
            }
            String used = context.computeOnClient(mc -> mc.gameRenderer.getAppliedPostEffects().toString());
            System.out.println("[infection] at " + infection + " percent the post effects are " + used);
            check(infection < 25 != used.contains("sick_sight"), "wrong post effects at " + infection + " percent: " + used);
            onLevel(world, level -> player(level).setHealth(infection > 90 ? 7 : 20));
            shot(context, "player_1_sight_" + infection);
        }
        // from outside
        for (int infection : new int[]{45, 85}) {
            onLevel(world, level -> {
                player(level).setHealth(20);
                PlayerInfection.set(player(level), infection);
                player(level).addEffect(new MobEffectInstance(ModEffects.SUPPRESSED, 2000, 0, false, false, true));
            });
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(30);
            shot(context, "player_2_body_" + infection);
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        }
        onLevel(world, level -> {
            player(level).removeAllEffects();
            PlayerInfection.set(player(level), 45);
            player(level).getInventory().setSelectedSlot(4);
        });
        context.waitTicks(10);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(3);
        shot(context, "player_3_scanner");

        // the body gets up in front of its former owner
        onLevel(world, level -> {
            clear(level);
            ServerPlayer player = player(level);
            pack(player, level);
            player.teleportTo(level, stand.x, stand.y, stand.z - 4, java.util.Set.of(), 0, 0, true);
            ready(player);
        });
        context.waitTicks(5);
        onLevel(world, level -> PlayerInfection.succumb(player(level)));
        context.waitTicks(4);
        context.waitFor(mc -> mc.player != null && mc.player.isAlive());
        onLevel(world, level -> {
            player(level).setGameMode(GameType.SPECTATOR);
            player(level).teleportTo(level, stand.x, stand.y + 0.2, stand.z, java.util.Set.of(), 180, 12, true);
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        for (int ticks : new int[]{60, 28, 14}) {
            check(until1(context, world, level -> first(level, RisenPlayer.class).ticksToStand(0) <= ticks), "the body does not get up");
            shot(context, "player_4_rising_" + ticks);
        }
        context.waitTicks(30);
        onLevel(world, level -> {
            first(level, RisenPlayer.class).setNoAi(true);
            first(level, RisenPlayer.class).snapTo(stand.x, first(level, RisenPlayer.class).getY(), stand.z - 4, 0, 0);
        });
        context.waitTicks(6);
        shot(context, "player_5_risen");
        onLevel(world, level -> {
            RisenPlayer body = first(level, RisenPlayer.class);
            body.setAggressive(true);
        });
        context.waitTicks(20);
        shot(context, "player_6_hunting");
        onLevel(world, level -> {
            RisenPlayer body = first(level, RisenPlayer.class);
            Infection.setStage(body, 4);
            body.snapTo(stand.x, body.getY(), stand.z - 9, 0, 0); // it is too tall to see all of it from nearby
        });
        context.waitTicks(20);
        shot(context, "player_7_stage4");
        context.getInput().pressKey(options -> options.keyToggleGui);
    }

    private static boolean until1(ClientGameTestContext context, TestSingleplayerContext world, Function<ServerLevel, Boolean> done) {
        for (int i = 0; i < 120; i++) {
            boolean[] ok = new boolean[1];
            onLevel(world, level -> ok[0] = done.apply(level));
            if (ok[0]) {
                return true;
            }
            context.waitTick();
        }
        return false;
    }

    /** Dry, flat and open ground near the player. */
    private static BlockPos meadow(ServerLevel level) {
        BlockPos from = player(level).blockPosition();
        for (int r = 0; r < 300; r += 6) {
            for (int a = 0; a < Math.max(1, r / 4); a++) {
                double angle = a * Math.PI * 2 / Math.max(1, r / 4);
                int x = from.getX() + (int) (Math.cos(angle) * r);
                int z = from.getZ() + (int) (Math.sin(angle) * r);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                boolean good = true;
                for (int dx = -5; dx <= 5 && good; dx += 2) {
                    for (int dz = -14; dz <= 4 && good; dz += 2) {
                        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x + dx, 0, z + dz));
                        good = Math.abs(top.getY() - y) <= 1 && level.getFluidState(top.below()).isEmpty() && level.getBlockState(top.below()).isSolidRender();
                    }
                }
                if (good) {
                    return new BlockPos(x, y, z);
                }
            }
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, from);
    }
}
