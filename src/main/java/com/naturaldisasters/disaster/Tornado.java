package com.naturaldisasters.disaster;

import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Tornado extends Disaster {
    private static final class Flying {
        final FallingBlockEntity entity;
        final int releaseAt;
        int time;
        Flying(FallingBlockEntity entity, int releaseAt) { this.entity = entity; this.releaseAt = releaseAt; }
    }

    private final List<Flying> flying = new ArrayList<>();
    private Vec3 heading;

    public Tornado(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
        heading = dir;
    }

    /** Radio del embudo a ras de suelo. */
    private double coreRadius() { return 1.5 + 0.75 * intensity.level(); }
    @Override public float radius() { return 6 + 3 * intensity.level(); }
    @Override public float height() { return 18 + 5 * intensity.level(); }
    @Override public int weather() { return 2; }

    @Override
    protected void tickDisaster() {
        move();
        if (every(1)) tearBlocks();
        pullEntities();
        spinBlocks();
        if (every(30)) sound(pos, SoundEvents.ELYTRA_FLYING, 2.0F + intensity.level() * 0.3F, 0.55F);
    }

    private void move() {
        if (every(40)) {
            double a = Math.atan2(direction.z, direction.x) + (random.nextDouble() - 0.5) * 1.6;
            heading = new Vec3(Math.cos(a), 0, Math.sin(a));
        }
        double step = intensity.speed() / 20.0;
        Vec3 next = pos.add(heading.scale(step));
        BlockPos ground = BlockWork.surface(level, next);
        if (ground == null) { // borde del mundo cargado: da la vuelta
            heading = heading.scale(-1);
            direction = direction.scale(-1);
            return;
        }
        pos = new Vec3(next.x, pos.y + Math.max(-1, Math.min(1, ground.getY() - pos.y)) * 0.25, next.z);
    }

    private void tearBlocks() {
        for (int n = 0; n < intensity.blocksPerTick() && BlockWork.hasBudget(); n++) {
            Vec3 p = randomPoint(coreRadius() * 1.3);
            BlockPos top = BlockWork.surface(level, p);
            if (top == null) continue;
            // Las hojas están por encima de la altura "sin hojas": se buscan aparte.
            int leavesY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, top.getX(), top.getZ());
            BlockPos target = new BlockPos(top.getX(), leavesY - 1, top.getZ());
            if (!BlockWork.breakable(level, target, intensity.maxHardness())) continue;
            BlockState state = level.getBlockState(target);
            boolean canFly = flying.size() < Math.min(intensity.flyingBlocks(), ModConfig.get().maxFlyingBlocks)
                    && state.isCollisionShapeFullBlock(level, target) && ModConfig.get().destroyBlocks;
            if (canFly && random.nextInt(3) == 0) {
                BlockWork.consume();
                FallingBlockEntity fb = FallingBlockEntity.fall(level, target, state);
                fb.dropItem = false;
                fb.setHurtsEntities(intensity.damage(), 20);
                fb.setNoGravity(true);
                fb.setDeltaMovement(0, 0.6, 0);
                flying.add(new Flying(fb, 40 + random.nextInt(60)));
            } else if (!state.isCollisionShapeFullBlock(level, target) || random.nextInt(4) == 0) {
                BlockWork.remove(level, target);
            }
        }
    }

    private void spinBlocks() {
        Iterator<Flying> it = flying.iterator();
        while (it.hasNext()) {
            Flying f = it.next();
            FallingBlockEntity fb = f.entity;
            if (!fb.isAlive()) { it.remove(); continue; }
            f.time++;
            if (f.time >= f.releaseAt) {
                launch(fb);
                it.remove();
                continue;
            }
            double h = Math.max(0, fb.getY() - pos.y);
            Vec3 v = vortex(fb.position(), coreRadius() * (0.6 + h / height() * 2.0));
            fb.setDeltaMovement(v.x, h < height() * 0.7 ? 0.35 : 0.0, v.z);
            fb.hurtMarked = true;
            // Daño por impacto contra entidades cercanas.
            for (Entity e : level.getEntities(fb, fb.getBoundingBox().inflate(0.4))) {
                if (!(e instanceof FallingBlockEntity) && !e.isSpectator()) {
                    hurt(e, level.damageSources().fallingBlock(fb), intensity.damage() * 2);
                }
            }
        }
    }

    private void launch(FallingBlockEntity fb) {
        fb.setNoGravity(false);
        // Cerca del spawn protegido el bloque desaparece al caer en vez de colocarse.
        for (int dx = -24; dx <= 24; dx += 24) {
            for (int dz = -24; dz <= 24; dz += 24) {
                if (BlockWork.inSpawn(level, fb.getX() + dx, fb.getZ() + dz)) fb.disableDrop();
            }
        }
        Vec3 out = new Vec3(fb.getX() - pos.x, 0, fb.getZ() - pos.z).normalize();
        fb.setDeltaMovement(out.scale(0.4 + intensity.level() * 0.08).add(0, 0.3, 0));
        fb.hurtMarked = true;
    }

    /** Velocidad horizontal: giro alrededor del eje más atracción hacia la pared del embudo. */
    private Vec3 vortex(Vec3 at, double orbit) {
        double dx = at.x - pos.x, dz = at.z - pos.z;
        double dist = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
        double nx = dx / dist, nz = dz / dist;
        double spin = 0.25 + 0.05 * intensity.level();
        double radial = Math.max(-0.35, Math.min(0.15, (orbit - dist) * 0.08));
        return new Vec3(-nz * spin + nx * radial, 0, nx * spin + nz * radial);
    }

    private void pullEntities() {
        double range = radius();
        for (Entity e : entities(range)) {
            if (e instanceof FallingBlockEntity) continue;
            double dist = Math.hypot(e.getX() - pos.x, e.getZ() - pos.z);
            if (dist > range) continue;
            double strength = (1 - dist / range) * (0.04 + 0.016 * intensity.level());
            Vec3 in = new Vec3(pos.x - e.getX(), 0, pos.z - e.getZ()).normalize();
            double lift = 0;
            if (dist < coreRadius() * 2.5) {
                Vec3 v = vortex(e.position(), coreRadius() * 1.5);
                in = in.add(v.scale(2.0));
                double h = e.getY() - pos.y;
                lift = h < height() * 0.6 ? 0.08 + 0.008 * intensity.level() : 0.02;
                e.fallDistance = 0;
                if (every(intensity.effectInterval())) hurt(e, level.damageSources().flyIntoWall(), intensity.damage());
            }
            push(e, in.scale(strength).add(0, lift, 0));
        }
    }

    @Override
    public void end() {
        flying.forEach(f -> { if (f.entity.isAlive()) launch(f.entity); });
        flying.clear();
    }
}
