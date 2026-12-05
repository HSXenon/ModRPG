package com.mimod.ore;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Gólem de una mena: protege como el de hierro, su golpe tiene el efecto de su mena y se cura con su material. */
public class OreGolemEntity extends IronGolemEntity {
    public OreGolemEntity(EntityType<? extends IronGolemEntity> type, World world) {
        super(type, world);
    }

    public OreKind ore() {
        return OreGolems.ORE_OF.get(getType());
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) onHit(living);
        return hit;
    }

    /** Efecto especial de cada mena al golpear. */
    public void onHit(LivingEntity target) {
        switch (ore()) {
            case COAL -> target.setOnFireFor(4);
            case COPPER -> target.addVelocity(0, 0.6, 0);
            case GOLD -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 0), this);
            case REDSTONE -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1), this);
            case LAPIS -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 30, 0), this);
            case QUARTZ -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0), this);
            case EMERALD -> heal(3);
            case NETHERITE -> target.takeKnockback(1.5, getX() - target.getX(), getZ() - target.getZ());
            case UMBRITE -> target.teleport(target.getX() + random.nextBetween(-6, 6), target.getY(), target.getZ() + random.nextBetween(-6, 6), true);
            case DRACONITE -> target.setOnFireFor(8);
            case RESONITE -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0), this);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0), this);
            }
            default -> {}
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!stack.isOf(ore().material) || getHealth() >= getMaxHealth()) return ActionResult.PASS;
        heal(getMaxHealth() / 4);
        playSound(SoundEvents.ENTITY_IRON_GOLEM_REPAIR, 1.0F, 1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F);
        stack.decrementUnlessCreative(1, player);
        return ActionResult.success(getWorld().isClient);
    }
}
