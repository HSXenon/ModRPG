package com.mimod.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/** Armadura del Warden: mejor que la netherita; el casco quita la Oscuridad del Warden y del sculk. */
public class WardenArmorItem extends ArmorItem {
    public WardenArmorItem(RegistryEntry<ArmorMaterial> material, Type type, Settings settings) {
        super(material, type, settings);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && getType() == Type.HELMET && entity instanceof LivingEntity living
                && living.getEquippedStack(EquipmentSlot.HEAD) == stack && living.hasStatusEffect(StatusEffects.DARKNESS)) {
            living.removeStatusEffect(StatusEffects.DARKNESS);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        if (getType() == Type.HELMET) tooltip.add(Text.translatable("tooltip.mimod.warden_helmet").formatted(Formatting.DARK_AQUA));
        super.appendTooltip(stack, context, tooltip, type);
    }
}
