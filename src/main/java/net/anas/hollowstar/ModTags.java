package net.anas.hollowstar;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Larvae and infected attacks leave these alone. The bosses among them give in when the cataclysm has come. */
    public static final TagKey<EntityType<?>> RESISTS_INFECTION = TagKey.create(Registries.ENTITY_TYPE, HollowStar.id("resists_infection"));
    /** Infects more often when it strikes. */
    public static final TagKey<EntityType<?>> SPREADS_FAST = TagKey.create(Registries.ENTITY_TYPE, HollowStar.id("spreads_fast"));
    /** The ground itself. What is too large to go round things walks over it, not through it. */
    public static final TagKey<Block> HOLDS_APEX = TagKey.create(Registries.BLOCK, HollowStar.id("holds_apex"));
    /** What a stage 3 parasite can break through. Stage 4 breaks almost everything softer than iron. */
    public static final TagKey<Block> BROKEN_BY_HUNTERS = TagKey.create(Registries.BLOCK, HollowStar.id("broken_by_hunters"));

    /** Armour that parasites have trouble biting through. Every piece keeps a part of an infection out. */
    public static final TagKey<Item> CHITIN_ARMOR = TagKey.create(Registries.ITEM, HollowStar.id("chitin_armor"));

    private ModTags() {
    }
}
