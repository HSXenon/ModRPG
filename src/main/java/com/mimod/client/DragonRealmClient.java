package com.mimod.client;

import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EvokerEntityRenderer;
import net.minecraft.client.render.entity.PhantomEntityRenderer;
import net.minecraft.client.render.entity.WitherSkeletonEntityRenderer;

public class DragonRealmClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DRAGON_PORTAL, RenderLayer.getTranslucent());

        // De momento se usan los modelos y texturas de vanilla; el tamaño viene del atributo de escala
        // (jefes) o del tamaño de phantom (dragón del vacío).
        EntityRendererRegistry.register(ModEntities.DRAGON_KNIGHT, WitherSkeletonEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.VOID_SORCERER, EvokerEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.VOID_WYVERN, PhantomEntityRenderer::new);
    }
}
