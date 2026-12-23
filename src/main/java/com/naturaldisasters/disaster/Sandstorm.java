package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import com.naturaldisasters.registry.ModContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public class Sandstorm extends WindStorm {
    public Sandstorm(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override protected Block layer() { return ModContent.SAND_LAYER; }

    @Override
    protected void affect(LivingEntity e) {
        slow(e);
        if (intensity.level() >= 6) effect(e, MobEffects.DIG_SLOWDOWN, 0);
        if (intensity.level() >= 7) hurt(e, level.damageSources().inWall(), intensity.damage() * 0.5F);
    }
}
