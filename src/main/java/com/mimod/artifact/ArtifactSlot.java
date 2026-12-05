package com.mimod.artifact;

import net.minecraft.text.Text;

/** Tipo de ranura de artefacto. */
public enum ArtifactSlot {
    RING, NECKLACE, BELT, CHARM;

    /** Ranuras del jugador, en orden: dos anillos, amuleto, cinturón y talismán. */
    public static final ArtifactSlot[] LAYOUT = {RING, RING, NECKLACE, BELT, CHARM};

    public Text label() {
        return Text.translatable("artifact.mimod.slot." + name().toLowerCase());
    }
}
