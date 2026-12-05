package com.mimod.artifact;

import com.mimod.item.CraftRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Artefacto: puesto en su ranura sube la vida máxima; cada nivel de rareza añade un 15 %. */
public class ArtifactItem extends Item {
    public final ArtifactSlot slot;
    private final int baseHealth;

    public ArtifactItem(ArtifactSlot slot, int baseHealth, Settings settings) {
        super(settings.maxCount(1));
        this.slot = slot;
        this.baseHealth = baseHealth;
    }

    /** Puntos de vida (2 = un corazón) que da este objeto concreto. */
    public static int health(ItemStack stack) {
        if (!(stack.getItem() instanceof ArtifactItem artifact)) return 0;
        return Math.round(artifact.baseHealth * (1 + 0.15F * CraftRarity.of(stack).ordinal()));
    }

    /** "3" o "2.5" corazones. */
    public static String hearts(int health) {
        return health % 2 == 0 ? String.valueOf(health / 2) : String.valueOf(health / 2.0);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("artifact.mimod.health", hearts(health(stack))).formatted(Formatting.RED));
        tooltip.add(Text.translatable("artifact.mimod.slot", slot.label()).formatted(Formatting.GRAY));
    }
}
