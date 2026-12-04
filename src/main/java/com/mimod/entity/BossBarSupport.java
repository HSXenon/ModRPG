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
