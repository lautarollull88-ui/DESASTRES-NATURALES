package com.naturaldisasters.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

public class SpriteParticle extends TextureSheetParticle {
    private final float spin;

    private SpriteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                           float size, float gravity, int lifetime, float spin) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = gravity;
        this.friction = 0.97F;
        this.quadSize = size * (0.7F + random.nextFloat() * 0.6F);
        this.lifetime = lifetime + random.nextInt(Math.max(1, lifetime / 3));
        this.spin = (random.nextBoolean() ? spin : -spin);
        this.roll = this.oRoll = random.nextFloat() * 6.28F;
        this.hasPhysics = gravity > 0.2F;
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += spin;
        // Desvanecimiento suave al final de la vida.
        alpha = Math.min(1.0F, (lifetime - age) / 8.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites, float size, float gravity, int lifetime, float spin)
            implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            SpriteParticle p = new SpriteParticle(level, x, y, z, vx, vy, vz, size, gravity, lifetime, spin);
            p.pickSprite(sprites);
            return p;
        }
    }
}
