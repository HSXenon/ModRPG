package com.mimod.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Con el cristal en una mano, sube un nivel la rareza del objeto de la otra mano. */
public class RefiningCrystalItem extends Item {
    public RefiningCrystalItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack crystal = player.getStackInHand(hand);
        ItemStack target = player.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (!CraftRarity.canHave(target) || CraftRarity.of(target) == CraftRarity.MYTHIC) {
            if (!world.isClient) player.sendMessage(Text.translatable("message.mimod.refine_fail").formatted(Formatting.GRAY), true);
            return TypedActionResult.fail(crystal);
        }
        if (!world.isClient) {
            CraftRarity.upgrade(target, world.random);
            crystal.decrementUnlessCreative(1, player);
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.0F, 1.2F);
            player.sendMessage(Text.translatable("message.mimod.refined", CraftRarity.of(target).label()), true);
        }
        return TypedActionResult.success(crystal, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.refining_crystal").formatted(Formatting.GRAY));
    }
}
