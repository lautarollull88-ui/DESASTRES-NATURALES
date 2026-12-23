package com.naturaldisasters.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.naturaldisasters.NaturalDisasters;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Archivo: config/naturaldisasters.json */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance = new ModConfig();

    // --- Desastres aleatorios ---
    public boolean randomDisasters = false;
    public int randomCheckSeconds = 120;
    public double randomChance = 0.15;
    public int randomMinIntensity = 1;
    public int randomMaxIntensity = 5;
    public List<String> randomTypes = new ArrayList<>(List.of("tornado", "sandstorm", "tsunami",
            "earthquake", "wildfire", "flood", "hail", "blizzard", "meteor", "thunderstorm"));

    // --- Mundo y protección ---
    public boolean destroyBlocks = true;
    public boolean protectSpawn = true;
    public int spawnProtectionRadius = 64;
    public boolean protectEntitiesInSpawn = false;
    public boolean protectContainers = true;
    public double damageMultiplier = 1.0;

    // --- Rendimiento ---
    public int maxActiveDisasters = 3;
    public int maxBlockChangesPerTick = 600;
    public int maxFlyingBlocks = 80;

    // --- Visuales (cliente) ---
    public double particleDensity = 1.0;
    public boolean cameraShake = true;
    public boolean screenEffects = true;

    public static ModConfig get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("naturaldisasters.json");
    }

    public static boolean load() {
        try {
            if (Files.exists(path())) {
                ModConfig c = GSON.fromJson(Files.readString(path()), ModConfig.class);
                if (c != null) instance = c;
            }
            instance.validate();
            save();
            return true;
        } catch (IOException | RuntimeException e) {
            // Si el JSON está mal escrito no se sobrescribe: se mantienen los valores actuales.
            NaturalDisasters.LOG.error("No se pudo leer la configuración", e);
            return false;
        }
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(instance));
        } catch (IOException e) {
            NaturalDisasters.LOG.error("No se pudo guardar la configuración", e);
        }
    }

    private void validate() {
        randomCheckSeconds = Math.max(5, randomCheckSeconds);
        randomChance = Math.max(0, Math.min(1, randomChance));
        randomMinIntensity = Math.max(1, Math.min(10, randomMinIntensity));
        randomMaxIntensity = Math.max(randomMinIntensity, Math.min(10, randomMaxIntensity));
        if (randomTypes == null) randomTypes = new ArrayList<>();
        spawnProtectionRadius = Math.max(0, spawnProtectionRadius);
        damageMultiplier = Math.max(0, damageMultiplier);
        maxActiveDisasters = Math.max(1, Math.min(10, maxActiveDisasters));
        maxBlockChangesPerTick = Math.max(20, Math.min(5000, maxBlockChangesPerTick));
        maxFlyingBlocks = Math.max(0, Math.min(400, maxFlyingBlocks));
        particleDensity = Math.max(0, Math.min(2, particleDensity));
    }
}
