package com.mimod.backpack;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

/** Inventario que lee y escribe el contenido de la propia mochila en cada cambio. */
public class BackpackInventory extends SimpleInventory {
    private final ItemStack backpack;

    public BackpackInventory(int size, ItemStack backpack) {
        super(size);
        this.backpack = backpack;
        backpack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(getHeldStacks());
    }

    /** Ni mochilas ni cajas de shulker dentro (evita mochilas infinitas). */
    public static boolean allowed(ItemStack stack) {
        return !(stack.getItem() instanceof BackpackItem)
                && !(stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock);
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return allowed(stack);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (!backpack.isEmpty()) backpack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(getHeldStacks()));
    }
}
