package com.mimod.mixin;

import com.mimod.rpg.Reputation;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reputación con las aldeas: precios y tratos raros al comerciar, y +1 por cada trato. */
@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin {
    @Inject(method = "prepareOffersFor", at = @At("TAIL"))
    private void mimod$reputationPrices(PlayerEntity player, CallbackInfo ci) {
        if (!player.getWorld().isClient) Reputation.prepare(((VillagerEntity) (Object) this).getOffers(), player);
    }

    @Inject(method = "resetCustomer", at = @At("HEAD"))
    private void mimod$removeRareOffers(CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient) Reputation.cleanup(self.getOffers(), self.getCustomer());
    }

    @Inject(method = "afterUsing", at = @At("HEAD"))
    private void mimod$tradeReputation(TradeOffer offer, CallbackInfo ci) {
        if (((VillagerEntity) (Object) this).getCustomer() instanceof ServerPlayerEntity player) {
            Reputation.add(player, 1);
            com.mimod.rpg.Skills.add(player, com.mimod.rpg.Skills.Skill.COMERCIO, 3);
        }
    }
}
