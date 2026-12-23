package com.naturaldisasters.core;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Agua puesta por tsunamis e inundaciones. Se guarda con el mundo: si el servidor
 * se cierra o se cae, al volver a cargar se retira sola.
 */
public class TempWater extends SavedData {
    private static final Factory<TempWater> FACTORY = new Factory<>(TempWater::new, TempWater::load, null);
    private final Int2ObjectOpenHashMap<LongArrayList> owned = new Int2ObjectOpenHashMap<>();
    private final LongArrayFIFOQueue removal = new LongArrayFIFOQueue();
    /** Valor original de waterSourceConversion mientras está desactivado (null = sin cambios). */
    private Boolean previousConversion;

    public static TempWater get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "naturaldisasters_water");
    }

    private static TempWater load(CompoundTag tag, HolderLookup.Provider registries) {
        TempWater data = new TempWater();
        for (long p : tag.getLongArray("blocks")) data.removal.enqueue(p);
        if (tag.contains("conversion")) data.previousConversion = tag.getBoolean("conversion");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        LongArrayList all = new LongArrayList();
        for (LongArrayList list : owned.values()) all.addAll(list);
        for (int i = 0, n = removal.size(); i < n; i++) {
            long p = removal.dequeueLong();
            all.add(p);
            removal.enqueue(p);
        }
        tag.putLongArray("blocks", all.toLongArray());
        if (previousConversion != null) tag.putBoolean("conversion", previousConversion);
        return tag;
    }

    public boolean place(ServerLevel level, int owner, BlockPos pos) {
        if (!BlockWork.canTouch(level, pos)) return false;
        BlockState state = level.getBlockState(pos);
        boolean flowing = state.is(Blocks.WATER) && !state.getFluidState().isSource();
        if (!flowing && !(state.getFluidState().isEmpty() && state.canBeReplaced())) return false;
        if (previousConversion == null) {
            // Evita que el agua temporal forme fuentes infinitas permanentes.
            var rule = level.getGameRules().getRule(GameRules.RULE_WATER_SOURCE_CONVERSION);
            previousConversion = rule.get();
            rule.set(false, level.getServer());
        }
        if (!BlockWork.set(level, pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
        owned.computeIfAbsent(owner, k -> new LongArrayList()).add(pos.asLong());
        setDirty();
        return true;
    }

    /** Marca para retirar los primeros "count" bloques colocados por un desastre. */
    public void release(int owner, int count) {
        LongArrayList list = owned.get(owner);
        if (list == null) return;
        int n = Math.min(count, list.size());
        for (int i = 0; i < n; i++) removal.enqueue(list.getLong(i));
        list.removeElements(0, n);
        if (list.isEmpty()) owned.remove(owner);
        setDirty();
    }

    public void releaseAll(int owner) { release(owner, Integer.MAX_VALUE); }

    public void tick(ServerLevel level, int limit) {
        int n = Math.min(limit, removal.size());
        for (int i = 0; i < n; i++) {
            long packed = removal.dequeueLong();
            BlockPos pos = BlockPos.of(packed);
            if (!level.isLoaded(pos)) {
                removal.enqueue(packed); // se reintenta cuando el chunk vuelva a cargarse
            } else if (level.getBlockState(pos).is(Blocks.WATER)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            setDirty();
        }
        if (previousConversion != null && removal.isEmpty() && owned.isEmpty()) {
            level.getGameRules().getRule(GameRules.RULE_WATER_SOURCE_CONVERSION).set(previousConversion, level.getServer());
            previousConversion = null;
            setDirty();
        }
    }
}
