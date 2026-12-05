package com.mimod.waystone;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.PersistentState;

import java.util.LinkedHashMap;
import java.util.Map;

/** Todas las piedras de viaje del mundo con su nombre (se guarda con el mundo normal). */
public class WaystoneState extends PersistentState {
    private static final String ID = "mimod_waystones";
    private static final String[] START = {"Al", "Bel", "Cor", "Dra", "El", "Fen", "Gal", "Hel", "Ir", "Kal", "Lor", "Mar", "Nor", "Or",
            "Pel", "Ros", "Sel", "Tor", "Ul", "Val", "Zar"};
    private static final String[] END = {"aria", "dor", "esta", "ia", "ira", "mar", "nor", "ora", "quel", "rion", "ssa", "teo", "valle", "zón"};

    public static final PersistentState.Type<WaystoneState> TYPE = new PersistentState.Type<>(WaystoneState::new, WaystoneState::fromNbt, null);

    private final Map<GlobalPos, String> waystones = new LinkedHashMap<>();

    public static WaystoneState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, ID);
    }

    public Map<GlobalPos, String> all() {
        return waystones;
    }

    public String name(GlobalPos pos) {
        return waystones.get(pos);
    }

    /** Registra la piedra si no lo estaba; sin nombre propio recibe uno inventado. */
    public String register(GlobalPos pos, String customName, Random random) {
        String existing = waystones.get(pos);
        if (existing != null && customName == null) return existing;
        String name = customName != null ? customName : START[random.nextInt(START.length)] + END[random.nextInt(END.length)];
        waystones.put(pos, name);
        markDirty();
        return name;
    }

    public boolean remove(GlobalPos pos) {
        boolean removed = waystones.remove(pos) != null;
        if (removed) markDirty();
        return removed;
    }

    private static WaystoneState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        WaystoneState state = new WaystoneState();
        for (NbtElement e : nbt.getList("Waystones", NbtElement.COMPOUND_TYPE)) {
            NbtCompound c = (NbtCompound) e;
            var dim = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(c.getString("Dim")));
            state.waystones.put(GlobalPos.create(dim, BlockPos.fromLong(c.getLong("Pos"))), c.getString("Name"));
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtList list = new NbtList();
        waystones.forEach((pos, name) -> {
            NbtCompound c = new NbtCompound();
            c.putString("Dim", pos.dimension().getValue().toString());
            c.putLong("Pos", pos.pos().asLong());
            c.putString("Name", name);
            list.add(c);
        });
        nbt.put("Waystones", list);
        return nbt;
    }
}
