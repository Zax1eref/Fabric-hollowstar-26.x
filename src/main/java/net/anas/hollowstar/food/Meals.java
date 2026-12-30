package net.anas.hollowstar.food;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What infected food does to whoever eats it. Every kind has a way of its own, and all of them bring something into the body. */
final class Meals {
    /** How far a scream out of a steak carries. */
    private static final double HEARD = 40;
    private static final double PULLS = 64;

    private enum Trick {
        NONE,
        /** It bites back. */
        BITE,
        /** It screams, whispers or listens, and they come. */
        CALL,
        /** Something in it was alive. */
        HATCH,
        /** It eats what you have eaten before. */
        STARVE,
        /** You bring it up again, and not only that. */
        VOMIT,
        /** Something stands behind you. */
        STARE,
        /** It goes where it wants to go, and takes you with it. */
        DRAG
    }

    private record Bad(Holder<MobEffect> effect, int seconds, int strength) {
    }

    private record Meal(float infection, Trick trick, List<Bad> effects) {
    }

    private static final Map<Item, Meal> MEALS = new HashMap<>();
    private static final Meal ANY = new Meal(8, Trick.VOMIT, List.of(new Bad(MobEffects.HUNGER, 20, 1)));

    static {
        // from the field
        meal(Items.APPLE, 8, Trick.BITE);
        meal(Items.CARROT, 8, Trick.STARE, bad(MobEffects.BLINDNESS, 12, 0));
        meal(Items.POTATO, 8, Trick.STARE, bad(MobEffects.DARKNESS, 15, 0));
        meal(Items.BAKED_POTATO, 9, Trick.VOMIT, bad(MobEffects.HUNGER, 30, 1));
        meal(Items.POISONOUS_POTATO, 14, Trick.CALL, bad(MobEffects.POISON, 14, 1));
        meal(Items.BEETROOT, 8, Trick.NONE, bad(MobEffects.WEAKNESS, 30, 0), bad(MobEffects.SLOWNESS, 15, 0));
        meal(Items.MELON_SLICE, 5, Trick.BITE);
        meal(Items.SWEET_BERRIES, 5, Trick.NONE, bad(MobEffects.WITHER, 6, 0));
        meal(Items.GLOW_BERRIES, 5, Trick.CALL, bad(MobEffects.GLOWING, 30, 0));
        meal(Items.CHORUS_FRUIT, 9, Trick.DRAG, bad(MobEffects.NAUSEA, 8, 0));
        meal(Items.DRIED_KELP, 4, Trick.NONE, bad(MobEffects.MINING_FATIGUE, 25, 1));
        // from the kitchen
        meal(Items.BREAD, 9, Trick.NONE, bad(MobEffects.SLOWNESS, 20, 1), bad(MobEffects.MINING_FATIGUE, 20, 0));
        meal(Items.COOKIE, 5, Trick.NONE, bad(MobEffects.WITHER, 5, 1));
        meal(Items.PUMPKIN_PIE, 9, Trick.STARVE, bad(MobEffects.HUNGER, 40, 1));
        meal(Items.BEETROOT_SOUP, 10, Trick.STARE, bad(MobEffects.GLOWING, 40, 0));
        meal(Items.MUSHROOM_STEW, 10, Trick.CALL);
        meal(Items.RABBIT_STEW, 12, Trick.VOMIT, bad(MobEffects.WEAKNESS, 40, 1));
        meal(Items.SUSPICIOUS_STEW, 12, Trick.STARE, bad(MobEffects.NAUSEA, 15, 0), bad(MobEffects.DARKNESS, 15, 0));
        meal(Items.CAKE, 7, Trick.STARVE, bad(MobEffects.HUNGER, 20, 1));
        meal(Items.MILK_BUCKET, 14, Trick.VOMIT, bad(MobEffects.WITHER, 8, 0));
        // meat
        meal(Items.BEEF, 14, Trick.CALL);
        meal(Items.COOKED_BEEF, 12, Trick.STARVE, bad(MobEffects.HUNGER, 40, 1));
        meal(Items.PORKCHOP, 14, Trick.CALL, bad(MobEffects.WEAKNESS, 20, 0));
        meal(Items.COOKED_PORKCHOP, 12, Trick.BITE, bad(MobEffects.SLOWNESS, 15, 1));
        meal(Items.CHICKEN, 14, Trick.HATCH);
        meal(Items.COOKED_CHICKEN, 12, Trick.NONE, bad(MobEffects.SLOWNESS, 6, 5));
        meal(Items.MUTTON, 14, Trick.STARE, bad(MobEffects.NAUSEA, 12, 0));
        meal(Items.COOKED_MUTTON, 12, Trick.STARE, bad(MobEffects.DARKNESS, 20, 0));
        meal(Items.RABBIT, 14, Trick.BITE);
        meal(Items.COOKED_RABBIT, 12, Trick.BITE, bad(MobEffects.WEAKNESS, 20, 0));
        meal(Items.ROTTEN_FLESH, 16, Trick.STARVE, bad(MobEffects.HUNGER, 60, 2));
        meal(Items.SPIDER_EYE, 16, Trick.STARE, bad(MobEffects.POISON, 10, 1), bad(MobEffects.BLINDNESS, 10, 0));
        // from the water
        meal(Items.COD, 12, Trick.BITE);
        meal(Items.COOKED_COD, 10, Trick.VOMIT);
        meal(Items.SALMON, 12, Trick.NONE, bad(MobEffects.SLOWNESS, 20, 1));
        meal(Items.COOKED_SALMON, 10, Trick.STARVE, bad(MobEffects.HUNGER, 30, 1));
        meal(Items.TROPICAL_FISH, 10, Trick.NONE, bad(MobEffects.WEAKNESS, 30, 1));
        meal(Items.PUFFERFISH, 18, Trick.VOMIT, bad(MobEffects.WITHER, 10, 1));
    }

    private Meals() {
    }

    private static Bad bad(Holder<MobEffect> effect, int seconds, int strength) {
        return new Bad(effect, seconds, strength);
    }

    private static void meal(Item food, float infection, Trick trick, Bad... effects) {
        MEALS.put(food, new Meal(infection, trick, List.of(effects)));
    }

    /** Somebody swallowed it. */
    static boolean eaten(ServerLevel level, Item food, LivingEntity eater) {
        Meal meal = MEALS.getOrDefault(food, ANY);
        if (Infection.isParasite(eater)) {
            return false; // it tastes like home
        }
        if (eater instanceof Mob mob) {
            if (Infection.canTake(mob)) {
                Infection.infect(mob);
            }
            return true;
        }
        for (Bad bad : meal.effects()) {
            eater.addEffect(new MobEffectInstance(bad.effect(), bad.seconds() * 20, bad.strength()));
        }
        if (eater instanceof ServerPlayer player) {
            PlayerInfection.swallow(player, meal.infection());
        }
        play(level, meal.trick(), eater);
        return true;
    }

    private static void play(ServerLevel level, Trick trick, LivingEntity eater) {
        switch (trick) {
            case BITE -> {
                sound(level, eater, ModSounds.TEETH, 1, 1.2F);
                eater.hurtServer(level, PlayerInfection.damage(eater), 4);
                Infection.burst(eater, 8);
            }
            case CALL -> {
                sound(level, eater, ModSounds.WAIL, 2, 1.2F);
                for (Mob hunter : level.getEntitiesOfClass(Mob.class, eater.getBoundingBox().inflate(HEARD, HEARD / 2, HEARD), mob -> Infection.isParasite(mob) && Infection.isPrey(mob, eater))) {
                    if (hunter.getTarget() == null) {
                        hunter.setTarget(eater);
                        hunter.getNavigation().moveTo(eater, 1.1);
                    }
                }
            }
            case HATCH -> {
                sound(level, eater, ModSounds.BURROW_IN, 1, 1);
                if (eater instanceof ServerPlayer player) {
                    PlayerInfection.swallow(player, 12);
                    player.sendOverlayMessage(Component.translatable("message.hollowstar.dug_in"));
                }
            }
            case STARVE -> {
                sound(level, eater, ModSounds.GULP, 1, 0.8F);
                if (eater instanceof ServerPlayer player) {
                    player.getFoodData().setFoodLevel(Math.max(2, player.getFoodData().getFoodLevel() - 9));
                    player.getFoodData().setSaturation(0);
                }
            }
            case VOMIT -> {
                sound(level, eater, ModSounds.VOMIT, 1, 1.2F);
                eater.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
                if (eater instanceof ServerPlayer player) {
                    player.getFoodData().setFoodLevel(Math.max(2, player.getFoodData().getFoodLevel() - 5));
                }
            }
            case STARE -> {
                if (eater instanceof ServerPlayer player) {
                    PlayerInfection.behind(player);
                }
            }
            case DRAG -> level.getEntitiesOfClass(Mob.class, eater.getBoundingBox().inflate(PULLS), mob -> mob.isAlive() && Infection.isParasite(mob)).stream().min(Comparator.comparingDouble(eater::distanceToSqr)).ifPresent(kin -> {
                for (int tries = 0; tries < 12 && !eater.randomTeleport(kin.getX() + eater.getRandom().nextInt(9) - 4, kin.getY() + eater.getRandom().nextInt(3), kin.getZ() + eater.getRandom().nextInt(9) - 4, false, state -> true); tries++) {
                    // somewhere near it there is a place to stand
                }
                sound(level, eater, ModSounds.VANISH, 1, 0.8F);
            });
            case NONE -> {
            }
        }
    }

    private static void sound(ServerLevel level, LivingEntity at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
