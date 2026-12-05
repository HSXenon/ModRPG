package com.mimod.village;

import com.google.common.collect.ImmutableSet;
import com.mimod.DragonRealmMod;
import com.mimod.gem.Gems;
import com.mimod.item.ModItems;
import com.mimod.item.totem.Totems;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;

/**
 * Aldeanos nuevos: Joyero (trabaja en el Encantador rúnico; gemas y cristales de refinamiento) y
 * Tallador de tótems (trabaja en el Altar de tótems; núcleos y tótems del mod).
 */
public final class ModVillagers {
    private ModVillagers() {}

    public static final Block TOTEM_ALTAR = Registry.register(Registries.BLOCK, id("totem_altar"),
            new Block(AbstractBlock.Settings.create().mapColor(MapColor.BROWN).strength(2.5F).sounds(BlockSoundGroup.WOOD)));
    public static final Item TOTEM_ALTAR_ITEM = Registry.register(Registries.ITEM, id("totem_altar"), new BlockItem(TOTEM_ALTAR, new Item.Settings()));

    public static final RegistryKey<PointOfInterestType> JEWELER_POI = poi("jeweler", Gems.RUNIC_ENCHANTER);
    public static final RegistryKey<PointOfInterestType> TOTEM_CARVER_POI = poi("totem_carver", TOTEM_ALTAR);
    public static final VillagerProfession JEWELER = profession("jeweler", JEWELER_POI);
    public static final VillagerProfession TOTEM_CARVER = profession("totem_carver", TOTEM_CARVER_POI);

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    private static RegistryKey<PointOfInterestType> poi(String name, Block block) {
        PointOfInterestHelper.register(id(name), 1, 1, block);
        return RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, id(name));
    }

    private static VillagerProfession profession(String name, RegistryKey<PointOfInterestType> poi) {
        return Registry.register(Registries.VILLAGER_PROFESSION, id(name), new VillagerProfession(name,
                entry -> entry.matchesKey(poi), entry -> entry.matchesKey(poi), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.ENTITY_VILLAGER_WORK_LIBRARIAN));
    }

    /** Vende {@code item} por esmeraldas. */
    private static TradeOffers.Factory sell(ItemConvertible item, int emeralds, int xp) {
        return (entity, random) -> new TradeOffer(new TradedItem(Items.EMERALD, emeralds), new ItemStack(item), 6, xp, 0.05F);
    }

    /** Compra {@code count} de {@code item} por una esmeralda. */
    private static TradeOffers.Factory buy(ItemConvertible item, int count, int xp) {
        return (entity, random) -> new TradeOffer(new TradedItem(item, count), new ItemStack(Items.EMERALD), 16, xp, 0.05F);
    }

    public static void init() {
        TradeOfferHelper.registerVillagerOffers(JEWELER, 1, f -> {
            f.add(buy(Items.REDSTONE, 20, 2));
            f.add(buy(Items.LAPIS_LAZULI, 16, 2));
            f.add(sell(Gems.ITEMS.get(Gems.Type.RUBY), 12, 5));
        });
        TradeOfferHelper.registerVillagerOffers(JEWELER, 2, f -> {
            f.add(sell(Gems.ITEMS.get(Gems.Type.SAPPHIRE), 12, 10));
            f.add(sell(Gems.ITEMS.get(Gems.Type.TOPAZ), 12, 10));
        });
        TradeOfferHelper.registerVillagerOffers(JEWELER, 3, f -> {
            f.add(sell(Gems.ITEMS.get(Gems.Type.BLOODSTONE), 18, 15));
            f.add(sell(Gems.ITEMS.get(Gems.Type.EMBER), 18, 15));
        });
        TradeOfferHelper.registerVillagerOffers(JEWELER, 4, f -> f.add(sell(ModItems.REFINING_CRYSTAL, 24, 20)));
        TradeOfferHelper.registerVillagerOffers(JEWELER, 5, f -> f.add(sell(ModItems.REFINING_CRYSTAL, 18, 30)));

        TradeOfferHelper.registerVillagerOffers(TOTEM_CARVER, 1, f -> {
            f.add(buy(Items.GOLD_INGOT, 6, 2));
            f.add(sell(Totems.CORE, 8, 5));
        });
        TradeOfferHelper.registerVillagerOffers(TOTEM_CARVER, 2, f -> Totems.PASSIVE.subList(0, 2).forEach(t -> f.add(sell(t, 24, 10))));
        TradeOfferHelper.registerVillagerOffers(TOTEM_CARVER, 3, f -> Totems.PASSIVE.subList(2, Totems.PASSIVE.size()).forEach(t -> f.add(sell(t, 24, 15))));
        TradeOfferHelper.registerVillagerOffers(TOTEM_CARVER, 4, f -> Totems.DEATH.subList(0, 3).forEach(t -> f.add(sell(t, 40, 20))));
        TradeOfferHelper.registerVillagerOffers(TOTEM_CARVER, 5, f -> Totems.DEATH.subList(3, Totems.DEATH.size()).forEach(t -> f.add(sell(t, 48, 30))));
    }
}
