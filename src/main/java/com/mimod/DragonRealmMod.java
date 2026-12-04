package com.mimod;

import com.mimod.entity.ModEntities;
import com.mimod.portal.PortalShape;
import com.mimod.realm.RealmDirector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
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
        ModBlocks.init();
        ModEntities.init();
        RealmDirector.init();
        registerPortalIgnition();
        registerDragonReward();
    }

    /** Ojo de ender sobre un marco de piedra del End → se enciende el portal al Dragon Realm. */
    private static void registerPortalIgnition() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.ENDER_EYE) || player.isSpectator()) return ActionResult.PASS;

            BlockPos framePos = hit.getBlockPos();
            if (!PortalShape.isFrame(world.getBlockState(framePos))) return ActionResult.PASS;

            var shape = PortalShape.find(world, framePos.offset(hit.getSide()));
            if (shape.isEmpty()) return ActionResult.PASS;

            if (!world.isClient) {
                PortalShape.fill(world, shape.get());
                world.playSound(null, framePos, SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                stack.decrementUnlessCreative(1, player);
            }
            return ActionResult.success(world.isClient);
        });
    }

    /**
     * Al morir una Ender Dragon dentro del Dragon Realm, los jugadores cercanos ganan +1 corazón.
     *
     * Nota: la dragona no pasa por LivingEntity#onDeath en un combate normal (su fase DYING le pone
     * la vida a 0 directamente), así que AFTER_DEATH no se dispara. Por eso se detecta cuando se
     * elimina del mundo con motivo KILLED, que ocurre tanto al terminar la animación como con /kill.
     */
    private static void registerDragonReward() {
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (!(entity instanceof EnderDragonEntity)) return;
            if (entity.getRemovalReason() != Entity.RemovalReason.KILLED) return;
            if (!world.getRegistryKey().equals(DRAGON_REALM)) return;
            rewardNearbyPlayers(world, entity, 128);
        });
    }

    public static void rewardNearbyPlayers(ServerWorld world, Entity source, double radius) {
        Box area = new Box(source.getBlockPos()).expand(radius);
        for (ServerPlayerEntity player : world.getPlayers(p -> area.contains(p.getPos()))) {
            grantExtraHeart(player);
        }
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
