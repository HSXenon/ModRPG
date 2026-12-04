package com.mimod.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Flutterer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Dragón Abisal — dragón volador de las Tierras del Vacío con modelo propio.
 * Vuela libremente, muerde cuerpo a cuerpo y lanza un abanico de llamas cuando su objetivo está a media distancia.
 */
public class AbyssalDragonEntity extends HostileEntity implements Flutterer {
    private static final int BREATH_COOLDOWN = 100;
    private int breathCooldown = 60;

    public AbyssalDragonEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.moveControl = new FlightMoveControl(this, 20, true);
        this.experiencePoints = 30;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 80.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 0.7)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.add(5, new FlyGoal(this, 1.0));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation navigation = new BirdNavigation(this, world);
        navigation.setCanPathThroughDoors(false);
        navigation.setCanSwim(true);
        return navigation;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (breathCooldown > 0) breathCooldown--;
        LivingEntity target = getTarget();
        if (breathCooldown > 0 || target == null || !target.isAlive() || !(getWorld() instanceof ServerWorld world)) return;
        double dist = squaredDistanceTo(target);
        if (dist < 9.0 || dist > 24 * 24 || !canSee(target)) return;

        Vec3d mouth = getPos().add(getRotationVector().multiply(getWidth())).add(0, getHeight() * 0.6, 0);
        Vec3d aim = target.getEyePos().subtract(mouth).normalize();
        for (int i = 0; i < 5; i++) {
            Vec3d dir = aim.add(random.nextGaussian() * 0.08, random.nextGaussian() * 0.05, random.nextGaussian() * 0.08);
            SmallFireballEntity flame = new SmallFireballEntity(world, this, dir.normalize());
            flame.setPosition(mouth);
            world.spawnEntity(flame);
        }
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.HOSTILE, 1.5F, 0.6F);
        breathCooldown = BREATH_COOLDOWN + random.nextInt(40);
    }

    @Override
    public boolean isInAir() {
        return !isOnGround();
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_PHANTOM_DEATH; }
    @Override protected float getSoundVolume() { return 1.5F; }
    @Override public float getSoundPitch() { return 1.3F; }
}
