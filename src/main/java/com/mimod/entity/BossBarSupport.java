package com.mimod.entity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Barra de jefe que ven los jugadores que tienen cargada la entidad. */
public class BossBarSupport {
    private final ServerBossBar bar;

    public BossBarSupport(String translationKey, Formatting color, BossBar.Color barColor) {
        bar = new ServerBossBar(Text.translatable(translationKey).formatted(color), barColor, BossBar.Style.NOTCHED_10);
    }

    public static final String PHASE_TWO = "mimod_phase_two";

    /** Actualiza la barra; true una sola vez (queda guardado con la entidad) cuando la vida baja de la mitad. */
    public boolean tick(LivingEntity entity) {
        update(entity);
        if (entity.getHealth() > entity.getMaxHealth() / 2 || !entity.addCommandTag(PHASE_TWO)) return false;
        bar.setStyle(BossBar.Style.NOTCHED_20);
        return true;
    }

    public static boolean phaseTwo(net.minecraft.entity.Entity entity) {
        return entity.getCommandTags().contains(PHASE_TWO);
    }

    /** Aparece {@code count} criaturas alrededor del jefe. */
    public static void summon(net.minecraft.server.world.ServerWorld world, LivingEntity boss, net.minecraft.entity.EntityType<?> type, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            var pos = net.minecraft.util.math.BlockPos.ofFloored(boss.getX() + Math.cos(angle) * 3, boss.getY(), boss.getZ() + Math.sin(angle) * 3);
            type.spawn(world, pos, net.minecraft.entity.SpawnReason.MOB_SUMMONED);
        }
        world.spawnParticles(net.minecraft.particle.ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getBodyY(0.5), boss.getZ(), 40, 2, 1, 2, 0.05);
    }

    public void update(LivingEntity entity) {
        bar.setPercent(entity.getHealth() / entity.getMaxHealth());
    }

    public void add(ServerPlayerEntity player) {
        bar.addPlayer(player);
    }

    public void remove(ServerPlayerEntity player) {
        bar.removePlayer(player);
    }

    public Iterable<ServerPlayerEntity> players() {
        return bar.getPlayers();
    }
}
