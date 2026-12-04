package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Dragón del Vacío — dragón menor que patrulla el Dragon Realm.
 * Vuela en círculos y ataca en picado (como un phantom gigante) y escupe bolas de aliento de dragón.
 * No arde con la luz del día.
 */
public class VoidWyvernEntity extends PhantomEntity {
    public static final int WYVERN_SIZE = 6;

    private int fireballCooldown = 100;

    public VoidWyvernEntity(EntityType<? extends PhantomEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 20;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_ARMOR, 4.0);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty,
                                           SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        setPhantomSize(WYVERN_SIZE); // el daño de ataque pasa a ser 6 + tamaño = 12
        return data;
    }

    @Override
    protected boolean isAffectedByDaylight() {
        return false;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (fireballCooldown > 0) {
            fireballCooldown--;
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || squaredDistanceTo(target) > 40 * 40 || !canSee(target)) return;

        Vec3d from = getPos().add(0, getHeight() * 0.5, 0);
        Vec3d dir = target.getPos().add(0, target.getHeight() * 0.5, 0).subtract(from).normalize();
        DragonFireballEntity fireball = new DragonFireballEntity(world, this, dir);
        fireball.setPosition(from.add(dir.multiply(2.0)));
        world.spawnEntity(fireball);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, SoundCategory.HOSTILE, 1.5F, 1.4F);
        fireballCooldown = 100 + random.nextInt(80);
    }
}
