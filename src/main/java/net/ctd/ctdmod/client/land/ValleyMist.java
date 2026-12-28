package net.ctd.ctdmod.client.land;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.worldgen.land.Lands;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Banks of mist that lie in the hollows of the Celestial Peaks, wide and slow. They thin out around the player, who always sees where to step. */
public final class ValleyMist extends TextureSheetParticle {
    /** How far they are laid, how many places are tried each tick, and how far apart the ground is compared. */
    private static final int FAR = 112;
    private static final int TRIES = 10;
    private static final int AROUND = 20;
    /** How much lower than around a hollow is. */
    private static final int HOLLOW = 4;
    private static final float NEAR = 7;
    private static final float CLEAR = 26;

    private final float full;
    private final double drift;

    private ValleyMist(ClientLevel level, double x, double y, double z, SpriteSet images) {
        super(level, x, y, z);
        pickSprite(images);
        hasPhysics = false;
        lifetime = 360 + random.nextInt(240);
        quadSize = 9 + random.nextFloat() * 9;
        full = 0.32f + random.nextFloat() * 0.2f;
        drift = 0.006 + random.nextDouble() * 0.01;
        alpha = 0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public AABB getRenderBoundingBox(float partialTicks) {
        return AABB.ofSize(getPos(), 2 * quadSize, 2 * quadSize, 2 * quadSize);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        x += drift;
        z += drift * 0.4;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float life = Mth.sin(Mth.PI * Mth.clamp((age + partialTicks) / lifetime, 0, 1));
        float away = Mth.clamp(((float) camera.getPosition().distanceTo(getPos()) - NEAR) / (CLEAR - NEAR), 0, 1);
        alpha = full * Math.min(1, life * 1.6f) * away;
        if (alpha > 0.01f) {
            super.render(buffer, camera, partialTicks);
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(CTDParticles.MIST_BANK.get(), images -> (type, level, x, y, z, vx, vy, vz) -> new ValleyMist(level, x, y, z, images));
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
    static final class Laying {
        private Laying() {
        }

        @SubscribeEvent
        static void onTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
                return;
            }
            RandomSource random = minecraft.level.random;
            for (int i = 0; i < TRIES; i++) {
                int x = minecraft.player.getBlockX() + random.nextInt(2 * FAR + 1) - FAR;
                int z = minecraft.player.getBlockZ() + random.nextInt(2 * FAR + 1) - FAR;
                lay(minecraft, random, x, z);
            }
        }

        private static void lay(Minecraft minecraft, RandomSource random, int x, int z) {
            ClientLevel level = minecraft.level;
            if (!level.hasChunk(x >> 4, z >> 4)) {
                return;
            }
            int ground = height(level, x, z);
            if (!level.getBiome(new BlockPos(x, ground, z)).is(Lands.CELESTIAL_PEAKS)) {
                return;
            }
            int around = (height(level, x + AROUND, z) + height(level, x - AROUND, z) + height(level, x, z + AROUND) + height(level, x, z - AROUND)) / 4;
            if (ground < around - HOLLOW) {
                minecraft.particleEngine.createParticle(CTDParticles.MIST_BANK.get(), x, ground + 2 + random.nextInt(7), z, 0, 0, 0);
            }
        }

        private static int height(ClientLevel level, int x, int z) {
            return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        }
    }
}
