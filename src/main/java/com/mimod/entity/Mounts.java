package com.mimod.entity;

import com.mimod.world.CrystalForest;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.BiomeKeys;

/** Monturas domables: lobo gigante (taigas y nieve), escarabajo del vacío (Tierras del Vacío) y grifo (bosque de cristal y prados). */
public final class Mounts {
    private Mounts() {}

    public static final EntityType<MountEntity> GIANT_WOLF = ModEntities.register("giant_wolf", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.3F, 1.9F).eyeHeight(1.6F).passengerAttachments(1.75F).maxTrackingRange(10), 0x8E8E94, 0xE0E0E6);
    public static final EntityType<MountEntity> VOID_BEETLE = ModEntities.register("void_beetle", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.6F, 1.2F).eyeHeight(0.8F).passengerAttachments(1.15F).maxTrackingRange(10), 0x1E0E32, 0xB070FF);
    public static final EntityType<MountEntity> GRIFFIN = ModEntities.register("griffin", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.5F, 1.8F).eyeHeight(1.6F).passengerAttachments(1.7F).maxTrackingRange(10), 0x8A5A30, 0xF0F0F0);
    public static final Map<EntityType<?>, MountEntity.Kind> KIND_OF = Map.of(
            GIANT_WOLF, MountEntity.Kind.GIANT_WOLF, VOID_BEETLE, MountEntity.Kind.VOID_BEETLE, GRIFFIN, MountEntity.Kind.GRIFFIN);

    public static void init() {
        KIND_OF.forEach((type, kind) -> {
            @SuppressWarnings("unchecked") EntityType<MountEntity> mount = (EntityType<MountEntity>) type;
            FabricDefaultAttributeRegistry.register(mount, kind.attributes());
            SpawnRestriction.register(mount, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    (t, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(BlockTags.ANIMALS_SPAWNABLE_ON)
                            || world.getBlockState(pos.down()).isIn(ModEntities.FAUNA_SPAWNABLE_ON));
        });
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_TAIGA).or(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS,
                BiomeKeys.SNOWY_TAIGA, BiomeKeys.GROVE)), SpawnGroup.CREATURE, GIANT_WOLF, 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(biome("void_forest"), biome("ashen_wastes"), biome("crystal_fields")),
                SpawnGroup.CREATURE, VOID_BEETLE, 8, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(CrystalForest.KEY, BiomeKeys.MEADOW, BiomeKeys.WINDSWEPT_HILLS),
                SpawnGroup.CREATURE, GRIFFIN, 5, 1, 1);
    }

    private static RegistryKey<net.minecraft.world.biome.Biome> biome(String name) {
        return RegistryKey.of(RegistryKeys.BIOME, Identifier.of("mimod", name));
    }
}
