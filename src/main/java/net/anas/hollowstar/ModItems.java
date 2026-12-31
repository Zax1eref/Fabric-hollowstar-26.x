package net.anas.hollowstar;

import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.fire.FlamethrowerItem;
import net.anas.hollowstar.fire.PurgeGrenadeItem;
import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.anas.hollowstar.ore.Living;
import net.anas.hollowstar.item.JournalItem;
import net.anas.hollowstar.item.LureItem;
import net.anas.hollowstar.item.MindHeartItem;
import net.anas.hollowstar.item.MedicineItem;
import net.anas.hollowstar.item.ScannerItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Every Hollow Star item. */
public final class ModItems {
    /** All items in creative-tab order. */
    public static final List<Item> ALL = new ArrayList<>();

    public static final ToolMaterial MUTATED_BONE_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_IRON_TOOL, 750, 7.0F, 3.0F, 14, repairTag("repairs_mutated_bone_gear"));
    public static final ToolMaterial ALIEN_METAL_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1850, 8.5F, 3.5F, 12, repairTag("repairs_alien_metal_gear"));
    public static final ToolMaterial IRON_TEETH_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 640, 7.5F, 2.0F, 14, repairTag("repairs_iron_teeth"));
    public static final ToolMaterial NERVE_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_IRON_TOOL, 520, 6.0F, 1.5F, 18, repairTag("repairs_nerves"));
    public static final ToolMaterial SPINE_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1900, 9.0F, 4.0F, 16, repairTag("repairs_spine"));
    public static final ArmorMaterial CHITIN_MATERIAL = new ArmorMaterial(
            30,
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 7, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3, ArmorType.BODY, 10),
            12, ModSounds.holder(ModSounds.WEAR), 1.5F, 0.0F, repairTag("repairs_chitin_armor"),
            ResourceKey.create(EquipmentAssets.ROOT_ID, HollowStar.id("chitin")));

    // Parasite materials
    public static final Item INFECTED_TISSUE = item("infected_tissue", p -> p);
    public static final Item LARVA_SAMPLE = item("larva_sample", p -> p.stacksTo(16));
    public static final Item VENOM_SAC = item("venom_sac", p -> p);
    public static final Item MUTATED_BONE = item("mutated_bone", p -> p);
    public static final Item CHITIN_PLATE = item("chitin_plate", p -> p);
    public static final Item APEX_CORE = item("apex_core", p -> p.stacksTo(16).rarity(Rarity.RARE));
    public static final Item HIVE_CORE = item("hive_core", p -> p.stacksTo(16).rarity(Rarity.RARE).component(DataComponents.LORE, about("hive_core")));

    // Meteorite materials
    public static final Item METEORITE_SHARD = item("meteorite_shard", p -> p.fireResistant());
    public static final Item ALIEN_METAL_INGOT = item("alien_metal_ingot", p -> p.fireResistant().rarity(Rarity.UNCOMMON));

    // What infected ores turned into
    public static final Item BLACK_LUNG = part("black_lung", p -> p.cookingFuel(ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, HollowStar.id("cooking/time_black_lung"))));
    public static final Item IRON_MOLAR = part("iron_molar", p -> p);
    public static final Item COPPER_NERVE = part("copper_nerve", p -> p);
    public static final Item GOLDEN_EYE = part("golden_eye", p -> p);
    public static final Item LIVING_CLOT = part("living_clot", p -> p);
    public static final Item BLUE_TONGUE = part("blue_tongue", p -> p);
    public static final Item UNBORN_DIAMOND = part("unborn_diamond", p -> p);
    public static final Item EMERALD_GALL = part("emerald_gall", p -> p);
    public static final Item MILK_TEETH = part("milk_teeth", p -> p);
    public static final Item GILDED_GRUB = medicine("gilded_grub", ItemUseAnimation.EAT, ModSounds.ROT_EAT, p -> p.food(new FoodProperties(3, 4, true)), eater -> {
        eater.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60 * 20, 1));
        PlayerInfection.swallow(eater, 4);
    });
    public static final Item OLD_VERTEBRA = part("old_vertebra", p -> p.fireResistant().rarity(Rarity.UNCOMMON));

    // Research and treatment
    public static final Item EMPTY_SYRINGE = item("empty_syringe", p -> p.stacksTo(16).component(DataComponents.LORE, about("empty_syringe")));
    public static final Item SAMPLING_SYRINGE = item("sampling_syringe", p -> p.stacksTo(16).component(DataComponents.LORE, about("sampling_syringe")));
    public static final Item SUPPRESSANT = medicine("suppressant", ItemUseAnimation.DRINK, ModSounds.DRINK, p -> p.stacksTo(16), patient ->
            patient.addEffect(new MobEffectInstance(ModEffects.SUPPRESSED, PlayerInfection.SUPPRESSED_TICKS, 0, false, false, true)));
    public static final Item CURATIVE_SERUM = medicine("curative_serum", ItemUseAnimation.BLOCK, ModSounds.INJECT, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON).usingConvertsTo(EMPTY_SYRINGE), patient -> {
        PlayerInfection.cure(patient);
        patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
    });
    public static final Item VACCINE = medicine("vaccine", ItemUseAnimation.DRINK, ModSounds.DRINK, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON), patient ->
            patient.addEffect(new MobEffectInstance(ModEffects.VACCINATED, PlayerInfection.VACCINATED_TICKS, 0, false, false, true)));
    public static final Item INFECTION_SCANNER = item("infection_scanner", ScannerItem::new, p -> p.stacksTo(1).component(DataComponents.LORE, about("infection_scanner")));
    public static final Item PARASITE_JOURNAL = item("parasite_journal", JournalItem::new, p -> p.stacksTo(1).component(DataComponents.LORE, about("parasite_journal")));

    // Weapons
    public static final Item DISSECTION_KNIFE = item("dissection_knife", p -> p.sword(ToolMaterial.IRON, 1.0F, -1.6F).component(DataComponents.LORE, about("dissection_knife")));
    public static final Item MUTATED_BONE_SWORD = item("mutated_bone_sword", p -> p.sword(MUTATED_BONE_MATERIAL, 3.0F, -2.4F));
    public static final Item ALIEN_METAL_AXE = item("alien_metal_axe", p -> p.axe(ALIEN_METAL_MATERIAL, 5.0F, -3.0F).fireResistant());
    public static final Item FLAMETHROWER = item("flamethrower", FlamethrowerItem::new, p -> p.stacksTo(1).component(ModComponents.FUEL, FlamethrowerItem.FULL)
            .component(DataComponents.USE_EFFECTS, new UseEffects(false, true, 0.7F)).component(DataComponents.LORE, about("flamethrower")));
    public static final Item FUEL_TANK = item("fuel_tank", p -> p.stacksTo(4).component(DataComponents.LORE, about("fuel_tank")));
    public static final Item PURGE_GRENADE = item("purge_grenade", PurgeGrenadeItem::new, p -> p.stacksTo(16).component(DataComponents.LORE, about("purge_grenade")));

    // Made of infected ores
    public static final Item GNAWER = item("gnawer", Living.Gnawer::new, p -> p.pickaxe(IRON_TEETH_MATERIAL, 2.0F, -2.8F).component(DataComponents.LORE, about("gnawer")));
    public static final Item NERVE_LASH = item("nerve_lash", Living.Lash::new, p -> p.sword(NERVE_MATERIAL, 3.0F, -2.2F).attributes(ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(HollowStar.id("nerve_lash"), 2.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build())
            .component(DataComponents.LORE, about("nerve_lash")));
    public static final Item SPINE_BLADE = item("spine_blade", Living.Spine::new, p -> p.sword(SPINE_MATERIAL, 4.0F, -2.5F).fireResistant().rarity(Rarity.RARE).component(DataComponents.LORE, about("spine_blade")));
    public static final Item WATCHING_EYE = item("watching_eye", Living.Eye::new, p -> p.stacksTo(1).component(DataComponents.LORE, about("watching_eye")));
    public static final Item BREATHING_LUNG = item("breathing_lung", Living.Lung::new, p -> p.durability(32).component(DataComponents.LORE, about("breathing_lung")));
    public static final Item SPEAKING_TONGUE = item("speaking_tongue", Living.Tongue::new, p -> p.durability(24).component(DataComponents.LORE, about("speaking_tongue")));
    public static final Item SECOND_HEART = item("second_heart", Living.Heart::new, p -> p.durability(16).rarity(Rarity.UNCOMMON).component(DataComponents.LORE, about("second_heart")));
    public static final Item SURROGATE = item("surrogate", Living.Surrogate::new, p -> p.durability(Living.Surrogate.LASTS).rarity(Rarity.UNCOMMON).component(DataComponents.LORE, about("surrogate")));
    public static final Item BITTER_GALL = medicine("bitter_gall", ItemUseAnimation.DRINK, ModSounds.DRINK, p -> p.stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE), patient -> {
        PlayerInfection.set(patient, PlayerInfection.get(patient) - 20);
        patient.getFoodData().setFoodLevel(Math.max(1, patient.getFoodData().getFoodLevel() - 8));
        patient.getFoodData().setSaturation(0);
        patient.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0));
        patient.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
        Infection.sound(patient, ModSounds.VOMIT, 1.1F);
        Infection.burst(patient, 14);
    });

    // Armour
    public static final Item INFECTION_MASK = item("infection_mask", p -> p.stacksTo(1)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(ModSounds.holder(ModSounds.WEAR)).build())
            .component(DataComponents.LORE, about("infection_mask")));
    public static final Item CHITIN_HELMET = item("chitin_helmet", p -> p.humanoidArmor(CHITIN_MATERIAL, ArmorType.HELMET).component(DataComponents.LORE, about("chitin_armor")));
    public static final Item CHITIN_CHESTPLATE = item("chitin_chestplate", p -> p.humanoidArmor(CHITIN_MATERIAL, ArmorType.CHESTPLATE).component(DataComponents.LORE, about("chitin_armor")));
    public static final Item CHITIN_LEGGINGS = item("chitin_leggings", p -> p.humanoidArmor(CHITIN_MATERIAL, ArmorType.LEGGINGS).component(DataComponents.LORE, about("chitin_armor")));
    public static final Item CHITIN_BOOTS = item("chitin_boots", p -> p.humanoidArmor(CHITIN_MATERIAL, ArmorType.BOOTS).component(DataComponents.LORE, about("chitin_armor")));

    // Boss
    public static final Item HIVE_LURE = item("hive_lure", LureItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC).component(DataComponents.LORE, about("hive_lure")));
    public static final Item HIVE_MIND_HEART = item("hive_mind_heart", MindHeartItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC).fireResistant().component(DataComponents.LORE, about("hive_mind_heart")));

    public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, HollowStar.id("items"));

    private ModItems() {
    }

    static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.hollowstar.items"))
                .icon(() -> new ItemStack(HIVE_CORE))
                .displayItems((parameters, output) -> {
                    ALL.forEach(output::accept);
                    parameters.holders().lookupOrThrow(Registries.ITEM).get(Rot.CAN_ROT).ifPresent(foods -> foods.forEach(food -> output.accept(Rot.infected(new ItemStack(food)))));
                })
                .build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, HollowStar.id("infected_blocks"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.hollowstar.infected_blocks"))
                .icon(() -> Rot.infected(new ItemStack(Items.GRASS_BLOCK)))
                .displayItems((parameters, output) -> BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(Rot::canHold).forEach(block -> output.accept(Rot.infected(block))))
                .build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, HollowStar.id("spawn_eggs"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.hollowstar.spawn_eggs"))
                .icon(() -> ModEntities.spawnEgg(ParasiteKind.COW, Infection.MAX_STAGE))
                .displayItems((parameters, output) -> ModEntities.spawnEggs().forEach(output::accept))
                .build());
    }

    private static Item medicine(String name, ItemUseAnimation animation, SoundEvent sound, UnaryOperator<Item.Properties> settings, Consumer<ServerPlayer> effect) {
        Consumable use = Consumable.builder().consumeSeconds(1.4F).animation(animation).sound(ModSounds.holder(sound)).hasConsumeParticles(false).build();
        return item(name, p -> new MedicineItem(p, effect), p -> settings.apply(p).component(DataComponents.CONSUMABLE, use).component(DataComponents.LORE, about(name)));
    }

    /** What an item does, in grey below its name. */
    private static ItemLore about(String name) {
        return new ItemLore(List.of(Component.translatable("item.hollowstar." + name + ".about").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
    }

    private static Item part(String name, UnaryOperator<Item.Properties> settings) {
        return item(name, p -> settings.apply(p).component(DataComponents.LORE, about(name)));
    }

    private static Item item(String name, UnaryOperator<Item.Properties> settings) {
        return item(name, Item::new, settings);
    }

    private static Item item(String name, Function<Item.Properties, Item> maker, UnaryOperator<Item.Properties> settings) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, HollowStar.id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, maker.apply(settings.apply(new Item.Properties().setId(key))));
        ALL.add(item);
        return item;
    }

    private static TagKey<Item> repairTag(String name) {
        return TagKey.create(Registries.ITEM, HollowStar.id(name));
    }
}
