package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** Ofrenda: clic derecho en el suelo invoca al jefe (en su dimensión, si tiene una). */
public class BossSummonItem extends Item {
    private final Supplier<EntityType<?>> boss;
    private final @Nullable RegistryKey<World> dimension;

    public BossSummonItem(Supplier<EntityType<?>> boss, @Nullable RegistryKey<World> dimension, Settings settings) {
        super(settings);
        this.boss = boss;
        this.dimension = dimension;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world)) return ActionResult.SUCCESS;
        if (dimension != null && world.getRegistryKey() != dimension) {
            if (context.getPlayer() != null) context.getPlayer().sendMessage(Text.translatable("message.mimod.summon_wrong_dimension").formatted(Formatting.GRAY), true);
            return ActionResult.FAIL;
        }
        if (boss.get().spawn(world, context.getBlockPos().up(), SpawnReason.MOB_SUMMONED) == null) return ActionResult.FAIL;
        context.getStack().decrementUnlessCreative(1, context.getPlayer());
        world.playSound(null, context.getBlockPos(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0F, 0.8F);
        return ActionResult.CONSUME;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(getTranslationKey() + ".desc").formatted(Formatting.GRAY));
    }
}
