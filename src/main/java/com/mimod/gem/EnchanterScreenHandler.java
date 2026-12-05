package com.mimod.gem;

import com.mimod.DragonRealmMod;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ranura del objeto, ranura de pago (gemas) e inventario. Cada botón aplica el siguiente nivel de un encantamiento. */
public class EnchanterScreenHandler extends ScreenHandler {
    public static final TagKey<net.minecraft.item.Item> PAYMENT = TagKey.of(RegistryKeys.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "enchanter_payment"));
    public static final int ITEM_X = 15, ITEM_Y = 22, PAY_X = 15, PAY_Y = 56;

    /** Siguiente nivel de un encantamiento y lo que cuesta. */
    public record Option(RegistryEntry<Enchantment> enchantment, int level, int levels, int gems) {}

    private final Inventory inventory = new SimpleInventory(2) {
        @Override
        public void markDirty() {
            super.markDirty();
            onContentChanged(this);
        }
    };
    private final ScreenHandlerContext context;

    public EnchanterScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY);
    }

    public EnchanterScreenHandler(int syncId, PlayerInventory playerInventory, ScreenHandlerContext context) {
        super(Gems.SCREEN_HANDLER, syncId);
        this.context = context;
        addSlot(new Slot(inventory, 0, ITEM_X, ITEM_Y) {
            @Override
            public int getMaxItemCount() {
                return 1;
            }
        });
        addSlot(new Slot(inventory, 1, PAY_X, PAY_Y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isIn(PAYMENT);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 152));
    }

    public ItemStack target() {
        return inventory.getStack(0);
    }

    public ItemStack payment() {
        return inventory.getStack(1);
    }

    /** Encantamientos posibles para el objeto (sin maldiciones), en orden alfabético de id. */
    public static List<Option> options(ItemStack stack, DynamicRegistryManager registries) {
        List<Option> out = new ArrayList<>();
        if (stack.isEmpty() || stack.isOf(Items.BOOK) || stack.isOf(Items.ENCHANTED_BOOK)) return out;
        ItemEnchantmentsComponent current = EnchantmentHelper.getEnchantments(stack);
        registries.get(RegistryKeys.ENCHANTMENT).streamEntries()
                .sorted(Comparator.comparing(e -> e.registryKey().getValue().toString()))
                .forEach(entry -> {
                    if (entry.isIn(EnchantmentTags.CURSE) || !entry.value().isAcceptableItem(stack)) return;
                    int level = current.getLevel(entry);
                    if (level >= entry.value().getMaxLevel()) return;
                    if (level == 0 && !EnchantmentHelper.isCompatible(current.getEnchantments(), entry)) return;
                    int next = level + 1;
                    out.add(new Option(entry, next, 4 * next, next));
                });
        return out;
    }

    public static boolean affordable(Option option, PlayerEntity player, ItemStack payment) {
        return player.getAbilities().creativeMode || player.experienceLevel >= option.levels() && payment.getCount() >= option.gems();
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        List<Option> options = options(target(), player.getRegistryManager());
        if (id < 0 || id >= options.size() || !affordable(options.get(id), player, payment())) return false;
        Option option = options.get(id);
        EnchantmentHelper.apply(target(), builder -> builder.set(option.enchantment(), option.level()));
        if (!player.getAbilities().creativeMode) {
            player.addExperienceLevels(-option.levels());
            payment().decrement(option.gems());
        }
        inventory.markDirty();
        context.run((world, pos) -> world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, 1.0F));
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        if (index < 2) {
            if (!insertItem(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.isIn(PAYMENT)) {
            if (!insertItem(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (!insertItem(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        context.run((world, pos) -> dropInventory(player, inventory));
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(context, player, Gems.RUNIC_ENCHANTER);
    }
}
