package com.mimod.client;

import com.mimod.quest.Quest;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

/** Aviso emergente (como el de los logros) al completar una misión. */
public class QuestToast implements Toast {
    private static final Identifier TEXTURE = Identifier.ofVanilla("toast/advancement");
    private static final long DURATION = 5000L;
    private final Quest quest;

    public QuestToast(Quest quest) {
        this.quest = quest;
    }

    @Override
    public Visibility draw(DrawContext ctx, ToastManager manager, long startTime) {
        var text = manager.getClient().textRenderer;
        ctx.drawGuiTexture(TEXTURE, 0, 0, getWidth(), getHeight());
        ctx.drawItem(quest.icon(), 8, 8);
        ctx.drawText(text, Text.translatable("quest.mimod.toast"), 30, 7, 0xFFE0B040, false);
        ctx.drawText(text, Language.getInstance().reorder(text.trimToWidth(quest.description(), getWidth() - 36)), 30, 18, 0xFFFFFFFF, false);
        return startTime >= DURATION * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
