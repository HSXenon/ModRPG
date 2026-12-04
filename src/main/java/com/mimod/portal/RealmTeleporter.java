package com.mimod.portal;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.realm.RealmState;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Decide a dónde lleva el portal:
 * - Desde cualquier dimensión → plataforma de llegada del Dragon Realm (cerca de 0,0, sobre la isla central).
 * - Desde el Dragon Realm → el portal por el que entró ese jugador (o el spawn del mundo).
 *
 * La plataforma de llegada tiene un portal de vuelta ya encendido; si alguien lo rompe,
 * se reconstruye la próxima vez que alguien llegue.
 */
public final class RealmTeleporter {
    private RealmTeleporter() {}

    private static final TeleportTarget.PostDimensionTransition AFTER_TELEPORT =
            TeleportTarget.SEND_TRAVEL_THROUGH_PORTAL_PACKET.then(TeleportTarget.ADD_PORTAL_CHUNK_TICKET);

    /** Interior del portal de vuelta en el hub: x ∈ [-1, 0], y ∈ [hubY, hubY + 2], z = HUB_PORTAL_Z. */
    private static final int HUB_PORTAL_Z = 4;
    private static final int HUB_RADIUS = 4;

    public static @Nullable TeleportTarget createTarget(ServerWorld from, Entity entity, BlockPos portalPos) {
        MinecraftServer server = from.getServer();
        RealmState state = RealmState.get(server);

        if (from.getRegistryKey().equals(DragonRealmMod.DRAGON_REALM)) {
            ServerWorld overworld = server.getOverworld();
            BlockPos target = state.getReturnPos(entity.getUuid());
            if (target == null || !isSafe(overworld, target)) {
                BlockPos column = target != null ? target : overworld.getSpawnPos();
                overworld.getChunk(column);
                target = overworld.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
            }
            return new TeleportTarget(overworld, Vec3d.ofBottomCenter(target), Vec3d.ZERO,
                    entity.getYaw(), entity.getPitch(), AFTER_TELEPORT);
        }

        ServerWorld realm = server.getWorld(DragonRealmMod.DRAGON_REALM);
        if (realm == null) return null;

        if (entity instanceof PlayerEntity && from.getRegistryKey().equals(net.minecraft.world.World.OVERWORLD)) {
            state.setReturnPos(entity.getUuid(), lowestPortalBlock(from, portalPos));
        }
        BlockPos arrival = ensureHub(realm, state);
        // Mirando hacia el sur, de frente al portal de vuelta.
        return new TeleportTarget(realm, Vec3d.ofBottomCenter(arrival), Vec3d.ZERO, 0.0F, 0.0F, AFTER_TELEPORT);
    }

    /** Baja por la columna de bloques de portal para que el jugador aparezca con los pies en el suelo. */
    private static BlockPos lowestPortalBlock(ServerWorld world, BlockPos pos) {
        BlockPos.Mutable p = pos.mutableCopy();
        while (world.getBlockState(p.down()).isOf(ModBlocks.DRAGON_PORTAL)) p.move(Direction.DOWN);
        return p.toImmutable();
    }

    private static boolean isSafe(ServerWorld world, BlockPos feet) {
        world.getChunk(feet);
        BlockState legs = world.getBlockState(feet);
        BlockState head = world.getBlockState(feet.up());
        return legs.getCollisionShape(world, feet).isEmpty() && head.getCollisionShape(world, feet.up()).isEmpty();
    }

    /** Asegura que existe la plataforma de llegada con su portal de vuelta. Devuelve la posición de llegada. */
    public static BlockPos ensureHub(ServerWorld realm, RealmState state) {
        if (!state.hasHubY()) {
            realm.getChunk(0, 0);
            int top = realm.getTopY(Heightmap.Type.MOTION_BLOCKING, 0, 0);
            if (top <= realm.getBottomY() + 1) top = 64; // vacío: plataforma flotante
            state.setHubY(MathHelper.clamp(top, realm.getBottomY() + 2, realm.getTopY() - 8));
        }
        int y = state.getHubY();
        if (!realm.getBlockState(new BlockPos(0, y, HUB_PORTAL_Z)).isOf(ModBlocks.DRAGON_PORTAL)) {
            buildHub(realm, y);
        }
        return new BlockPos(0, y, 0);
    }

    private static void buildHub(ServerWorld world, int y) {
        // Suelo de obsidiana y aire por encima.
        for (int x = -HUB_RADIUS; x <= HUB_RADIUS; x++) {
            for (int z = -HUB_RADIUS; z <= HUB_RADIUS; z++) {
                world.setBlockState(new BlockPos(x, y - 1, z), Blocks.OBSIDIAN.getDefaultState());
                for (int dy = 0; dy < 5; dy++) {
                    world.setBlockState(new BlockPos(x, y + dy, z), Blocks.AIR.getDefaultState());
                }
            }
        }
        // Marco de ladrillos de piedra del End (4 x 5) con interior de 2 x 3.
        List<BlockPos> interior = new ArrayList<>();
        for (int x = -2; x <= 1; x++) {
            for (int yy = y - 1; yy <= y + 3; yy++) {
                BlockPos pos = new BlockPos(x, yy, HUB_PORTAL_Z);
                boolean isInterior = x >= -1 && x <= 0 && yy >= y && yy <= y + 2;
                if (isInterior) {
                    interior.add(pos);
                } else {
                    world.setBlockState(pos, Blocks.END_STONE_BRICKS.getDefaultState());
                }
            }
        }
        PortalShape.fill(world, new PortalShape.Result(Direction.Axis.X, interior));
    }
}
