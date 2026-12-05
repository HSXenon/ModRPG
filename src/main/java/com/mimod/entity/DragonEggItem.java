package com.mimod.entity;

import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

import java.util.List;

/** Huevo de dragón abisal: en el suelo nace una cría ya domesticada por quien lo usa. */
public class DragonEggItem extends Item {
    public DragonEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world) || context.getPlayer() == null) return ActionResult.SUCCESS;
        DragonPetEntity pet = ModEntities.DRAGON_PET.spawn(world, context.getBlockPos().up(), SpawnReason.SPAWN_EGG);
        if (pet == null) return ActionResult.FAIL;
        pet.setOwner(context.getPlayer());
        pet.setLevel(1);
        pet.setHealth(pet.getMaxHealth());
        context.getStack().decrementUnlessCreative(1, context.getPlayer());
        world.playSound(null, context.getBlockPos(), SoundEvents.ENTITY_TURTLE_EGG_HATCH, SoundCategory.NEUTRAL, 1.0F, 0.8F);
        return ActionResult.CONSUME;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.mimod.abyssal_egg.desc").formatted(Formatting.GRAY));
    }
}
