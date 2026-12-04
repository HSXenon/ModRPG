package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import com.mimod.entity.VoidSorcererEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.ChickenEntityRenderer;
import net.minecraft.client.render.entity.CowEntityRenderer;
import net.minecraft.client.render.entity.EvokerEntityRenderer;
import net.minecraft.client.render.entity.PhantomEntityRenderer;
import net.minecraft.client.render.entity.RabbitEntityRenderer;
import net.minecraft.client.render.entity.RavagerEntityRenderer;
import net.minecraft.client.render.entity.WitherSkeletonEntityRenderer;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.util.Identifier;

/**
 * Las criaturas usan los modelos de vanilla con texturas propias (generadas con tools/gen_textures.py).
 */
public class DragonRealmClient implements ClientModInitializer {
    private static Identifier texture(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),
                ModBlocks.DRAGON_PORTAL, ModBlocks.VOID_PORTAL, ModBlocks.DRAGON_CRYSTAL_BLOCK);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                ModBlocks.VOID_SAPLING, ModBlocks.VOID_BLOOM, ModBlocks.DRAGON_CRYSTAL_CLUSTER);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.VOID_LEAVES, RenderLayer.getCutoutMipped());

        Identifier knight = texture("dragon_knight"), sorcerer = texture("void_sorcerer"), wyvern = texture("void_wyvern"),
                titan = texture("void_titan"), bison = texture("void_bison"), fowl = texture("ash_fowl"), hare = texture("crystal_hare");

        EntityRendererRegistry.register(ModEntities.DRAGON_KNIGHT, ctx -> new WitherSkeletonEntityRenderer(ctx) {
            @Override public Identifier getTexture(WitherSkeletonEntity e) { return knight; }
        });
        EntityRendererRegistry.register(ModEntities.VOID_SORCERER, ctx -> new EvokerEntityRenderer<VoidSorcererEntity>(ctx) {
            @Override public Identifier getTexture(VoidSorcererEntity e) { return sorcerer; }
        });
        EntityRendererRegistry.register(ModEntities.VOID_WYVERN, ctx -> new PhantomEntityRenderer(ctx) {
            @Override public Identifier getTexture(PhantomEntity e) { return wyvern; }
        });
        EntityRendererRegistry.register(ModEntities.VOID_TITAN, ctx -> new RavagerEntityRenderer(ctx) {
            @Override public Identifier getTexture(RavagerEntity e) { return titan; }
        });
        EntityRendererRegistry.register(ModEntities.VOID_BISON, ctx -> new CowEntityRenderer(ctx) {
            @Override public Identifier getTexture(CowEntity e) { return bison; }
        });
        EntityRendererRegistry.register(ModEntities.ASH_FOWL, ctx -> new ChickenEntityRenderer(ctx) {
            @Override public Identifier getTexture(ChickenEntity e) { return fowl; }
        });
        EntityRendererRegistry.register(ModEntities.CRYSTAL_HARE, ctx -> new RabbitEntityRenderer(ctx) {
            @Override public Identifier getTexture(RabbitEntity e) { return hare; }
        });
    }
}
