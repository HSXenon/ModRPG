package com.mimod.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Espada del dragón: +30 % de daño contra los enemigos de las Tierras del Vacío ({@code mimod:realm_enemies}). */
public class DragonSwordItem extends SwordItem {
    public static final float REALM_ENEMY_BONUS = 1.3F;

    public DragonSwordItem(ToolMaterial material, Settings settings) {
        super(material, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.dragon_sword").formatted(Formatting.GOLD));
        super.appendTooltip(stack, context, tooltip, type);
    }

    /** Llamado desde LivingEntityMixin: solo golpes directos cuerpo a cuerpo con la espada en la mano. */
    public static float boostDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount > 0 && source.isDirect() && source.getAttacker() instanceof LivingEntity attacker
                && attacker.getMainHandStack().getItem() instanceof DragonSwordItem
                && target.getType().isIn(VoidArmorItem.REALM_ENEMIES)) {
            return amount * REALM_ENEMY_BONUS;
        }
        return amount;
    }
}
