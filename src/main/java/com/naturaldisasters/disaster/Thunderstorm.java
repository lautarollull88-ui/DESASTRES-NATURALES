package com.naturaldisasters.disaster;

import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

public class Thunderstorm extends Disaster {
    public Thunderstorm(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 24 + 6 * intensity.level(); }
    @Override public int weather() { return 2; }

    @Override
    protected void tickDisaster() {
        for (Entity e : entities(radius())) push(e, direction.scale(0.002 * intensity.level()));
        if (!every(intensity.effectInterval() * 2)) return;
        BlockPos p = BlockWork.surface(level, randomPoint(radius()));
        if (p == null) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(p));
        // Sobre zonas protegidas (o sin destrucción) el rayo es solo visual.
        bolt.setVisualOnly(!ModConfig.get().destroyBlocks || BlockWork.inSpawn(level, p.getX(), p.getZ())
                || intensity.level() < 4);
        level.addFreshEntity(bolt);
    }
}
