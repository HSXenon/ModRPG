package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.EnumMap;
import java.util.List;

public final class ModItems {
    private ModItems() {}

    // ---------------------------------------------------------------- materiales
    /** Lo suelta el Hechicero del Vacío. */
    public static final Item VOID_SHARD = register("void_shard", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    /** Lo suelta el Wither. */
    public static final Item WITHER_ESSENCE = register("wither_essence", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    /** Lo suelta la Ender Dragon (1 por muerte). */
    public static final Item DRAGON_HEART = register("dragon_heart", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));

    // ---------------------------------------------------------------- armadura del vacío
    /** Defensa igual al diamante/netherita (3/8/6/3); dureza 2.5 (diamante 2, netherita 3). */
    public static final RegistryEntry<ArmorMaterial> VOID_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, Identifier.of(DragonRealmMod.MOD_ID, "void"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(VOID_SHARD),
                    List.of(new ArmorMaterial.Layer(Identifier.of(DragonRealmMod.MOD_ID, "void"))),
                    2.5F, 0.05F));
    /** Durabilidad: diamante 33, netherita 37. */
    private static final int VOID_DURABILITY = 35;

    public static final Item VOID_HELMET = register("void_helmet", armor(ArmorItem.Type.HELMET));
    public static final Item VOID_CHESTPLATE = register("void_chestplate", armor(ArmorItem.Type.CHESTPLATE));
    public static final Item VOID_LEGGINGS = register("void_leggings", armor(ArmorItem.Type.LEGGINGS));
    public static final Item VOID_BOOTS = register("void_boots", armor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- herramientas y armas
    public static final Item VOID_SWORD = register("void_sword", new SwordItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.VOID, 3, -2.4F))));
    public static final Item VOID_AXE = register("void_axe", new AxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(AxeItem.createAttributeModifiers(ModToolMaterials.VOID, 5.0F, -3.0F))));
    public static final Item VOID_PICKAXE = register("void_pickaxe", new PickaxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.VOID, 1.0F, -2.8F))));
    public static final Item WITHER_SWORD = register("wither_sword", new WitherSwordItem(ModToolMaterials.WITHER,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.WITHER, 3, -2.4F))));
    public static final Item DRAGON_SWORD = register("dragon_sword", new DragonSwordItem(ModToolMaterials.DRAGON,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.DRAGON, 3, -2.4F))));

    // ---------------------------------------------------------------- mazos (3x3)
    public static final List<Item> HAMMERS = List.of(
            hammer("wooden", ToolMaterials.WOOD, false), hammer("stone", ToolMaterials.STONE, false),
            hammer("iron", ToolMaterials.IRON, false), hammer("golden", ToolMaterials.GOLD, false),
            hammer("diamond", ToolMaterials.DIAMOND, false), hammer("netherite", ToolMaterials.NETHERITE, true),
            hammer("void", ModToolMaterials.VOID, false), hammer("wither", ModToolMaterials.WITHER, true),
            hammer("dragon", ModToolMaterials.DRAGON, true));

    private static Item hammer(String material, ToolMaterial toolMaterial, boolean fireproof) {
        Item.Settings settings = new Item.Settings();
        if (fireproof) settings.fireproof();
        return register(material + "_hammer", new HammerItem(toolMaterial, settings));
    }

    private static Item armor(ArmorItem.Type type) {
        return new VoidArmorItem(VOID_ARMOR_MATERIAL, type,
                new Item.Settings().maxDamage(type.getMaxDamage(VOID_DURABILITY)));
    }

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), item);
    }

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP,
            Identifier.of(DragonRealmMod.MOD_ID, "dragon_realm"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(VOID_SWORD))
                    .displayName(Text.translatable("itemGroup.mimod.dragon_realm"))
                    .entries((context, entries) -> {
                        entries.add(VOID_SHARD);
                        entries.add(WITHER_ESSENCE);
                        entries.add(DRAGON_HEART);
                        entries.add(VOID_SWORD);
                        entries.add(VOID_AXE);
                        entries.add(VOID_PICKAXE);
                        entries.add(VOID_HELMET);
                        entries.add(VOID_CHESTPLATE);
                        entries.add(VOID_LEGGINGS);
                        entries.add(VOID_BOOTS);
                        entries.add(WITHER_SWORD);
                        entries.add(DRAGON_SWORD);
                        HAMMERS.forEach(entries::add);
                        for (Block block : ModBlocks.WITH_ITEMS) entries.add(block);
                        for (Item egg : ModEntities.SPAWN_EGGS) entries.add(egg);
                    })
                    .build());

    public static void init() {
        HammerItem.registerAreaMining();
        // El Wither suelta 1-2 Esencias del Wither.
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            if (source.isBuiltin() && key.equals(EntityType.WITHER.getLootTableId())) {
                builder.pool(LootPool.builder()
                        .with(ItemEntry.builder(WITHER_ESSENCE))
                        .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1, 2))));
            }
        });
    }

    private static final class Util {
        static EnumMap<ArmorItem.Type, Integer> defense(int boots, int leggings, int chest, int helmet, int body) {
            EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
            map.put(ArmorItem.Type.BOOTS, boots);
            map.put(ArmorItem.Type.LEGGINGS, leggings);
            map.put(ArmorItem.Type.CHESTPLATE, chest);
            map.put(ArmorItem.Type.HELMET, helmet);
            map.put(ArmorItem.Type.BODY, body);
            return map;
        }
    }
}
