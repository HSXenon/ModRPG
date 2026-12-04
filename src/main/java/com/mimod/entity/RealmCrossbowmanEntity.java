package com.mimod.entity;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Ballesteros de las Tierras del Vacío (base: saqueador). La ballesta sale encantada con probabilidad
 * {@code enchantChance} (carga rápida, multidisparo o perforación) y nunca se suelta al morir.
 * Si tienen {@code arrowPotion}, sus flechas llevan ese efecto.
 */
public class RealmCrossbowmanEntity extends PillagerEntity {
    @SuppressWarnings("unchecked")
    private static final RegistryKey<Enchantment>[] CROSSBOW_ENCHANTMENTS =
            new RegistryKey[]{Enchantments.QUICK_CHARGE, Enchantments.MULTISHOT, Enchantments.PIERCING};

    private final float enchantChance;
    private final @Nullable RegistryEntry<Potion> arrowPotion;

    public RealmCrossbowmanEntity(EntityType<? extends PillagerEntity> type, World world,
                                  float enchantChance, @Nullable RegistryEntry<Potion> arrowPotion) {
        super(type, world);
        this.enchantChance = enchantChance;
        this.arrowPotion = arrowPotion;
        this.experiencePoints = 12;
    }

    public static DefaultAttributeContainer.Builder createAttributes(double health, double speed) {
        return PillagerEntity.createPillagerAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void initEquipment(Random random, LocalDifficulty localDifficulty) {
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        if (random.nextFloat() < enchantChance) {
            var registry = getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT);
            RegistryKey<Enchantment> key = CROSSBOW_ENCHANTMENTS[random.nextInt(CROSSBOW_ENCHANTMENTS.length)];
            registry.getEntry(key).ifPresent(e -> crossbow.addEnchantment(e, 1 + random.nextInt(e.value().getMaxLevel())));
        }
        equipStack(EquipmentSlot.MAINHAND, crossbow);
        setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    /** Sin los encantamientos de dificultad de vanilla: solo cuenta {@code enchantChance}. */
    @Override
    protected void updateEnchantments(ServerWorldAccess world, Random random, LocalDifficulty localDifficulty) {
    }

    @Override
    public boolean canLead() {
        return false; // sin estandarte de capitán ni Mal Presagio
    }

    @Override
    public ItemStack getProjectileType(ItemStack stack) {
        if (arrowPotion == null) return super.getProjectileType(stack);
        ItemStack arrow = new ItemStack(Items.TIPPED_ARROW);
        arrow.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(arrowPotion));
        return arrow;
    }
}
