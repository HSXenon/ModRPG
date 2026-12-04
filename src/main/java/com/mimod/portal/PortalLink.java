package com.mimod.portal;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Un tipo de portal: qué marco lo forma, con qué objeto se enciende y a qué dimensión lleva.
 * Desde cualquier otra dimensión lleva a {@code destination}; desde {@code destination} vuelve al overworld.
 *
 * @param hubFloor  suelo de la plataforma de llegada
 * @param hubFrame  bloque del marco del portal de vuelta (debe estar en {@code frame})
 */
public record PortalLink(RegistryKey<World> destination, TagKey<Block> frame, Item igniter,
                         Supplier<Block> portal, Supplier<Block> hubFloor, Supplier<Block> hubFrame) {

    public BlockState portalState(Direction.Axis axis) {
        return portal.get().getDefaultState().with(RealmPortalBlock.AXIS, axis);
    }

    /** Interior del portal si {@code framePos} es parte de un marco válido y la cara apunta a su interior. */
    public Optional<PortalShape.Result> findShape(WorldAccess world, BlockPos framePos, Direction side) {
        if (!world.getBlockState(framePos).isIn(frame)) return Optional.empty();
        return PortalShape.find(world, framePos.offset(side), frame);
    }

    /** Enciende el portal; devuelve false si el marco no es válido. */
    public boolean tryIgnite(WorldAccess world, BlockPos framePos, Direction side) {
        Optional<PortalShape.Result> shape = findShape(world, framePos, side);
        shape.ifPresent(result -> PortalShape.fill(world, result, this));
        return shape.isPresent();
    }
}
