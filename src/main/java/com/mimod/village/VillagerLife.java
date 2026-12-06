package com.mimod.village;

import com.mimod.DragonRealmMod;
import com.mimod.rpg.Reputation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Vida propia de los aldeanos: cada uno recibe nombre, personalidad y regalo favorito al interactuar por
 * primera vez. Clic derecho abre un menú por chat (saludar, bromear, dar regalo, comerciar, cortejar,
 * familia); la relación sube o baja y, lo bastante alta con un anillo de compromiso, permite casarse.
 * Los matrimonios tienen hijos de vez en cuando (aldeanos a escala reducida que crecen solos) y suben
 * la reputación de la aldea en cada interacción positiva.
 */
public final class VillagerLife {
    private VillagerLife() {}

    public enum Trait {
        AMABLE(3, 1), GRUNON(-1, -2), TIMIDO(1, -1), ALEGRE(1, 3), SERIO(0, -1);

        public final int greetBonus, jokeBonus;

        Trait(int greetBonus, int jokeBonus) {
            this.greetBonus = greetBonus;
            this.jokeBonus = jokeBonus;
        }
    }

    private static final String[] NAMES = {"Mateo", "Lucia", "Diego", "Sofia", "Hugo", "Elena", "Pablo",
            "Marta", "Bruno", "Clara", "Ines", "Tomas", "Nora", "Leo", "Vera"};
    private static final Item[] GIFTS = {Items.BREAD, Items.APPLE, Items.CAKE, Items.COOKIE, Items.SUNFLOWER,
            Items.HONEY_BOTTLE, Items.PAPER, Items.EMERALD};
    private static final Random RNG = Random.create();
    public static final int MARRY_THRESHOLD = 150;
    public static final int MAX_RELATION = 200, MIN_RELATION = -100;

    public record Data(String name, int trait, String gift, Map<String, Integer> relationship, String spouse, int children) {
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Data::name),
                Codec.INT.fieldOf("trait").forGetter(Data::trait),
                Codec.STRING.fieldOf("gift").forGetter(Data::gift),
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("relationship").forGetter(Data::relationship),
                Codec.STRING.fieldOf("spouse").forGetter(Data::spouse),
                Codec.INT.fieldOf("children").forGetter(Data::children)
        ).apply(i, Data::new));

        public static Data random() {
            Trait t = Trait.values()[RNG.nextInt(Trait.values().length)];
            Item gift = GIFTS[RNG.nextInt(GIFTS.length)];
            String name = NAMES[RNG.nextInt(NAMES.length)];
            return new Data(name, t.ordinal(), Registries.ITEM.getId(gift).toString(), Map.of(), "", 0);
        }

        public Trait traitValue() {
            return Trait.values()[Math.floorMod(trait, Trait.values().length)];
        }

        public Item giftItem() {
            Item item = Registries.ITEM.get(Identifier.tryParse(gift));
            return item == Items.AIR ? Items.BREAD : item;
        }

        public int relationWith(PlayerEntity player) {
            return relationship.getOrDefault(player.getUuidAsString(), 0);
        }

        public Data withRelation(PlayerEntity player, int value) {
            Map<String, Integer> copy = new HashMap<>(relationship);
            copy.put(player.getUuidAsString(), Math.max(MIN_RELATION, Math.min(MAX_RELATION, value)));
            return new Data(name, trait, gift, copy, spouse, children);
        }

        public Data withSpouse(String uuid) {
            return new Data(name, trait, gift, relationship, uuid, children);
        }

        public Data withChildren(int value) {
            return new Data(name, trait, gift, relationship, spouse, value);
        }
    }

    public static final AttachmentType<Data> PERSONALITY = AttachmentRegistry.<Data>builder()
            .persistent(Data.CODEC).initializer(Data::random)
            .buildAndRegister(id("villager_life"));
    public static final AttachmentType<Integer> GROW_TICKS = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).initializer(() -> 0)
            .buildAndRegister(id("villager_grow_ticks"));

    public static final Item WEDDING_RING = Registry.register(Registries.ITEM, id("wedding_ring"),
            new Item(new Item.Settings().rarity(net.minecraft.util.Rarity.RARE)));

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    public static Data data(VillagerEntity villager) {
        return villager.getAttachedOrCreate(PERSONALITY);
    }

    private static boolean isChild(VillagerEntity villager) {
        return villager.getAttachedOrElse(GROW_TICKS, 0) > 0;
    }

    public static void init() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient || hand != Hand.MAIN_HAND || player.isSneaking() || !(entity instanceof VillagerEntity villager)
                    || isChild(villager)) {
                return ActionResult.PASS;
            }
            if (player instanceof ServerPlayerEntity serverPlayer) openMenu(serverPlayer, villager);
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("aldeano")
                .then(argument("accion", StringArgumentType.word())
                        .then(argument("id", IntegerArgumentType.integer())
                                .executes(ctx -> handleAction(ctx.getSource().getPlayerOrThrow(),
                                        StringArgumentType.getString(ctx, "accion"),
                                        IntegerArgumentType.getInteger(ctx, "id")))))));
        ServerTickEvents.END_SERVER_TICK.register(VillagerLife::tickServer);
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity player && killed instanceof VillagerEntity villager) {
                Data data = data(villager);
                if (data.spouse().equals(player.getUuidAsString())) player.sendMessage(
                        Text.translatable("villager_life.mimod.widowed").formatted(Formatting.DARK_RED), false);
            }
        });
    }

    private static int scanTimer = 0;

    private static void tickServer(MinecraftServer server) {
        if (++scanTimer < 200) return;
        scanTimer = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerWorld world = player.getServerWorld();
            for (VillagerEntity villager : world.getEntitiesByClass(VillagerEntity.class, player.getBoundingBox().expand(32), v -> true)) {
                tickVillager(world, villager);
            }
        }
    }

    private static void tickVillager(ServerWorld world, VillagerEntity villager) {
        int grow = villager.getAttachedOrElse(GROW_TICKS, 0);
        if (grow > 0) {
            grow -= 200;
            villager.setAttached(GROW_TICKS, Math.max(0, grow));
            var scale = villager.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
            if (scale != null) scale.setBaseValue(grow <= 0 ? 1.0 : 0.5 + 0.5 * (1.0 - grow / 24000.0));
            return;
        }
        Data data = data(villager);
        if (data.spouse().isEmpty()) return;
        ServerPlayerEntity spouse = world.getServer().getPlayerManager().getPlayer(java.util.UUID.fromString(data.spouse()));
        if (spouse == null || !villager.isAlive() || villager.squaredDistanceTo(spouse) > 2500) return;
        if (RNG.nextInt(30) == 0) {
            spouse.getInventory().offerOrDrop(new ItemStack(data.giftItem(), 1 + RNG.nextInt(3)));
            spouse.sendMessage(Text.translatable("villager_life.mimod.daily_gift", data.name()).formatted(Formatting.LIGHT_PURPLE), true);
        }
        if (data.children() < 3 && RNG.nextInt(200) == 0) {
            VillagerEntity child = EntityType.VILLAGER.create(world);
            if (child != null) {
                child.refreshPositionAndAngles(villager.getX(), villager.getY(), villager.getZ(), villager.getYaw(), 0);
                child.setAttached(PERSONALITY, Data.random());
                child.setAttached(GROW_TICKS, 24000);
                var scale = child.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
                if (scale != null) scale.setBaseValue(0.5);
                world.spawnEntity(child);
                villager.setAttached(PERSONALITY, data.withChildren(data.children() + 1));
                spouse.sendMessage(Text.translatable("villager_life.mimod.born", data.name()).formatted(Formatting.GREEN), false);
            }
        }
    }

    private static void openMenu(ServerPlayerEntity player, VillagerEntity villager) {
        Data data = data(villager);
        int id = villager.getId();
        player.sendMessage(Text.translatable("villager_life.mimod.header", data.name(),
                Text.translatable("villager_life.mimod.trait." + data.traitValue().name().toLowerCase(Locale.ROOT)),
                data.relationWith(player)).formatted(Formatting.GOLD), false);
        if (!data.spouse().isEmpty()) {
            player.sendMessage(Text.translatable(data.spouse().equals(player.getUuidAsString())
                    ? "villager_life.mimod.your_spouse" : "villager_life.mimod.married").formatted(Formatting.LIGHT_PURPLE), false);
        }
        player.sendMessage(menuLine("saludar", id, Formatting.GREEN)
                .append(menuLine("bromear", id, Formatting.YELLOW))
                .append(menuLine("regalo", id, Formatting.AQUA)), false);
        player.sendMessage(menuLine("comerciar", id, Formatting.GOLD)
                .append(menuLine("cortejar", id, Formatting.LIGHT_PURPLE))
                .append(menuLine("familia", id, Formatting.GRAY)), false);
    }

    private static MutableText menuLine(String action, int id, Formatting color) {
        return Text.literal(" [").formatted(Formatting.DARK_GRAY)
                .append(Text.translatable("villager_life.mimod.action." + action).formatted(color)
                        .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/aldeano " + action + " " + id))))
                .append(Text.literal("] ").formatted(Formatting.DARK_GRAY));
    }

    public static int handleAction(ServerPlayerEntity player, String action, int entityId) {
        if (!(player.getServerWorld().getEntityById(entityId) instanceof VillagerEntity villager) || !villager.isAlive()) return 0;
        if (villager.squaredDistanceTo(player) > 144) {
            player.sendMessage(Text.translatable("villager_life.mimod.too_far").formatted(Formatting.GRAY), true);
            return 0;
        }
        Data data = data(villager);
        switch (action) {
            case "saludar" -> {
                int bonus = 2 + data.traitValue().greetBonus;
                villager.setAttached(PERSONALITY, data.withRelation(player, data.relationWith(player) + bonus));
                player.sendMessage(Text.translatable("villager_life.mimod.greeted", data.name()).formatted(Formatting.GREEN), true);
                Reputation.add(player, 1);
                villager.playSound(SoundEvents.ENTITY_VILLAGER_AMBIENT, 1F, 1F);
            }
            case "bromear" -> {
                int bonus = data.traitValue().jokeBonus;
                villager.setAttached(PERSONALITY, data.withRelation(player, data.relationWith(player) + bonus));
                player.sendMessage(Text.translatable(bonus >= 0 ? "villager_life.mimod.joke_ok" : "villager_life.mimod.joke_bad",
                        data.name()).formatted(bonus >= 0 ? Formatting.GREEN : Formatting.RED), true);
                villager.playSound(bonus >= 0 ? SoundEvents.ENTITY_VILLAGER_YES : SoundEvents.ENTITY_VILLAGER_NO, 1F, 1F);
            }
            case "regalo" -> gift(player, villager, data);
            case "comerciar" -> player.sendMessage(Text.translatable("villager_life.mimod.trade_hint").formatted(Formatting.GRAY), true);
            case "cortejar" -> marry(player, villager, data);
            case "familia" -> family(player, villager, data);
            default -> {}
        }
        return 1;
    }

    private static void gift(ServerPlayerEntity player, VillagerEntity villager, Data data) {
        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) {
            player.sendMessage(Text.translatable("villager_life.mimod.no_gift").formatted(Formatting.GRAY), true);
            return;
        }
        boolean loved = stack.isOf(data.giftItem());
        int amount = loved ? 15 : (stack.isOf(Items.EMERALD) || stack.isOf(Items.DIAMOND) ? 6 : 2);
        villager.setAttached(PERSONALITY, data.withRelation(player, data.relationWith(player) + amount));
        stack.decrement(1);
        Reputation.add(player, 1);
        player.sendMessage(Text.translatable(loved ? "villager_life.mimod.gift_loved" : "villager_life.mimod.gift_ok",
                data.name()).formatted(loved ? Formatting.LIGHT_PURPLE : Formatting.GREEN), true);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1F, 1F);
    }

    private static void marry(ServerPlayerEntity player, VillagerEntity villager, Data data) {
        if (!data.spouse().isEmpty()) {
            player.sendMessage(Text.translatable("villager_life.mimod.already_married").formatted(Formatting.RED), true);
            return;
        }
        if (data.relationWith(player) < MARRY_THRESHOLD) {
            player.sendMessage(Text.translatable("villager_life.mimod.needs_relation", MARRY_THRESHOLD).formatted(Formatting.GRAY), true);
            return;
        }
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(WEDDING_RING)) {
            player.sendMessage(Text.translatable("villager_life.mimod.needs_ring").formatted(Formatting.GRAY), true);
            return;
        }
        stack.decrement(1);
        villager.setAttached(PERSONALITY, data.withSpouse(player.getUuidAsString()));
        Reputation.add(player, 20);
        player.getServerWorld().getServer().getPlayerManager().broadcast(
                Text.translatable("villager_life.mimod.wedding", player.getDisplayName(), data.name()).formatted(Formatting.GOLD), false);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_CELEBRATE, 1F, 1F);
    }

    private static void family(ServerPlayerEntity player, VillagerEntity villager, Data data) {
        if (data.spouse().isEmpty()) {
            player.sendMessage(Text.translatable("villager_life.mimod.no_family").formatted(Formatting.GRAY), true);
            return;
        }
        player.sendMessage(Text.translatable("villager_life.mimod.family_info", data.name(), data.children()).formatted(Formatting.AQUA), false);
    }
}
