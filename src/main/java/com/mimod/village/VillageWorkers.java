package com.mimod.village;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import java.util.Locale;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.AttackWithOwnerGoal;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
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
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/**
 * Herrero (repara armas y armaduras con hierro) y trabajadores contratables (granjero, minero, guardia,
 * leñador, comerciante): se contratan pagando esmeraldas en la mano, siguen al jugador y cada 30 s le dan
 * un pequeño beneficio según su rol (el guardia, en vez de regalos, se cura cerca del dueño).
 */
public final class VillageWorkers {
    private VillageWorkers() {}

    public enum Role {
        FARMER(20, Items.WHEAT, 20, 2, 0), MINER(24, Items.RAW_IRON, 20, 2, 0), GUARD(32, null, 40, 7, 6),
        LUMBERJACK(20, Items.OAK_LOG, 20, 2, 0), MERCHANT(28, Items.EMERALD, 20, 2, 0);

        public final int cost;
        public final Item gift;
        public final double health, damage, armor;

        Role(int cost, Item gift, double health, double damage, double armor) {
            this.cost = cost;
            this.gift = gift;
            this.health = health;
            this.damage = damage;
            this.armor = armor;
        }

        public DefaultAttributeContainer.Builder attributes() {
            return TameableEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                    .add(EntityAttributes.GENERIC_ARMOR, armor).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24);
        }
    }

    public static final EntityType<BlacksmithEntity> BLACKSMITH = ModEntities.register("blacksmith",
            EntityType.Builder.create(BlacksmithEntity::new, SpawnGroup.MISC).dimensions(0.6F, 1.95F).maxTrackingRange(8), 0x4A4A52, 0xC0401E);
    public static final EntityType<HiredWorkerEntity> HIRED_WORKER = ModEntities.register("hired_worker",
            EntityType.Builder.create(HiredWorkerEntity::new, SpawnGroup.MISC).dimensions(0.6F, 1.95F).maxTrackingRange(10), 0x7A5A34, 0xE8C080);

    public static void init() {
        FabricDefaultAttributeRegistry.register(BLACKSMITH, PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3));
        FabricDefaultAttributeRegistry.register(HIRED_WORKER, Role.FARMER.attributes());
    }

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    /** Herrero: repara durabilidad a cambio de lingotes de hierro (1 lingote = 4 puntos). */
    public static class BlacksmithEntity extends PathAwareEntity {
        public BlacksmithEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
            setPersistent();
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(6, new WanderAroundFarGoal(this, 0.5));
            goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(8, new LookAroundGoal(this));
        }

        public void repair(PlayerEntity player, ItemStack stack) {
            int damage = stack.getDamage();
            if (damage <= 0) {
                player.sendMessage(Text.translatable("blacksmith.mimod.full").formatted(Formatting.GRAY), true);
                return;
            }
            int cost = Math.max(1, damage / 4);
            int available = player.isCreative() ? cost : player.getInventory().count(Items.IRON_INGOT);
            if (available <= 0) {
                player.sendMessage(Text.translatable("blacksmith.mimod.cost", cost).formatted(Formatting.GRAY), true);
                return;
            }
            int paid = Math.min(cost, available);
            if (!player.isCreative()) {
                for (int i = 0, left = paid; i < player.getInventory().size() && left > 0; i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (!s.isOf(Items.IRON_INGOT)) continue;
                    int take = Math.min(left, s.getCount());
                    s.decrement(take);
                    left -= take;
                }
            }
            stack.setDamage(Math.max(0, damage - paid * 4));
            player.sendMessage(Text.translatable("blacksmith.mimod.repaired").formatted(Formatting.GREEN), true);
            playSound(SoundEvents.BLOCK_ANVIL_USE, 1F, 1F);
        }

        @Override
        protected ActionResult interactMob(PlayerEntity player, Hand hand) {
            if (getWorld().isClient) return ActionResult.SUCCESS;
            ItemStack stack = player.getStackInHand(hand);
            if (stack.isDamageable()) repair(player, stack);
            else player.sendMessage(Text.translatable("blacksmith.mimod.hello").formatted(Formatting.GRAY), true);
            return ActionResult.CONSUME;
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_VILLAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_VILLAGER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_VILLAGER_DEATH; }
    }

    /** Trabajador contratable: se paga en esmeraldas, sigue al dueño y cada 30 s le da un beneficio de su rol. */
    public static class HiredWorkerEntity extends TameableEntity {
        private static final TrackedData<Integer> ROLE = DataTracker.registerData(HiredWorkerEntity.class, TrackedDataHandlerRegistry.INTEGER);
        private int giftCooldown = 600;

        public HiredWorkerEntity(EntityType<? extends TameableEntity> type, World world) {
            super(type, world);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {
            super.initDataTracker(builder);
            builder.add(ROLE, 0);
        }

        public Role role() {
            return Role.values()[Math.floorMod(dataTracker.get(ROLE), Role.values().length)];
        }

        public void setRole(Role role) {
            dataTracker.set(ROLE, role.ordinal());
        }

        public Identifier texture() {
            return id("textures/entity/hired_worker_" + role().name().toLowerCase(Locale.ROOT) + ".png");
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putString("Role", role().name());
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            if (nbt.contains("Role")) {
                try {
                    setRole(Role.valueOf(nbt.getString("Role")));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        @Override
        public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
            setRole(Role.values()[random.nextInt(Role.values().length)]);
            return super.initialize(world, difficulty, reason, data);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new SitGoal(this));
            goalSelector.add(3, new MeleeAttackGoal(this, 1.2, true));
            goalSelector.add(5, new FollowOwnerGoal(this, 1.1, 10.0F, 3.0F));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.8));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new TrackOwnerAttackerGoal(this));
            targetSelector.add(2, new AttackWithOwnerGoal(this));
            targetSelector.add(3, new RevengeGoal(this));
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (isTamed() && --giftCooldown <= 0) {
                giftCooldown = 600;
                if (getOwner() instanceof ServerPlayerEntity owner && owner.isAlive() && squaredDistanceTo(owner) < 400) {
                    if (role().gift != null) owner.getInventory().offerOrDrop(new ItemStack(role().gift, 2 + random.nextInt(3)));
                    else if (getHealth() < getMaxHealth()) heal(4);
                }
            }
        }

        /** Contrata al trabajador si el jugador paga el coste en esmeraldas (o es creativo); devuelve si se contrató. */
        public boolean hire(PlayerEntity player) {
            if (isTamed() || (!player.isCreative() && player.getInventory().count(Items.EMERALD) < role().cost)) return false;
            if (!player.isCreative()) {
                for (int i = 0, left = role().cost; i < player.getInventory().size() && left > 0; i++) {
                    ItemStack s = player.getInventory().getStack(i);
                    if (!s.isOf(Items.EMERALD)) continue;
                    int take = Math.min(left, s.getCount());
                    s.decrement(take);
                    left -= take;
                }
            }
            setOwner(player);
            getNavigation().stop();
            getWorld().sendEntityStatus(this, (byte) 7);
            player.sendMessage(Text.translatable("hired_worker.mimod.hired",
                    Text.translatable("hired_worker.mimod." + role().name().toLowerCase(Locale.ROOT))).formatted(Formatting.GREEN), true);
            return true;
        }

        @Override
        public ActionResult interactMob(PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            boolean client = getWorld().isClient;
            if (!isTamed() && stack.isOf(Items.EMERALD)) {
                if (!client) hire(player);
                return ActionResult.success(client);
            }
            if (isTamed() && isOwner(player) && stack.isEmpty()) {
                if (!client) {
                    setSitting(!isSitting());
                    setInSittingPose(isSitting());
                    getNavigation().stop();
                    setTarget(null);
                }
                return ActionResult.success(client);
            }
            return super.interactMob(player, hand);
        }

        @Override
        public TameableEntity createChild(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.passive.PassiveEntity mate) {
            return null;
        }

        @Override
        public boolean canBreedWith(net.minecraft.entity.passive.AnimalEntity other) {
            return false;
        }

        @Override
        public boolean isBreedingItem(ItemStack stack) {
            return false;
        }
    }
}
