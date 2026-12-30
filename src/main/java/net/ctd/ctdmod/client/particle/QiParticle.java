package net.ctd.ctdmod.client.particle;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CherryParticle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Particules de Qi : lumineuses, sans collision, additionnées à l'image. */
public abstract class QiParticle extends TextureSheetParticle {

    private static final ParticleRenderType ADDITIF = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "ctdmod:qi";
        }
    };

    protected QiParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        hasPhysics = false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ADDITIF;
    }

    @Override
    protected int getLightColor(float partiel) {
        return LightTexture.FULL_BRIGHT;
    }

    /** Trajectoire calculée depuis l'âge : la position précédente est gardée pour l'interpolation. */
    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        } else {
            avancer((float) age / lifetime);
        }
    }

    /** @param t âge de la particule, de 0 à 1 */
    protected abstract void avancer(float t);

    /** S'élève autour d'un axe vertical en s'écartant un peu, puis s'éteint. */
    private static final class Grain extends QiParticle {
        private final double axeX;
        private final double axeY;
        private final double axeZ;
        private final double rayon;
        private final float phase;
        private final float tours;
        private final float hauteur;

        Grain(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            axeX = Mth.floor(x) + .5;
            axeY = y;
            axeZ = Mth.floor(z) + .5;
            rayon = Math.hypot(x - axeX, z - axeZ);
            phase = (float) Math.atan2(z - axeZ, x - axeX);
            tours = (random.nextBoolean() ? 1 : -1) * (1.5F + random.nextFloat() * 2);
            hauteur = .7F + random.nextFloat() * .7F;
            lifetime = 45 + random.nextInt(35);
            quadSize = .03F + random.nextFloat() * .035F;
            alpha = 0;
        }

        @Override
        protected void avancer(float t) {
            double r = rayon * (1 + .4 * t);
            setPos(axeX + r * Mth.cos(phase + tours * t), axeY + hauteur * t, axeZ + r * Mth.sin(phase + tours * t));
            alpha = .9F * Mth.sin(Mth.PI * Mth.sqrt(t));
        }
    }

    /** Tourbillonne vers son point d'arrivée en accélérant. */
    private static final class Aspire extends QiParticle {
        private final double cibleX;
        private final double cibleY;
        private final double cibleZ;
        private final double rayon;
        private final double ecartY;
        private final float phase;

        Aspire(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x + dx, y + dy, z + dz);
            cibleX = x;
            cibleY = y;
            cibleZ = z;
            rayon = Math.max(.5, Math.hypot(dx, dz));
            ecartY = dy;
            phase = (float) Math.atan2(dz, dx);
            lifetime = 16 + random.nextInt(14);
            quadSize = .05F + random.nextFloat() * .05F;
            alpha = 0;
            avancer(0);
            xo = this.x;
            yo = this.y;
            zo = this.z;
        }

        @Override
        protected void avancer(float t) {
            float reste = 1 - t * t;
            float angle = phase + 4 * t * t;
            setPos(cibleX + rayon * reste * Mth.cos(angle), cibleY + ecartY * reste, cibleZ + rayon * reste * Mth.sin(angle));
            alpha = Math.min(1, t * 4) * Math.min(1, (1 - t) * 6);
        }
    }

    /** Étoile immobile qui s'ouvre et se referme. */
    private static final class Eclat extends QiParticle {
        private final SpriteSet images;
        private final double vx;
        private final double vy;
        private final double vz;

        Eclat(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet images) {
            super(level, x, y, z);
            this.images = images;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            lifetime = 9 + random.nextInt(6);
            quadSize = .1F + random.nextFloat() * .08F;
            setSpriteFromAge(images);
        }

        @Override
        protected void avancer(float t) {
            float frein = 1 - t;
            setPos(x + vx * frein, y + vy * frein, z + vz * frein);
            setSpriteFromAge(images);
        }
    }

    /** Rises slowly while it sways, and twinkles. */
    private static final class Firefly extends QiParticle {
        private static final double WANDERS = 1.3;

        private final Vec3 from;
        private final float phase;
        private final float size;

        Firefly(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            from = new Vec3(x, y, z);
            phase = random.nextFloat() * Mth.TWO_PI;
            lifetime = 100 + random.nextInt(100);
            size = 0.07F + random.nextFloat() * 0.05F;
            quadSize = size;
            setColor(0.86F, 1, 0.42F);
            alpha = 0;
        }

        /** It wanders about, and its light comes and goes. */
        @Override
        protected void avancer(float t) {
            float now = age * 0.05F;
            setPos(from.x + WANDERS * Mth.sin(phase + now), from.y + 0.35 * Mth.sin(2 * phase + 1.7F * now), from.z + WANDERS * Mth.cos(1.6F * phase + 0.8F * now));
            float light = Math.max(0, Mth.sin(phase * 3 + age * 0.13F));
            alpha = Math.min(1, 6 * Math.min(t, 1 - t)) * (0.12F + 0.88F * light);
            quadSize = size * (0.6F + 0.4F * light);
        }
    }

    private static final class HerbMote extends QiParticle {
        private final double fromX;
        private final double fromY;
        private final double fromZ;
        private final float phase;
        private final float rise;

        HerbMote(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            fromX = x;
            fromY = y;
            fromZ = z;
            phase = random.nextFloat() * Mth.TWO_PI;
            rise = 0.5F + random.nextFloat() * 0.6F;
            lifetime = 50 + random.nextInt(40);
            quadSize = 0.03F + random.nextFloat() * 0.03F;
            alpha = 0;
        }

        @Override
        protected void avancer(float t) {
            float turn = phase + 5 * t;
            setPos(fromX + 0.08 * Mth.cos(turn), fromY + rise * t, fromZ + 0.08 * Mth.sin(turn));
            alpha = Mth.sin(Mth.PI * t) * (0.75F + 0.25F * Mth.sin(phase + 40 * t));
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Enregistrement {

        private Enregistrement() {
        }

        @SubscribeEvent
        static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(CTDParticles.QI_MOTE.get(), images -> (type, level, x, y, z, vx, vy, vz) ->
                avecImage(new Grain(level, x, y, z), images));
            event.registerSpriteSet(CTDParticles.QI_ABSORB.get(), images -> (type, level, x, y, z, vx, vy, vz) ->
                avecImage(new Aspire(level, x, y, z, vx, vy, vz), images));
            event.registerSpriteSet(CTDParticles.HERB_MOTE.get(), images -> (type, level, x, y, z, vx, vy, vz) ->
                avecImage(new HerbMote(level, x, y, z), images));
            event.registerSpriteSet(CTDParticles.FIREFLY.get(), images -> (type, level, x, y, z, vx, vy, vz) ->
                avecImage(new Firefly(level, x, y, z), images));
            event.registerSpriteSet(CTDParticles.MAPLE_LEAF.get(), images -> (type, level, x, y, z, vx, vy, vz) -> new CherryParticle(level, x, y, z, images) {
            });
            event.registerSpriteSet(CTDParticles.QI_GLINT.get(), images -> (type, level, x, y, z, vx, vy, vz) ->
                new Eclat(level, x, y, z, vx, vy, vz, images));
        }

        private static QiParticle avecImage(QiParticle p, SpriteSet images) {
            p.pickSprite(images);
            return p;
        }
    }
}
