package com.naturaldisasters.core;

import com.naturaldisasters.config.ModConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Clase base. Para crear un desastre nuevo hereda de aquí y regístralo en DisasterType. */
public abstract class Disaster {
    private static int nextId = 1;

    public final int id = nextId++;
    public final DisasterType type;
    public final ServerLevel level;
    public final Intensity intensity;
    public final RandomSource random;
    public Vec3 pos;
    /** Dirección horizontal unitaria de avance. */
    public Vec3 direction;
    public int age;
    public int duration;
    private boolean finished;

    protected Disaster(DisasterType type, ServerLevel level, Vec3 pos, Vec3 direction, Intensity intensity) {
        this.type = type;
        this.level = level;
        this.pos = pos;
        this.direction = direction;
        this.intensity = intensity;
        this.duration = intensity.durationTicks();
        this.random = level.getRandom();
    }

    /** Radio de acción en bloques (también se usa para las partículas del cliente). */
    public abstract float radius();
    public float height() { return 20; }
    /** Clima que necesita: 0 ninguno, 1 lluvia, 2 tormenta eléctrica. */
    public int weather() { return 0; }
    public void start() {}
    protected abstract void tickDisaster();
    /** Limpieza al terminar o al detenerlo. */
    public void end() {}

    public final void tick() {
        tickDisaster();
        if (++age >= duration) finished = true;
    }

    public final boolean isFinished() { return finished; }

    protected boolean every(int ticks) { return age % Math.max(1, ticks) == 0; }

    /** Entidades afectables dentro del radio horizontal dado. */
    protected List<Entity> entities(double radius) {
        AABB box = new AABB(pos.x - radius, pos.y - 24, pos.z - radius, pos.x + radius, pos.y + height() + 8, pos.z + radius);
        return level.getEntities((Entity) null, box, e -> !e.isSpectator()
                && !(e instanceof Player p && p.getAbilities().flying)
                && !(ModConfig.get().protectEntitiesInSpawn && BlockWork.inSpawn(level, e.getX(), e.getZ())));
    }

    protected void hurt(Entity e, DamageSource source, float amount) {
        if (e instanceof LivingEntity) e.hurt(source, (float) (amount * ModConfig.get().damageMultiplier));
    }

    /** Suma velocidad y fuerza su sincronización (necesario para los jugadores). */
    protected void push(Entity e, Vec3 velocity) {
        Vec3 v = e.getDeltaMovement().add(velocity);
        double max = 2.2;
        if (v.length() > max) v = v.normalize().scale(max);
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    protected void sound(Vec3 at, SoundEvent event, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.WEATHER, volume, pitch);
    }

    protected Vec3 randomPoint(double radius) {
        double a = random.nextDouble() * Math.PI * 2;
        double r = Math.sqrt(random.nextDouble()) * radius;
        return pos.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }
}
