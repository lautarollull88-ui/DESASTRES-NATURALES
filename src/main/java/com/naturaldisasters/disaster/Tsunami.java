package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** Muro de agua que sale del agua más cercana y avanza hacia tierra. */
public class Tsunami extends Disaster {
    private static final int THICKNESS = 6;
    private Direction forward;
    private BlockPos origin;
    private double travelled;
    private int nextSlice;
    private final ArrayDeque<BlockPos> pending = new ArrayDeque<>();
    /** Bloques de agua colocados por cada franja, para retirar la cola de la ola. */
    private final IntArrayList slices = new IntArrayList();
    private int released;
    private int placedThisSlice;

    public Tsunami(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    private int width() { return 16 + 8 * intensity.level(); }
    private int waveHeight() { return 2 + intensity.level(); }
    private int distance() { return 40 + 8 * intensity.level(); }
    private double waveSpeed() { return (3.0 + 0.9 * intensity.level()) / 20.0; }
    @Override public float radius() { return width() / 2.0F; }
    @Override public float height() { return waveHeight(); }
    @Override public int weather() { return intensity.level() >= 4 ? 1 : 0; }

    @Override
    public void start() {
        BlockPos target = BlockPos.containing(pos);
        // Busca agua en las 4 direcciones; si no hay, la ola viene desde atrás del que la invoca.
        Direction from = null;
        int best = Integer.MAX_VALUE;
        int waterY = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int r = 8; r <= 128 && r < best; r += 4) {
                BlockPos s = BlockWork.surface(level, target.getX() + d.getStepX() * r, target.getZ() + d.getStepZ() * r);
                if (s != null && level.getFluidState(s.below()).is(Fluids.WATER)) {
                    best = r;
                    from = d;
                    waterY = s.getY();
                }
            }
        }
        if (from == null) {
            forward = Direction.getNearest(direction.x, 0, direction.z);
            best = 30;
            BlockPos s = BlockWork.surface(level, target.getX(), target.getZ());
            waterY = s == null ? target.getY() : s.getY();
        } else {
            forward = from.getOpposite();
        }
        origin = new BlockPos(target.getX() - forward.getStepX() * best, waterY, target.getZ() - forward.getStepZ() * best);
        direction = Vec3.atLowerCornerOf(forward.getNormal());
        pos = Vec3.atBottomCenterOf(origin);
        sound(Vec3.atCenterOf(target), SoundEvents.LIGHTNING_BOLT_THUNDER, 6.0F, 0.5F);
    }

    @Override
    protected void tickDisaster() {
        TempWater water = TempWater.get(level);
        boolean advancing = travelled < distance();
        // La ola solo avanza cuando el presupuesto de bloques ha alcanzado a la anterior.
        if (advancing && pending.size() < width() * 2) {
            travelled += waveSpeed();
            while (nextSlice <= travelled) queueSlice(nextSlice++);
        }
        while (!pending.isEmpty() && BlockWork.hasBudget()) {
            BlockPos p = pending.poll();
            smash(p);
            if (water.place(level, id, p)) placedThisSlice++;
            if (pending.isEmpty() || along(pending.peek()) != along(p)) {
                slices.add(placedThisSlice);
                placedThisSlice = 0;
                if (slices.size() - released > THICKNESS) water.release(id, slices.getInt(released++) * 3 / 4);
            }
        }
        pos = Vec3.atBottomCenterOf(origin.relative(forward, (int) travelled));
        if (advancing) {
            sweep();
            foam();
        }
    }

    private int along(BlockPos p) {
        return (p.getX() - origin.getX()) * forward.getStepX() + (p.getZ() - origin.getZ()) * forward.getStepZ();
    }

    private void queueSlice(int s) {
        Direction side = forward.getClockWise();
        for (int t = -width() / 2; t <= width() / 2; t++) {
            BlockPos column = origin.relative(forward, s).relative(side, t);
            BlockPos ground = BlockWork.surface(level, column.getX(), column.getZ());
            if (ground == null) continue;
            int top = origin.getY() + waveHeight() - (Math.abs(t) > width() / 2 - 4 ? 2 : 0);
            for (int y = Math.max(ground.getY(), origin.getY() - 2); y < top; y++) {
                pending.add(new BlockPos(column.getX(), y, column.getZ()));
            }
        }
    }

    /** Rompe lo frágil; en intensidades altas también madera. */
    private void smash(BlockPos p) {
        if (!BlockWork.breakable(level, p, intensity.maxHardness())) return;
        BlockState s = level.getBlockState(p);
        boolean fragile = s.is(BlockTags.LEAVES) || s.getSoundType() == SoundType.GLASS
                || (intensity.level() >= 6 && (s.is(BlockTags.PLANKS) || s.is(BlockTags.WOODEN_FENCES)
                || s.is(BlockTags.WOODEN_DOORS))) || (intensity.level() >= 8 && s.is(BlockTags.LOGS));
        if (fragile) BlockWork.remove(level, p);
    }

    private void sweep() {
        Direction side = forward.getClockWise();
        for (Entity e : entities(distance() + width())) {
            double a = (e.getX() - origin.getX() - 0.5) * forward.getStepX() + (e.getZ() - origin.getZ() - 0.5) * forward.getStepZ();
            double t = (e.getX() - origin.getX() - 0.5) * side.getStepX() + (e.getZ() - origin.getZ() - 0.5) * side.getStepZ();
            if (a > travelled + 1 || a < travelled - THICKNESS || Math.abs(t) > width() / 2.0) continue;
            if (e.getY() > origin.getY() + waveHeight()) continue;
            push(e, direction.scale(0.08 + 0.02 * intensity.level()).add(0, 0.05, 0));
            if (every(intensity.effectInterval())) hurt(e, level.damageSources().drown(), intensity.damage() * 1.5F);
        }
    }

    private void foam() {
        Direction side = forward.getClockWise();
        for (int n = 0; n < 6; n++) {
            BlockPos p = origin.relative(forward, (int) travelled).relative(side, random.nextInt(width()) - width() / 2);
            level.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, origin.getY() + waveHeight(), p.getZ() + 0.5,
                    20, 1.0, 0.5, 1.0, 0.2);
        }
        if (every(15)) sound(pos, SoundEvents.GENERIC_SPLASH, 4.0F, 0.5F);
    }

    @Override
    public void end() {
        TempWater.get(level).releaseAll(id);
        pending.clear();
    }
}
