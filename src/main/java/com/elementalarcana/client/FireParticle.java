package com.elementalarcana.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Объёмные частицы пламени: языки, клубы, ядро, осколки-серпы и искры. Светятся в темноте. */
public class FireParticle extends TextureSheetParticle {
    public enum Kind { TONGUE, BLOB, CORE, SHARD, EMBER }

    private final Kind kind;
    private final float baseSize;
    private final float spin;

    protected FireParticle(ClientLevel level, double x, double y, double z, double xd0, double yd0, double zd0, SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.kind = kind;
        this.hasPhysics = false;
        this.friction = 0.96F;
        this.gravity = 0F;
        pickSprite(sprites);
        float r = this.random.nextFloat();
        switch (kind) {
            case TONGUE -> {
                this.lifetime = 14 + this.random.nextInt(11);
                this.baseSize = 0.55F + r * 0.55F;
                this.xd = xd0 * 0.3 + (this.random.nextFloat() - 0.5F) * 0.03;
                this.yd = 0.06 + this.random.nextFloat() * 0.10;
                this.zd = zd0 * 0.3 + (this.random.nextFloat() - 0.5F) * 0.03;
                this.spin = 0F;
                this.roll = this.oRoll = (this.random.nextFloat() - 0.5F) * 0.25F;
            }
            case BLOB -> {
                this.lifetime = 9 + this.random.nextInt(8);
                this.baseSize = 0.5F + r * 0.6F;
                this.xd = xd0 * 0.2 + (this.random.nextFloat() - 0.5F) * 0.02;
                this.yd = 0.02 + this.random.nextFloat() * 0.04;
                this.zd = zd0 * 0.2 + (this.random.nextFloat() - 0.5F) * 0.02;
                this.spin = (this.random.nextFloat() - 0.5F) * 0.2F;
                this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
            }
            case CORE -> {
                this.lifetime = 6 + this.random.nextInt(5);
                this.baseSize = 0.8F + r * 0.6F;
                this.xd = this.yd = this.zd = 0;
                this.spin = 0F;
            }
            case SHARD -> {
                this.lifetime = 10 + this.random.nextInt(9);
                this.baseSize = 0.3F + r * 0.35F;
                double len = Math.sqrt(xd0 * xd0 + yd0 * yd0 + zd0 * zd0);
                if (len < 1.0E-4) {
                    double a = this.random.nextDouble() * Math.PI * 2, b = (this.random.nextDouble() - 0.3) * 0.8;
                    this.xd = Math.cos(a) * 0.28; this.zd = Math.sin(a) * 0.28; this.yd = b * 0.3;
                } else {
                    this.xd = xd0; this.yd = yd0; this.zd = zd0;
                }
                this.friction = 0.9F;
                this.spin = (this.random.nextFloat() - 0.5F) * 0.7F;
                this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
            }
            default -> {
                this.lifetime = 24 + this.random.nextInt(26);
                this.baseSize = 0.05F + r * 0.07F;
                this.xd = (this.random.nextFloat() - 0.5F) * 0.12 + xd0 * 0.3;
                this.yd = 0.04 + this.random.nextFloat() * 0.10;
                this.zd = (this.random.nextFloat() - 0.5F) * 0.12 + zd0 * 0.3;
                this.gravity = -0.01F;
                this.spin = 0F;
            }
        }
        this.quadSize = this.baseSize;
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    @Override
    public int getLightColor(float partialTick) { return 0xF000F0; }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0F, 1F);
        return switch (kind) {
            case TONGUE -> baseSize * (t < 0.2F ? 0.5F + 2.5F * t : 1.0F - 0.55F * (t - 0.2F) / 0.8F);
            case BLOB -> baseSize * (0.7F + 0.9F * t);
            case CORE -> baseSize * (1.0F + 0.7F * t);
            case SHARD -> baseSize * (1.0F - 0.5F * t);
            default -> baseSize * (0.8F + 0.4F * (float) Math.sin(this.age * 0.9F));
        };
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += spin;
        float t = (float) this.age / this.lifetime;
        switch (kind) {
            case CORE -> {
                this.rCol = 1F; this.gCol = 1F - 0.12F * t; this.bCol = 1F - 0.45F * t;
                this.alpha = Mth.clamp(1F - t * t, 0F, 1F);
            }
            case EMBER -> {
                this.rCol = 1F; this.gCol = 0.95F - 0.35F * t; this.bCol = 0.8F - 0.6F * t;
                this.alpha = Mth.clamp((0.6F + 0.4F * (float) Math.sin(this.age * 1.3F)) * (1F - t * t), 0F, 1F);
            }
            default -> {
                this.rCol = 1F; this.gCol = 1F - 0.4F * t; this.bCol = 1F - 0.7F * t;
                this.alpha = t < 0.4F ? 1F : Mth.clamp(1F - (t - 0.4F) / 0.6F, 0F, 1F);
            }
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Kind kind;

        public Provider(SpriteSet sprites, Kind kind) {
            this.sprites = sprites;
            this.kind = kind;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new FireParticle(level, x, y, z, xd, yd, zd, sprites, kind);
        }
    }
}
