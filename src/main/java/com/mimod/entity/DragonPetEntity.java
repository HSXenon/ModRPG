package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.goal.AttackWithOwnerGoal;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SitGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TrackOwnerAttackerGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Cría de dragón abisal: mascota que sale de un huevo. Sube de nivel (1 a 10) matando o comiendo carne:
 * más vida, más daño y más tamaño. A nivel 10 es adulto y se puede montar: vuela hacia donde miras.
 * Clic derecho = sentarse/levantarse; con carne = comer; a nivel 10, clic derecho sin agacharse = montar.
 */
public class DragonPetEntity extends TameableEntity {
    public static final int MAX_LEVEL = 10;
    private static final TrackedData<Integer> LEVEL = DataTracker.registerData(DragonPetEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private int xp;

    public DragonPetEntity(EntityType<? extends TameableEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 28.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_SCALE, 0.4);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(LEVEL, 1);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new SitGoal(this));
        goalSelector.add(4, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(6, new FollowOwnerGoal(this, 1.1, 8.0F, 2.0F));
        goalSelector.add(8, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(9, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(10, new LookAroundGoal(this));
        targetSelector.add(1, new TrackOwnerAttackerGoal(this));
        targetSelector.add(2, new AttackWithOwnerGoal(this));
    }

    public int getLevel() {
        return dataTracker.get(LEVEL);
    }

    public int xpToNext() {
        return 40 * getLevel();
    }

    /** Vida 20 + 8/nivel, daño 3 + 1/nivel, tamaño 0.4 → 1.0. */
    public void setLevel(int level) {
        level = Math.max(1, Math.min(MAX_LEVEL, level));
        dataTracker.set(LEVEL, level);
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(20 + 8 * level);
        getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(3 + level);
        getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(0.4 + 0.6 * (level - 1) / (MAX_LEVEL - 1));
    }

    public void addXp(int amount) {
        if (getLevel() >= MAX_LEVEL) return;
        xp += amount;
        while (getLevel() < MAX_LEVEL && xp >= xpToNext()) {
            xp -= xpToNext();
            setLevel(getLevel() + 1);
            setHealth(getMaxHealth());
            if (getWorld() instanceof ServerWorld world) {
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getBodyY(0.8), getZ(), 20, 0.6, 0.5, 0.6, 0.1);
                world.playSound(null, getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 1.0F, 0.8F);
                if (getOwner() instanceof PlayerEntity owner) {
                    owner.sendMessage(Text.translatable(getLevel() == MAX_LEVEL ? "message.mimod.pet_adult" : "message.mimod.pet_level", getLevel())
                            .formatted(Formatting.GOLD), true);
                }
            }
        }
    }

    @Override
    public boolean onKilledOther(ServerWorld world, LivingEntity other) {
        addXp(Math.max(5, (int) other.getMaxHealth()));
        return super.onKilledOther(world, other);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!isOwner(player)) return super.interactMob(player, hand);
        if (stack.isIn(net.minecraft.registry.tag.ItemTags.MEAT)) {
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                heal(6);
                addXp(15);
                playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 0.8F);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (stack.isEmpty() && getLevel() >= MAX_LEVEL && !player.isSneaking()) {
            if (!getWorld().isClient) {
                setSitting(false);
                player.startRiding(this);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (stack.isEmpty()) {
            if (!getWorld().isClient) {
                setSitting(!isSitting());
                setInSittingPose(isSitting());
                getNavigation().stop();
                setTarget(null);
            }
            return ActionResult.success(getWorld().isClient);
        }
        return super.interactMob(player, hand);
    }

    // ------------------------------------------------------------ montura voladora

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof PlayerEntity player && isOwner(player) ? player : null;
    }

    @Override
    protected void tickControlled(PlayerEntity rider, Vec3d input) {
        super.tickControlled(rider, input);
        setRotation(rider.getYaw(), rider.getPitch() * 0.5F);
        prevYaw = bodyYaw = headYaw = getYaw();
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity rider, Vec3d input) {
        return new Vec3d(rider.sidewaysSpeed * 0.5, 0, rider.forwardSpeed);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity rider) {
        return 0.6F;
    }

    /** Montado: vuela en la dirección de la mirada del jinete (mira arriba para subir, abajo para bajar). */
    @Override
    public void travel(Vec3d input) {
        if (!flyRidden(this, input)) super.travel(input);
    }

    /** Vuelo montado (dragón y grifo): devuelve false si nadie lo controla. */
    public static boolean flyRidden(MobEntity mount, Vec3d input) {
        if (!(mount.getControllingPassenger() instanceof PlayerEntity rider)) return false;
        Vec3d look = rider.getRotationVector();
        Vec3d push = look.multiply(input.z * 0.9).add(look.crossProduct(new Vec3d(0, 1, 0)).normalize().multiply(-input.x * 0.5));
        mount.setVelocity(mount.getVelocity().multiply(0.8).add(push.multiply(0.2)));
        mount.move(MovementType.SELF, mount.getVelocity());
        mount.fallDistance = 0;
        return true;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    // ------------------------------------------------------------ guardado y resto

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("PetLevel", getLevel());
        nbt.putInt("PetXp", xp);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setLevel(nbt.getInt("PetLevel"));
        xp = nbt.getInt("PetXp");
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_PARROT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_PHANTOM_DEATH; }
    @Override public float getSoundPitch() { return 1.6F - 0.06F * getLevel(); }
}
