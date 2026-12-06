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

    /** Nivel para elegir clase. */
    public static final int CLASS_LEVEL = 5;

    /** Clases: cada una abre su fila de 3 talentos propios. */
    public enum PlayerClass {
        WARRIOR, ARCHER, MAGE, MINER;

        public String key() {
            return "class.mimod." + name().toLowerCase();
        }

        public static PlayerClass of(String name) {
            for (PlayerClass c : values()) if (c.name().equals(name)) return c;
            return null;
        }
    }

    public enum Talent {
        VITALITY(1, EntityAttributes.GENERIC_MAX_HEALTH, 2.0, EntityAttributeModifier.Operation.ADD_VALUE),
        STRENGTH(1, EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        AGILITY(1, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.03, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        DEFENSE(1, EntityAttributes.GENERIC_ARMOR, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        MINER(2, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.15, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        REACH(2, EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 0.5, EntityAttributeModifier.Operation.ADD_VALUE),
        VAMPIRE(2, null, 0, null),
        // Guerrero
        BRAWLER(PlayerClass.WARRIOR, EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.05, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        TOUGHNESS(PlayerClass.WARRIOR, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        IRON_SKIN(PlayerClass.WARRIOR, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.06, EntityAttributeModifier.Operation.ADD_VALUE),
        // Arquero
        SHARPSHOOTER(PlayerClass.ARCHER, null, 0, null),
        FLEET(PlayerClass.ARCHER, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.02, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        FEATHERFALL(PlayerClass.ARCHER, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        // Mago
        ARCANE(PlayerClass.MAGE, null, 0, null),
        WISDOM(PlayerClass.MAGE, null, 0, null),
        MEDITATION(PlayerClass.MAGE, null, 0, null),
        // Minero
        PROSPECTOR(PlayerClass.MINER, null, 0, null),
        EXCAVATOR(PlayerClass.MINER, EntityAttributes.PLAYER_MINING_EFFICIENCY, 1.0, EntityAttributeModifier.Operation.ADD_VALUE),
        LUCKY(PlayerClass.MINER, EntityAttributes.GENERIC_LUCK, 0.5, EntityAttributeModifier.Operation.ADD_VALUE);

        public static final int MAX_RANK = 5;
        public final int tier;
        /** Clase que lo abre (fila 3); null en las filas comunes. */
        public final PlayerClass playerClass;
        public final RegistryEntry<EntityAttribute> attribute;
        public final double perRank;
        public final EntityAttributeModifier.Operation operation;

        Talent(PlayerClass playerClass, RegistryEntry<EntityAttribute> attribute, double perRank, EntityAttributeModifier.Operation operation) {
            this(3, playerClass, attribute, perRank, operation);
        }

        Talent(int tier, RegistryEntry<EntityAttribute> attribute, double perRank, EntityAttributeModifier.Operation operation) {
            this(tier, null, attribute, perRank, operation);
        }

        Talent(int tier, PlayerClass playerClass, RegistryEntry<EntityAttribute> attribute, double perRank, EntityAttributeModifier.Operation operation) {
            this.tier = tier;
            this.playerClass = playerClass;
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

    /** Parte de los puntos de la clase que se pierde al cambiarla. */
    public static final float CLASS_CHANGE_LOSS = 0.3F;

    /** lost: puntos perdidos para siempre al cambiar de clase. */
    public record Stats(int level, int xp, Map<String, Integer> ranks, String className, int lost) {
        public static final Stats START = new Stats(1, 0, Map.of(), "", 0);
        public static final Codec<Stats> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("level").forGetter(Stats::level),
                Codec.INT.fieldOf("xp").forGetter(Stats::xp),
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("ranks").forGetter(Stats::ranks),
                Codec.STRING.optionalFieldOf("class", "").forGetter(Stats::className),
                Codec.INT.optionalFieldOf("lost", 0).forGetter(Stats::lost)
        ).apply(i, Stats::new));

        public PlayerClass playerClass() {
            return PlayerClass.of(className);
        }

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
            return level - 1 - spent() - lost;
        }

        public boolean canRaise(Talent t) {
            if (t.tier == 3) return points() > 0 && rank(t) < Talent.MAX_RANK && t.playerClass == playerClass();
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
        player.setAttached(STATS, new Stats(level, xp, s.ranks(), s.className(), s.lost()));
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
        player.setAttached(STATS, new Stats(s.level(), s.xp(), Map.copyOf(ranks), s.className(), s.lost()));
        apply(player);
        return true;
    }

    /** Elige (o cambia) de clase desde el nivel 5; de los puntos de la clase anterior se pierde el 30 % (redondeando arriba). */
    public static boolean chooseClass(ServerPlayerEntity player, PlayerClass playerClass) {
        Stats s = stats(player);
        if (playerClass == null || s.level() < CLASS_LEVEL || playerClass == s.playerClass()) return false;
        Map<String, Integer> ranks = new HashMap<>(s.ranks());
        int classPoints = 0;
        for (Talent t : Talent.values()) {
            if (t.tier == 3) classPoints += s.rank(t);
            if (t.tier == 3) ranks.remove(t.name());
        }
        int lost = (int) Math.ceil(classPoints * CLASS_CHANGE_LOSS);
        player.setAttached(STATS, new Stats(s.level(), s.xp(), Map.copyOf(ranks), playerClass.name(), s.lost() + lost));
        apply(player);
        player.sendMessage(Text.translatable("message.mimod.class_chosen", Text.translatable(playerClass.key())).formatted(Formatting.AQUA), false);
        if (lost > 0) player.sendMessage(Text.translatable("message.mimod.class_lost", lost).formatted(Formatting.RED), false);
        return true;
    }

    /** Rango del talento (0 si no es de su clase). */
    public static int rank(PlayerEntity player, Talent talent) {
        return stats(player).rank(talent);
    }

    /** Mago: enfriamiento de las habilidades de espada (−6 % por rango de Arcano). */
    public static float cooldownMultiplier(PlayerEntity player) {
        return 1F - 0.06F * rank(player, Talent.ARCANE);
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
                addXp(player, Math.round(Math.max(1, (int) (living.getMaxHealth() / 2)) * (1F + 0.1F * rank(player, Talent.WISDOM))));
            }
        });
        // Mago: Meditación cura medio corazón por rango cada 5 s.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 100 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                int rank = rank(player, Talent.MEDITATION);
                if (rank > 0 && player.isAlive() && player.getHealth() < player.getMaxHealth()) player.heal(0.5F * rank);
            }
        });
        // Arquero: Puntería, +8 % de daño de flecha por rango.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.entity.projectile.PersistentProjectileEntity arrow && arrow.getOwner() instanceof ServerPlayerEntity player
                    && arrow.addCommandTag("mimod_class_arrow")) {
                int rank = rank(player, Talent.SHARPSHOOTER);
                if (rank > 0) arrow.setDamage(arrow.getDamage() * (1 + 0.08 * rank));
            }
        });
        // Minero: Buscador, 6 % por rango de doble botín al picar menas (no con toque de seda).
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            int rank = rank(player, Talent.PROSPECTOR);
            if (rank == 0 || player.isCreative() || !(world instanceof net.minecraft.server.world.ServerWorld server)
                    || !state.isIn(net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags.ORES) || world.random.nextFloat() >= 0.06F * rank) return;
            var drops = net.minecraft.block.Block.getDroppedStacks(state, server, pos, blockEntity, player, player.getMainHandStack());
            if (drops.stream().anyMatch(d -> d.isOf(state.getBlock().asItem()))) return;
            drops.forEach(d -> net.minecraft.block.Block.dropStack(world, pos, d));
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
            if (payload.talent().startsWith("class:")) chooseClass(context.player(), PlayerClass.of(payload.talent().substring(6)));
            else if (payload.talent().equals("title:next")) Titles.cycle(context.player());
            else for (Talent t : Talent.values()) if (t.name().equals(payload.talent())) raise(context.player(), t);
        });
    }
}
