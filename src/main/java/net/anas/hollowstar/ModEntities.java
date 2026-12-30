package net.anas.hollowstar;

import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.anas.hollowstar.apex.Chrysalis;
import net.anas.hollowstar.brood.Brood;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.entity.Blight;
import net.anas.hollowstar.entity.Carcass;
import net.anas.hollowstar.entity.Meteor;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.entity.RisenPlayer;
import net.anas.hollowstar.entity.Shot;
import net.anas.hollowstar.fire.Inferno;
import net.anas.hollowstar.fire.PurgeGrenade;
import net.anas.hollowstar.hive.HiveHeart;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.mind.HiveMind;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TypedEntityData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every parasite and its spawn egg. */
public final class ModEntities {
    public static final Map<ParasiteKind, EntityType<Parasite>> PARASITES = new EnumMap<>(ParasiteKind.class);
    public static final Map<ParasiteKind, Item> SPAWN_EGGS = new EnumMap<>(ParasiteKind.class);

    /** The Hollow, three to each of these. */
    public static final Map<ApexKind, EntityType<Apex>> APEXES = new EnumMap<>(ApexKind.class);
    public static final Map<ApexKind, Item> APEX_EGGS = new EnumMap<>(ApexKind.class);
    /** The small Hollow. */
    public static final Map<BroodKind, EntityType<Brood>> BROODS = new EnumMap<>(BroodKind.class);
    public static final Map<BroodKind, Item> BROOD_EGGS = new EnumMap<>(BroodKind.class);
    public static final EntityType<Chrysalis> CHRYSALIS = chrysalis();

    /** The star itself. There is only one. */
    public static final EntityType<HiveMind> HIVE_MIND = hiveMind();
    public static final Item HIVE_MIND_EGG = egg("hive_mind", HIVE_MIND);

    public static final EntityType<Carcass> CARCASS = carcass();
    public static final EntityType<Meteor> METEOR = meteor();
    public static final EntityType<RisenPlayer> RISEN_PLAYER = risenPlayer();

    public static final EntityType<HiveHeart> HIVE_HEART = hiveHeart();
    public static final Item CHRYSALIS_EGG = egg("chrysalis", CHRYSALIS);
    public static final Item RISEN_PLAYER_EGG = egg("risen_player", RISEN_PLAYER);
    public static final Item HIVE_HEART_EGG = egg("hive_heart", HIVE_HEART);

    /**
     * The mobs that keep their own body when they are taken, by an id such as infected_creeper. It makes a real creeper that is
     * taken from its first tick on, for eggs, commands and spawners. No entity ever has one of these types.
     */
    public static final Map<EntityType<?>, EntityType<?>> TAKEN = new LinkedHashMap<>();
    public static final Map<EntityType<?>, Item> TAKEN_EGGS = new LinkedHashMap<>();
    public static final EntityType<Shot> SHOT = passing("shot", Shot::new, 0.4F, 1);
    public static final EntityType<Blight> BLIGHT = passing("blight", Blight::new, 1, 20);
    public static final EntityType<PurgeGrenade> PURGE_GRENADE = passing("purge_grenade", PurgeGrenade::new, 0.25F, 10);
    public static final EntityType<Inferno> INFERNO = passing("inferno", Inferno::new, 1, 20);

    private ModEntities() {
    }

    /** Part of a special move. It is over so soon that nothing is saved. */
    private static <T extends Entity> EntityType<T> passing(String name, EntityType.EntityFactory<T> factory, float size, int updates) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(size, size).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(updates).build(key));
    }

    private static EntityType<Carcass> carcass() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("carcass"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Carcass>of(Carcass::new, MobCategory.MISC)
                .sized(1, 0.45F).clientTrackingRange(6).updateInterval(20).build(key));
    }

    /** Flies straight, so its place is only sent once, when a player starts to see it. */
    private static EntityType<Meteor> meteor() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("meteor"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Meteor>of(Meteor::new, MobCategory.MISC)
                .sized(3, 3).fireImmune().clientTrackingRange(20).noUpdateInterval().build(key));
    }

    /** Stays on peaceful, or the belongings of the player would be gone. */
    private static EntityType<RisenPlayer> risenPlayer() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("risen_player"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<RisenPlayer>of(RisenPlayer::new, MobCategory.MONSTER)
                .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).noLootTable().build(key));
    }

    private static EntityType<HiveHeart> hiveHeart() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("hive_heart"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<HiveHeart>of(HiveHeart::new, MobCategory.MONSTER)
                .sized(2.3F, 2.8F).clientTrackingRange(10).updateInterval(4).build(key));
    }

    private static EntityType<Chrysalis> chrysalis() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("chrysalis"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Chrysalis>of(Chrysalis::new, MobCategory.MONSTER)
                .sized(2.6F, 3.4F).clientTrackingRange(10).updateInterval(4).noLootTable().notInPeaceful().build(key));
    }

    private static EntityType<HiveMind> hiveMind() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id("hive_mind"));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<HiveMind>of(HiveMind::new, MobCategory.MONSTER)
                .sized(2.7F, 6.2F).fireImmune().clientTrackingRange(20).updateInterval(2).notInPeaceful().build(key));
    }

    private static Item egg(String name, EntityType<? extends Mob> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, HollowStar.id(name + "_spawn_egg"));
        return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(type)));
    }

    private static void apexes() {
        FabricDefaultAttributeRegistry.register(CHRYSALIS, Chrysalis.createAttributes());
        for (ApexKind kind : ApexKind.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id(kind.id));
            EntityType<Apex> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Apex>of((t, level) -> new Apex(kind, t, level), MobCategory.MONSTER)
                    .sized(kind.form(Apex.FIRST).width(), kind.form(Apex.FIRST).height()).clientTrackingRange(16).updateInterval(2).noLootTable().notInPeaceful().build(key));
            FabricDefaultAttributeRegistry.register(type, Apex.createAttributes(kind));
            APEXES.put(kind, type);
            ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, HollowStar.id(kind.id + "_spawn_egg"));
            APEX_EGGS.put(kind, Registry.register(BuiltInRegistries.ITEM, egg, new SpawnEggItem(new Item.Properties().setId(egg).spawnEgg(type))));
        }
    }

    private static void broods() {
        for (BroodKind kind : BroodKind.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id(kind.id));
            EntityType<Brood> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Brood>of((t, level) -> new Brood(kind, t, level), MobCategory.MONSTER)
                    .sized(kind.width, kind.height).clientTrackingRange(8).notInPeaceful().build(key));
            FabricDefaultAttributeRegistry.register(type, Brood.createAttributes(kind));
            BROODS.put(kind, type);
            ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, HollowStar.id(kind.id + "_spawn_egg"));
            BROOD_EGGS.put(kind, Registry.register(BuiltInRegistries.ITEM, egg, new SpawnEggItem(new Item.Properties().setId(egg).spawnEgg(type))));
        }
    }

    private static void taken() {
        for (EntityType<?> host : BuiltInRegistries.ENTITY_TYPE.stream().toList()) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(host);
            if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) || !DefaultAttributes.hasSupplier(host) || ParasiteKind.of(host) != null
                    || host == EntityTypes.PLAYER || host == EntityTypes.MANNEQUIN || host == EntityTypes.ARMOR_STAND) {
                continue;
            }
            String name = "infected_" + id.getPath();
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id(name));
            EntityType<Mob> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Mob>of((t, level) -> Infection.unborn(host, level), MobCategory.MISC)
                    .sized(host.getWidth(), host.getHeight()).noLootTable().notInPeaceful().build(key));
            TAKEN.put(type, host);
            TAKEN_EGGS.put(type, egg(name, type));
        }
    }

    static void register() {
        apexes();
        broods();
        taken();
        FabricDefaultAttributeRegistry.register(HIVE_MIND, HiveMind.createAttributes());
        FabricDefaultAttributeRegistry.register(HIVE_HEART, HiveHeart.createAttributes());
        FabricDefaultAttributeRegistry.register(RISEN_PLAYER, RisenPlayer.createAttributes());
        for (ParasiteKind kind : ParasiteKind.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, HollowStar.id(kind.id));
            EntityType<Parasite> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                    EntityType.Builder.<Parasite>of((t, level) -> new Parasite(kind, t, level), MobCategory.MONSTER)
                            .sized(kind.form(1).width(), kind.form(1).height())
                            .clientTrackingRange(8)
                            .notInPeaceful()
                            .build(key));
            FabricDefaultAttributeRegistry.register(type, Parasite.createAttributes(kind));
            PARASITES.put(kind, type);

            ResourceKey<Item> egg = ResourceKey.create(Registries.ITEM, HollowStar.id(kind.id + "_spawn_egg"));
            SPAWN_EGGS.put(kind, Registry.register(BuiltInRegistries.ITEM, egg,
                    new SpawnEggItem(new Item.Properties().setId(egg).spawnEgg(type))));
        }
    }

    /** One egg for every stage of every parasite, and one for every one of the Hollow, for the creative tab. */
    public static List<ItemStack> spawnEggs() {
        List<ItemStack> eggs = new ArrayList<>();
        for (ParasiteKind kind : ParasiteKind.values()) {
            for (int stage = 1; stage <= kind.stages(); stage++) {
                eggs.add(spawnEgg(kind, stage));
            }
        }
        TAKEN_EGGS.forEach((type, egg) -> stages(eggs, egg, type));
        stages(eggs, RISEN_PLAYER_EGG, RISEN_PLAYER);
        BROOD_EGGS.values().forEach(egg -> eggs.add(new ItemStack(egg)));
        for (ApexKind kind : ApexKind.values()) {
            for (int stage = Apex.FIRST; stage <= Apex.LAST; stage++) {
                ItemStack egg = spawnEgg(APEX_EGGS.get(kind), APEXES.get(kind), stage);
                egg.set(DataComponents.ITEM_NAME, Component.translatable("item.hollowstar.spawn_egg.named", Component.translatable(APEXES.get(kind).getDescriptionId() + "." + stage)));
                eggs.add(egg);
            }
        }
        eggs.add(new ItemStack(CHRYSALIS_EGG));
        stages(eggs, HIVE_HEART_EGG, HIVE_HEART);
        eggs.add(new ItemStack(HIVE_MIND_EGG));
        return eggs;
    }

    private static void stages(List<ItemStack> eggs, Item egg, EntityType<?> type) {
        for (int stage = 1; stage <= Infection.MAX_STAGE; stage++) {
            eggs.add(spawnEgg(egg, type, stage));
        }
    }

    public static ItemStack spawnEgg(ParasiteKind kind, int stage) {
        return kind.stages() > 1 ? spawnEgg(SPAWN_EGGS.get(kind), PARASITES.get(kind), stage) : new ItemStack(SPAWN_EGGS.get(kind));
    }

    private static ItemStack spawnEgg(Item item, EntityType<?> type, int stage) {
        ItemStack egg = new ItemStack(item);
        CompoundTag data = new CompoundTag();
        data.putInt("Stage", stage);
        data.putFloat("Health", 1024); // as much as it can have, or the large ones begin with that of their first stage
        egg.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, data));
        egg.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) stage), List.of(), List.of(), List.of()));
        egg.set(DataComponents.ITEM_NAME, Component.translatable("item.hollowstar.spawn_egg.stage", egg.getItem().getName(egg), stage));
        return egg;
    }
}
