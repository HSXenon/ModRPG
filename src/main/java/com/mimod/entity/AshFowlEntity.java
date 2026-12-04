package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** Ave de Ceniza — fauna del Páramo de Ceniza. */
public class AshFowlEntity extends ChickenEntity {
    public AshFowlEntity(EntityType<? extends ChickenEntity> type, World world) {
        super(type, world);
    }

    @Override
    public ChickenEntity createChild(ServerWorld world, PassiveEntity mate) {
        return ModEntities.ASH_FOWL.create(world);
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }
}
