package com.mimod.mixin;

import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Radio de explosión (el mini creeper explota más pequeño). */
@Mixin(CreeperEntity.class)
public interface CreeperEntityAccessor {
    @Accessor("explosionRadius")
    void mimod$setExplosionRadius(int radius);
}
