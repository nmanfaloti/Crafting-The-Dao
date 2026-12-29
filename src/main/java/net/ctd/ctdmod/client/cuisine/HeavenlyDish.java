package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.creature.BeastPainter;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Hologram;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.cuisine.HeavenlyDishPayload;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A heavenly dish: a column of golden steam. For a legendary one the spirit of the beast takes shape in it, looks at the cook,
 * roars, and goes up with the steam.
 */
public final class HeavenlyDish implements WorldEffect {
    private static final int GOLD = 0xFFC94A;
    private static final int PALE_GOLD = 0xFFF0B8;
    private static final int POINTS = 40;
    private static final int PLAIN_TICKS = 90;
    private static final int LEGENDARY_TICKS = 190;
    /** When the spirit begins to show, when it roars and when it goes. */
    private static final int COMES = 26;
    private static final int ROARS = 78;
    private static final int GOES = 128;
    /** How many times its size the spirit has, and how high it stands over the pot, in blocks. */
    private static final float GIANT = 4.2f;
    private static final float STANDS = 5;
    /** It shows a little of its flank. */
    private static final float ASIDE = 32;

    private final HeavenlyDishPayload told;
    private final ClientLevel level;
    private final int seed;
    private int age;

    private HeavenlyDish(HeavenlyDishPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        seed = level.random.nextInt(200);
    }

    public static void play(HeavenlyDishPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            HeavenlyDish dish = new HeavenlyDish(told, level);
            WorldEffects.add(dish);
            dish.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 0.8f);
            dish.sound(SoundEvents.BELL_RESONATE, 1.5f, 1.3f);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        WorldEffects.sound(told.at(), sound, volume, pitch);
    }

    private boolean isLegendary() {
        return told.beast().isPresent();
    }

    @Override
    public void tick() {
        age++;
        if (!isLegendary()) {
            return;
        }
        if (age == COMES) {
            sound(SoundEvents.BEACON_ACTIVATE, 2.5f, 0.7f);
        }
        if (age == ROARS) {
            roar(told.beast().get());
        }
        if (age == GOES) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5f, 1.3f);
        }
    }

    private void roar(GuardianKind beast) {
        switch (beast) {
            case WHITE_TIGER -> sound(SoundEvents.RAVAGER_ROAR, 3, 1.1f);
            case EMBER_LION -> sound(SoundEvents.RAVAGER_ROAR, 3, 0.8f);
            case FROST_WOLF -> sound(SoundEvents.WOLF_HOWL, 3, 0.7f);
            case THUNDER_QILIN -> {
                sound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.4f);
                sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.3f);
            }
            case JADE_SERPENT -> sound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.8f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= (isLegendary() ? LEGENDARY_TICKS : PLAIN_TICKS) || Minecraft.getInstance().level != level;
    }

    @Override
    public Vec3 center() {
        return told.at();
    }

    @Override
    public double reach() {
        return 128;
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - ROARS;
        return isLegendary() && since >= 0 ? 0.3f * Mth.clamp(1 - since / 22, 0, 1) : 0;
    }

    /** The day fades while the spirit is there. */
    @Override
    public float gloom(float partialTick) {
        float now = age + partialTick;
        return isLegendary() ? 0.8f * over(now, 0, COMES) * (1 - over(now, GOES, LEGENDARY_TICKS - GOES)) : 0;
    }

    // DRAWN

    private static float over(float now, float from, float ticks) {
        return Mth.clamp((now - from) / ticks, 0, 1);
    }

    private static float eased(float part) {
        return 1 - (1 - part) * (1 - part) * (1 - part);
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        float whole = isLegendary() ? LEGENDARY_TICKS : PLAIN_TICKS;
        float left = 1 - over(now, whole - 45, 45);
        float high = isLegendary() ? 26 : 12;
        column(brush, now, high, left);
        told.beast().ifPresent(beast -> spirit(brush, beast, now));
    }

    /** Steam that climbs and widens, with threads of light around it. */
    private void column(FxBrush brush, float now, float high, float left) {
        Vec3 at = told.at();
        float opens = eased(over(now, 0, 24));
        brush.beam(at, high * opens, 0.5f * left + 0.05f, told.rgb(), 0.45f * left, seed);
        brush.beam(at, high * opens, 0.18f * left, PALE_GOLD, 0.9f * left, seed + 1);
        int puffs = isLegendary() ? 26 : 14;
        for (int i = 0; i < puffs; i++) {
            float life = (now * 0.013f + (float) i / puffs) % 1;
            float angle = seed + i * 2.4f + life * 3;
            float far = 0.2f + 1.5f * life;
            float shown = Mth.sin(Mth.PI * life) * left * over(now, 60 * life, 12);
            brush.facing(Effect.MIST, at.add(Mth.cos(angle) * far, high * 0.8 * life, Mth.sin(angle) * far), 0.7f + 2.2f * life, i % 3 == 0 ? told.rgb() : PALE_GOLD, 0.55f * shown, seed + i);
        }
        for (int k = 0; k < 3; k++) {
            float head = now * 0.016f + k / 3f;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float up = head % 1.4f - 0.4f * (1 - (float) i / POINTS);
                float t = Mth.clamp(up, 0, 1);
                float angle = Mth.TWO_PI * (k / 3f + 2.5f * t);
                float far = 0.35f + 1.3f * t;
                path.add(at.add(Mth.cos(angle) * far, high * 0.75 * t, Mth.sin(angle) * far));
            }
            brush.ribbon(Effect.RIBBON, path, along -> 0.16f * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), k == 0 ? told.rgb() : GOLD, along -> along * left, seed + k);
        }
        for (int i = 0; i < 2; i++) {
            float wide = eased(over(now, 8 * i, 30));
            brush.flat(Effect.WAVE, at.add(0, 0.1, 0), 0.4f + (5 - 1.6f * i) * wide, i == 0 ? GOLD : told.rgb(), 1 - wide, seed + i);
        }
        brush.facing(Effect.RAYS, at.add(0, 0.5, 0), 2.2f * opens, PALE_GOLD, 0.6f * left, seed);
        brush.facing(Effect.SPARKS, at.add(0, 1.5, 0), 2, GOLD, 0.9f * left, seed + 2);
    }

    private void spirit(FxBrush brush, GuardianKind beast, float now) {
        float shown = over(now, COMES, 34) * (1 - over(now, GOES, 40));
        if (shown <= 0) {
            return;
        }
        float goes = over(now, GOES, 50);
        float bite = over(now, ROARS - 6, 34);
        Vec3 stands = told.at().add(0, STANDS - 1.5 * (1 - eased(over(now, COMES, 40))) + 7 * goes * goes, 0);
        Vec3 heart = stands.add(0, beast.height() * GIANT * 0.5, 0);
        brush.facing(Effect.GLOW, heart, 7, told.rgb(), 0.35f * shown, seed);
        if (now >= ROARS) {
            float wide = eased(over(now, ROARS, 26));
            brush.facing(Effect.WAVE, heart, 2 + 11 * wide, PALE_GOLD, 0.9f * (1 - wide), seed);
            brush.flat(Effect.WAVE, told.at().add(0, 0.12, 0), 1 + 13 * wide, told.rgb(), 1 - wide, seed + 3);
        }
        PoseStack pose = brush.pose();
        pose.pushPose();
        Vec3 from = stands.subtract(brush.camera());
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotationDegrees(-told.yaw() + ASIDE));
        pose.scale(GIANT, GIANT, GIANT);
        // What waits to be drawn must not end up in the picture of the spirit
        brush.flush();
        Hologram.steam(buffers -> new BeastPainter(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)
                .draw(beast, new BeastPainter.Pose(now * 0.25f, 0.25f * goes, now, 0, 0, 0, bite < 1 ? bite : 0)), told.rgb(), shown);
        pose.popPose();
    }
}
