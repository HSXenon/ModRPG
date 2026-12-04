package com.mimod.entity;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

public final class ModEntities {
    private ModEntities() {}

    public static final List<Item> SPAWN_EGGS = new ArrayList<>();

    /** Bloques sobre los que aparece la fauna de las Tierras del Vacío (no depende de la luz). */
    public static final TagKey<Block> FAUNA_SPAWNABLE_ON =
            TagKey.of(RegistryKeys.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "fauna_spawnable_on"));

    // ---------------------------------------------------------------- enemigos
    public static final EntityType<DragonKnightEntity> DRAGON_KNIGHT = register("dragon_knight",
            EntityType.Builder.create(DragonKnightEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 2.4F).eyeHeight(2.1F).makeFireImmune().maxTrackingRange(10), 0x1E0A2E, 0xB37BFF);

    public static final EntityType<VoidSorcererEntity> VOID_SORCERER = register("void_sorcerer",
            EntityType.Builder.create(VoidSorcererEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).passengerAttachments(2.0F).vehicleAttachment(-0.6F).maxTrackingRange(10), 0x120A1A, 0xE06CFF);

    public static final EntityType<VoidWyvernEntity> VOID_WYVERN = register("void_wyvern",
            EntityType.Builder.create(VoidWyvernEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.9F, 0.5F).eyeHeight(0.175F).maxTrackingRange(8), 0x0B0614, 0x5E2B9C);

    public static final EntityType<VoidTitanEntity> VOID_TITAN = register("void_titan",
            EntityType.Builder.create(VoidTitanEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.95F, 2.2F).maxTrackingRange(12).makeFireImmune(), 0x24202F, 0xBE5AFF);

    public static final EntityType<VoidWatcherEntity> VOID_WATCHER = register("void_watcher",
            EntityType.Builder.create(VoidWatcherEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).eyeHeight(1.74F).maxTrackingRange(8), 0x3A1E60, 0x6EE6FA);

    public static final EntityType<AbyssalDragonEntity> ABYSSAL_DRAGON = register("abyssal_dragon",
            EntityType.Builder.create(AbyssalDragonEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.4F, 1.6F).eyeHeight(1.2F).makeFireImmune().maxTrackingRange(10), 0x14081F, 0xD23CFF);

    // ---------------------------------------------------------------- fauna
    public static final EntityType<VoidBisonEntity> VOID_BISON = register("void_bison",
            EntityType.Builder.create(VoidBisonEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.9F, 1.4F).eyeHeight(1.3F).maxTrackingRange(10), 0x2C245C, 0x9682DC);

    public static final EntityType<AshFowlEntity> ASH_FOWL = register("ash_fowl",
            EntityType.Builder.create(AshFowlEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4F, 0.7F).eyeHeight(0.644F).maxTrackingRange(10), 0x787070, 0xF07828);

    public static final EntityType<CrystalHareEntity> CRYSTAL_HARE = register("crystal_hare",
            EntityType.Builder.create(CrystalHareEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4F, 0.5F).maxTrackingRange(8), 0xC8EBF5, 0x78DCFF);

    private static <T extends MobEntity> EntityType<T> register(String name, EntityType.Builder<T> builder, int eggPrimary, int eggSecondary) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, id, builder.build(id.toString()));
        SPAWN_EGGS.add(Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name + "_spawn_egg"),
                new SpawnEggItem(type, eggPrimary, eggSecondary, new Item.Settings())));
        return type;
    }

    private static <T extends MobEntity> void faunaSpawn(EntityType<T> type) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(FAUNA_SPAWNABLE_ON));
    }

    private static <T extends HostileEntity> void monsterSpawn(EntityType<T> type) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(DRAGON_KNIGHT, DragonKnightEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_SORCERER, VoidSorcererEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_WYVERN, VoidWyvernEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_TITAN, VoidTitanEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_WATCHER, VoidWatcherEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ABYSSAL_DRAGON, AbyssalDragonEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_BISON, CowEntity.createCowAttributes());
        FabricDefaultAttributeRegistry.register(ASH_FOWL, ChickenEntity.createChickenAttributes());
        FabricDefaultAttributeRegistry.register(CRYSTAL_HARE, RabbitEntity.createRabbitAttributes());

        monsterSpawn(VOID_WATCHER);
        monsterSpawn(ABYSSAL_DRAGON);
        faunaSpawn(VOID_BISON);
        faunaSpawn(ASH_FOWL);
        faunaSpawn(CRYSTAL_HARE);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> SPAWN_EGGS.forEach(entries::add));
    }
}
