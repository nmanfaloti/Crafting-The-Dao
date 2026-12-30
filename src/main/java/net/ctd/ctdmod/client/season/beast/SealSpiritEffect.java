package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Hologram;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.beast.DragonSettings;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.ctd.ctdmod.season.seal.SealSettings;
import net.ctd.ctdmod.season.seal.SealSpirit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** The spirit of a divine beast called by the seal: the beast itself, smaller, made of light, and what it does around it. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SealSpiritEffect implements WorldEffect {
    private static final float COMES = 6;
    private static final int FADES = 12;
    private static final int WHITE = 0xFFFFFF;
    /** Of the size of the beast. */
    private static final float DRAGON = 0.5f;
    private static final float BIRD = 0.42f;
    private static final float TIGER = 0.5f;
    private static final float TORTOISE = 0.66f;
    /** Of the ring that the dragon makes, and how high it flies. */
    private static final double RING = 5.2;
    private static final double LINK = DragonSettings.RING * DRAGON;
    private static final double RING_HIGH = 3.4;
    private static final float RING_TURNS = 0.055f;
    private static final Vec3 FAR_AWAY = new Vec3(0, 100_000, 0);
    /** How far behind the bird its rider sees it from: all of it, and where it goes. */
    private static final float BEHIND_BIRD = 11;
    /** The tortoise lies on its dome: how low, how deep its belly goes into it, and from how high it comes down. */
    private static final float LIES = 0.3f;
    private static final double BELLY = 0.35;
    private static final double FALLS = 5;
    /** Rows of plates of the dome, and plates in each row. */
    private static final int ROWS = 4;
    private static final int PLATES = 9;

    private final SealSpirit spirit;
    private final ClientLevel level;
    private final int seed;
    private int age;
    /** Since it left. */
    private int gone;

    private SealSpiritEffect(SealSpirit spirit, ClientLevel level) {
        this.spirit = spirit;
        this.level = level;
        seed = level.random.nextInt(200);
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ClientLevel level && event.getEntity() instanceof SealSpirit spirit) {
            WorldEffects.add(new SealSpiritEffect(spirit, level));
        }
    }

    @SubscribeEvent
    static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (event.getCamera().getEntity().getVehicle() instanceof SealSpirit spirit) {
            float comes = Mth.clamp((spirit.tickCount + event.getCamera().getPartialTickTime()) / (2 * COMES), 0, 1);
            event.setDistance(Mth.lerp((float) Mth.smoothstep(comes), event.getDistance(), Math.max(event.getDistance(), BEHIND_BIRD)));
        }
    }

    @Override
    public void tick() {
        age++;
        if (spirit.isRemoved()) {
            gone++;
        } else if (spirit.kind() == DivineKind.WHITE_TIGER && age % 5 == 1) {
            WorldEffects.sound(spirit.position(), SoundEvents.RAVAGER_STEP, 1.5f, 0.8f);
        }
    }

    @Override
    public boolean isOver() {
        return gone > FADES || Minecraft.getInstance().level != level;
    }

    @Override
    public Vec3 center() {
        return spirit.position();
    }

    @Override
    public double reach() {
        return 96;
    }

    @Override
    public float shake(float partialTick) {
        return spirit.kind() == DivineKind.WHITE_TIGER && gone == 0 ? 0.12f : 0;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        float left = gone == 0 ? 1 : Mth.clamp(1 - (gone + partialTick) / FADES, 0, 1);
        float shown = Mth.clamp(now / COMES, 0, 1) * left;
        Vec3 at = gone == 0 ? spirit.getPosition(partialTick) : spirit.position();
        int rgb = SealSettings.color(spirit.kind());
        call(brush, at, now, rgb);
        switch (spirit.kind()) {
            case AZURE_DRAGON -> dragon(brush, at, now, shown, rgb);
            case VERMILION_BIRD -> bird(brush, at, now, shown, rgb, partialTick);
            case WHITE_TIGER -> tiger(brush, at, now, shown, rgb);
            case BLACK_TORTOISE -> tortoise(brush, at, now, shown, rgb);
        }
    }

    /** A ring on the ground when it comes. */
    private void call(FxBrush brush, Vec3 at, float now, int rgb) {
        float part = now / 14;
        if (part < 1) {
            brush.flat(Effect.WAVE, at.add(0, 0.15, 0), 1 + 5 * part, rgb, 1 - part, seed);
        }
    }

    /** What already waits is drawn first: it must not end up in the picture of the spirit. */
    private static void spirit(FxBrush brush, Vec3 at, float size, int rgb, float shown, Consumer<MultiBufferSource> painter) {
        if (shown <= 0.02f) {
            return;
        }
        brush.flush();
        PoseStack pose = brush.pose();
        pose.pushPose();
        Vec3 local = at.subtract(brush.camera());
        pose.translate(local.x, local.y, local.z);
        pose.scale(size, size, size);
        Hologram.steam(painter, rgb, shown, 2);
        pose.popPose();
    }

    // THE DRAGON

    /** Where it is on its ring, that far behind its head. */
    private static Vec3 onRing(float now, double back) {
        double angle = now * RING_TURNS - back / RING;
        return new Vec3(Math.cos(angle) * RING, RING_HIGH + 0.7 * Math.sin(2 * angle + now * 0.03), Math.sin(angle) * RING);
    }

    private void dragon(FxBrush brush, Vec3 at, float now, float shown, int rgb) {
        List<Vec3> body = IntStream.rangeClosed(1, DragonSettings.RINGS + 2).mapToObj(i -> onRing(now, i * LINK).scale(1 / DRAGON)).toList();
        Vec3 head = onRing(now, 0);
        Vec3 look = onRing(now, -0.6).subtract(head);
        float radius = (float) SealSettings.DRAGON_RADIUS;
        brush.flat(Effect.LIFE, at.add(0, 0.12, 0), radius, rgb, 0.55f * shown, seed);
        brush.flat(Effect.WAVE, at.add(0, 0.14, 0), radius * Mth.frac(now / 40), 0xB6F26A, 0.8f * shown * (1 - Mth.frac(now / 40)), seed + 1);
        spirit(brush, at, DRAGON, rgb, shown, buffers -> new DragonPainter(brush.pose(), buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
                .dragon(head.scale(1 / DRAGON), look, body, 0.25f, now, now * 0.13f, 0.6f, FAR_AWAY));
        for (int i = 0; i < 3; i++) {
            Vec3 falls = at.add(onRing(now, 4.0 * i + 2)).add(0, -1 - 2 * Mth.frac(now * 0.02f + i / 3f), 0);
            brush.facing(Effect.SPARKS, falls, 1.3f, 0xC2FFB8, 0.8f * shown, seed + i);
        }
    }

    // THE BIRD

    private void bird(FxBrush brush, Vec3 at, float now, float shown, int rgb, float partialTick) {
        float yaw = spirit.getViewYRot(partialTick);
        float pitch = spirit.getViewXRot(partialTick);
        Vec3 back = Vec3.directionFromRotation(pitch, yaw).scale(-1);
        // Its rider sees over its back, not through it
        Minecraft minecraft = Minecraft.getInstance();
        boolean isOwn = minecraft.player != null && minecraft.getCameraEntity() == minecraft.player && spirit.hasPassenger(minecraft.player) && minecraft.options.getCameraType().isFirstPerson();
        BirdPainter.Flight flight = new BirdPainter.Flight(yaw, pitch * (isOwn ? 1 : 0.7f), 0, 0, 0, 0, now * 0.42f, 30);
        spirit(brush, at.add(back.scale(isOwn ? -0.4 : -1.3)).add(0, isOwn ? -2.4 : 0, 0), BIRD, rgb, (isOwn ? 0.6f : 1) * shown, buffers -> new BirdPainter(brush.pose(), buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).bird(flight, now));
        for (int i = 1; i <= 5; i++) {
            brush.facing(i % 2 == 0 ? Effect.FIRE : Effect.SPARKS, at.add(back.scale(1.2 * i + 1.5)).add(0, -0.2, 0), 1.5f - 0.18f * i, i % 2 == 0 ? rgb : 0xFFE07A, 0.7f * shown, seed + 2 * i);
        }
    }

    // THE TIGER

    private void tiger(FxBrush brush, Vec3 at, float now, float shown, int rgb) {
        TigerPainter.Stance stance = new TigerPainter.Stance(spirit.getYRot(), -6, 0, now * 0.62f, 70, 1, 0, 0, 0, 0, 0, 0.8f, 0);
        spirit(brush, at, TIGER, rgb, shown, buffers -> new TigerPainter(brush.pose(), buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).tiger(stance, now));
        Vec3 way = Vec3.directionFromRotation(0, spirit.getYRot());
        Vec3 aside = new Vec3(-way.z, 0, way.x);
        for (int k = -2; k <= 2; k++) {                                     // the wind it leaves
            double side = 0.55 * k;
            double high = 0.7 + 0.5 * Math.abs(k);
            List<Vec3> path = List.of(at.add(way.scale(-7)).add(aside.scale(side * 1.7)).add(0, high, 0), at.add(way.scale(-3.5)).add(aside.scale(side * 1.3)).add(0, high, 0),
                    at.add(aside.scale(side)).add(0, high, 0));
            brush.ribbon(Effect.RIBBON, path, along -> 0.16f * along, k % 2 == 0 ? WHITE : 0x5AC8FF, along -> 0.9f * along * shown, seed + k + 2);
        }
    }

    // THE TORTOISE

    private void tortoise(FxBrush brush, Vec3 at, float now, float shown, int rgb) {
        double radius = SealSettings.DOME * (1 - Math.pow(1 - Mth.clamp(now / 10, 0, 1), 3));
        double lies = SealSettings.DOME - BELLY - TortoiseSettings.STANDS * (1 - LIES) * TORTOISE + FALLS * Math.pow(1 - Mth.clamp(now / 10, 0, 1), 2);
        TortoisePainter.Stance stance = new TortoisePainter.Stance(spirit.getYRot(), 0, 0, LIES, 0, 0, 0.3f, 0, new Vec3(0, 20, 60), 0, 0, 0, 0);
        spirit(brush, at.add(0, lies, 0), TORTOISE, rgb, shown, buffers -> new TortoisePainter(brush.pose(), buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).tortoise(stance, now));
        brush.flat(Effect.FROST, at.add(0, 0.12, 0), (float) radius, rgb, 0.45f * shown, seed);
        float pulse = 0.55f + 0.2f * Mth.sin(now * 0.12f);
        double turn = now * 0.006;
        for (int row = 0; row <= ROWS; row++) {                             // the plates of its shell
            List<Vec3> line = new ArrayList<>();
            for (int i = 0; i <= 2 * PLATES; i++) {
                line.add(at.add(onDome(radius, row, i, turn)));
            }
            brush.ribbon(Effect.BEAM, line, along -> 0.07f, rgb, along -> pulse * shown, seed + row);
            for (int i = 0; row < ROWS && i < 2 * PLATES; i++) {
                if ((i + row) % 2 == 1) {
                    brush.ribbon(Effect.BEAM, List.of(at.add(onDome(radius, row, i, turn)), at.add(onDome(radius, row + 1, i, turn))), along -> 0.07f, rgb, along -> pulse * shown, seed + i);
                }
            }
        }
        brush.flat(Effect.WAVE, at.add(0, 0.14, 0), (float) radius * 1.12f, WHITE, 0.6f * shown, seed + 9);
    }

    /** A corner of its plates: each row goes up and down, and the next one the other way. */
    private static Vec3 onDome(double radius, int row, int corner, double turn) {
        double zig = (corner + row) % 2 == 0 ? -0.17 : 0.17;
        double up = Math.min(1, Math.max(0, (row + zig) / (ROWS + 0.6))) * Mth.HALF_PI;
        double angle = turn + corner * Mth.PI / PLATES;
        return new Vec3(Math.cos(angle) * Math.cos(up), Math.sin(up), Math.sin(angle) * Math.cos(up)).scale(radius);
    }
}
