package com.mimod.quest;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Una misión: matar/conseguir/visitar {@code count} veces {@code target}; da {@code reward} y experiencia. */
public record Quest(String id, Chapter chapter, Type type, Identifier target, int count, Identifier reward, int rewardCount, int xp) {
    public enum Type { KILL, OBTAIN, VISIT }

    public enum Chapter { SURVIVAL, NETHER_END, DEPTHS, VOID_LANDS, DRAGON_REALM, SCULK_ABYSS;
        public Text title() {
            return Text.translatable("quest.chapter.mimod." + name().toLowerCase());
        }
    }

    public Text description() {
        return switch (type) {
            case KILL -> Text.translatable("quest.mimod.kill", count, Registries.ENTITY_TYPE.get(target).getName());
            case OBTAIN -> Text.translatable("quest.mimod.obtain", count, Registries.ITEM.get(target).getName());
            case VISIT -> Text.translatable("quest.mimod.visit", Text.translatable("dimension." + target.getNamespace() + "." + target.getPath()));
        };
    }

    public ItemStack rewardStack() {
        return new ItemStack(Registries.ITEM.get(reward), rewardCount);
    }
}
