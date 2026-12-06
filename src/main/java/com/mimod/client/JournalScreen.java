package com.mimod.client;

import com.mimod.rpg.Bestiary;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Diario del explorador: una página por criatura matada (vida, muertes, botín visto y biomas), con flechas para pasar. */
public class JournalScreen extends Screen {
    private static final int W = 240, H = 200;
    private List<Map.Entry<String, Bestiary.Entry>> pages = List.of();
    private int page, left, top;

    public JournalScreen() {
        super(Text.translatable("screen.mimod.journal"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        List<Map.Entry<String, Bestiary.Entry>> list = new ArrayList<>(Bestiary.entries(client.player).entrySet());
        list.sort(Map.Entry.comparingByKey());
        pages = list;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> page = Math.max(0, page - 1)).dimensions(left + 8, top + H - 26, 20, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> page = Math.min(Math.max(0, pages.size() - 1), page + 1))
                .dimensions(left + W - 28, top + H - 26, 20, 18).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(left, top, left + W, top + H, 0xC0201810);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 6, 0xFFD24A);
        if (pages.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_empty"), width / 2, top + 60, 0xAAAAAA);
            return;
        }
        var entry = pages.get(page);
        var type = Registries.ENTITY_TYPE.get(Identifier.of(entry.getKey()));
        Bestiary.Entry e = entry.getValue();
        int y = top + 22;
        ctx.drawCenteredTextWithShadow(textRenderer, type.getName(), width / 2, y, 0xFFFFFF);
        y += 16;
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_kills", e.kills()), left + 10, y, 0xFFFFFF);
        y += 12;
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_health", Math.round(e.health()), Math.round(e.health()) / 2.0),
                left + 10, y, 0xFF6060);
        y += 16;
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_drops"), left + 10, y, 0xFFD24A);
        y += 11;
        if (e.drops().isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_nothing"), left + 16, y, 0x888888);
            y += 10;
        }
        for (int i = 0; i < e.drops().size(); i++) {
            var item = Registries.ITEM.get(Identifier.of(e.drops().get(i)));
            ctx.drawItem(item.getDefaultStack(), left + 12 + (i % 4) * 56, y + (i / 4) * 18);
            ctx.drawTextWithShadow(textRenderer, textRenderer.wrapLines(item.getName(), 36).get(0), left + 30 + (i % 4) * 56, y + 5 + (i / 4) * 18, 0xDDDDDD);
        }
        y += ((e.drops().size() + 3) / 4) * 18 + 6;
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.journal_biomes"), left + 10, y, 0x80E080);
        y += 11;
        for (String biome : e.biomes()) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable(Util.createTranslationKey("biome", Identifier.of(biome))), left + 16, y, 0xDDDDDD);
            y += 10;
        }
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal((page + 1) + " / " + pages.size()), width / 2, top + H - 20, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
