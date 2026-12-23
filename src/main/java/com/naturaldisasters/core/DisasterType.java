package com.naturaldisasters.core;

import com.naturaldisasters.disaster.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de desastres. */
public record DisasterType(String id, Factory factory) {
    public interface Factory {
        Disaster create(DisasterType type, ServerLevel level, Vec3 pos, Vec3 direction, Intensity intensity);
    }

    public static final Map<String, DisasterType> ALL = new LinkedHashMap<>();
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("arena", "sandstorm"), Map.entry("terremoto", "earthquake"),
            Map.entry("incendio", "wildfire"), Map.entry("inundacion", "flood"),
            Map.entry("granizo", "hail"), Map.entry("ventisca", "blizzard"),
            Map.entry("meteoritos", "meteor"), Map.entry("tormenta", "thunderstorm"));

    static {
        register("tornado", Tornado::new);
        register("sandstorm", Sandstorm::new);
        register("tsunami", Tsunami::new);
        register("earthquake", Earthquake::new);
        register("wildfire", Wildfire::new);
        register("flood", Flood::new);
        register("hail", Hailstorm::new);
        register("blizzard", Blizzard::new);
        register("meteor", MeteorShower::new);
        register("thunderstorm", Thunderstorm::new);
    }

    public static void register(String id, Factory factory) {
        ALL.put(id, new DisasterType(id, factory));
    }

    public static DisasterType byName(String name) {
        return ALL.get(ALIASES.getOrDefault(name, name));
    }
}
