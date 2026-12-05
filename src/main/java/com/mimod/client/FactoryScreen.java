package com.mimod.client;

import com.mimod.machine.FactoryScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Pantalla del horno factoría: llama de combustible y una barra de progreso por columna. */
public class FactoryScreen extends HandledScreen<FactoryScreenHandler> {
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");

    public FactoryScreen(FactoryScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 176;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        GuiDraw.container(ctx, handler, x, y, backgroundWidth, backgroundHeight);
        // Llama encima del combustible (14x14, se vacía de arriba abajo).
        int flame = MathHelper.ceil(handler.burn() * 13) + 1;
        if (handler.burn() > 0) {
            ctx.drawGuiTexture(FLAME, 14, 14, 0, 14 - flame, x + FactoryScreenHandler.FUEL_X + 1,
                    y + FactoryScreenHandler.FUEL_Y - 18 + 14 - flame, 14, flame);
        }
        // Barra de progreso entre cada entrada y su salida.
        int top = y + FactoryScreenHandler.INPUT_Y + 19, height = FactoryScreenHandler.OUTPUT_Y - FactoryScreenHandler.INPUT_Y - 22;
        for (int i = 0; i < handler.tier.slots; i++) {
            int bx = x + handler.columnX(i) + 6;
            ctx.fill(bx, top, bx + 4, top + height, 0xFF555555);
            int filled = Math.round(handler.progress(i) * height);
            if (filled > 0) ctx.fill(bx, top, bx + 4, top + filled, 0xFFFF9020);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
