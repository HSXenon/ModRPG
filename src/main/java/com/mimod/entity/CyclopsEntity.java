package com.mimod.entity;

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
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/**
 * Cíclope: gigante de un ojo que vive en todas las dimensiones (textura y botín por dimensión).
 * Golpea con su garrote y, cada cierto tiempo, pisotea el suelo dañando y lanzando por los aires
 * a todo lo que tenga cerca.
 */
public class CyclopsEntity extends DimensionalMonster {
    public static final int STOMP_COOLDOWN = 160;
    public static final double STOMP_RADIUS = 4.5;
    protected int stompCooldown = 60;

    public CyclopsEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 30;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 80.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0)
                .add(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 1.5)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(3, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.7));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (stompCooldown > 0) stompCooldown--;
        LivingEntity target = getTarget();
        if (stompCooldown == 0 && target != null && isOnGround() && squaredDistanceTo(target) < STOMP_RADIUS * STOMP_RADIUS) {
            stomp();
        }
    }

    /** Pisotón: daño y empuje hacia arriba a todo lo que esté cerca (menos a otros cíclopes). */
    public void stomp() {
        if (!(getWorld() instanceof ServerWorld world)) return;
        stompCooldown = STOMP_COOLDOWN;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(STOMP_RADIUS, 1.5, STOMP_RADIUS),
                e -> e != this && !(e instanceof CyclopsEntity) && e.isAlive())) {
            if (e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) continue;
            e.damage(getDamageSources().mobAttack(this), 6.0F);
            double dx = e.getX() - getX(), dz = e.getZ() - getZ(), len = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            e.addVelocity(dx / len * 0.6, 0.6, dz / len * 0.6);
            e.velocityModified = true;
        }
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, getSteppingBlockState()), getX(), getY() + 0.1, getZ(),
                60, STOMP_RADIUS / 2, 0.1, STOMP_RADIUS / 2, 0.15);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_RAVAGER_STUNNED, SoundCategory.HOSTILE, 1.5F, 0.6F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.entity.damage.DamageSource source) {
        return SoundEvents.ENTITY_RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.7F;
    }
}
