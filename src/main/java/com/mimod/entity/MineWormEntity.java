package com.mimod.entity;

import com.mimod.DragonRealmMod;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/** Gusano de mina: vive bajo tierra en todas las dimensiones; su aspecto (y su botín) depende de la dimensión. */
public class MineWormEntity extends HostileEntity {
    public enum Variant {
        OVERWORLD("minecraft:overworld"), NETHER("minecraft:the_nether"), END("minecraft:the_end"),
        VOID_LANDS("mimod:void_lands"), DRAGON_REALM("mimod:dragon_realm"), SCULK_ABYSS("mimod:sculk_abyss");

        public final Identifier dimension;

        Variant(String dimension) {
            this.dimension = Identifier.of(dimension);
        }

        public String id() {
            return name().toLowerCase();
        }

        public static Variant of(RegistryKey<World> world) {
            for (Variant v : values()) if (v.dimension.equals(world.getValue())) return v;
            return OVERWORLD;
        }
    }

    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(MineWormEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public MineWormEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 3;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0);
    }

    public Variant getVariant() {
        return Variant.values()[Math.floorMod(dataTracker.get(VARIANT), Variant.values().length)];
    }

    public void setVariant(Variant variant) {
        dataTracker.set(VARIANT, variant.ordinal());
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(3, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.add(5, new WanderAroundGoal(this, 0.8));
        goalSelector.add(6, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
        setVariant(Variant.of(world.toServerWorld().getRegistryKey()));
        return super.initialize(world, difficulty, reason, data);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("Variant", getVariant().id());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        for (Variant v : Variant.values()) if (v.id().equals(nbt.getString("Variant"))) setVariant(v);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.entity.damage.DamageSource source) {
        return SoundEvents.ENTITY_SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SILVERFISH_DEATH;
    }

    public static Identifier texture(Variant variant) {
        return Identifier.of(DragonRealmMod.MOD_ID, "textures/entity/mine_worm_" + variant.id() + ".png");
    }
}
