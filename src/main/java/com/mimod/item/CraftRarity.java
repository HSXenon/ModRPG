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
 * Más rareza = menos enfriamiento de las habilidades y más probabilidad de que una espada fabricada tenga habilidad.
 * Se sube con el Cristal de refinamiento (si la espada no tenía habilidad, se vuelve a tirar con la nueva rareza).
 */
public enum CraftRarity {
    COMMON(Formatting.WHITE, 50, 1.0F, 0.25F),
    UNCOMMON(Formatting.GREEN, 28, 0.85F, 0.45F),
    RARE(Formatting.AQUA, 14, 0.7F, 0.7F),
    EPIC(Formatting.LIGHT_PURPLE, 6, 0.55F, 1.0F),
    MYTHIC(Formatting.GOLD, 2, 0.4F, 1.0F);

    public static final ComponentType<Integer> COMPONENT = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "craft_rarity"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, 4)).packetCodec(PacketCodecs.VAR_INT).build());
    /** Si la espada tiene habilidad de clic derecho. Sin el componente (botín, creativo, espadas antiguas) sí la tiene. */
    public static final ComponentType<Boolean> ABILITY = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "has_ability"),
            ComponentType.<Boolean>builder().codec(Codec.BOOL).packetCodec(PacketCodecs.BOOL).build());
    private static final int TOTAL_WEIGHT = 100;

    public final Formatting color;
    public final int weight;
    public final float cooldownMultiplier;
    public final float abilityChance;

    CraftRarity(Formatting color, int weight, float cooldownMultiplier, float abilityChance) {
        this.color = color;
        this.weight = weight;
        this.cooldownMultiplier = cooldownMultiplier;
        this.abilityChance = abilityChance;
    }

    public static boolean hasAbility(ItemStack stack) {
        return stack.getOrDefault(ABILITY, true);
    }

    /** Tira la habilidad de una espada según su rareza actual. */
    private static void rollAbility(ItemStack stack, Random random) {
        if (SwordAbilities.of(stack.getItem()) == null) return;
        stack.set(ABILITY, random.nextFloat() < of(stack).abilityChance);
        if (hasAbility(stack)) SwordAbilities.roll(stack, random, false);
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
        if (canHave(stack) && !stack.contains(COMPONENT)) {
            stack.set(COMPONENT, roll(random).ordinal());
            rollAbility(stack, random);
        }
    }

    /** Sube un nivel; devuelve false si ya es mítica o no admite rareza. Una espada sin habilidad vuelve a tirarla; con habilidad
     * tira otra y se queda con ella si no es de categoría más baja. */
    public static boolean upgrade(ItemStack stack, Random random) {
        if (!canHave(stack) || of(stack) == MYTHIC) return false;
        stack.set(COMPONENT, of(stack).ordinal() + 1);
        if (!hasAbility(stack)) rollAbility(stack, random);
        else SwordAbilities.roll(stack, random, true);
        return true;
    }

    static void init() {}
}
