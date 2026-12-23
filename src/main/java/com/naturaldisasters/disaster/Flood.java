package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** El agua sube capa a capa y se retira al terminar. */
public class Flood extends Disaster {
    private int baseY;
    private int layer;
    private int cursor;

    public Flood(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    private int rise() { return 1 + intensity.level() / 2; }
    @Override public float radius() { return 10 + 4 * intensity.level(); }
    @Override public float height() { return rise(); }
    @Override public int weather() { return intensity.level() >= 6 ? 2 : 1; }

    @Override
    public void start() {
        BlockPos s = BlockWork.surface(level, pos);
        baseY = s == null ? (int) pos.y : s.getY();
        pos = new Vec3(pos.x, baseY, pos.z);
    }

    @Override
    protected void tickDisaster() {
        TempWater water = TempWater.get(level);
        int r = (int) radius(), side = r * 2 + 1;
        // Las capas se reparten en la primera mitad de la duración.
        int allowedLayers = Math.min(rise(), 1 + age * rise() * 2 / Math.max(1, duration));
        int checks = 0;
        while (layer < allowedLayers && BlockWork.hasBudget() && checks++ < 1500) {
            int dx = cursor % side - r, dz = cursor / side - r;
            if (dx * dx + dz * dz <= r * r) {
                int x = (int) Math.floor(pos.x) + dx, z = (int) Math.floor(pos.z) + dz;
                BlockPos ground = BlockWork.surface(level, x, z);
                BlockPos p = new BlockPos(x, baseY + layer, z);
                // Solo en columnas cuyo suelo está por debajo del nivel del agua.
                if (ground != null && ground.getY() <= p.getY()) water.place(level, id, p);
            }
            if (++cursor >= side * side) {
                cursor = 0;
                layer++;
            }
        }
        if (every(intensity.effectInterval())) {
            for (Entity e : entities(radius())) {
                if (!e.isInWater()) continue;
                push(e, direction.scale(0.03 * intensity.level()));
                if (e.isUnderWater() && intensity.level() >= 5) hurt(e, level.damageSources().drown(), intensity.damage() * 0.5F);
            }
        }
    }

    @Override
    public void end() {
        TempWater.get(level).releaseAll(id);
    }
}
