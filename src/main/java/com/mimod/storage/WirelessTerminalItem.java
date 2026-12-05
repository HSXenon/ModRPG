package com.mimod.storage;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.List;

/** Mando inalámbrico: Mayúsculas + clic derecho en un terminal lo enlaza; luego clic derecho lo abre desde lejos. */
public class WirelessTerminalItem extends Item {
    public WirelessTerminalItem(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isSneaking() || !context.getWorld().getBlockState(context.getBlockPos()).isOf(Storage.TERMINAL)) {
            return ActionResult.PASS;
        }
        if (!context.getWorld().isClient) {
            context.getStack().set(Storage.LINKED_TERMINAL, GlobalPos.create(context.getWorld().getRegistryKey(), context.getBlockPos()));
            player.sendMessage(Text.translatable("message.mimod.terminal_linked").formatted(Formatting.GREEN), true);
        }
        return ActionResult.success(context.getWorld().isClient);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        GlobalPos link = stack.get(Storage.LINKED_TERMINAL);
        if (world.isClient) return link == null ? TypedActionResult.fail(stack) : TypedActionResult.success(stack, true);
        if (link == null) {
            player.sendMessage(Text.translatable("message.mimod.terminal_unlinked").formatted(Formatting.GRAY), true);
        } else if (!link.dimension().equals(world.getRegistryKey())) {
            player.sendMessage(Text.translatable("message.mimod.terminal_other_dimension").formatted(Formatting.RED), true);
        } else if (!world.getBlockState(link.pos()).isOf(Storage.TERMINAL)) {
            player.sendMessage(Text.translatable("message.mimod.terminal_missing").formatted(Formatting.RED), true);
        } else {
            Storage.open(player, world, link.pos(), true);
            return TypedActionResult.success(stack);
        }
        return TypedActionResult.fail(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        GlobalPos link = stack.get(Storage.LINKED_TERMINAL);
        tooltip.add(link == null ? Text.translatable("tooltip.mimod.wireless.unlinked").formatted(Formatting.GRAY)
                : Text.translatable("tooltip.mimod.wireless.linked", link.pos().getX(), link.pos().getY(), link.pos().getZ()).formatted(Formatting.AQUA));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return stack.contains(Storage.LINKED_TERMINAL);
    }
}
