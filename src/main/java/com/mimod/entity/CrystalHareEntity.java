package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** Liebre de Cristal — fauna de los Campos de Cristal. */
public class CrystalHareEntity extends RabbitEntity {
    public CrystalHareEntity(EntityType<? extends RabbitEntity> type, World world) {
        super(type, world);
    }

    @Override
    public RabbitEntity createChild(ServerWorld world, PassiveEntity mate) {
        return ModEntities.CRYSTAL_HARE.create(world);
    }
}
