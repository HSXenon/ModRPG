package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** Bisonte del Vacío — fauna del Bosque del Vacío. */
public class VoidBisonEntity extends CowEntity {
    public VoidBisonEntity(EntityType<? extends CowEntity> type, World world) {
        super(type, world);
    }

    @Override
    public CowEntity createChild(ServerWorld world, PassiveEntity mate) {
        return ModEntities.VOID_BISON.create(world);
    }
}
