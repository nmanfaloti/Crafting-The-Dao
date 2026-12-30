package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.season.SkyDome;
import net.ctd.ctdmod.season.beast.BeastVisits;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The signs of a divine beast: the sky takes its colour and its clouds gather over where it is, and its cry comes from there. Jade
 * and winding for the Azure Dragon; for the Vermilion Bird they burn, and open like two wings;
 * for the White Tiger they are pale, and torn by four great claws; for the Black Tortoise it is
 * night at any hour, and the lights of the north hang under a shell of stars.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class DivineSky {
    private static final float COMES = 0.008f;
    private static final float TICKS = 20;
    private static final int LOOP = 72_000;
    /** Ticks after the first sign, then between two cries, and how close it is no longer heard as from afar. */
    private static final int FIRST_CRY = 50;
    private static final int CRIES = 500;
    private static final double CLOSE = 60;
    private static final double HEARD_FROM = 14;
    /** How high in the sky the eye of the clouds is, for one unit away. */
    private static final double HIGH = 0.55;

    private static final Map<DivineKind, Sign> SIGNS = new EnumMap<>(Map.of(
            DivineKind.AZURE_DRAGON, new Sign("azure_sky", SoundEvents.ENDER_DRAGON_GROWL, 0.52f, 1.12f, 1.06f),
            DivineKind.VERMILION_BIRD, new Sign("vermilion_sky", SoundEvents.PHANTOM_DEATH, 1.35f, 0.82f, 0.55f),
            DivineKind.WHITE_TIGER, new Sign("white_sky", SoundEvents.RAVAGER_ROAR, 1.10f, 1.03f, 0.88f),
            DivineKind.BLACK_TORTOISE, new Sign("black_sky", SoundEvents.WARDEN_ROAR, 0.42f, 0.62f, 0.86f)));

    /** The sky of one of them: its shader, its cry, and what the colours of the horizon become. */
    private static final class Sign {
        private final String name;
        private final SoundEvent voice;
        private final float red;
        private final float green;
        private final float blue;
        private ShaderInstance shader;
        private float shown;
        private float shownBefore;
        private Vec3 toward = new Vec3(0, 1, 0);
        private int cry = FIRST_CRY;

        private Sign(String name, SoundEvent voice, float red, float green, float blue) {
            this.name = name;
            this.voice = voice;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        private void tick(ClientLevel level, Vec3 eyes, Optional<BlockPos> place) {
            shownBefore = shown;
            shown = Mth.clamp(shown + (place.isPresent() ? COMES : -COMES), 0, 1);
            if (place.isEmpty()) {
                cry = FIRST_CRY;
                return;
            }
            Vec3 way = place.get().getCenter().subtract(eyes).multiply(1, 0, 1);
            double far = way.length();
            Vec3 flat = far < 1 ? Vec3.ZERO : way.scale(Math.min(1, far / CLOSE) / far);        // over the head of who is under it
            toward = toward.lerp(flat.add(0, HIGH + 1 - Math.min(1, far / CLOSE), 0).normalize(), 0.05).normalize();
            if (--cry <= 0) {
                cry = CRIES + level.random.nextInt(CRIES);
                if (far > CLOSE) {
                    Vec3 at = eyes.add(way.normalize().scale(HEARD_FROM));
                    level.playLocalSound(at.x, at.y + 5, at.z, voice, SoundSource.WEATHER, 1.6f, 0.55f, false);
                    level.playLocalSound(at.x, at.y + 5, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8f, 0.5f, false);
                }
            }
        }

        private void draw(RenderLevelStageEvent event, ClientLevel level, float partialTick) {
            if (shader == null || shown <= 0) {
                return;
            }
            shader.safeGetUniform("Seconds").set((level.getGameTime() % LOOP + partialTick) / TICKS);
            shader.safeGetUniform("Shown").set(Mth.lerp(partialTick, shownBefore, shown));
            shader.safeGetUniform("Day").set(Mth.clamp(level.getSkyDarken(partialTick) * 1.25f - 0.25f, 0, 1));
            shader.safeGetUniform("Toward").set((float) toward.x, (float) toward.y, (float) toward.z);
            SkyDome.draw(event.getModelViewMatrix(), shader, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        }
    }

    private DivineSky() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null) {
            SIGNS.values().forEach(sign -> sign.shown = sign.shownBefore = 0);
            BeastVisits.forget();
        } else if (!game.isPaused()) {
            SIGNS.forEach((kind, sign) -> sign.tick(game.level, game.player.getEyePosition(), BeastVisits.place(game.level, kind)));
        }
    }

    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            SIGNS.values().forEach(sign -> sign.draw(event, Minecraft.getInstance().level, partialTick));
        }
    }

    /** The horizon takes the colour of the sky, as bright as it was. */
    @SubscribeEvent
    static void onFog(ViewportEvent.ComputeFogColor event) {
        for (Sign sign : SIGNS.values()) {
            if (sign.shown > 0) {
                float bright = (event.getRed() + event.getGreen() + event.getBlue()) / 3;
                event.setRed(Mth.lerp(0.75f * sign.shown, event.getRed(), Math.min(1, bright * sign.red)));
                event.setGreen(Mth.lerp(0.75f * sign.shown, event.getGreen(), Math.min(1, bright * sign.green)));
                event.setBlue(Mth.lerp(0.75f * sign.shown, event.getBlue(), Math.min(1, bright * sign.blue)));
            }
        }
    }

    public static void register(RegisterShadersEvent event) {
        for (Sign sign : SIGNS.values()) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, sign.name), DefaultVertexFormat.POSITION),
                        loaded -> sign.shader = loaded);
            } catch (IOException e) {
                throw new IllegalStateException(sign.name, e);
            }
        }
    }
}
