package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Caballero Dracónico — primer jefe del Dragon Realm.
 *
 * Habilidades:
 *  - Embestida: salta hacia su objetivo cuando está a media distancia y golpea al llegar.
 *  - Onda sísmica: golpe en área que daña, empuja y ralentiza a los jugadores cercanos.
 *  - Furia (por debajo del 50 % de vida): gana fuerza y velocidad y llama a 2 dragones del vacío.
 */
public class DragonKnightEntity extends WitherSkeletonEntity {
    private static final int CHARGE_COOLDOWN = 160;
    private static final int SHOCKWAVE_COOLDOWN = 200;

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.mimod.dragon_knight").formatted(Formatting.DARK_PURPLE),
            BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);

    private int chargeCooldown = 80;
    private int shockwaveCooldown = 120;
    private int chargeTicks = 0;
    private boolean enraged = false;

    public DragonKnightEntity(EntityType<? extends WitherSkeletonEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 150;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return AbstractSkeletonEntity.createAbstractSkeletonAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 250.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12.0)
                .add(EntityAttributes.GENERIC_ARMOR, 12.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_SCALE, 1.5);
    }

    @Override
    protected void initEquipment(Random random, LocalDifficulty localDifficulty) {
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        for (EquipmentSlot slot : EquipmentSlot.values()) setEquipmentDropChance(slot, 0.0F);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty,
                                           SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        setPersistent();
        setCustomName(Text.translatable("entity.mimod.dragon_knight"));
        return data;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        bossBar.setPercent(getHealth() / getMaxHealth());
        if (!(getWorld() instanceof ServerWorld world)) return;

        if (!enraged && getHealth() < getMaxHealth() / 2) enrage(world);

        LivingEntity target = getTarget();
        if (chargeCooldown > 0) chargeCooldown--;
        if (shockwaveCooldown > 0) shockwaveCooldown--;

        // Golpe al terminar la embestida.
        if (chargeTicks > 0) {
            chargeTicks--;
            if (target != null && squaredDistanceTo(target) < 6.0) {
                tryAttack(target);
                chargeTicks = 0;
            }
        }

        if (target == null || !target.isAlive()) return;
        double dist = squaredDistanceTo(target);

        if (shockwaveCooldown == 0 && dist < 36.0) {
            shockwave(world);
            shockwaveCooldown = enraged ? SHOCKWAVE_COOLDOWN / 2 : SHOCKWAVE_COOLDOWN;
        } else if (chargeCooldown == 0 && dist > 25.0 && dist < 400.0 && canSee(target)) {
            Vec3d dir = target.getPos().subtract(getPos()).normalize();
            setVelocity(dir.x * 1.6, 0.45, dir.z * 1.6);
            velocityDirty = true;
            chargeTicks = 20;
            chargeCooldown = enraged ? CHARGE_COOLDOWN / 2 : CHARGE_COOLDOWN;
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 1.5F, 1.2F);
        }
    }

    private void shockwave(ServerWorld world) {
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5F, 0.6F);
        world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 12, 3.0, 0.5, 3.0, 0.0);
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(6.0),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            player.damage(getDamageSources().mobAttack(this), 8.0F);
            player.takeKnockback(1.6, getX() - player.getX(), getZ() - player.getZ());
            player.velocityModified = true;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
        }
    }

    private void enrage(ServerWorld world) {
        enraged = true;
        addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, StatusEffectInstance.INFINITE, 1));
        addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 0));
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 2.0F, 1.0F);
        for (int i = 0; i < 2; i++) {
            VoidWyvernEntity wyvern = ModEntities.VOID_WYVERN.create(world);
            if (wyvern == null) continue;
            wyvern.refreshPositionAndAngles(getX() + (i == 0 ? 4 : -4), getY() + 8, getZ(), 0, 0);
            wyvern.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null);
            if (getTarget() != null) wyvern.setTarget(getTarget());
            world.spawnEntity(wyvern);
        }
        for (ServerPlayerEntity player : bossBar.getPlayers()) {
            player.sendMessage(Text.translatable("message.mimod.dragon_knight.enraged").formatted(Formatting.RED), true);
        }
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        // No recibe daño de caída tras sus embestidas.
        if (source.isOf(net.minecraft.entity.damage.DamageTypes.FALL)) return false;
        return super.damage(source, amount);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Enraged", enraged);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        enraged = nbt.getBoolean("Enraged");
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }
}
