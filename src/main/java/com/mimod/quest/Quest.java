package com.mimod.quest;

import com.mimod.ModBlocks;
import com.mimod.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Map;

/** Una misión: matar/conseguir/visitar {@code count} veces {@code target}; da {@code reward} y experiencia. */
public record Quest(String id, Chapter chapter, Type type, Identifier target, int count, Identifier reward, int rewardCount, int xp) {
    public enum Type { KILL, OBTAIN, VISIT, EXPLORE }

    public enum Chapter {
        SURVIVAL(Items.IRON_SWORD), NETHER_END(Items.ENDER_EYE), DEPTHS(Items.IRON_PICKAXE),
        VOID_LANDS(ModItems.VOID_SHARD), DRAGON_REALM(ModItems.DRAGON_HEART), SCULK_ABYSS(Items.ECHO_SHARD),
        EXPLORATION(Items.FILLED_MAP), INVENTIONS(Items.PISTON), VILLAGE(Items.EMERALD), DAILY(Items.CLOCK);

        private final Item icon;

        Chapter(Item icon) {
            this.icon = icon;
        }

        public Text title() {
            return Text.translatable("quest.chapter.mimod." + name().toLowerCase());
        }

        public ItemStack icon() {
            return new ItemStack(icon);
        }
    }

    private static final Map<String, Item> DIMENSION_ICONS = Map.of(
            "minecraft:the_nether", Items.NETHERRACK, "minecraft:the_end", Items.END_STONE,
            "mimod:void_lands", ModBlocks.DRACONIC_OBSIDIAN.asItem(), "mimod:dragon_realm", Items.DRAGON_EGG,
            "mimod:sculk_abyss", ModBlocks.SCULK_OBSIDIAN.asItem());

    private static final Map<String, Item> STRUCTURE_ICONS = Map.of(
            "traveler_camp", Items.CAMPFIRE, "stone_ruin", Items.MOSSY_STONE_BRICKS, "abandoned_cabin", Items.SPRUCE_DOOR,
            "void_fortress", ModBlocks.VOID_STONE_BRICKS.asItem(), "dragon_citadel", Items.PURPUR_BLOCK, "sculk_cathedral", Items.SCULK_CATALYST,
            "dungeon", Items.CHISELED_STONE_BRICKS);

    /** Icono de la misión: el objeto, el huevo de la criatura o un bloque de la dimensión. */
    public ItemStack icon() {
        return switch (type) {
            case KILL -> {
                SpawnEggItem egg = SpawnEggItem.forEntity(Registries.ENTITY_TYPE.get(target));
                yield new ItemStack(egg != null ? egg : Items.IRON_SWORD);
            }
            case OBTAIN -> new ItemStack(Registries.ITEM.get(target));
            case VISIT -> new ItemStack(DIMENSION_ICONS.getOrDefault(target.toString(), Items.COMPASS));
            case EXPLORE -> new ItemStack(STRUCTURE_ICONS.getOrDefault(target.getPath(), Items.COMPASS));
        };
    }

    public Text description() {
        return switch (type) {
            case KILL -> Text.translatable("quest.mimod.kill", count, Registries.ENTITY_TYPE.get(target).getName());
            case OBTAIN -> Text.translatable("quest.mimod.obtain", count, Registries.ITEM.get(target).getName());
            case VISIT -> Text.translatable("quest.mimod.visit", Text.translatable("dimension." + target.getNamespace() + "." + target.getPath()));
            case EXPLORE -> Text.translatable("quest.mimod.explore", Text.translatable("structure." + target.getNamespace() + "." + target.getPath()));
        };
    }

    public ItemStack rewardStack() {
        return new ItemStack(Registries.ITEM.get(reward), rewardCount);
    }
}
