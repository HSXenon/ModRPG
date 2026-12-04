package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.AbyssalDragonEntity;
import com.mimod.entity.ModEntities;
import com.mimod.entity.VoidSorcererEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.PillagerEntityRenderer;
import net.minecraft.client.render.entity.SlimeEntityRenderer;
import net.minecraft.client.render.entity.SpiderEntityRenderer;
import net.minecraft.client.render.entity.VexEntityRenderer;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.VexEntity;
import com.mimod.entity.MineWeaverEntity;
import net.minecraft.client.render.entity.ZombieEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.ZombieEntity;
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
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Las criaturas usan modelos de vanilla con texturas propias (generadas con tools/gen_textures.py),
 * salvo el Dragón Abisal, que tiene modelo propio ({@link AbyssalDragonModel}).
 */
public class DragonRealmClient implements ClientModInitializer {
    private static final EntityModelLayer ABYSSAL_DRAGON_LAYER =
            new EntityModelLayer(Identifier.of(DragonRealmMod.MOD_ID, "abyssal_dragon"), "main");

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
                titan = texture("void_titan"),
                watcher = texture("void_watcher"), dragon = texture("abyssal_dragon"), bison = texture("void_bison"), fowl = texture("ash_fowl"), hare = texture("crystal_hare");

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
            { addFeature(new GlowFeature<>(this, texture("void_titan_glow"))); }
            @Override public Identifier getTexture(RavagerEntity e) { return titan; }
        });
        EntityRendererRegistry.register(ModEntities.VOID_WATCHER, ctx -> new ZombieEntityRenderer(ctx) {
            { addFeature(new GlowFeature<>(this, texture("void_watcher_glow"))); }
            @Override public Identifier getTexture(ZombieEntity e) { return watcher; }
        });
        for (var type : List.of(ModEntities.VOID_CROSSBOWMAN, ModEntities.CRYSTAL_STALKER)) {
            Identifier tex = texture(Registries.ENTITY_TYPE.getId(type).getPath());
            EntityRendererRegistry.register(type, ctx -> new PillagerEntityRenderer(ctx) {
                @Override public Identifier getTexture(PillagerEntity e) { return tex; }
            });
        }
        Identifier miner = texture("lost_miner"), weaver = texture("mine_weaver"), wraith = texture("shaft_wraith"), oreSlime = texture("ore_slime");
        EntityRendererRegistry.register(ModEntities.LOST_MINER, ctx -> new ZombieEntityRenderer(ctx) {
            @Override public Identifier getTexture(ZombieEntity e) { return miner; }
        });
        EntityRendererRegistry.register(ModEntities.MINE_WEAVER, ctx -> new SpiderEntityRenderer<MineWeaverEntity>(ctx) {
            @Override public Identifier getTexture(MineWeaverEntity e) { return weaver; }
        });
        EntityRendererRegistry.register(ModEntities.SHAFT_WRAITH, ctx -> new VexEntityRenderer(ctx) {
            @Override public Identifier getTexture(VexEntity e) { return wraith; }
        });
        EntityRendererRegistry.register(ModEntities.ORE_SLIME, ctx -> new SlimeEntityRenderer(ctx) {
            @Override public Identifier getTexture(SlimeEntity e) { return oreSlime; }
        });
        EntityModelLayerRegistry.registerModelLayer(ABYSSAL_DRAGON_LAYER, AbyssalDragonModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.ABYSSAL_DRAGON, ctx -> new MobEntityRenderer<AbyssalDragonEntity, AbyssalDragonModel>(
                ctx, new AbyssalDragonModel(ctx.getPart(ABYSSAL_DRAGON_LAYER)), 1.6F) {
            { addFeature(new GlowFeature<>(this, texture("abyssal_dragon_glow"))); }
            @Override public Identifier getTexture(AbyssalDragonEntity e) { return dragon; }
            @Override protected void scale(AbyssalDragonEntity e, MatrixStack matrices, float tickDelta) { matrices.scale(1.5F, 1.5F, 1.5F); }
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
