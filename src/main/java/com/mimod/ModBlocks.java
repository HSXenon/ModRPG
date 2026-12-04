package com.mimod;

import com.mimod.portal.DragonPortalBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class ModBlocks {
    private ModBlocks() {}

    /** Bloque de portal que se crea dentro del marco al usar un ojo de ender. */
    public static final DragonPortalBlock DRAGON_PORTAL = register("dragon_portal",
            new DragonPortalBlock(AbstractBlock.Settings.create()
                    .noCollision()
                    .strength(-1.0F)
                    .sounds(BlockSoundGroup.GLASS)
                    .luminance(state -> 11)
                    .pistonBehavior(PistonBehavior.BLOCK)
                    .dropsNothing()));

    private static <T extends Block> T register(String name, T block) {
        return Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name), block);
    }

    /** Fuerza la carga de la clase (y por lo tanto el registro). */
    public static void init() {}
}
