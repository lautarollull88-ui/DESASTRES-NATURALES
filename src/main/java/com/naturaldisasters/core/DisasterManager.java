package com.naturaldisasters.core;

import com.naturaldisasters.NaturalDisasters;
import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class DisasterManager {
    private static final List<Disaster> ACTIVE = new ArrayList<>();
    /** Dimensiones cuyo clima hemos cambiado nosotros. */
    private static final Set<ServerLevel> WEATHER = new HashSet<>();

    public static List<Disaster> active() { return List.copyOf(ACTIVE); }

    /** Devuelve null si ya se alcanzó el máximo de desastres activos. */
    public static Disaster spawn(DisasterType type, ServerLevel level, Vec3 pos, Vec3 direction, int power) {
        if (ACTIVE.size() >= ModConfig.get().maxActiveDisasters) return null;
        Vec3 dir = new Vec3(direction.x, 0, direction.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : dir.normalize();
        Disaster d = type.factory().create(type, level, pos, dir, new Intensity(power));
        d.start();
        ACTIVE.add(d);
        return d;
    }

    public static int stop(Predicate<Disaster> which) {
        int count = 0;
        for (Disaster d : List.copyOf(ACTIVE)) {
            if (!which.test(d)) continue;
            finish(d);
            count++;
        }
        return count;
    }

    private static void finish(Disaster d) {
        ACTIVE.remove(d);
        try {
            d.end();
        } catch (RuntimeException e) {
            NaturalDisasters.LOG.error("Error al terminar {}", d.type.id(), e);
        }
    }

    public static void tick(MinecraftServer server) {
        BlockWork.resetBudget();
        for (Disaster d : List.copyOf(ACTIVE)) {
            try {
                d.tick();
                if (d.isFinished()) finish(d);
            } catch (RuntimeException e) {
                // Un error nunca debe tumbar el servidor: se cancela solo ese desastre.
                NaturalDisasters.LOG.error("Error en {}; se detiene", d.type.id(), e);
                finish(d);
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            TempWater.get(level).tick(level, ModConfig.get().maxBlockChangesPerTick);
            updateWeather(level);
        }
        if (server.getTickCount() % 4 == 0) Net.sync(server, ACTIVE);
        randomSpawn(server);
    }

    private static void updateWeather(ServerLevel level) {
        int needed = 0;
        for (Disaster d : ACTIVE) if (d.level == level) needed = Math.max(needed, d.weather());
        if (needed > 0) {
            if (!WEATHER.contains(level) || level.getGameTime() % 100 == 0) {
                level.setWeatherParameters(0, 1200, true, needed == 2);
                WEATHER.add(level);
            }
        } else if (WEATHER.remove(level)) {
            level.setWeatherParameters(12000, 0, false, false);
        }
    }

    private static void randomSpawn(MinecraftServer server) {
        ModConfig c = ModConfig.get();
        if (!c.randomDisasters || server.getTickCount() % (c.randomCheckSeconds * 20) != 0) return;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty() || c.randomTypes.isEmpty()) return;
        var random = server.overworld().getRandom();
        if (random.nextDouble() >= c.randomChance) return;
        ServerPlayer p = players.get(random.nextInt(players.size()));
        DisasterType type = DisasterType.byName(c.randomTypes.get(random.nextInt(c.randomTypes.size())));
        if (type == null || BlockWork.inSpawn(p.serverLevel(), p.getX(), p.getZ())) return;
        if (p.serverLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        double angle = random.nextDouble() * Math.PI * 2;
        Vec3 pos = p.position().add(Math.cos(angle) * 30, 0, Math.sin(angle) * 30);
        int power = c.randomMinIntensity + random.nextInt(c.randomMaxIntensity - c.randomMinIntensity + 1);
        if (spawn(type, p.serverLevel(), pos, p.position().subtract(pos), power) != null) {
            server.getPlayerList().broadcastSystemMessage(Component.translatable("naturaldisasters.random",
                    Component.translatable("naturaldisasters.type." + type.id()), power), false);
        }
    }

    public static void shutdown(MinecraftServer server) {
        stop(d -> true);
        for (ServerLevel level : server.getAllLevels()) {
            TempWater.get(level).tick(level, Integer.MAX_VALUE);
            updateWeather(level);
        }
        WEATHER.clear();
    }
}
