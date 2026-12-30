package net.anas.hollowstar.client;

import net.anas.hollowstar.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteSet;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The particles of {@link ModParticles}. */
abstract class Mote extends SingleQuadParticle {
    private static final int DROPS = 4;
    private static final FacingCameraMode FLAT = (target, camera, partialTick) -> target.rotationX(-Mth.HALF_PI);

    final FabricSpriteSet sprites;

    private Mote(ClientLevel level, double x, double y, double z, FabricSpriteSet sprites, int life, float size) {
        super(level, x, y, z, sprites.getSprites().getFirst());
        this.sprites = sprites;
        this.lifetime = Math.max(2, (int) (life * (0.75F + 0.5F * this.random.nextFloat())));
        this.quadSize = size * (0.8F + 0.4F * this.random.nextFloat());
        this.setSize(0.05F, 0.05F);
    }

    static void register() {
        add(ModParticles.BLOOD, Blood::new);
        add(ModParticles.FLIES, Fly::new);
        add(ModParticles.SHADE, Shade::new);
        add(ModParticles.EYE, Eye::new);
        add(ModParticles.WAIL, Wail::new);
        add(ModParticles.RAKE, Rake::new);
        add(ModParticles.FLAKE, Flake::new);
        add(ModParticles.FLAME, Flame::new);
    }

    private interface Maker {
        Mote make(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites);
    }

    private static void add(SimpleParticleType type, Maker maker) {
        ParticleProviderRegistry.getInstance().register(type, sprites -> (options, level, x, y, z, vx, vy, vz, random) -> maker.make(level, x, y, z, vx, vy, vz, sprites));
    }

    TextureAtlasSprite frame(int i) {
        return this.sprites.getSprites().get(Math.min(i, this.sprites.getSprites().size() - 1));
    }

    /** All pictures from the first to the last during its life. */
    void play() {
        this.setSprite(this.frame(this.age * this.sprites.getSprites().size() / this.lifetime));
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    private static class Blood extends Mote {
        private boolean landed;

        Blood(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 60, 0.07F);
            this.setParticleSpeed(vx * 1.6 + (this.random.nextFloat() - 0.5) * 0.1, vy * 1.6 + this.random.nextFloat() * 0.12, vz * 1.6 + (this.random.nextFloat() - 0.5) * 0.1);
            this.gravity = 0.9F;
            this.setSprite(this.frame(this.random.nextInt(DROPS)));
        }

        @Override
        public void tick() {
            super.tick();
            if (this.onGround && !this.landed) {
                this.landed = true;
                this.setSprite(this.frame(DROPS + this.random.nextInt(3)));
                this.quadSize *= 1.6F + this.random.nextFloat() * 1.4F;
                this.setParticleSpeed(0, 0, 0);
                this.gravity = 0;
                this.y += 0.012 + this.random.nextFloat() * 0.01;
                this.yo = this.y;
                this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
                this.age = 0;
                this.lifetime = 70 + this.random.nextInt(60);
            }
            if (this.landed) {
                this.setAlpha(Math.min(1, (this.lifetime - this.age) / 20F));
            }
        }

        @Override
        public FacingCameraMode getFacingCameraMode() {
            return this.landed ? FLAT : FacingCameraMode.LOOKAT_XYZ;
        }
    }

    private static class Fly extends Mote {
        Fly(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 34, 0.06F);
            this.setParticleSpeed(vx, vy, vz);
            this.friction = 0.8F;
        }

        @Override
        public void tick() {
            super.tick();
            this.setSprite(this.frame(this.age % 2));
            this.xd += (this.random.nextFloat() - 0.5) * 0.12;
            this.yd += (this.random.nextFloat() - 0.47) * 0.1;
            this.zd += (this.random.nextFloat() - 0.5) * 0.12;
        }
    }

    private static class Shade extends Mote {
        private final float turn = (this.random.nextFloat() - 0.5F) * 0.06F;

        Shade(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 34, 0.42F);
            this.setParticleSpeed(vx * 0.5, vy * 0.5 + 0.008, vz * 0.5);
            this.friction = 0.93F;
            this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        }

        @Override
        public void tick() {
            super.tick();
            this.oRoll = this.roll;
            this.roll += this.turn;
            this.quadSize *= 1.018F;
            this.play();
        }
    }

    private static class Eye extends Mote {
        Eye(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 34, 0.2F);
            this.setParticleSpeed(vx * 0.1, vy * 0.1, vz * 0.1);
            this.hasPhysics = false;
        }

        @Override
        public void tick() {
            super.tick();
            // it stays open for most of the time
            float k = (float) this.age / this.lifetime;
            this.setSprite(this.frame(k < 0.08F ? 0 : k < 0.16F ? 1 : k < 0.36F ? 2 : k < 0.56F ? 3 : k < 0.76F ? 5 : k < 0.88F ? 2 : k < 0.94F ? 6 : 7));
        }

        @Override
        protected int getLightCoords(float partialTick) { // you can just see it in the dark
            int light = super.getLightCoords(partialTick);
            return LightCoordsUtil.withBlock(light, Math.max(LightCoordsUtil.block(light), 9));
        }
    }

    private static class Wail extends Mote {
        Wail(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 16, 0.62F);
            this.setParticleSpeed(vx, vy, vz);
            this.hasPhysics = false;
            this.roll = this.oRoll = (this.random.nextFloat() - 0.5F) * 0.7F;
        }

        @Override
        public void tick() {
            super.tick();
            this.oRoll = this.roll;
            this.roll += (this.random.nextFloat() - 0.5F) * 0.22F; // it shakes
            this.quadSize *= 1.045F;
            this.play();
        }

        @Override
        protected int getLightCoords(float partialTick) {
            int light = super.getLightCoords(partialTick);
            return LightCoordsUtil.withBlock(light, Math.max(LightCoordsUtil.block(light), 8));
        }
    }

    private static class Flake extends Mote {
        private final float late = this.random.nextFloat() * Mth.TWO_PI;
        private final float full;

        Flake(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 220, 0.075F);
            this.setSprite(this.frame(this.random.nextInt(4)));
            this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
            this.full = this.alpha;
            this.setAlpha(0);
            if (level.dimensionType().hasSkyLight() && !level.canSeeSky(BlockPos.containing(x, y, z))) {
                this.remove(); // none of it indoors
            }
        }

        @Override
        public void tick() {
            super.tick();
            float t = this.age * 0.05F + this.late;
            this.xd = 0.018 + 0.016 * Mth.sin(t); // it swings from side to side like a leaf
            this.zd = 0.014 * Mth.cos(t * 0.8F);
            this.yd = this.onGround ? 0 : -0.028 - 0.012 * Mth.cos(t * 2);
            this.oRoll = this.roll;
            if (!this.onGround) {
                this.roll += 0.035F * Mth.sin(t);
            }
            this.setAlpha(this.full * Math.min(1, Math.min(this.age / 15F, (this.lifetime - this.age) / 25F)));
        }
    }

    /** Flies like something wet, swells and goes up when it is burnt out. */
    private static class Flame extends Mote {
        private final float turn = (this.random.nextFloat() - 0.5F) * 0.16F;
        private final float swells = 1.09F + 0.04F * this.random.nextFloat();

        /** Small in front of the eyes of whoever holds it, so that they still see where they aim. */
        @Override
        public float getQuadSize(float partialTick) {
            double near = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceTo(new Vec3(this.x, this.y, this.z));
            return super.getQuadSize(partialTick) * (float) Math.clamp((near - 0.5) / 3, 0.12, 1);
        }

        Flame(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 17, 0.13F);
            this.setParticleSpeed(vx, vy, vz);
            this.friction = 0.9F;
            this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
            this.play();
        }

        @Override
        public void tick() {
            super.tick();
            this.oRoll = this.roll;
            this.roll += this.turn;
            this.yd += 0.008 * this.age / this.lifetime;
            if (this.quadSize < 0.75F) {
                this.quadSize *= this.swells;
            }
            this.play();
        }

        @Override
        protected int getLightCoords(float partialTick) { // the soot at the end is as dark as everything else
            int light = super.getLightCoords(partialTick);
            return LightCoordsUtil.withBlock(light, Math.max(LightCoordsUtil.block(light), 15 - 9 * this.age / this.lifetime));
        }
    }

    private static class Rake extends Mote {
        Rake(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FabricSpriteSet sprites) {
            super(level, x, y, z, sprites, 9, 0.8F);
            this.setParticleSpeed(0, 0, 0);
            this.roll = this.oRoll = (this.random.nextFloat() - 0.5F) * 0.9F + (this.random.nextBoolean() ? Mth.HALF_PI : 0);
        }

        @Override
        public void tick() {
            super.tick();
            this.play();
        }
    }
}
