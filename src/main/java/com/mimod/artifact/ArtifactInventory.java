package com.mimod.artifact;

import com.mojang.serialization.Codec;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;

import java.util.List;

/** Las ranuras de artefactos de un jugador (se guardan con él). */
public class ArtifactInventory extends SimpleInventory {
    public static final Codec<ArtifactInventory> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(ArtifactInventory::new, inv -> inv.getHeldStacks());

    public ArtifactInventory() {
        super(ArtifactSlot.LAYOUT.length);
    }

    private ArtifactInventory(List<ItemStack> stacks) {
        this();
        for (int i = 0; i < Math.min(stacks.size(), size()); i++) setStack(i, stacks.get(i));
    }

    public static boolean fits(int index, ItemStack stack) {
        return stack.getItem() instanceof ArtifactItem artifact && artifact.slot == ArtifactSlot.LAYOUT[index];
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    @Override
    public int getMaxCountPerStack() {
        return 1;
    }

    public int totalHealth() {
        int total = 0;
        for (ItemStack stack : getHeldStacks()) total += ArtifactItem.health(stack);
        return total;
    }
}
