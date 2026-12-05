package com.mimod.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;

/** Cuenta las piezas de un tipo de armadura que lleva puestas una entidad. */
public final class ArmorSets {
    private ArmorSets() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static int count(LivingEntity entity, Class<?> armorClass) {
        int pieces = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (armorClass.isInstance(entity.getEquippedStack(slot).getItem())) pieces++;
        }
        return pieces;
    }
}
