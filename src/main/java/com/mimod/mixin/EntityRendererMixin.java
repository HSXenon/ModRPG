package com.mimod.mixin;

import com.mimod.rpg.HealthBars;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Barra de vida flotante sobre las criaturas heridas o apuntadas (como una etiqueta de nombre). */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    @Shadow @Final protected EntityRenderDispatcher dispatcher;

    @Shadow public abstract TextRenderer getTextRenderer();

    @Inject(method = "render", at = @At("TAIL"))
    private void mimod$healthBar(T entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(entity instanceof LivingEntity living) || client.options.hudHidden || client.world == null) return;
        if (dispatcher.getSquaredDistanceToCamera(entity) > HealthBars.RANGE * HealthBars.RANGE) return;
        if (!HealthBars.shows(living, client.targetedEntity == entity)) return;
        Text text = HealthBars.text(living.getHealth(), living.getMaxHealth(), HealthBars.level(living, client.world.getTimeOfDay()));
        matrices.push();
        matrices.translate(0, entity.getHeight() + (entity.hasCustomName() ? 0.75 : 0.5), 0);
        matrices.multiply(dispatcher.getRotation());
        matrices.scale(0.025F, -0.025F, 0.025F);
        TextRenderer font = getTextRenderer();
        int background = (int) (client.options.getTextBackgroundOpacity(0.25F) * 255.0F) << 24;
        font.draw(text, -font.getWidth(text) / 2F, 0, 0xFFFFFFFF, false, matrices.peek().getPositionMatrix(), consumers,
                TextRenderer.TextLayerType.NORMAL, background, light);
        matrices.pop();
    }
}
