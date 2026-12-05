package com.mimod.entity;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Dimensión de la que es una criatura con aspecto propio en cada una (gusano de mina, cíclope). */
public enum DimensionVariant {
    OVERWORLD("minecraft:overworld"), NETHER("minecraft:the_nether"), END("minecraft:the_end"),
    VOID_LANDS("mimod:void_lands"), DRAGON_REALM("mimod:dragon_realm"), SCULK_ABYSS("mimod:sculk_abyss");

    public final Identifier dimension;

    DimensionVariant(String dimension) {
        this.dimension = Identifier.of(dimension);
    }

    public String id() {
        return name().toLowerCase();
    }

    public static DimensionVariant of(RegistryKey<World> world) {
        for (DimensionVariant v : values()) if (v.dimension.equals(world.getValue())) return v;
        return OVERWORLD;
    }
}
