package com.naturaldisasters.core;

import com.naturaldisasters.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Único punto de acceso para cambiar bloques: protege el mundo y limita el lag. */
public final class BlockWork {
    private static int budget;

    public static void resetBudget() { budget = ModConfig.get().maxBlockChangesPerTick; }

    public static boolean hasBudget() { return budget > 0; }

    public static boolean inSpawn(ServerLevel level, double x, double z) {
        ModConfig c = ModConfig.get();
        if (!c.protectSpawn || level.dimension() != Level.OVERWORLD) return false;
        BlockPos s = level.getSharedSpawnPos();
        return Math.abs(x - s.getX()) <= c.spawnProtectionRadius && Math.abs(z - s.getZ()) <= c.spawnProtectionRadius;
    }

    /** ¿Se puede tocar esta posición? Nunca carga chunks. */
    public static boolean canTouch(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) return false;
        if (!level.getWorldBorder().isWithinBounds(pos) || inSpawn(level, pos.getX(), pos.getZ())) return false;
        BlockState state = level.getBlockState(pos);
        if (state.getDestroySpeed(level, pos) < 0) return false; // bedrock, portales, barreras
        return !(ModConfig.get().protectContainers && state.hasBlockEntity());
    }

    public static boolean set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (budget <= 0 || !ModConfig.get().destroyBlocks || !canTouch(level, pos)) return false;
        budget--;
        return level.setBlock(pos, state, flags);
    }

    public static boolean remove(ServerLevel level, BlockPos pos) {
        return set(level, pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL);
    }

    public static boolean breakable(ServerLevel level, BlockPos pos, float maxHardness) {
        if (!canTouch(level, pos)) return false;
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty() && !state.is(Blocks.OBSIDIAN)
                && state.getDestroySpeed(level, pos) <= maxHardness;
    }

    public static void consume() { budget--; }

    /** Primer hueco libre sobre el suelo (ignora hojas). Devuelve null si el chunk no está cargado. */
    public static BlockPos surface(ServerLevel level, int x, int z) {
        if (!level.isLoaded(new BlockPos(x, level.getMinBuildHeight(), z))) return null;
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    public static BlockPos surface(ServerLevel level, Vec3 v) {
        return surface(level, (int) Math.floor(v.x), (int) Math.floor(v.z));
    }
}
