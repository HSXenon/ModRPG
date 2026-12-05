package com.mimod.client;

import com.mimod.rpg.PlayerLevels;
import com.mimod.rpg.PlayerLevels.Talent;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.EnumMap;
import java.util.Map;

/** Tecla L: nivel, barra de experiencia, puntos y talentos (dos filas; la segunda se abre con 10 puntos en la primera). */
public class TalentScreen extends Screen {
    private static final int W = 300, H = 230, ROW = 24;
    private final Map<Talent, ButtonWidget> buttons = new EnumMap<>(Talent.class);
    private int left, top;

    public TalentScreen() {
        super(Text.translatable("screen.mimod.talents"));
    }

    private int rowY(Talent t) {
        return top + 58 + t.ordinal() * ROW + (t.tier == 2 ? 14 : 0);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        for (Talent t : Talent.values()) {
            buttons.put(t, addDrawableChild(ButtonWidget.builder(Text.literal("+"),
                    b -> ClientPlayNetworking.send(new PlayerLevels.RaisePayload(t.name()))).dimensions(left + W - 30, rowY(t), 20, 20).build()));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        PlayerLevels.Stats s = PlayerLevels.stats(client.player);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 6, 0xFFD24A);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.level", s.level(), s.points()), left + 8, top + 22, 0xFFFFFF);
        int barW = W - 16, filled = s.level() >= PlayerLevels.MAX_LEVEL ? barW : barW * s.xp() / PlayerLevels.xpToNext(s.level());
        ctx.fill(left + 8, top + 36, left + 8 + barW, top + 42, 0xFF303030);
        ctx.fill(left + 8, top + 36, left + 8 + filled, top + 42, 0xFF60E060);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.tier_two", PlayerLevels.TIER_TWO_COST).formatted(Formatting.GRAY),
                left + 8, rowY(Talent.MINER) - 12, 0xAAAAAA);
        for (Talent t : Talent.values()) {
            int y = rowY(t) + 6;
            boolean locked = t.tier == 2 && s.spentInTier(1) < PlayerLevels.TIER_TWO_COST;
            ctx.drawTextWithShadow(textRenderer, Text.translatable(t.key()).append(" " + s.rank(t) + "/" + Talent.MAX_RANK),
                    left + 8, y, locked ? 0x777777 : 0xFFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.translatable(t.key() + ".desc"), left + 120, y, 0xAAAAAA);
            buttons.get(t).active = s.canRaise(t);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
