package com.mimod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.UUID;

public class DragonRealmMod implements ModInitializer {
    public static final String MOD_ID = "mimod";

    /** Clave de la dimensión definida en data/mimod/dimension/dragon_realm.json */
    public static final RegistryKey<World> DRAGON_REALM =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "dragon_realm"));

    /** Máximo de corazones extra que se pueden ganar (cada corazón = 2 de vida). */
    private static final int MAX_EXTRA_HEARTS = 10;
    private static final String HEART_PREFIX = "heart_";

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof EnderDragonEntity)) return;
            if (!(entity.getWorld() instanceof ServerWorld world)) return;
            if (world.getRegistryKey() != DRAGON_REALM) return;

            // Premia a los jugadores cercanos al lugar de la muerte.
            Box area = new Box(entity.getBlockPos()).expand(128);
            for (ServerPlayerEntity player : world.getPlayers(p -> area.contains(p.getPos()))) {
                grantExtraHeart(player);
            }
        });
    }

    private static void grantExtraHeart(ServerPlayerEntity player) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health == null) return;

        long current = health.getModifiers().stream()
                .filter(m -> m.id().getNamespace().equals(MOD_ID)
                        && m.id().getPath().startsWith(HEART_PREFIX))
                .count();
        if (current >= MAX_EXTRA_HEARTS) {
            player.sendMessage(Text.literal("Ya tienes el máximo de corazones extra.")
                    .formatted(Formatting.GRAY), false);
            return;
        }

        Identifier id = Identifier.of(MOD_ID, HEART_PREFIX + UUID.randomUUID());
        health.addPersistentModifier(new EntityAttributeModifier(
                id, 2.0, EntityAttributeModifier.Operation.ADD_VALUE));

        player.sendMessage(Text.literal("¡Has ganado un corazón extra! ❤")
                .formatted(Formatting.RED), false);
    }
}
