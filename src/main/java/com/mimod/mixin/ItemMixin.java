package com.mimod.mixin;

import com.mimod.item.CraftRarity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rareza al fabricar (mesa de trabajo, shift-clic y herrería pasan por aquí). */
@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "onCraftByPlayer", at = @At("HEAD"))
    private void mimod$rollRarity(ItemStack stack, World world, PlayerEntity player, CallbackInfo ci) {
        if (!world.isClient) CraftRarity.assignOnCraft(stack, world.random);
    }
}
