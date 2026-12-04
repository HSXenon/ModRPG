package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

/** Limo de Mineral — limo de piedra con vetas de mineral que vive en las minas; al dividirse suelta mineral en bruto. */
public class OreSlimeEntity extends SlimeEntity {
    private static final ParticleEffect PARTICLES = new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.RAW_IRON));

    public OreSlimeEntity(EntityType<? extends SlimeEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected ParticleEffect getParticles() {
        return PARTICLES;
    }
}
