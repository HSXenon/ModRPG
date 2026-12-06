package com.mimod.client;

import com.mimod.rpg.PlayerLevels;
import com.mimod.rpg.PlayerLevels.PlayerClass;
import com.mimod.rpg.PlayerLevels.Talent;
import com.mimod.rpg.Reputation;
import com.mimod.rpg.Titles;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.EnumMap;
import java.util.Map;

/**
 * Tecla L: nivel, reputación, título, talentos comunes (dos filas; la segunda se abre con 10 puntos en la primera) y la
 * clase con sus 3 talentos propios.
 */
public class TalentScreen extends Screen {
    private static final int W = 300, H = 322, ROW = 20;
    private final Map<Talent, ButtonWidget> buttons = new EnumMap<>(Talent.class);
    private final Map<PlayerClass, ButtonWidget> classButtons = new EnumMap<>(PlayerClass.class);
    private int left, top;

    public TalentScreen() {
        super(Text.translatable("screen.mimod.talents"));
    }

    private int indexInTier(Talent t) {
        int i = 0;
        for (Talent o : Talent.values()) {
            if (o == t) return i;
            if (o.tier == t.tier && o.playerClass == t.playerClass) i++;
        }
        return i;
    }

    private int rowY(Talent t) {
        int base = switch (t.tier) {
            case 1 -> 74;
            case 2 -> 166;
            default -> 256;
        };
        return top + base + indexInTier(t) * ROW;
    }

    private static void send(String what) {
        ClientPlayNetworking.send(new PlayerLevels.RaisePayload(what));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        for (Talent t : Talent.values()) {
            buttons.put(t, addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> send(t.name())).dimensions(left + W - 28, rowY(t), 20, 18).build()));
        }
        for (PlayerClass c : PlayerClass.values()) {
            classButtons.put(c, addDrawableChild(ButtonWidget.builder(Text.translatable(c.key()), b -> send("class:" + c.name()))
                    .dimensions(left + 48 + c.ordinal() * 62, top + 232, 60, 18).build()));
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.mimod.title_button"), b -> send("title:next"))
                .dimensions(left + W - 68, top + 46, 60, 18).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        PlayerLevels.Stats s = PlayerLevels.stats(client.player);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 6, 0xFFD24A);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.level", s.level(), s.points()), left + 8, top + 20, 0xFFFFFF);
        int barW = W - 16, filled = s.level() >= PlayerLevels.MAX_LEVEL ? barW : barW * s.xp() / PlayerLevels.xpToNext(s.level());
        ctx.fill(left + 8, top + 32, left + 8 + barW, top + 38, 0xFF303030);
        ctx.fill(left + 8, top + 32, left + 8 + filled, top + 38, 0xFF60E060);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.reputation", Reputation.standing(client.player).label(),
                Reputation.get(client.player)), left + 8, top + 46, 0xFFFFFF);
        Titles.Title current = Titles.current(client.player);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.title", current == null ? Text.translatable("title.mimod.none") : current.label()),
                left + 8, top + 58, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.tier_two", PlayerLevels.TIER_TWO_COST).formatted(Formatting.GRAY),
                left + 8, top + 154, 0xAAAAAA);
        PlayerClass chosen = s.playerClass();
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.class"), left + 8, top + 237, 0xFFFFFF);
        if (chosen == null) {
            ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.mimod.class_hint", PlayerLevels.CLASS_LEVEL).formatted(Formatting.GRAY),
                    left + 8, top + 258, 0xAAAAAA);
        }
        for (PlayerClass c : PlayerClass.values()) {
            classButtons.get(c).active = c != chosen && s.level() >= PlayerLevels.CLASS_LEVEL;
        }
        for (Talent t : Talent.values()) {
            ButtonWidget button = buttons.get(t);
            button.visible = t.tier < 3 || t.playerClass == chosen;
            button.active = s.canRaise(t);
            if (!button.visible) continue;
            int y = rowY(t) + 5;
            boolean locked = t.tier == 2 && s.spentInTier(1) < PlayerLevels.TIER_TWO_COST;
            ctx.drawTextWithShadow(textRenderer, Text.translatable(t.key()).append(" " + s.rank(t) + "/" + Talent.MAX_RANK),
                    left + 8, y, locked ? 0x777777 : t.tier == 3 ? 0x9FE8FF : 0xFFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.translatable(t.key() + ".desc"), left + 118, y, 0xAAAAAA);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
