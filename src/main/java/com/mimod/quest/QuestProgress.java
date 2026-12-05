package com.mimod.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Progreso de un jugador (inmutable; se guarda en el jugador y se conserva al morir). */
public record QuestProgress(Map<String, Integer> progress, Set<String> completed) {
    public static final QuestProgress EMPTY = new QuestProgress(Map.of(), Set.of());
    public static final Codec<QuestProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("progress").forGetter(QuestProgress::progress),
            Codec.STRING.listOf().xmap(Set::copyOf, List::copyOf).fieldOf("completed").forGetter(QuestProgress::completed)
    ).apply(i, QuestProgress::new));

    public int get(Quest quest) {
        return completed.contains(quest.id()) ? quest.count() : progress.getOrDefault(quest.id(), 0);
    }

    public boolean isDone(Quest quest) {
        return completed.contains(quest.id());
    }

    public QuestProgress with(Quest quest, int value) {
        Map<String, Integer> p = new HashMap<>(progress);
        Set<String> c = new HashSet<>(completed);
        if (value >= quest.count()) {
            p.remove(quest.id());
            c.add(quest.id());
        } else {
            p.put(quest.id(), value);
        }
        return new QuestProgress(Map.copyOf(p), Set.copyOf(c));
    }
}
