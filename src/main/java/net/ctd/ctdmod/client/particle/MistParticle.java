package net.ctd.ctdmod.client.particle;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** A puff of colored mist: it rises slowly, spreads and fades. */
public final class MistParticle extends TextureSheetParticle {
    private static final float RISES = 0.008f;
    private static final float SPREADS = 0.5f;
    private static final float THICK = 0.75f;
    /** Share of its life it takes to come. */
    private static final float COMES = 0.1f;
    private static final int GLOWS = 11;
    private static final float TURNS = 0.02f;

    private final float size;

    private MistParticle(ClientLevel level, double x, double y, double z, ColorParticleOption color, SpriteSet images) {
        super(level, x, y, z);
        hasPhysics = false;
        pickSprite(images);
        setColor(color.getRed(), color.getGreen(), color.getBlue());
        size = 0.28f + random.nextFloat() * 0.22f;
        lifetime = 18 + random.nextInt(12);
        roll = random.nextFloat() * Mth.TWO_PI;
        oRoll = roll;
        alpha = 0;
        yd = RISES;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public float getQuadSize(float partialTick) {
        return size * (1 + SPREADS * (age + partialTick) / lifetime);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        roll += TURNS;
        move(0, yd, 0);
        float t = (float) age / lifetime;
        // there at once, and slow to go: it must not be left behind by someone who runs
        alpha = THICK * Math.min(1, t / COMES) * (1 - t);
    }

    /** Never quite dark: it is seen at night. */
    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        return LightTexture.pack(Math.max(GLOWS, LightTexture.block(light)), LightTexture.sky(light));
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(CTDParticles.MIST.get(), images -> (color, level, x, y, z, vx, vy, vz) -> new MistParticle(level, x, y, z, color, images));
        }
    }
}
