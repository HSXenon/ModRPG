package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

/**
 * Rareza de fabricación: todo objeto no apilable fabricado (mesa de trabajo o herrería) recibe una al azar.
 * Más rareza = menos enfriamiento de las habilidades. Se sube con el Cristal de refinamiento.
 */
public enum CraftRarity {
    COMMON(Formatting.WHITE, 50, 1.0F),
    UNCOMMON(Formatting.GREEN, 28, 0.85F),
    RARE(Formatting.AQUA, 14, 0.7F),
    EPIC(Formatting.LIGHT_PURPLE, 6, 0.55F),
    MYTHIC(Formatting.GOLD, 2, 0.4F);

    public static final ComponentType<Integer> COMPONENT = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "craft_rarity"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, 4)).packetCodec(PacketCodecs.VAR_INT).build());
    private static final int TOTAL_WEIGHT = 100;

    public final Formatting color;
    public final int weight;
    public final float cooldownMultiplier;

    CraftRarity(Formatting color, int weight, float cooldownMultiplier) {
        this.color = color;
        this.weight = weight;
        this.cooldownMultiplier = cooldownMultiplier;
    }

    public Text label() {
        return Text.translatable("rarity.mimod." + name().toLowerCase()).formatted(color, Formatting.BOLD);
    }

    public static CraftRarity of(ItemStack stack) {
        return values()[stack.getOrDefault(COMPONENT, 0)];
    }

    public static boolean canHave(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxCount() == 1;
    }

    public static CraftRarity roll(Random random) {
        int r = random.nextInt(TOTAL_WEIGHT);
        for (CraftRarity rarity : values()) {
            if ((r -= rarity.weight) < 0) return rarity;
        }
        return COMMON;
    }

    /** Llamado al fabricar: no cambia la rareza que ya tenga (p. ej. diamante → netherita en la herrería). */
    public static void assignOnCraft(ItemStack stack, Random random) {
        if (canHave(stack) && !stack.contains(COMPONENT)) stack.set(COMPONENT, roll(random).ordinal());
    }

    /** Sube un nivel; devuelve false si ya es mítica o no admite rareza. */
    public static boolean upgrade(ItemStack stack) {
        if (!canHave(stack) || of(stack) == MYTHIC) return false;
        stack.set(COMPONENT, of(stack).ordinal() + 1);
        return true;
    }

    static void init() {}
}
