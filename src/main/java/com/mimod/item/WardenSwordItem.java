package com.mimod.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Espada del Warden: +15 % de daño contra el Warden. */
public class WardenSwordItem extends SwordItem {
    public static final float WARDEN_BONUS = 1.15F;

    public WardenSwordItem(ToolMaterial material, Settings settings) {
        super(material, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.warden_sword").formatted(Formatting.DARK_AQUA));
        super.appendTooltip(stack, context, tooltip, type);
    }

    /** Llamado desde LivingEntityMixin: solo golpes directos con la espada en la mano. */
    public static float boostDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount > 0 && target instanceof WardenEntity && source.isDirect() && source.getAttacker() instanceof LivingEntity attacker
                && attacker.getMainHandStack().getItem() instanceof WardenSwordItem) {
            return amount * WARDEN_BONUS;
        }
        return amount;
    }
}
