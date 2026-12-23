package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public class Hailstorm extends Disaster {
    public Hailstorm(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 16 + 5 * intensity.level(); }
    @Override public int weather() { return intensity.level() >= 5 ? 2 : 1; }

    @Override
    protected void tickDisaster() {
        pos = pos.add(direction.scale(intensity.speed() / 60.0));
        for (int n = 0; n < intensity.blocksPerTick() && BlockWork.hasBudget(); n++) strikeBlock();
        if (every(intensity.effectInterval())) {
            for (Entity e : entities(radius())) {
                if (level.canSeeSky(BlockPos.containing(e.getEyePosition())) && random.nextInt(12) < 2 + intensity.level()) {
                    hurt(e, level.damageSources().generic(), intensity.damage());
                }
            }
        }
        if (every(3)) sound(randomPoint(10), SoundEvents.STONE_HIT, 0.8F, 1.6F + random.nextFloat() * 0.4F);
    }

    private void strikeBlock() {
        BlockPos ground = BlockWork.surface(level, randomPoint(radius()));
        if (ground == null) return;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, ground.getX(), ground.getZ());
        BlockPos p = new BlockPos(ground.getX(), top - 1, ground.getZ());
        if (!BlockWork.breakable(level, p, 1.0F)) return;
        BlockState s = level.getBlockState(p);
        boolean fragile = (s.getSoundType() == SoundType.GLASS && intensity.level() >= 4)
                || s.is(BlockTags.CROPS) || s.is(BlockTags.FLOWERS)
                || (s.is(BlockTags.LEAVES) && intensity.level() >= 6);
        if (fragile && random.nextInt(11) < intensity.level()) {
            sound(Vec3.atCenterOf(p), s.getSoundType().getBreakSound(), 1.0F, 1.0F);
            BlockWork.remove(level, p);
        }
    }
}
