package com.mimod.portal;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Datos guardados del Dragon Realm (en el overworld, archivo data/mimod_realm.dat):
 * - Por qué portal del overworld entró cada jugador, para devolverlo ahí.
 * - Altura de la plataforma de llegada.
 * - Cuántos jefes se han derrotado (para invocar a la Ender Dragon).
 */
public class RealmState extends PersistentState {
    private static final String ID = "mimod_realm";

    private final Map<UUID, BlockPos> returnPositions = new HashMap<>();
    private int hubY = Integer.MIN_VALUE;
    private int bossesDefeated = 0;

    public static final PersistentState.Type<RealmState> TYPE =
            new PersistentState.Type<>(RealmState::new, RealmState::fromNbt, null);

    public static RealmState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, ID);
    }

    private static RealmState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        RealmState state = new RealmState();
        NbtCompound returns = nbt.getCompound("Returns");
        for (String key : returns.getKeys()) {
            try {
                state.returnPositions.put(UUID.fromString(key), BlockPos.fromLong(returns.getLong(key)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (nbt.contains("HubY")) state.hubY = nbt.getInt("HubY");
        state.bossesDefeated = nbt.getInt("BossesDefeated");
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtCompound returns = new NbtCompound();
        returnPositions.forEach((uuid, pos) -> returns.putLong(uuid.toString(), pos.asLong()));
        nbt.put("Returns", returns);
        if (hubY != Integer.MIN_VALUE) nbt.putInt("HubY", hubY);
        nbt.putInt("BossesDefeated", bossesDefeated);
        return nbt;
    }

    public @Nullable BlockPos getReturnPos(UUID uuid) {
        return returnPositions.get(uuid);
    }

    public void setReturnPos(UUID uuid, BlockPos pos) {
        returnPositions.put(uuid, pos.toImmutable());
        markDirty();
    }

    public boolean hasHubY() {
        return hubY != Integer.MIN_VALUE;
    }

    public int getHubY() {
        return hubY;
    }

    public void setHubY(int y) {
        hubY = y;
        markDirty();
    }

    public int getBossesDefeated() {
        return bossesDefeated;
    }

    public void setBossesDefeated(int value) {
        bossesDefeated = value;
        markDirty();
    }
}
