package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;

/**
 * Reputación con las aldeas (de -1000 a 1000, se conserva al morir): sube al vencer asedios, completar misiones, comerciar
 * y matar saqueadores; baja al herir o matar aldeanos y gólems. Con más reputación los precios bajan y aparecen tratos raros.
 */
public final class Reputation {
    private Reputation() {}

    public enum Standing {
        HATED(-1000, -0.25F, Formatting.DARK_RED), NEUTRAL(-99, 0F, Formatting.GRAY), FRIEND(100, 0.10F, Formatting.GREEN),
        ALLY(300, 0.20F, Formatting.AQUA), HERO(600, 0.30F, Formatting.GOLD);

        public final int min;
        /** Rebaja de precio (negativa = más caro). */
        public final float discount;
        public final Formatting color;

        Standing(int min, float discount, Formatting color) {
            this.min = min;
            this.discount = discount;
            this.color = color;
        }

        public Text label() {
            return Text.translatable("reputation.mimod." + name().toLowerCase()).formatted(color);
        }

        public static Standing of(int points) {
            Standing result = HATED;
            for (Standing s : values()) if (points >= s.min) result = s;
            return result;
        }
    }

    public static final int MAX = 1000;
    public static final AttachmentType<Integer> POINTS = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).copyOnDeath().initializer(() -> 0)
            .syncWith(PacketCodecs.VAR_INT.cast(), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "village_reputation"));

    public static int get(PlayerEntity player) {
        return player.getAttachedOrElse(POINTS, 0);
    }

    public static Standing standing(PlayerEntity player) {
        return Standing.of(get(player));
    }

    public static void add(ServerPlayerEntity player, int amount) {
        Standing before = standing(player);
        player.setAttached(POINTS, Math.max(-MAX, Math.min(MAX, get(player) + amount)));
        if (amount > 0) Skills.add(player, Skills.Skill.RELACIONES, amount);
        Standing after = standing(player);
        if (after != before) {
            player.sendMessage(Text.translatable("message.mimod.reputation", after.label()).formatted(Formatting.YELLOW), false);
            if (after == Standing.HERO) Titles.unlock(player, Titles.Title.VILLAGE_HERO);
        }
    }

    /** Tratos raros que se abren con la reputación (aliado y héroe). */
    public static List<TradeOffer> rareOffers(PlayerEntity player) {
        List<TradeOffer> offers = new ArrayList<>();
        Standing s = standing(player);
        if (s.ordinal() >= Standing.ALLY.ordinal()) {
            offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 20), new ItemStack(com.mimod.item.ModItems.REFINING_CRYSTAL), 3, 10, 0.05F));
            offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 12), new ItemStack(com.mimod.item.totem.Totems.CORE), 3, 10, 0.05F));
        }
        if (s == Standing.HERO) {
            offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 32), Optional.of(new TradedItem(Items.DIAMOND, 1)),
                    new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), 2, 20, 0.05F));
            player.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.MENDING).ifPresent(mending ->
                    offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 24), EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(mending, 1)),
                            2, 20, 0.05F)));
        }
        return offers;
    }

    private static boolean same(TradeOffer a, TradeOffer b) {
        return ItemStack.areEqual(a.getSellItem(), b.getSellItem()) && a.getFirstBuyItem().itemStack().getItem() == b.getFirstBuyItem().itemStack().getItem();
    }

    /** Al abrir el comercio: rebaja (o encarece) según la reputación y añade los tratos raros. */
    public static void prepare(TradeOfferList offers, PlayerEntity player) {
        float discount = standing(player).discount;
        if (discount != 0) {
            for (TradeOffer offer : offers) {
                int price = offer.getOriginalFirstBuyItem().getCount();
                int change = Math.max(1, Math.round(price * Math.abs(discount)));
                offer.increaseSpecialPrice(discount > 0 ? -change : change);
            }
        }
        for (TradeOffer rare : rareOffers(player)) {
            if (offers.stream().noneMatch(o -> same(o, rare))) offers.add(rare);
        }
    }

    /** Al cerrar el comercio: se quitan los tratos raros (son solo para quien tiene la reputación). */
    public static void cleanup(TradeOfferList offers, PlayerEntity player) {
        if (player == null) return;
        var rare = rareOffers(player);
        offers.removeIf(o -> rare.stream().anyMatch(r -> same(o, r)));
    }

    public static void init() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (!(killer instanceof ServerPlayerEntity player)) return;
            if (killed instanceof RaiderEntity) add(player, 3);
            else if (killed instanceof VillagerEntity) add(player, -50);
            else if (killed instanceof IronGolemEntity) add(player, -25);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof VillagerEntity && entity.isAlive() && source.getAttacker() instanceof ServerPlayerEntity player) add(player, -5);
        });
    }
}
