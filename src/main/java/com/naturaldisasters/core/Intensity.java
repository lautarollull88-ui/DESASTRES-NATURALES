package com.naturaldisasters.core;

/** Todos los valores que dependen de la intensidad (1..10) están aquí. */
public record Intensity(int level) {
    private static final float[] HARDNESS = {0.3F, 0.6F, 0.8F, 1.0F, 1.5F, 2.0F, 2.5F, 3.0F, 4.0F, 5.0F};

    public Intensity {
        level = Math.max(1, Math.min(10, level));
    }

    /** Duración en ticks (20 ticks = 1 s). */
    public int durationTicks() { return (20 + 10 * (level - 1)) * 20; }
    /** Daño base por golpe (2 puntos = 1 corazón). */
    public float damage() { return 0.5F * level; }
    /** Velocidad de desplazamiento en bloques por segundo. */
    public double speed() { return 1.0 + 0.5 * level; }
    /** Ticks entre efectos (daño, rayos, derrumbes...). */
    public int effectInterval() { return 44 - 4 * level; }
    /** Intentos de modificar bloques por tick. */
    public int blocksPerTick() { return 3 * level; }
    /** Bloques que un tornado puede tener volando a la vez. */
    public int flyingBlocks() { return 8 * level; }
    /** Dureza máxima de un bloque que se puede arrancar o romper. */
    public float maxHardness() { return HARDNESS[level - 1]; }
}
