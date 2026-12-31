package net.anas.hollowstar.food;

import com.mojang.serialization.MapCodec;
import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModComponents;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.taint.Taint;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Food that something grows in. It keeps its name and still fills the stomach, but it looks at whoever wants to eat it, and it does not
 * agree with anybody. It comes from infected plants, from chests that are taken and from the ground it was left on. Only fire cleans it:
 * what comes out of a furnace is healthy. Blocks that are broken where something grows in them are the same, and infect the place they are put.
 */
public final class Rot {
    /** What it can grow in. The pictures and the words for every kind are made by tools/item_models/food.py. */
    public static final TagKey<Item> CAN_ROT = TagKey.create(Registries.ITEM, HollowStar.id("can_rot"));
    /** How long food may lie on ground where nothing healthy is left. */
    private static final int GROUND_TICKS = 10 * 20;
    private static final int LOOK_EVERY = 20;

    /** What {@link Meals} does, as a part of the item itself. */
    public record Eaten() implements ConsumeEffect {
        private static final Eaten INSTANCE = new Eaten();
        static final Type<Eaten> TYPE = new Type<>(MapCodec.unit(INSTANCE), StreamCodec.<RegistryFriendlyByteBuf, Eaten>unit(INSTANCE));

        @Override
        public Type<Eaten> getType() {
            return TYPE;
        }

        @Override
        public boolean apply(Level level, ItemStack food, LivingEntity eater) {
            return level instanceof ServerLevel server && Meals.eaten(server, food.getItem(), eater);
        }
    }

    private Rot() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, HollowStar.id("eaten"), Eaten.TYPE);
    }

    public static boolean is(ItemStack stack) {
        return stack.has(ModComponents.ROTTEN);
    }

    /** Something gets into this food, if it is food. Returns whether it did. */
    public static boolean infect(ItemStack stack) {
        if (is(stack) || !stack.is(CAN_ROT)) {
            return false;
        }
        String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        stack.set(ModComponents.ROTTEN, Unit.INSTANCE);
        stack.set(DataComponents.ITEM_MODEL, HollowStar.id("rotten/" + name));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.hollowstar.rotten." + name).withStyle(style -> style.withColor(ChatFormatting.DARK_RED).withItalic(true)))));
        Consumable eating = stack.get(DataComponents.CONSUMABLE);
        if (eating != null) {
            List<ConsumeEffect> effects = new ArrayList<>(eating.onConsumeEffects());
            effects.removeIf(effect -> effect instanceof ClearAllStatusEffectsConsumeEffect); // milk like this is no remedy
            effects.add(Eaten.INSTANCE);
            stack.set(DataComponents.CONSUMABLE, new Consumable(eating.consumeSeconds(), eating.animation(), ModSounds.holder(ModSounds.ROT_EAT), eating.hasConsumeParticles(), effects));
        }
        return true;
    }

    /** Whether this is a block that can be carried around while something grows in it. */
    public static boolean canHold(ItemStack stack) {
        return !stack.is(CAN_ROT) && canHold(stack.getItem()) && Taint.canTake(((BlockItem) stack.getItem()).getBlock().defaultBlockState());
    }

    /** The same before the tags are known. Seeds, string and redstone are not blocks, they only become one. */
    public static boolean canHold(Item item) {
        return item instanceof BlockItem placed && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft") && BuiltInRegistries.ITEM.getKey(item).equals(BuiltInRegistries.BLOCK.getKey(placed.getBlock()));
    }

    /** The same stack, with something in it: food, or a block that is as much taken as the one it comes from. */
    public static ItemStack infected(ItemStack stack) {
        if (!is(stack) && !infect(stack) && canHold(stack)) {
            stack.set(DataComponents.ITEM_NAME, Component.translatable("item.hollowstar.infected_block", stack.getItem().getName(stack)));
            stack.set(ModComponents.ROTTEN, Unit.INSTANCE);
        }
        return stack;
    }

    // ------------------------------------------------------------ how it spreads

    /** Whatever is made from it is not better than what went into it. */
    public static ItemStack crafted(RecipeInput input, ItemStack result) {
        for (int i = 0; i < input.size(); i++) {
            if (is(input.getItem(i))) {
                return infected(result);
            }
        }
        return result;
    }

    /** Called every tick for everything that lies around. */
    public static void lying(ItemEntity item) {
        if (item.tickCount % LOOK_EVERY == 0 && item.tickCount >= GROUND_TICKS && item.onGround() && item.level() instanceof ServerLevel level && !is(item.getItem()) && item.getItem().is(CAN_ROT)
                && Taint.stage(level, item.getBlockPosBelowThatAffectsMyMovement()) == Taint.WHOLE) {
            item.setItem(infected(item.getItem().copy()));
            level.playSound(null, item.getX(), item.getY(), item.getZ(), ModSounds.SPLAT, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
    }

    /** A chest that is wholly taken digests what is in it. */
    public static void digest(ServerLevel level, BlockPos pos, @Nullable Player opens) {
        BlockEntity block = level.getBlockEntity(pos);
        if (!(block instanceof Container container)) {
            return;
        }
        if (block instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null) {
            if (opens == null) {
                return; // nobody has looked into it yet, so nobody knows what is in it
            }
            chest.unpackLootTable(opens);
        }
        boolean any = false;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            any |= infect(container.getItem(slot));
        }
        if (any) {
            container.setChanged();
        }
    }

    /** Animals trust whoever feeds them. */
    public static boolean feed(Player player, Mob mob, ItemStack food) {
        if (!is(food) || !(mob instanceof Animal animal) || !animal.isFood(food) || !Infection.canTake(mob)) {
            return false;
        }
        if (!player.level().isClientSide()) {
            food.consume(1, player);
            Infection.sound(mob, ModSounds.ROT_EAT, 1.1F);
            Infection.infect(mob);
        }
        return true;
    }

    /** A piece of a cake that is taken. */
    public static void slice(ServerLevel level, Player player) {
        Infection.sound(player, ModSounds.ROT_EAT, 1);
        Meals.eaten(level, Items.CAKE, player);
    }

    public static void crack(ThrownEgg egg) {
        if (egg.level() instanceof ServerLevel level) {
            Infection.burst(egg, 10);
            Infection.sound(egg, ModSounds.EGG_HATCH, 1.2F);
            if (level.getDifficulty() != Difficulty.PEACEFUL) {
                ParasiteEggBlock.release(level, egg.blockPosition(), 1);
            }
            egg.discard();
        }
    }
}
