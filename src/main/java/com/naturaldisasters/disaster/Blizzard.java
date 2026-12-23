package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class Blizzard extends WindStorm {
    public Blizzard(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override protected Block layer() { return Blocks.SNOW; }

    @Override
    protected void affect(LivingEntity e) {
        slow(e);
        if (e.canFreeze()) e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40,
                e.getTicksFrozen() + 10 * intensity.level()));
        if (intensity.level() >= 6) hurt(e, level.damageSources().freeze(), intensity.damage() * 0.5F);
    }
}
