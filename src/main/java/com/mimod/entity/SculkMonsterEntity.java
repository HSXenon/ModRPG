package com.mimod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Criatura cuerpo a cuerpo del Abismo de Sculk (acechador, bruto, ácaro): al golpear puede aplicar
 * un efecto y lanzar al objetivo hacia arriba. Usa los sonidos del Warden con otro tono.
 */
public class SculkMonsterEntity extends HostileEntity {
    private final @Nullable RegistryEntry<StatusEffect> hitEffect;
    private final int hitTicks;
    private final float pitch;
    private final double launch;

    public SculkMonsterEntity(EntityType<? extends HostileEntity> type, World world,
                              @Nullable RegistryEntry<StatusEffect> hitEffect, int hitTicks, float pitch, double launch) {
        super(type, world);
        this.hitEffect = hitEffect;
        this.hitTicks = hitTicks;
        this.pitch = pitch;
        this.launch = launch;
        this.experiencePoints = 8;
    }

    public static DefaultAttributeContainer.Builder createAttributes(double health, double damage, double speed, double armor, double knockbackResistance) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_ARMOR, armor)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, knockbackResistance)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.add(6, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(8, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) {
            if (hitEffect != null) living.addStatusEffect(new StatusEffectInstance(hitEffect, hitTicks, 0), this);
            if (launch > 0) {
                living.addVelocity(0, launch, 0);
                living.velocityModified = true;
            }
        }
        return hit;
    }

    @Override
    public float getSoundPitch() {
        return pitch + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_WARDEN_TENDRIL_CLICKS;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WARDEN_DEATH;
    }
}
