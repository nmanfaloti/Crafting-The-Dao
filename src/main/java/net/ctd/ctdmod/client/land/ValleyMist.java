package net.ctd.ctdmod.client.land;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Banks of mist that lie in the lands of cultivation, wide and slow, each with its color. They thin out around the player, who always sees where to step. */
public final class ValleyMist extends TextureSheetParticle {
    /** How far they are laid, how many places are tried each tick, and how far apart the ground is compared. */
    private static final int FAR = 112;
    private static final int TRIES = 10;
    private static final int AROUND = 20;
    private static final int DAY = 24000;
    private static final int EVENING = 12500;
    /** How high the leaves must be for a ray to come through. */
    private static final int COVER = 9;

    /**
     * @param hollow how much lower than around the ground must be; a large negative number: anywhere
     * @param chance how many of the places tried are kept
     * @param shafts how many of the others get a ray of sun, by day
     */
    private record Haze(int color, int hollow, float chance, float thick, float shafts) {
    }

    private static final Map<ResourceKey<Biome>, Haze> HAZES = Map.of(
            Lands.CELESTIAL_PEAKS, new Haze(0xF4FAFF, 4, 1, 1, 0),
            Lands.PLUM_MOUNTAINS, new Haze(0xFFE3EE, 3, 0.8f, 0.7f, 0),
            Lands.BAMBOO_SEA, new Haze(0xCFF5DC, -99, 0.12f, 0.6f, 0.5f),
            Lands.EMBER_VALLEY, new Haze(0xFFD9B0, 5, 0.8f, 0.6f, 0),
            Lands.DEMONIC_WASTES, new Haze(0x6E1420, -99, 0.16f, 0.95f, 0));
    private static final float NEAR = 7;
    private static final float CLEAR = 26;

    private float full;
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

    private void dye(Haze haze) {
        setColor((haze.color >> 16 & 255) / 255f, (haze.color >> 8 & 255) / 255f, (haze.color & 255) / 255f);
        full *= haze.thick;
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
            Haze haze = level.getBiome(new BlockPos(x, ground, z)).unwrapKey().map(HAZES::get).orElse(null);
            if (haze == null) {
                return;
            }
            if (random.nextFloat() < haze.shafts && level.getDayTime() % DAY < EVENING && !level.isRaining()) {
                int floor = floor(level, x, ground, z);
                if (ground - floor > COVER) {
                    minecraft.particleEngine.createParticle(CTDParticles.LIGHT_SHAFT.get(), x, floor, z, 0, ground - floor, 0);
                }
                return;
            }
            int around = (height(level, x + AROUND, z) + height(level, x - AROUND, z) + height(level, x, z + AROUND) + height(level, x, z - AROUND)) / 4;
            if (ground < around - haze.hollow && random.nextFloat() < haze.chance
                    && minecraft.particleEngine.createParticle(CTDParticles.MIST_BANK.get(), x, floor(level, x, ground, z) + 2 + random.nextInt(7), z, 0, 0, 0) instanceof ValleyMist mist) {
                mist.dye(haze);
            }
        }

        /** Under the trees: mist lies on the ground, not on the leaves. */
        private static int floor(ClientLevel level, int x, int top, int z) {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top, z);
            while (at.getY() > top - 50 && !level.getBlockState(at.move(0, -1, 0)).isSolidRender(level, at)) {
                // through leaves, stalks and air
            }
            return at.getY() + 1;
        }

        private static int height(ClientLevel level, int x, int z) {
            return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        }
    }
}
