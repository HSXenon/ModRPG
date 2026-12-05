package com.mimod.quest;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Libro de misiones: clic derecho abre la pantalla de misiones (la registra el cliente en {@link #openScreen}). */
public class QuestBookItem extends Item {
    public static Runnable openScreen = () -> {};

    public QuestBookItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (world.isClient) openScreen.run();
        return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
    }
}
