package com.naturaldisasters.client;

import com.naturaldisasters.config.ModConfig;
import com.naturaldisasters.net.Net;
import com.naturaldisasters.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Efectos visuales calculados en cada cliente a partir del estado enviado por el servidor. */
public final class ClientDisasters {
    private static List<Net.State> states = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static float shake;
    private static float fog;
    private static int fogColor = 0xC2A36B;
    private static int time;

    public static void update(List<Net.State> next) { states = next; }

    public static void clear() {
        states = new ArrayList<>();
        shake = 0;
        fog = 0;
    }

    public static float shake() { return ModConfig.get().cameraShake ? shake : 0; }
    /** 0 = sin niebla, 1 = visibilidad mínima. */
    public static float fog() { return fog; }
    public static int fogColor() { return fogColor; }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        time++;
        float targetShake = 0, targetFog = 0;
        Vec3 me = mc.player.position();
        boolean sky = mc.level.canSeeSky(BlockPos.containing(mc.player.getEyePosition()));
        for (Net.State s : states) {
            double dist = Math.hypot(me.x - s.x(), me.z - s.z());
            float near = (float) Math.max(0, 1 - dist / (s.radius() * 1.5));
            int count = (int) ((4 + s.power() * 4) * ModConfig.get().particleDensity);
            switch (s.type()) {
                case "tornado" -> {
                    funnel(mc, s, count);
                    targetShake = Math.max(targetShake, near * s.power() * 0.15F);
                }
                case "earthquake" -> {
                    float edge = dist < s.radius() ? 1 : near;
                    targetShake = Math.max(targetShake, edge * (0.25F + s.power() * 0.4F));
                    ambient(mc, s, ModContent.DUST, count / 8, 0.0, 1.5, 0.02);
                }
                case "sandstorm", "blizzard" -> {
                    boolean sand = s.type().equals("sandstorm");
                    if (dist < s.radius()) {
                        float thickness = Math.min(1, (float) ((s.radius() - dist) / 12.0));
                        targetFog = Math.max(targetFog, thickness * (0.3F + s.power() * 0.07F) * (sky ? 1 : 0.25F));
                        fogColor = sand ? 0xC2A36B : 0xDCE6EE;
                    }
                    double wind = 0.3 + s.power() * 0.07;
                    around(mc, s, sand ? ModContent.SAND : ModContent.SNOW, count * 3, wind);
                    around(mc, s, sand ? ModContent.DUST : ModContent.SNOW, count / 3, wind * 0.6);
                }
                case "tsunami" -> {
                    wave(mc, s, count * 3);
                    targetShake = Math.max(targetShake, near * s.power() * 0.1F);
                }
                case "hail" -> around(mc, s, ModContent.HAIL, count * 2, 0.05);
                case "wildfire" -> {
                    ambient(mc, s, ModContent.EMBER, count, 1.0, 8.0, 0.05);
                    ambient(mc, s, ParticleTypes.LARGE_SMOKE, count / 4, 2.0, 8.0, 0.03);
                    if (dist < s.radius()) {
                        targetFog = Math.max(targetFog, 0.15F + s.power() * 0.02F);
                        fogColor = 0x6B5045;
                    }
                }
                case "thunderstorm" -> {
                    if (dist < s.radius()) {
                        targetFog = Math.max(targetFog, 0.15F);
                        fogColor = 0x3A4048;
                    }
                }
                default -> {}
            }
        }
        shake += (targetShake - shake) * 0.15F;
        fog += (targetFog - fog) * 0.05F;
    }

    private static void spawn(Minecraft mc, ParticleOptions type, double x, double y, double z,
                              double vx, double vy, double vz) {
        mc.level.addAlwaysVisibleParticle(type, true, x, y, z, vx, vy, vz);
    }

    /** Embudo: estrecho abajo y ancho arriba, girando. */
    private static void funnel(Minecraft mc, Net.State s, int count) {
        double core = 1.5 + 0.75 * s.power();
        for (int i = 0; i < count * 2; i++) {
            double h = RANDOM.nextDouble();
            double r = core * (0.35 + h * h * 2.2) * (0.85 + RANDOM.nextDouble() * 0.3);
            double a = RANDOM.nextDouble() * Math.PI * 2;
            double spin = 0.25 + s.power() * 0.03;
            double sway = Math.sin(time * 0.05 + h * 3) * h * core * 0.5;
            spawn(mc, ModContent.DUST, s.x() + Math.cos(a) * r + sway, s.y() + h * s.height(), s.z() + Math.sin(a) * r,
                    -Math.sin(a) * spin, 0.08, Math.cos(a) * spin);
            if (i % 4 == 0) {
                spawn(mc, ModContent.DEBRIS, s.x() + Math.cos(a) * core, s.y() + h * 5, s.z() + Math.sin(a) * core,
                        -Math.sin(a) * spin * 2, 0.3, Math.cos(a) * spin * 2);
            }
        }
    }

    /** Partículas alrededor de la cámara, solo dentro del área del desastre. */
    private static void around(Minecraft mc, Net.State s, ParticleOptions type, int count, double wind) {
        Vec3 me = mc.player.position();
        boolean hail = type == ModContent.HAIL;
        for (int i = 0; i < count; i++) {
            double x = me.x + RANDOM.nextGaussian() * 12, z = me.z + RANDOM.nextGaussian() * 12;
            if (Math.hypot(x - s.x(), z - s.z()) > s.radius()) continue;
            double y = me.y + (hail ? 6 + RANDOM.nextDouble() * 8 : RANDOM.nextDouble() * 8 - 1);
            if (!mc.level.canSeeSky(BlockPos.containing(x, y, z))) continue;
            spawn(mc, type, x, y, z, s.dirX() * wind, hail ? -0.8 : (RANDOM.nextDouble() - 0.5) * 0.05, s.dirZ() * wind);
        }
    }

    private static void ambient(Minecraft mc, Net.State s, ParticleOptions type, int count, double low,
                                double spread, double rise) {
        for (int i = 0; i < count; i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2, r = Math.sqrt(RANDOM.nextDouble()) * s.radius() * 0.8;
            double x = s.x() + Math.cos(a) * r, z = s.z() + Math.sin(a) * r;
            int ground = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    (int) Math.floor(x), (int) Math.floor(z));
            spawn(mc, type, x, ground + low + RANDOM.nextDouble() * spread, z, s.dirX() * 0.1, rise, s.dirZ() * 0.1);
        }
    }

    /** Espuma en la cresta de la ola. */
    private static void wave(Minecraft mc, Net.State s, int count) {
        double sideX = -s.dirZ(), sideZ = s.dirX();
        for (int i = 0; i < count; i++) {
            double t = (RANDOM.nextDouble() * 2 - 1) * s.radius();
            double x = s.x() + sideX * t + s.dirX() * RANDOM.nextDouble();
            double z = s.z() + sideZ * t + s.dirZ() * RANDOM.nextDouble();
            spawn(mc, ModContent.FOAM, x, s.y() + s.height() + RANDOM.nextDouble(), z,
                    s.dirX() * 0.25, RANDOM.nextDouble() * 0.2, s.dirZ() * 0.25);
        }
    }

    /** Velo de color sobre la pantalla. */
    public static void renderOverlay(GuiGraphics g) {
        if (!ModConfig.get().screenEffects || fog < 0.05F) return;
        int alpha = (int) (Math.min(1, fog) * 70);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (alpha << 24) | fogColor);
    }
}
