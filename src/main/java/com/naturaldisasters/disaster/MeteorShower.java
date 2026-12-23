package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class MeteorShower extends Disaster {
    private static final class Meteor {
        Vec3 pos;
        final Vec3 velocity;
        Meteor(Vec3 pos, Vec3 velocity) { this.pos = pos; this.velocity = velocity; }
    }

    private final List<Meteor> meteors = new ArrayList<>();

    public MeteorShower(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 16 + 4 * intensity.level(); }

    @Override
    protected void tickDisaster() {
        if (every(intensity.effectInterval() * 2) && meteors.size() < 12) {
            BlockPos target = BlockWork.surface(level, randomPoint(radius()));
            if (target != null) {
                Vec3 velocity = new Vec3(direction.x * 0.5, -1.0 - 0.08 * intensity.level(), direction.z * 0.5);
                double ticks = 50 / -velocity.y;
                meteors.add(new Meteor(Vec3.atCenterOf(target).subtract(velocity.scale(ticks)), velocity));
            }
        }
        Iterator<Meteor> it = meteors.iterator();
        while (it.hasNext()) {
            Meteor m = it.next();
            m.pos = m.pos.add(m.velocity);
            level.sendParticles(ParticleTypes.FLAME, m.pos.x, m.pos.y, m.pos.z, 12, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, m.pos.x, m.pos.y + 1, m.pos.z, 6, 0.3, 0.3, 0.3, 0.01);
            BlockPos p = BlockPos.containing(m.pos);
            if (!level.isLoaded(p) || m.pos.y < level.getMinBuildHeight()) {
                it.remove();
            } else if (!level.getBlockState(p).isAir()) {
                impact(m.pos, p);
                it.remove();
            }
        }
    }

    private void impact(Vec3 at, BlockPos center) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 6.0F, 0.6F);
        // Daño propio (no se usa Level.explode, para respetar la protección de bloques).
        double reach = 3 + intensity.level() * 0.6;
        for (Entity e : level.getEntities((Entity) null, new net.minecraft.world.phys.AABB(center).inflate(reach), x -> !x.isSpectator())) {
            if (com.naturaldisasters.config.ModConfig.get().protectEntitiesInSpawn && BlockWork.inSpawn(level, e.getX(), e.getZ())) continue;
            double dist = e.position().distanceTo(at);
            if (dist > reach) continue;
            hurt(e, level.damageSources().explosion(null, null), (float) (intensity.damage() * 4 * (1 - dist / reach)));
            push(e, e.position().subtract(at).normalize().scale(0.8 * (1 - dist / reach)).add(0, 0.3, 0));
        }
        int r = 1 + intensity.level() / 3;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (p.distSqr(center) <= r * r && BlockWork.breakable(level, p, 5.0F)) BlockWork.remove(level, p.immutable());
        }
        BlockPos floor = BlockWork.surface(level, at);
        if (floor != null && BlockWork.canTouch(level, floor.below())) {
            BlockWork.set(level, floor.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void end() { meteors.clear(); }
}
