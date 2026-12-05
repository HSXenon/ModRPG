package com.mimod.machine;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Combustible a la izquierda; cada entrada arriba con su salida debajo; inventario del jugador abajo. */
public class FactoryScreenHandler extends ScreenHandler {
    public static final int FUEL_X = 8, FUEL_Y = 48, INPUT_Y = 18, OUTPUT_Y = 58, COLUMN = 19;
    public final FactoryTier tier;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final int machineSlots;

    /** Lado del cliente. */
    public FactoryScreenHandler(int syncId, PlayerInventory playerInventory, Integer tier) {
        this(syncId, playerInventory, FactoryTier.values()[tier], new SimpleInventory(1 + 2 * FactoryTier.values()[tier].slots),
                new ArrayPropertyDelegate(FactoryFurnaceBlockEntity.PROPERTIES));
    }

    public FactoryScreenHandler(int syncId, PlayerInventory playerInventory, FactoryTier tier, Inventory inventory, PropertyDelegate properties) {
        super(Machines.FACTORY_SCREEN_HANDLER, syncId);
        this.tier = tier;
        this.inventory = inventory;
        this.properties = properties;
        this.machineSlots = inventory.size();
        addSlot(new Slot(inventory, FactoryFurnaceBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return FactoryFurnaceBlockEntity.isFuel(stack);
            }
        });
        for (int i = 0; i < tier.slots; i++) addSlot(new Slot(inventory, 1 + i, columnX(i), INPUT_Y));
        for (int i = 0; i < tier.slots; i++) {
            addSlot(new Slot(inventory, 1 + tier.slots + i, columnX(i), OUTPUT_Y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTakeItem(PlayerEntity player, ItemStack stack) {
                    if (inventory instanceof FactoryFurnaceBlockEntity factory) factory.dropExperience(player);
                    super.onTakeItem(player, stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 152));
        addProperties(properties);
    }

    /** Columnas centradas en el espacio a la derecha del combustible. */
    public int columnX(int i) {
        return 34 + (FactoryTier.MAX_SLOTS - tier.slots) * COLUMN / 2 + i * COLUMN;
    }

    public float burn() {
        int max = properties.get(1);
        return max == 0 ? 0 : properties.get(0) / (float) max;
    }

    public float progress(int slot) {
        int total = properties.get(3 + 2 * slot);
        return total == 0 ? 0 : properties.get(2 + 2 * slot) / (float) total;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        if (index < machineSlots) {
            if (!insertItem(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickTransfer(stack, original);
            if (index > tier.slots) slot.onTakeItem(player, original);
        } else if (FactoryFurnaceBlockEntity.isFuel(stack) && insertItem(stack, 0, 1, false)) {
            // al combustible
        } else if (!insertItem(stack, 1, 1 + tier.slots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }
}
