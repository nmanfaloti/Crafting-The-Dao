package net.ctd.ctdmod.client.cultivation.flight;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

/** The air that whoever rides a flying artifact goes through: thin lines that rush past, and its breath. For their eyes and ears only. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class Wind implements WorldEffect {
    /** In blocks per second: slower than this, no line; then one more in each tick for every such step. */
    private static final float FROM = 9;
    private static final float STEP = 8;
    private static final int MOST = 4;
    private static final int LASTS = 10;
    /** Where a line begins: how far ahead, and how far from the way of the rider. In blocks. */
    private static final float NEAREST = 7;
    private static final float DEPTH = 9;
    private static final float CLEAR = 2.6f;
    private static final float AROUND = 3.5f;
    /** Its length, in seconds of flight. */
    private static final float LENGTH = 0.1f;
    private static final float WIDE = 0.022f;
    private static final float LIGHT = 0.38f;
    private static final int RGB = 0xF0F8FF;
    /** Nothing is drawn nearer to the crosshair than this: cosine. */
    private static final double CROSSHAIR = Math.cos(Math.toRadians(9));

    private record Line(Vec3 start, Vec3 middle, Vec3 end, int born) {
    }

    /** Being told twice of the same ride brings no second wind. */
    private static Wind current;

    private final LocalPlayer rider;
    private final FlyingMount mount;
    private final RandomSource random = RandomSource.create();
    private final List<Line> lines = new ArrayList<>();
    private int age;

    private Wind(LocalPlayer rider, FlyingMount mount) {
        this.rider = rider;
        this.mount = mount;
    }

    @SubscribeEvent
    static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() == Minecraft.getInstance().player && event.getEntityBeingMounted() instanceof FlyingMount mount) {
            current = new Wind((LocalPlayer) event.getEntityMounting(), mount);
            WorldEffects.add(current);
            Minecraft.getInstance().getSoundManager().play(new Breath(current));
        }
    }

    @Override
    public void tick() {
        age++;
        lines.removeIf(line -> age - line.born >= LASTS);
        float speed = Riders.speed(rider, 1);
        Vec3 way = mount.getDeltaMovement();
        if (speed < FROM || way.lengthSqr() == 0) {
            return;
        }
        way = way.normalize();
        Vec3 side = Vec3.directionFromRotation(0, mount.getYRot() + 90);
        Vec3 up = side.cross(way);
        for (int i = Math.min(MOST, 1 + (int) ((speed - FROM) / STEP)); i > 0; i--) {
            float angle = Mth.TWO_PI * random.nextFloat();
            float far = CLEAR + AROUND * random.nextFloat();
            Vec3 start = rider.getEyePosition().add(way.scale(NEAREST + DEPTH * random.nextFloat())).add(side.scale(far * Mth.cos(angle))).add(up.scale(far * Mth.sin(angle)));
            Vec3 end = start.add(way.scale(LENGTH * speed * (0.6f + 0.8f * random.nextFloat())));
            lines.add(new Line(start, start.lerp(end, 0.5), end, age));
        }
    }

    @Override
    public boolean isOver() {
        return current != this || rider.isRemoved() || rider.getVehicle() != mount;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        Vec3 look = rider.getViewVector(partialTick);
        for (Line line : lines) {
            float light = LIGHT * Mth.sin(Mth.PI * Mth.clamp((age + partialTick - line.born) / LASTS, 0, 1));
            if (light > 0 && line.middle.subtract(brush.camera()).normalize().dot(look) < CROSSHAIR) {
                brush.ribbon(Effect.RIBBON, List.of(line.start, line.middle, line.end), along -> WIDE * Mth.sin(Mth.PI * along), RGB, along -> light, line.born);
            }
        }
    }

    @Override
    public Vec3 center() {
        return rider.position();
    }

    @Override
    public double reach() {
        return NEAREST + DEPTH;
    }

    /** Louder and higher as they go faster. */
    private static final class Breath extends AbstractTickableSoundInstance {
        private static final float LOUD = 0.55f;
        private static final float FULL = 30;
        private static final float SILENT = 0.001f;

        private final Wind wind;

        private Breath(Wind wind) {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.wind = wind;
            looping = true;
            delay = 0;
            volume = SILENT;
            relative = true;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (wind.isOver()) {
                stop();
                return;
            }
            float share = Math.min(1, Riders.speed(wind.rider, 1) / FULL);
            volume = SILENT + LOUD * share * share;
            pitch = 0.7f + 0.5f * share;
        }
    }
}
