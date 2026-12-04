package com.mimod.portal;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Detecta un marco de portal vertical hecho de bloques del tag {@code mimod:dragon_portal_frame}
 * (piedra del End y ladrillos de piedra del End) y rellena su interior con el bloque de portal.
 *
 * El interior puede tener cualquier forma cerrada, con un mínimo de 2 de ancho x 3 de alto y
 * un máximo de 21 x 21, igual que un portal del Nether.
 */
public final class PortalShape {
    private PortalShape() {}

    public static final TagKey<Block> FRAME_BLOCKS =
            TagKey.of(RegistryKeys.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "dragon_portal_frame"));

    public static final int MAX_SIZE = 21;
    private static final int MIN_WIDTH = 2;
    private static final int MIN_HEIGHT = 3;

    public record Result(Direction.Axis axis, List<BlockPos> interior) {}

    public static boolean isFrame(BlockState state) {
        return state.isIn(FRAME_BLOCKS);
    }

    /** Busca un marco válido cuyo interior contenga {@code start}, probando ambos ejes horizontales. */
    public static Optional<Result> find(WorldAccess world, BlockPos start) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            Optional<Result> result = findOnAxis(world, start, axis);
            if (result.isPresent()) return result;
        }
        return Optional.empty();
    }

    private static Optional<Result> findOnAxis(WorldAccess world, BlockPos start, Direction.Axis axis) {
        if (!world.getBlockState(start).isAir()) return Optional.empty();

        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction[] inPlane = {Direction.UP, Direction.DOWN, side, side.getOpposite()};

        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        int minH = coord(start, axis), maxH = minH, minY = start.getY(), maxY = minY;

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction dir : inPlane) {
                BlockPos next = pos.offset(dir);
                if (visited.contains(next)) continue;
                BlockState state = world.getBlockState(next);
                if (state.isAir()) {
                    int h = coord(next, axis);
                    minH = Math.min(minH, h);
                    maxH = Math.max(maxH, h);
                    minY = Math.min(minY, next.getY());
                    maxY = Math.max(maxY, next.getY());
                    // El "interior" se sale del tamaño máximo: no es un marco cerrado.
                    if (maxH - minH >= MAX_SIZE || maxY - minY >= MAX_SIZE) return Optional.empty();
                    visited.add(next);
                    queue.add(next);
                } else if (!isFrame(state)) {
                    return Optional.empty();
                }
            }
        }

        if (maxH - minH + 1 < MIN_WIDTH || maxY - minY + 1 < MIN_HEIGHT) return Optional.empty();
        return Optional.of(new Result(axis, new ArrayList<>(visited)));
    }

    private static int coord(BlockPos pos, Direction.Axis axis) {
        return axis == Direction.Axis.X ? pos.getX() : pos.getZ();
    }

    /** Rellena el interior sin disparar actualizaciones de vecinos (igual que el portal del Nether). */
    public static void fill(WorldAccess world, Result result) {
        BlockState portal = ModBlocks.DRAGON_PORTAL.getDefaultState().with(DragonPortalBlock.AXIS, result.axis());
        for (BlockPos pos : result.interior()) {
            world.setBlockState(pos, portal, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }
}
