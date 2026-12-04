package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Vigía del Vacío — armadura vacía con un ojo. Si te ve (hasta {@link #GAZE_RANGE} bloques),
 * te aplica fatiga minera (30 s) y lentitud I (10 s); vuelve a hacerlo cuando se te pasa la fatiga.
 */
public class VoidWatcherEntity extends ZombieEntity {
    public static final double GAZE_RANGE = 16.0;
    public static final int FATIGUE_TICKS = 30 * 20;
    public static final int SLOWNESS_TICKS = 10 * 20;

    public VoidWatcherEntity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 10;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return ZombieEntity.createZombieAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.ZOMBIE_SPAWN_REINFORCEMENTS, 0.0);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty,
                                           SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        setBaby(false);
        if (hasVehicle()) stopRiding(); // sin jinetes de gallina
        return data;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (age % 10 != 0 || !(getWorld() instanceof ServerWorld world)) return;
        for (PlayerEntity player : BossAbilities.playersAround(this, world, GAZE_RANGE)) {
            if (squaredDistanceTo(player) > GAZE_RANGE * GAZE_RANGE || !canSee(player)
                    || player.hasStatusEffect(StatusEffects.MINING_FATIGUE)) continue;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, FATIGUE_TICKS, 0), this);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, SLOWNESS_TICKS, 0), this);
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 0.6F, 1.4F);
        }
    }

    @Override protected boolean burnsInDaylight() { return false; }
    @Override protected boolean canConvertInWater() { return false; }
    @Override public boolean canBreakDoors() { return false; }
}
