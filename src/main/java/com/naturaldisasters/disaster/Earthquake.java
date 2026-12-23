package com.naturaldisasters.disaster;

import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class Earthquake extends Disaster {
    private static final class Crack {
        Vec3 tip;
        double angle;
        Crack(Vec3 tip, double angle) { this.tip = tip; this.angle = angle; }
    }

    private final List<Crack> cracks = new ArrayList<>();

    public Earthquake(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
        duration = (10 + 4 * i.level()) * 20;
    }

    @Override public float radius() { return 12 + 6 * intensity.level(); }

    @Override
    public void start() {
        if (intensity.level() < 3) return; // los temblores leves no agrietan
        int count = 1 + intensity.level() / 2;
        for (int n = 0; n < count; n++) cracks.add(new Crack(pos, Math.PI * 2 * n / count + random.nextDouble() * 0.5));
    }

    @Override
    protected void tickDisaster() {
        if (every(4)) growCracks();
        for (int n = 0; n < intensity.level() && BlockWork.hasBudget(); n++) collapse();
        if (every(intensity.effectInterval())) {
            for (Entity e : entities(radius())) {
                if (!e.onGround()) continue;
                push(e, new Vec3((random.nextDouble() - 0.5) * 0.08 * intensity.level(), 0.12,
                        (random.nextDouble() - 0.5) * 0.08 * intensity.level()));
                if (intensity.level() >= 4) hurt(e, level.damageSources().generic(), intensity.damage() * 0.5F);
            }
        }
        if (every(20)) sound(randomPoint(10), SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0F, 0.3F);
    }

    private void growCracks() {
        int width = intensity.level() >= 8 ? 3 : intensity.level() >= 5 ? 2 : 1;
        int depth = 2 + intensity.level();
        for (Crack c : cracks) {
            if (c.tip.distanceTo(pos) > radius()) continue;
            c.angle += (random.nextDouble() - 0.5) * 0.9;
            c.tip = c.tip.add(Math.cos(c.angle), 0, Math.sin(c.angle));
            Vec3 side = new Vec3(-Math.sin(c.angle), 0, Math.cos(c.angle));
            for (int w = 0; w < width; w++) {
                BlockPos top = BlockWork.surface(level, c.tip.add(side.scale(w)));
                if (top == null) continue;
                for (int d = 1; d <= depth - w * 2; d++) {
                    BlockPos p = top.below(d);
                    if (BlockWork.breakable(level, p, 5.0F)) BlockWork.remove(level, p);
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(top.below(depth + 1))),
                        top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 12, 0.5, 0.3, 0.5, 0.1);
            }
        }
    }

    /** Los bloques sin apoyo caen (derrumbes en cuevas, techos, puentes y árboles). */
    private void collapse() {
        Vec3 p = randomPoint(radius());
        BlockPos top = BlockWork.surface(level, p);
        if (top == null || !ModConfig.get().destroyBlocks) return;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(top.getX(), top.getY(), top.getZ());
        for (int d = 1; d <= 20; d++) {
            m.setY(top.getY() - d);
            if (!BlockWork.breakable(level, m, intensity.maxHardness())) continue;
            BlockState state = level.getBlockState(m);
            if (state.isCollisionShapeFullBlock(level, m) && level.getBlockState(m.below()).isAir()) {
                BlockWork.consume();
                FallingBlockEntity fb = FallingBlockEntity.fall(level, m.immutable(), state);
                fb.setHurtsEntities(intensity.damage(), 20);
                return;
            }
        }
        // En intensidad alta también se agrieta lo construido: cristales y bloques sueltos.
        BlockPos surface = top.below();
        if (intensity.level() >= 7 && random.nextInt(6) == 0 && BlockWork.breakable(level, surface, 0.5F)) {
            BlockWork.remove(level, surface);
        }
    }
}
