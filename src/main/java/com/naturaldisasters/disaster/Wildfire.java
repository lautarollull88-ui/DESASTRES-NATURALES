package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Fuego que se propaga con el viento. Al detenerlo se apagan los focos creados. */
public class Wildfire extends Disaster {
    private final LongOpenHashSet fires = new LongOpenHashSet();

    public Wildfire(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 8 + 5 * intensity.level(); }

    @Override
    protected void tickDisaster() {
        // El frente avanza en la dirección del viento.
        pos = pos.add(direction.scale(intensity.speed() / 100.0));
        if (every(Math.max(2, intensity.effectInterval() / 4))) {
            double front = Math.min(radius(), 4 + radius() * age * 2.0 / duration);
            for (int n = 0; n < intensity.level() * 4 && BlockWork.hasBudget(); n++) ignite(randomPoint(front));
        }
        if (every(10) && !fires.isEmpty()) {
            sound(randomPoint(8), SoundEvents.FIRE_AMBIENT, 2.0F, 0.8F);
            for (int n = 0; n < intensity.level(); n++) {
                BlockPos s = BlockWork.surface(level, randomPoint(radius() * 0.6));
                if (s != null) level.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 2, s.getZ(), 6, 1, 1, 1, 0.02);
            }
        }
    }

    private void ignite(Vec3 at) {
        BlockPos ground = BlockWork.surface(level, at);
        if (ground == null) return;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, ground.getX(), ground.getZ());
        BlockPos fuel = new BlockPos(ground.getX(), top - 1, ground.getZ());
        BlockState state = level.getBlockState(fuel);
        BlockPos firePos = fuel.above();
        // Hierba alta y flores arden en su sitio.
        if (state.canBeReplaced() && state.ignitedByLava()) {
            firePos = fuel;
        } else if (!state.ignitedByLava() && !state.is(Blocks.GRASS_BLOCK)) {
            return;
        }
        if (state.is(Blocks.GRASS_BLOCK) && intensity.level() >= 5 && random.nextInt(3) == 0
                && BlockWork.canTouch(level, fuel)) {
            BlockWork.set(level, fuel, Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        if (state.is(BlockTags.LEAVES) && random.nextInt(3) == 0 && BlockWork.canTouch(level, fuel)) {
            BlockWork.remove(level, fuel);
            return;
        }
        BlockState here = level.getBlockState(firePos);
        if (!here.getFluidState().isEmpty() || !(here.isAir() || here.canBeReplaced())) return;
        BlockState fire = BaseFireBlock.getState(level, firePos);
        boolean supported = fire.canSurvive(level, firePos)
                || level.getBlockState(firePos.below()).isFaceSturdy(level, firePos.below(), Direction.UP);
        if (supported && BlockWork.set(level, firePos, fire, Block.UPDATE_ALL)) fires.add(firePos.asLong());
    }

    @Override
    public void end() {
        for (long packed : fires.toLongArray()) {
            BlockPos p = BlockPos.of(packed);
            if (level.isLoaded(p) && level.getBlockState(p).is(Blocks.FIRE)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        fires.clear();
    }
}
