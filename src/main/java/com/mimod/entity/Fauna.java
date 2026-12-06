package com.mimod.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PolarBearEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Fauna realista por bioma: ciervos y osos en bosques, focas en biomas fríos, monos en la selva y
 * cocodrilos (depredadores) en las ciénagas; los camellos del desierto ya son de Minecraft, solo aparecen
 * más a menudo. Reutilizan animales base de Minecraft (igual que el bisonte del Vacío) salvo el cocodrilo,
 * que es un depredador propio.
 */
public final class Fauna {
    private Fauna() {}

    public static final EntityType<DeerEntity> DEER = ModEntities.register("deer",
            EntityType.Builder.create(DeerEntity::new, SpawnGroup.CREATURE).dimensions(0.9F, 1.3F).maxTrackingRange(10), 0x6E4A2A, 0xE8D8B0);
    public static final EntityType<BearEntity> BEAR = ModEntities.register("bear",
            EntityType.Builder.create(BearEntity::new, SpawnGroup.CREATURE).dimensions(1.3F, 1.4F).maxTrackingRange(10), 0x4A3A28, 0x1A1410);
    public static final EntityType<SealEntity> SEAL = ModEntities.register("seal",
            EntityType.Builder.create(SealEntity::new, SpawnGroup.CREATURE).dimensions(0.7F, 0.6F).maxTrackingRange(10), 0x7A8088, 0xE0E4E8);
    public static final EntityType<MonkeyEntity> MONKEY = ModEntities.register("monkey",
            EntityType.Builder.create(MonkeyEntity::new, SpawnGroup.CREATURE).dimensions(0.6F, 0.7F).maxTrackingRange(10), 0x5A4030, 0xD0B080);
    public static final EntityType<CrocodileEntity> CROCODILE = ModEntities.register("crocodile",
            EntityType.Builder.create(CrocodileEntity::new, SpawnGroup.MONSTER).dimensions(1.5F, 0.6F).maxTrackingRange(10), 0x3A4428, 0xC8A830);

    public static void init() {
        FabricDefaultAttributeRegistry.register(DEER, CowEntity.createCowAttributes());
        FabricDefaultAttributeRegistry.register(BEAR, PolarBearEntity.createPolarBearAttributes());
        FabricDefaultAttributeRegistry.register(SEAL, RabbitEntity.createRabbitAttributes());
        FabricDefaultAttributeRegistry.register(MONKEY, RabbitEntity.createRabbitAttributes());
        FabricDefaultAttributeRegistry.register(CROCODILE, HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6)
                .add(EntityAttributes.GENERIC_ARMOR, 2).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20));
        for (EntityType<? extends net.minecraft.entity.mob.MobEntity> type : java.util.List.of(DEER, BEAR, SEAL, MONKEY, CROCODILE)) {
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    (t, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(BlockTags.ANIMALS_SPAWNABLE_ON)
                            || world.getBlockState(pos.down()).isIn(ModEntities.FAUNA_SPAWNABLE_ON));
        }
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.FOREST, BiomeKeys.BIRCH_FOREST, BiomeKeys.OLD_GROWTH_BIRCH_FOREST,
                BiomeKeys.DARK_FOREST, BiomeKeys.TAIGA), SpawnGroup.CREATURE, DEER, 10, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.FOREST, BiomeKeys.TAIGA, BiomeKeys.OLD_GROWTH_PINE_TAIGA,
                BiomeKeys.OLD_GROWTH_SPRUCE_TAIGA), SpawnGroup.CREATURE, BEAR, 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS, BiomeKeys.ICE_SPIKES, BiomeKeys.FROZEN_PEAKS,
                BiomeKeys.SNOWY_TAIGA, BiomeKeys.FROZEN_OCEAN), SpawnGroup.CREATURE, SEAL, 8, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), SpawnGroup.CREATURE, MONKEY, 10, 2, 5);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP), SpawnGroup.MONSTER, CROCODILE, 8, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.DESERT), SpawnGroup.CREATURE, EntityType.CAMEL, 6, 1, 2);
    }

    public static class DeerEntity extends CowEntity {
        public DeerEntity(EntityType<? extends CowEntity> type, World world) {
            super(type, world);
        }

        @Override
        public CowEntity createChild(ServerWorld world, PassiveEntity mate) {
            return DEER.create(world);
        }
    }

    public static class BearEntity extends PolarBearEntity {
        public BearEntity(EntityType<? extends PolarBearEntity> type, World world) {
            super(type, world);
        }

        @Override
        public PolarBearEntity createChild(ServerWorld world, PassiveEntity mate) {
            return BEAR.create(world);
        }
    }

    public static class SealEntity extends RabbitEntity {
        public SealEntity(EntityType<? extends RabbitEntity> type, World world) {
            super(type, world);
        }

        @Override
        public RabbitEntity createChild(ServerWorld world, PassiveEntity mate) {
            return SEAL.create(world);
        }
    }

    public static class MonkeyEntity extends RabbitEntity {
        public MonkeyEntity(EntityType<? extends RabbitEntity> type, World world) {
            super(type, world);
        }

        @Override
        public RabbitEntity createChild(ServerWorld world, PassiveEntity mate) {
            return MONKEY.create(world);
        }
    }

    /** Cocodrilo: depredador de las ciénagas que ataca a presas y jugadores por igual. */
    public static class CrocodileEntity extends HostileEntity {
        public CrocodileEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true));
            goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
            goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(7, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
            targetSelector.add(3, new ActiveTargetGoal<>(this, AnimalEntity.class, true));
        }
    }
}
