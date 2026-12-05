package com.mimod.item;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Armadura del Wither: quien te golpea recibe Marchitamiento 2 s (nivel II con el set completo). */
public class WitherArmorItem extends ArmorItem {
    public static final int WITHER_TICKS = 40;

    public WitherArmorItem(RegistryEntry<ArmorMaterial> material, Type type, Settings settings) {
        super(material, type, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.wither_armor").formatted(Formatting.DARK_GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }

    static void registerRetaliation() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseTaken, taken, blocked) -> {
            if (blocked || !(source.getAttacker() instanceof LivingEntity attacker) || attacker == entity) return;
            int pieces = ArmorSets.count(entity, WitherArmorItem.class);
            if (pieces > 0) attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, WITHER_TICKS, pieces == 4 ? 1 : 0), entity);
        });
    }
}
