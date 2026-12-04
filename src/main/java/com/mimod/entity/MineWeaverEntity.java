package com.mimod.entity;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Tejedora de las Minas — araña pequeña de las minas abandonadas; al morderte te deja atrapado en una telaraña. */
public class MineWeaverEntity extends SpiderEntity {
    public MineWeaverEntity(EntityType<? extends SpiderEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return SpiderEntity.createSpiderAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 14.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34)
                .add(EntityAttributes.GENERIC_SCALE, 0.75);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && !getWorld().isClient && random.nextFloat() < 0.4F) {
            BlockPos feet = target.getBlockPos();
            if (getWorld().getBlockState(feet).isAir()) getWorld().setBlockState(feet, Blocks.COBWEB.getDefaultState());
        }
        return hit;
    }
}
