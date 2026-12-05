package com.mimod.waystone;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Piedra de viaje: clic derecho la descubre y abre el mapa; desde el mapa se viaja a las descubiertas. */
public class WaystoneBlock extends Block {
    public static final MapCodec<WaystoneBlock> CODEC = createCodec(WaystoneBlock::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(2, 0, 2, 14, 3, 14), createCuboidShape(4, 3, 4, 12, 15, 12),
            createCuboidShape(3, 15, 3, 13, 16, 13));

    public WaystoneBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            Waystones.discover(serverPlayer, serverWorld, pos);
            Waystones.openMap(serverPlayer, pos);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world instanceof ServerWorld serverWorld) {
            var custom = stack.get(DataComponentTypes.CUSTOM_NAME);
            Waystones.register(serverWorld, pos, custom == null ? null : custom.getString());
            if (placer instanceof ServerPlayerEntity player) Waystones.discover(player, serverWorld, pos);
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world instanceof ServerWorld serverWorld) Waystones.unregister(serverWorld, pos);
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(3) == 0) {
            world.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + random.nextGaussian() * 0.3, pos.getY() + 1.2,
                    pos.getZ() + 0.5 + random.nextGaussian() * 0.3, 0, -0.5, 0);
        }
    }
}
