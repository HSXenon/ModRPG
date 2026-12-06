package com.mimod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.world.World;

/** Guardián del vacío: vigila los templos submarinos; más duro que el vanilla y su rayo marchita y ciega. */
public class VoidGuardianEntity extends GuardianEntity {
    public VoidGuardianEntity(EntityType<? extends GuardianEntity> type, World world) {
        super(type, world);
        experiencePoints = 15;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return GuardianEntity.createGuardianAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 50)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9).add(EntityAttributes.GENERIC_ARMOR, 6);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 0), this);
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0), this);
        }
        return hit;
    }
}
