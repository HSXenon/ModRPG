package com.mimod.biome;

import com.mimod.entity.BossAbilities;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.item.ModItems;
import com.mimod.rpg.PlayerLevels;
import com.mimod.world.MobProgression;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * Jefes de las torres por bioma (ver {@link com.mimod.world.Dungeons}: cada altar de este fichero invoca a uno al
 * acercarte). Faraón de Arena (desierto), Colmillo de la Selva (selva), Bruja de la Ciénaga (pantano) y
 * Guardián Helado (nieve/taiga).
 */
public final class BiomeBosses {
    private BiomeBosses() {}

    public static final EntityType<SandPharaohEntity> SAND_PHARAOH = ModEntities.register("sand_pharaoh",
            EntityType.Builder.create(SandPharaohEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 2.7F).maxTrackingRange(12), 0xC2A05A, 0x5A3E1B);
    public static final EntityType<JungleFangEntity> JUNGLE_FANG = ModEntities.register("jungle_fang",
            EntityType.Builder.create(JungleFangEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 2.6F).maxTrackingRange(12), 0x2E6B2E, 0x173617);
    public static final EntityType<BogHagEntity> BOG_HAG = ModEntities.register("bog_hag",
            EntityType.Builder.create(BogHagEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 2.6F).maxTrackingRange(12), 0x4C5A3A, 0x8E6FB0);
    public static final EntityType<FrostWardenEntity> FROST_WARDEN = ModEntities.register("frost_warden",
            EntityType.Builder.create(FrostWardenEntity::new, SpawnGroup.MONSTER).dimensions(1.2F, 2.8F).maxTrackingRange(12), 0xBEE7F5, 0x5C7A8C);

    public static void init() {
        FabricDefaultAttributeRegistry.register(SAND_PHARAOH, SandPharaohEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(JUNGLE_FANG, JungleFangEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BOG_HAG, BogHagEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(FROST_WARDEN, FrostWardenEntity.createAttributes());
    }

    /** Botín extra al morir: más cristales y esmeraldas cuanta más dificultad tenga el mundo y más nivel quien lo mata. */
    private static void bonusLoot(HostileEntity boss, DamageSource source) {
        if (!(boss.getWorld() instanceof ServerWorld world)) return;
        int tier = MobProgression.tier(world);
        int level = source.getAttacker() instanceof PlayerEntity player ? PlayerLevels.stats(player).level() : 1;
        boss.dropStack(new ItemStack(ModItems.REFINING_CRYSTAL, 1 + tier / 2 + level / 20));
        boss.dropStack(new ItemStack(Items.EMERALD, 4 + tier * 2 + level / 5));
    }

    /** Faraón de Arena: ceguera al golpear; cada pocos segundos levanta una tormenta de arena a su alrededor. */
    public static class SandPharaohEntity extends HostileEntity {
        private static final int COOLDOWN = 140;
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.sand_pharaoh", Formatting.GOLD, BossBar.Color.YELLOW);
        private int stormCooldown = COOLDOWN;

        public SandPharaohEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 250;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 260).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10)
                    .add(EntityAttributes.GENERIC_ARMOR, 6).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.26)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0), this);
            return hit;
        }

        private void sandstorm(ServerWorld world) {
            BossAbilities.shockwave(this, world, 5.0, 5F, 0.6, 0.3);
            for (PlayerEntity player : BossAbilities.playersAround(this, world, 5.0)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0), this);
            }
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                BossBarSupport.summon(world, this, EntityType.HUSK, 2);
                addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 0));
            }
            if (BossBarSupport.phaseTwo(this) && stormCooldown > COOLDOWN / 2) stormCooldown = COOLDOWN / 2;
            if (--stormCooldown <= 0) {
                sandstorm(world);
                stormCooldown = BossBarSupport.phaseTwo(this) ? COOLDOWN / 2 : COOLDOWN;
            }
        }

        @Override
        protected void dropLoot(DamageSource source, boolean causedByPlayer) {
            super.dropLoot(source, causedByPlayer);
            bonusLoot(this, source);
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_HUSK_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_HUSK_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_HUSK_DEATH; }
    }

    /** Colmillo de la Selva: veneno al golpear; de cuando en cuando un salto venenoso en área. */
    public static class JungleFangEntity extends HostileEntity {
        private static final int COOLDOWN = 120;
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.jungle_fang", Formatting.DARK_GREEN, BossBar.Color.GREEN);
        private int poisonCooldown = COOLDOWN;

        public JungleFangEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 240;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 240).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 11)
                    .add(EntityAttributes.GENERIC_ARMOR, 4).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.7));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80, 0), this);
            return hit;
        }

        private void venomousLeap(ServerWorld world) {
            BossAbilities.shockwave(this, world, 4.5, 4F, 0.8, 0.4);
            for (PlayerEntity player : BossAbilities.playersAround(this, world, 4.5)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0), this);
            }
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                BossBarSupport.summon(world, this, EntityType.SPIDER, 2);
                addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 1));
            }
            if (BossBarSupport.phaseTwo(this) && poisonCooldown > COOLDOWN / 2) poisonCooldown = COOLDOWN / 2;
            if (--poisonCooldown <= 0) {
                venomousLeap(world);
                poisonCooldown = BossBarSupport.phaseTwo(this) ? COOLDOWN / 2 : COOLDOWN;
            }
        }

        @Override
        protected void dropLoot(DamageSource source, boolean causedByPlayer) {
            super.dropLoot(source, causedByPlayer);
            bonusLoot(this, source);
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_SPIDER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_SPIDER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_SPIDER_DEATH; }
    }

    /** Bruja de la Ciénaga: veneno y náusea al golpear; suelta nieblas tóxicas periódicas. */
    public static class BogHagEntity extends HostileEntity {
        private static final int COOLDOWN = 130;
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.bog_hag", Formatting.DARK_GREEN, BossBar.Color.GREEN);
        private int fogCooldown = COOLDOWN;

        public BogHagEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 230;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 230).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9)
                    .add(EntityAttributes.GENERIC_ARMOR, 5).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) {
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0), this);
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 60, 0), this);
            }
            return hit;
        }

        private void toxicFog(ServerWorld world) {
            BossAbilities.shockwave(this, world, 6.0, 3F, 0.4, 0.2);
            for (PlayerEntity player : BossAbilities.playersAround(this, world, 6.0)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0), this);
            }
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                BossBarSupport.summon(world, this, EntityType.WITCH, 2);
                addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, StatusEffectInstance.INFINITE, 0));
            }
            if (BossBarSupport.phaseTwo(this) && fogCooldown > COOLDOWN / 2) fogCooldown = COOLDOWN / 2;
            if (--fogCooldown <= 0) {
                toxicFog(world);
                fogCooldown = BossBarSupport.phaseTwo(this) ? COOLDOWN / 2 : COOLDOWN;
            }
        }

        @Override
        protected void dropLoot(DamageSource source, boolean causedByPlayer) {
            super.dropLoot(source, causedByPlayer);
            bonusLoot(this, source);
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_WITCH_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_WITCH_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_WITCH_DEATH; }
    }

    /** Guardián Helado: lentitud al golpear; ventiscas periódicas que ralentizan y entorpecen al minar. */
    public static class FrostWardenEntity extends HostileEntity {
        private static final int COOLDOWN = 150;
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.frost_warden", Formatting.AQUA, BossBar.Color.BLUE);
        private int blizzardCooldown = COOLDOWN;

        public FrostWardenEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 270;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 280).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 11)
                    .add(EntityAttributes.GENERIC_ARMOR, 8).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.7).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
            return hit;
        }

        private void blizzard(ServerWorld world) {
            BossAbilities.shockwave(this, world, 5.5, 4F, 0.5, 0.2);
            for (PlayerEntity player : BossAbilities.playersAround(this, world, 5.5)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1), this);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 100, 0), this);
            }
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) {
                BossBarSupport.summon(world, this, EntityType.STRAY, 2);
                addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
            }
            if (BossBarSupport.phaseTwo(this) && blizzardCooldown > COOLDOWN / 2) blizzardCooldown = COOLDOWN / 2;
            if (--blizzardCooldown <= 0) {
                blizzard(world);
                blizzardCooldown = BossBarSupport.phaseTwo(this) ? COOLDOWN / 2 : COOLDOWN;
            }
        }

        @Override
        protected void dropLoot(DamageSource source, boolean causedByPlayer) {
            super.dropLoot(source, causedByPlayer);
            bonusLoot(this, source);
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_STRAY_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_STRAY_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_STRAY_DEATH; }
    }
}
