package com.mimod.test.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.SaveLoading;
import net.minecraft.test.TestServer;
import net.minecraft.world.dimension.DimensionOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Solo para pruebas: el servidor de GameTest de vanilla crea el mundo con un registro de dimensiones vacío,
 * así que las dimensiones de datapack (mimod:void_lands, mimod:dragon_realm) no existirían. Aquí se le pasan
 * las dimensiones cargadas, como hace la creación normal de un mundo.
 */
@Mixin(TestServer.class)
public class TestServerMixin {
    @ModifyArg(method = "method_40377", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/dimension/DimensionOptionsRegistryHolder;toConfig(Lnet/minecraft/registry/Registry;)Lnet/minecraft/world/dimension/DimensionOptionsRegistryHolder$DimensionsConfig;"))
    private static Registry<DimensionOptions> mimod$includeDatapackDimensions(Registry<DimensionOptions> empty,
                                                                               @Local(argsOnly = true) SaveLoading.LoadContextSupplierContext context) {
        return context.dimensionsRegistryManager().get(RegistryKeys.DIMENSION);
    }
}
