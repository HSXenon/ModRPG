package com.mimod.gem;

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

/** Clic derecho con el arma o armadura en la otra mano: la encaja si queda hueco. */
public class GemItem extends Item {
    public final Gems.Type type;

    public GemItem(Gems.Type type, Settings settings) {
        super(settings);
        this.type = type;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack gem = player.getStackInHand(hand);
        ItemStack target = player.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (world.isClient) return TypedActionResult.success(gem, true);
        if (!Gems.socket(target, type)) {
            player.sendMessage(Text.translatable("message.mimod.socket_fail").formatted(Formatting.GRAY), true);
            return TypedActionResult.fail(gem);
        }
        gem.decrementUnlessCreative(1, player);
        world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, SoundCategory.PLAYERS, 1.0F, 1.4F);
        player.sendMessage(Text.translatable("message.mimod.socketed", type.title()), true);
        return TypedActionResult.success(gem, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("gem.mimod." + this.type.id + ".desc").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.mimod.gem_use").formatted(Formatting.DARK_GRAY));
    }
}
