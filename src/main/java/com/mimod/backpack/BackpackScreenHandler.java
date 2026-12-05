package com.mimod.backpack;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/** Ranuras de la mochila + inventario del jugador (como un cofre). La mochila abierta no se puede mover. */
public class BackpackScreenHandler extends ScreenHandler {
    public final int rows;
    /** Ranura del inventario del jugador donde está la mochila (40 = mano izquierda). */
    public final int backpackSlot;
    public final ItemStack backpack;
    private final Inventory inventory;

    public static int encode(int rows, int slot) {
        return rows * 64 + slot;
    }

    /** Lado del cliente. */
    public BackpackScreenHandler(int syncId, PlayerInventory playerInventory, Integer data) {
        this(syncId, playerInventory, data / 64, data % 64, ItemStack.EMPTY);
    }

    public BackpackScreenHandler(int syncId, PlayerInventory playerInventory, int rows, int backpackSlot, ItemStack backpack) {
        super(Backpacks.SCREEN_HANDLER, syncId);
        this.rows = rows;
        this.backpackSlot = backpackSlot;
        this.backpack = backpack;
        this.inventory = backpack.isEmpty() ? new SimpleInventory(rows * 9) : new BackpackInventory(rows * 9, backpack);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9, 8 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean canInsert(ItemStack stack) {
                        return BackpackInventory.allowed(stack);
                    }
                });
            }
        }
        int y = 18 + rows * 18 + 13;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(lockable(playerInventory, col + row * 9 + 9, 8 + col * 18, y + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(lockable(playerInventory, col, 8 + col * 18, y + 58));
    }

    private Slot lockable(PlayerInventory inventory, int index, int x, int y) {
        return new Slot(inventory, index, x, y) {
            @Override
            public boolean canTakeItems(PlayerEntity player) {
                return index != backpackSlot;
            }

            @Override
            public boolean canInsert(ItemStack stack) {
                return index != backpackSlot;
            }
        };
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        // Las teclas 1-9 y F (mano izquierda) intercambian con el hueco de la mochila: no se permite.
        if (actionType == SlotActionType.SWAP && (button == backpackSlot || button == 40 && backpackSlot == PlayerInventory.OFF_HAND_SLOT)) return;
        if (slotIndex >= 0 && slotIndex < slots.size() && slots.get(slotIndex).inventory instanceof PlayerInventory
                && slots.get(slotIndex).getIndex() == backpackSlot) return;
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        int size = rows * 9;
        if (index < size ? !insertItem(stack, size, slots.size(), true) : !insertItem(stack, 0, size, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return backpack.isEmpty() || player.getInventory().getStack(backpackSlot) == backpack;
    }
}
