package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import static net.minecraft.server.command.CommandManager.literal;

/**
 * Progresión abierta sin final fijo: siete líneas de habilidad (combate, magia, comercio, agricultura,
 * artesanía, exploración, relaciones) que suben solas con lo que ya haces en el juego — matar monstruos,
 * mejorar armas, comerciar, cosechar hortalizas, explorar estructuras y tratar con los aldeanos.
 */
public final class Skills {
    private Skills() {}

    public enum Skill { COMBATE, MAGIA, COMERCIO, AGRICULTURA, ARTESANIA, EXPLORACION, RELACIONES }

    public static final Codec<Map<String, Integer>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);
    public static final AttachmentType<Map<String, Integer>> XP = AttachmentRegistry.<Map<String, Integer>>builder()
            .persistent(CODEC).copyOnDeath().initializer(Map::of)
            .syncWith(PacketCodecs.codec(CODEC), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "skills"));

    public static int xp(net.minecraft.entity.player.PlayerEntity player, Skill skill) {
        return player.getAttachedOrElse(XP, Map.of()).getOrDefault(skill.name(), 0);
    }

    public static int xpToNext(int level) {
        return 100 + 50 * level;
    }

    public static int level(int totalXp) {
        int level = 0;
        while (totalXp >= xpToNext(level)) {
            totalXp -= xpToNext(level);
            level++;
        }
        return level;
    }

    public static void add(ServerPlayerEntity player, Skill skill, int amount) {
        if (amount <= 0) return;
        Map<String, Integer> map = player.getAttachedOrElse(XP, Map.of());
        int before = map.getOrDefault(skill.name(), 0);
        int after = before + amount;
        Map<String, Integer> copy = new HashMap<>(map);
        copy.put(skill.name(), after);
        player.setAttached(XP, copy);
        if (level(after) > level(before)) {
            player.sendMessage(Text.translatable("skill.mimod.levelup",
                    Text.translatable("skill.mimod." + skill.name().toLowerCase(Locale.ROOT)), level(after)).formatted(Formatting.AQUA), true);
        }
    }

    public static int showSummary(ServerPlayerEntity player) {
        player.sendMessage(Text.translatable("skill.mimod.header").formatted(Formatting.GOLD, Formatting.BOLD), false);
        for (Skill skill : Skill.values()) {
            int total = xp(player, skill);
            player.sendMessage(Text.literal(" ▶ ").formatted(Formatting.DARK_GRAY)
                    .append(Text.translatable("skill.mimod." + skill.name().toLowerCase(Locale.ROOT)).formatted(Formatting.YELLOW))
                    .append(Text.literal(" — nivel " + level(total)).formatted(Formatting.GREEN)), false);
        }
        return 1;
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("habilidades")
                .executes(ctx -> showSummary(ctx.getSource().getPlayerOrThrow()))));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player && entity != player) add(player, Skill.COMBATE, 2);
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity sp && state.getBlock() instanceof com.mimod.farming.Farming.CropBlock crop
                    && crop.isMature(state)) {
                add(sp, Skill.AGRICULTURA, 4);
            }
        });
    }
}
