package com.mimod.mixin;

import com.mimod.item.VoidArmorItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Tras armadura y encantamientos, aplica la reducción de la armadura del vacío. */
    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void mimod$voidArmor(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(VoidArmorItem.reduceDamage((LivingEntity) (Object) this, source, cir.getReturnValueF()));
    }
}
