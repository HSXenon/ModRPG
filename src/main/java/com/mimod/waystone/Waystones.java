package com.mimod.waystone;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.ArrayList;
import java.util.List;

/** Piedras de viaje: registro, descubrimiento por jugador, sincronización con el mapa y viajes. */
public final class Waystones {
    private Waystones() {}

    /** Niveles de experiencia por viaje (en creativo es gratis). */
    public static final int COST_SAME_DIMENSION = 1;
    public static final int COST_OTHER_DIMENSION = 3;

    public static final Block WAYSTONE = Registry.register(Registries.BLOCK, id("waystone"), new WaystoneBlock(
            AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).strength(4.0F, 1200.0F).requiresTool()
                    .sounds(BlockSoundGroup.DEEPSLATE_BRICKS).luminance(state -> 7).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
    public static final Item WAYSTONE_ITEM = Registry.register(Registries.ITEM, id("waystone"),
            new BlockItem(WAYSTONE, new Item.Settings().rarity(Rarity.UNCOMMON)));

    /** Piedras que ha descubierto cada jugador. */
    public static final AttachmentType<List<GlobalPos>> DISCOVERED = AttachmentRegistry.<List<GlobalPos>>builder()
            .persistent(GlobalPos.CODEC.listOf()).copyOnDeath().initializer(List::of)
            .buildAndRegister(id("discovered_waystones"));

    public record Entry(GlobalPos pos, String name) {
        public static final PacketCodec<RegistryByteBuf, Entry> CODEC = PacketCodec.tuple(
                GlobalPos.PACKET_CODEC, Entry::pos, PacketCodecs.STRING, Entry::name, Entry::new);
    }

    /** Servidor → cliente: piedras descubiertas que siguen existiendo. */
    public record ListPayload(List<Entry> entries) implements CustomPayload {
        public static final Id<ListPayload> ID = new Id<>(id("waystones"));
        public static final PacketCodec<RegistryByteBuf, ListPayload> CODEC = Entry.CODEC.collect(PacketCodecs.toList()).xmap(ListPayload::new, ListPayload::entries);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Servidor → cliente: abrir el mapa centrado en una piedra. */
    public record OpenMapPayload(BlockPos focus) implements CustomPayload {
        public static final Id<OpenMapPayload> ID = new Id<>(id("open_map"));
        public static final PacketCodec<RegistryByteBuf, OpenMapPayload> CODEC = BlockPos.PACKET_CODEC.<RegistryByteBuf>cast().xmap(OpenMapPayload::new, OpenMapPayload::focus);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Cliente → servidor: viajar a una piedra descubierta. */
    public record TravelPayload(GlobalPos target) implements CustomPayload {
        public static final Id<TravelPayload> ID = new Id<>(id("travel"));
        public static final PacketCodec<RegistryByteBuf, TravelPayload> CODEC = GlobalPos.PACKET_CODEC.<RegistryByteBuf>cast().xmap(TravelPayload::new, TravelPayload::target);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    public static String register(ServerWorld world, BlockPos pos, String customName) {
        return WaystoneState.get(world.getServer()).register(GlobalPos.create(world.getRegistryKey(), pos.toImmutable()), customName, world.getRandom());
    }

    static void unregister(ServerWorld world, BlockPos pos) {
        if (WaystoneState.get(world.getServer()).remove(GlobalPos.create(world.getRegistryKey(), pos))) {
            world.getServer().getPlayerManager().getPlayerList().forEach(Waystones::sync);
        }
    }

    /** Las piedras generadas en estructuras se registran al usarlas por primera vez. */
    public static void discover(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        String name = register(world, pos, null);
        GlobalPos global = GlobalPos.create(world.getRegistryKey(), pos.toImmutable());
        List<GlobalPos> known = player.getAttachedOrElse(DISCOVERED, List.of());
        if (!known.contains(global)) {
            List<GlobalPos> updated = new ArrayList<>(known);
            updated.add(global);
            player.setAttached(DISCOVERED, List.copyOf(updated));
            player.sendMessage(Text.translatable("message.mimod.waystone_discovered", name).formatted(Formatting.AQUA), true);
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.BLOCKS, 1.0F, 1.2F);
        }
        sync(player);
    }

    /** Descubiertas que todavía existen. */
    public static List<Entry> known(ServerPlayerEntity player) {
        WaystoneState state = WaystoneState.get(player.getServer());
        List<Entry> entries = new ArrayList<>();
        for (GlobalPos pos : player.getAttachedOrElse(DISCOVERED, List.of())) {
            String name = state.name(pos);
            if (name != null) entries.add(new Entry(pos, name));
        }
        return entries;
    }

    public static void sync(ServerPlayerEntity player) {
        if (ServerPlayNetworking.canSend(player, ListPayload.ID)) ServerPlayNetworking.send(player, new ListPayload(known(player)));
    }

    static void openMap(ServerPlayerEntity player, BlockPos focus) {
        if (ServerPlayNetworking.canSend(player, OpenMapPayload.ID)) ServerPlayNetworking.send(player, new OpenMapPayload(focus));
    }

    public static int cost(ServerPlayerEntity player, GlobalPos target) {
        if (player.isCreative()) return 0;
        return target.dimension().equals(player.getWorld().getRegistryKey()) ? COST_SAME_DIMENSION : COST_OTHER_DIMENSION;
    }

    /** Viaja a una piedra descubierta (comprueba que siga ahí y que haya niveles). */
    public static boolean travel(ServerPlayerEntity player, GlobalPos target) {
        if (known(player).stream().noneMatch(e -> e.pos().equals(target))) return false;
        ServerWorld world = player.getServer().getWorld(target.dimension());
        if (world == null || !world.getBlockState(target.pos()).isOf(WAYSTONE)) {
            if (world != null) unregister(world, target.pos());
            player.sendMessage(Text.translatable("message.mimod.waystone_gone").formatted(Formatting.RED), true);
            return false;
        }
        int cost = cost(player, target);
        if (player.experienceLevel < cost) {
            player.sendMessage(Text.translatable("message.mimod.waystone_cost", cost).formatted(Formatting.RED), true);
            return false;
        }
        player.addExperienceLevels(-cost);
        BlockPos pos = target.pos();
        player.teleport(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, player.getYaw(), player.getPitch());
        world.playSound(null, pos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(ListPayload.ID, ListPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenMapPayload.ID, OpenMapPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TravelPayload.ID, TravelPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TravelPayload.ID, (payload, context) -> travel(context.player(), payload.target()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
    }
}
