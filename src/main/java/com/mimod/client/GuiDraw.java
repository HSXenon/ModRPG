package com.mimod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Paneles y ranuras al estilo de los inventarios vanilla, dibujados sin textura. */
public final class GuiDraw {
    private GuiDraw() {}

    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, 0xFF000000);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        ctx.fill(x + 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        ctx.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    /** Marco de 18x18 cuya esquina interior es (x, y), la posición del objeto. */
    public static void slot(DrawContext ctx, int x, int y) {
        ctx.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
        ctx.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
        ctx.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    /** Panel más todas las ranuras del menú. */
    public static void container(DrawContext ctx, ScreenHandler handler, int x, int y, int w, int h) {
        panel(ctx, x, y, w, h);
        for (Slot slot : handler.slots) slot(ctx, x + slot.x, y + slot.y);
    }
}
