package com.naturaldisasters.disaster;

import com.naturaldisasters.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Base de la tormenta de arena y la ventisca. */
abstract class WindStorm extends Disaster {
    WindStorm(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 20 + 8 * intensity.level(); }
    @Override public float height() { return 24; }

    protected abstract Block layer();
    protected abstract void affect(LivingEntity e);

    @Override
    protected void tickDisaster() {
        pos = pos.add(direction.scale(intensity.speed() / 40.0));
        for (Entity e : entities(radius())) {
            if (Math.hypot(e.getX() - pos.x, e.getZ() - pos.z) > radius()) continue;
            if (!exposed(e)) continue;
            double gust = 0.6 + 0.4 * Math.sin(age / 17.0);
            push(e, direction.scale(0.006 * intensity.level() * gust));
            if (e instanceof LivingEntity living && every(intensity.effectInterval())) affect(living);
        }
        for (int n = 0; n < intensity.blocksPerTick() && BlockWork.hasBudget(); n++) deposit();
        if (every(40)) sound(randomPoint(12), SoundEvents.ELYTRA_FLYING, 1.5F, 0.4F);
    }

    /** Al aire libre = con cielo sobre la cabeza. */
    protected boolean exposed(Entity e) {
        return level.canSeeSky(BlockPos.containing(e.getEyePosition()));
    }

    protected void effect(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false));
    }

    protected void slow(LivingEntity e) {
        if (intensity.level() >= 4) effect(e, MobEffects.MOVEMENT_SLOWDOWN, intensity.level() >= 8 ? 1 : 0);
    }

    private void deposit() {
        BlockPos p = BlockWork.surface(level, randomPoint(radius()));
        if (p == null) return;
        BlockState here = level.getBlockState(p);
        BlockState layer = layer().defaultBlockState();
        if (here.is(layer())) {
            int layers = here.getValue(SnowLayerBlock.LAYERS);
            if (layers < 1 + intensity.level() / 3) {
                BlockWork.set(level, p, here.setValue(SnowLayerBlock.LAYERS, layers + 1), Block.UPDATE_CLIENTS);
            }
        } else if (here.getFluidState().isEmpty() && here.canBeReplaced() && layer.canSurvive(level, p)) {
            BlockWork.set(level, p, layer, Block.UPDATE_CLIENTS);
        }
    }
}
