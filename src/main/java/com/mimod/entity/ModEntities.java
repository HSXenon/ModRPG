package com.mimod.entity;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    private ModEntities() {}

    public static final EntityType<DragonKnightEntity> DRAGON_KNIGHT = register("dragon_knight",
            EntityType.Builder.create(DragonKnightEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 2.4F).eyeHeight(2.1F).makeFireImmune().maxTrackingRange(10));

    public static final EntityType<VoidSorcererEntity> VOID_SORCERER = register("void_sorcerer",
            EntityType.Builder.create(VoidSorcererEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).passengerAttachments(2.0F).vehicleAttachment(-0.6F).maxTrackingRange(10));

    public static final EntityType<VoidWyvernEntity> VOID_WYVERN = register("void_wyvern",
            EntityType.Builder.create(VoidWyvernEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.9F, 0.5F).eyeHeight(0.175F).maxTrackingRange(8));

    public static final Item DRAGON_KNIGHT_SPAWN_EGG = registerEgg("dragon_knight_spawn_egg", DRAGON_KNIGHT, 0x1E0A2E, 0xB37BFF);
    public static final Item VOID_SORCERER_SPAWN_EGG = registerEgg("void_sorcerer_spawn_egg", VOID_SORCERER, 0x120A1A, 0xE06CFF);
    public static final Item VOID_WYVERN_SPAWN_EGG = registerEgg("void_wyvern_spawn_egg", VOID_WYVERN, 0x0B0614, 0x5E2B9C);

    private static <T extends net.minecraft.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        return Registry.register(Registries.ENTITY_TYPE, id, builder.build(id.toString()));
    }

    private static Item registerEgg(String name, EntityType<? extends MobEntity> type, int primary, int secondary) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name),
                new SpawnEggItem(type, primary, secondary, new Item.Settings()));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(DRAGON_KNIGHT, DragonKnightEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_SORCERER, VoidSorcererEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_WYVERN, VoidWyvernEntity.createAttributes());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
            entries.add(DRAGON_KNIGHT_SPAWN_EGG);
            entries.add(VOID_SORCERER_SPAWN_EGG);
            entries.add(VOID_WYVERN_SPAWN_EGG);
        });
    }
}
