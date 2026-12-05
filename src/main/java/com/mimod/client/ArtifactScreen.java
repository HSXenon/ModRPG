package com.mimod.client;

import com.mimod.artifact.ArtifactInventory;
import com.mimod.artifact.ArtifactItem;
import com.mimod.artifact.ArtifactScreenHandler;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.item.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

import java.util.Map;

/** Pantalla de ranuras de artefactos, dibujada al estilo del inventario vanilla. */
public class ArtifactScreen extends HandledScreen<ArtifactScreenHandler> {
    private static final Map<ArtifactSlot, Item> GHOSTS = Map.of(ArtifactSlot.RING, ModItems.LIFE_RING,
            ArtifactSlot.NECKLACE, ModItems.VITALITY_AMULET, ArtifactSlot.BELT, ModItems.VOID_BELT, ArtifactSlot.CHARM, ModItems.DRAGON_TALISMAN);

    public ArtifactScreen(ArtifactScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 166;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        ctx.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFF000000);
        ctx.fill(x + 1, y + 1, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xFFFFFFFF);
        ctx.fill(x + 3, y + 3, x + backgroundWidth - 1, y + backgroundHeight - 1, 0xFF555555);
        ctx.fill(x + 3, y + 3, x + backgroundWidth - 3, y + backgroundHeight - 3, 0xFFC6C6C6);
        for (Slot slot : handler.slots) {
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            ctx.fill(sx, sy, sx + 18, sy + 18, 0xFFFFFFFF);
            ctx.fill(sx, sy, sx + 17, sy + 17, 0xFF373737);
            ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
            if (slot.inventory instanceof ArtifactInventory && !slot.hasStack()) {
                // Silueta del tipo de artefacto que admite la ranura.
                ctx.drawItem(new ItemStack(GHOSTS.get(ArtifactSlot.LAYOUT[slot.getIndex()])), sx + 1, sy + 1);
                ctx.getMatrices().push();
                ctx.getMatrices().translate(0, 0, 200);
                ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xB08B8B8B);
                ctx.getMatrices().pop();
            }
        }
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        super.drawForeground(ctx, mouseX, mouseY);
        Text bonus = Text.translatable("screen.mimod.artifacts.bonus", ArtifactItem.hearts(handler.artifacts.totalHealth()));
        ctx.drawText(textRenderer, bonus, (backgroundWidth - textRenderer.getWidth(bonus)) / 2, ArtifactScreenHandler.SLOT_Y + 24, 0xA01818, false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
        if (focusedSlot != null && !focusedSlot.hasStack() && focusedSlot.inventory instanceof ArtifactInventory) {
            ctx.drawTooltip(textRenderer, Text.translatable("artifact.mimod.slot", ArtifactSlot.LAYOUT[focusedSlot.getIndex()].label()), mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (DragonRealmClient.ARTIFACT_KEY.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
