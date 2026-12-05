package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Niveles del jugador (1 a 50): experiencia propia al matar monstruos y al completar misiones. Cada nivel da 1 punto
 * para los talentos (pantalla con la tecla L). Se conserva al morir.
 */
public final class PlayerLevels {
    private PlayerLevels() {}

    public static final int MAX_LEVEL = 50;
    /** Puntos gastados en la primera fila para desbloquear la segunda. */
    public static final int TIER_TWO_COST = 10;

    public enum Talent {
        VITALITY(1, EntityAttributes.GENERIC_MAX_HEALTH, 2.0, EntityAttributeModifier.Operation.ADD_VALUE),
        STRENGTH(1, EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        AGILITY(1, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.03, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        DEFENSE(1, EntityAttributes.GENERIC_ARMOR, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        MINER(2, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.15, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        REACH(2, EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 0.5, EntityAttributeModifier.Operation.ADD_VALUE),
        VAMPIRE(2, null, 0, null);

        public static final int MAX_RANK = 5;
        public final int tier;
        public final RegistryEntry<EntityAttribute> attribute;
        public final double perRank;
        public final EntityAttributeModifier.Operation operation;

        Talent(int tier, RegistryEntry<EntityAttribute> attribute, double perRank, EntityAttributeModifier.Operation operation) {
            this.tier = tier;
            this.attribute = attribute;
            this.perRank = perRank;
            this.operation = operation;
        }

        public String key() {
            return "talent.mimod." + name().toLowerCase();
        }

        Identifier modifierId() {
            return Identifier.of(DragonRealmMod.MOD_ID, "talent_" + name().toLowerCase());
        }
    }

    public record Stats(int level, int xp, Map<String, Integer> ranks) {
        public static final Stats START = new Stats(1, 0, Map.of());
        public static final Codec<Stats> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("level").forGetter(Stats::level),
                Codec.INT.fieldOf("xp").forGetter(Stats::xp),
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("ranks").forGetter(Stats::ranks)
        ).apply(i, Stats::new));

        public int rank(Talent t) {
            return ranks.getOrDefault(t.name(), 0);
        }

        public int spent() {
            return ranks.values().stream().mapToInt(Integer::intValue).sum();
        }

        public int spentInTier(int tier) {
            int sum = 0;
            for (Talent t : Talent.values()) if (t.tier == tier) sum += rank(t);
            return sum;
        }

        public int points() {
            return level - 1 - spent();
        }

        public boolean canRaise(Talent t) {
            return points() > 0 && rank(t) < Talent.MAX_RANK && (t.tier == 1 || spentInTier(1) >= TIER_TWO_COST);
        }
    }

    public static final AttachmentType<Stats> STATS = AttachmentRegistry.<Stats>builder()
            .persistent(Stats.CODEC).copyOnDeath().initializer(() -> Stats.START)
            .syncWith(PacketCodecs.codec(Stats.CODEC), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "player_level"));

    /** Cliente → servidor: subir un rango del talento. */
    public record RaisePayload(String talent) implements CustomPayload {
        public static final Id<RaisePayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "raise_talent"));
        public static final PacketCodec<RegistryByteBuf, RaisePayload> CODEC = PacketCodecs.STRING.<RegistryByteBuf>cast()
                .xmap(RaisePayload::new, RaisePayload::talent);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static Stats stats(PlayerEntity player) {
        return player.getAttachedOrElse(STATS, Stats.START);
    }

    /** Experiencia para pasar del nivel dado al siguiente. */
    public static int xpToNext(int level) {
        return 50 + 25 * level;
    }

    public static void addXp(ServerPlayerEntity player, int amount) {
        Stats s = stats(player);
        if (s.level() >= MAX_LEVEL || amount <= 0) return;
        int level = s.level(), xp = s.xp() + amount;
        while (level < MAX_LEVEL && xp >= xpToNext(level)) {
            xp -= xpToNext(level);
            level++;
        }
        if (level >= MAX_LEVEL) xp = 0;
        player.setAttached(STATS, new Stats(level, xp, s.ranks()));
        if (level > s.level()) {
            player.sendMessage(Text.translatable("message.mimod.level_up", level).formatted(Formatting.GOLD), false);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.4F);
        }
    }

    public static boolean raise(ServerPlayerEntity player, Talent talent) {
        Stats s = stats(player);
        if (!s.canRaise(talent)) return false;
        Map<String, Integer> ranks = new HashMap<>(s.ranks());
        ranks.merge(talent.name(), 1, Integer::sum);
        player.setAttached(STATS, new Stats(s.level(), s.xp(), Map.copyOf(ranks)));
        apply(player);
        return true;
    }

    /** Pone los modificadores de atributo de los talentos (al entrar, reaparecer y subir un rango). */
    public static void apply(PlayerEntity player) {
        Stats s = stats(player);
        for (Talent t : Talent.values()) {
            if (t.attribute == null) continue;
            var instance = player.getAttributeInstance(t.attribute);
            if (instance == null) continue;
            instance.removeModifier(t.modifierId());
            if (s.rank(t) > 0) instance.addPersistentModifier(new EntityAttributeModifier(t.modifierId(), t.perRank * s.rank(t), t.operation));
        }
    }

    public static void init() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity player && killed instanceof Monster && killed instanceof LivingEntity living) {
                addXp(player, Math.max(1, (int) (living.getMaxHealth() / 2)));
            }
        });
        // Vampirismo: 3 % del daño por rango.
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity player && source.getSource() == player) {
                int rank = stats(player).rank(Talent.VAMPIRE);
                if (rank > 0) player.heal(taken * 0.03F * rank);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> apply(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> apply(newPlayer));
        PayloadTypeRegistry.playC2S().register(RaisePayload.ID, RaisePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RaisePayload.ID, (payload, context) -> {
            for (Talent t : Talent.values()) if (t.name().equals(payload.talent())) raise(context.player(), t);
        });
    }
}
