package com.mimod.mixin;

import com.mimod.ore.OreGolems;
import net.minecraft.block.BlockState;
import net.minecraft.block.CarvedPumpkinBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gólems de mena: al poner la calabaza sobre 4 bloques de una mena en T. */
@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {
    @Inject(method = "onBlockAdded", at = @At("TAIL"))
    private void mimod$oreGolem(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify, CallbackInfo ci) {
        if (!oldState.isOf(state.getBlock()) && world.getBlockState(pos).isOf(state.getBlock())) OreGolems.trySpawn(world, pos);
    }
}
