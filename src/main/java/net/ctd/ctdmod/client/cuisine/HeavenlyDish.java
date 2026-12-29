package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.creature.BeastPainter;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.client.vfx.Hologram;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.cuisine.CookingPotEntity;
import net.ctd.ctdmod.cuisine.HeavenlyDishPayload;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * A heavenly dish: a column of golden steam. For a legendary one the spirit of the beast takes shape in it, looks at the cook,
 * roars with its own element, leaps to the sky and comes down as a golden rain.
 */
public final class HeavenlyDish implements WorldEffect {
    private static final int GOLD = 0xFFC94A;
    private static final int PALE_GOLD = 0xFFF0B8;
    private static final int POINTS = 40;
    private static final int PLAIN_TICKS = 90;
    private static final int LEGENDARY_TICKS = 205;
    /** When the spirit begins to show, when it roars and when it goes. */
    private static final int COMES = 26;
    private static final int ROARS = 78;
    private static final int GOES = 126;
    /** How long its leap to the sky lasts. */
    private static final int LEAP = 34;
    /** How many times its size the spirit has, and how high it stands over the ground, in blocks. */
    private static final float GIANT = 4.2f;
    private static final float STANDS = 1.6f;
    /** How far behind the pot, seen from the cook. */
    private static final float BEHIND = 15;
    /** From the ground to the broth. */
    private static final float SURFACE = CookingPotEntity.SURFACE;
    private static final ResourceLocation MOON = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");
    private static final float MOON_SIZE = 34;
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
        if (age == GOES + LEAP / 2) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.5f, 1.5f);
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
        return isLegendary() ? 0.9f * over(now, 0, COMES) * (1 - over(now, GOES, LEGENDARY_TICKS - GOES)) : 0;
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
        float left = 1 - over(now, whole - 40, 40);
        lotus(brush, told.at().add(0, 0.12 - SURFACE, 0), 1.9f, now, left);
        if (told.beast().isPresent()) {
            legend(brush, told.beast().get(), now, left);
        } else {
            column(brush, told.at(), 13, 1, now, left * soft(brush, told.at()));
        }
    }

    /** The cook stands close: what is at the pot must not blind them. */
    private static float soft(FxBrush brush, Vec3 at) {
        return Mth.clamp((float) (brush.camera().subtract(at).horizontalDistance() - 1) / 5, 0.3f, 1);
    }

    /** A flower of light opens on the ground. */
    private void lotus(FxBrush brush, Vec3 ground, float size, float now, float left) {
        float opens = eased(over(now, 0, 26));
        brush.flat(Effect.PURITY, ground, size * opens, PALE_GOLD, 0.95f * left, seed);
        brush.flat(Effect.SWIRL, ground, size * 1.25f * opens, told.rgb(), 0.7f * left, seed + 1);
        ring(brush, ground, new Vec3(1, 0, 0), new Vec3(0, 0, 1), size * (0.4f + 1.6f * eased(over(now, 2, 24))), 0.1f * size, GOLD, 1 - over(now, 2, 24));
    }

    /** A band of light that closes on itself. */
    private void ring(FxBrush brush, Vec3 heart, Vec3 right, Vec3 up, float radius, float width, int rgb, float strength) {
        if (strength <= 0.01f) {
            return;
        }
        for (int half = 0; half < 2; half++) {
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float angle = Mth.PI * (half + 1.12f * i / POINTS);
                path.add(heart.add(right.scale(Mth.cos(angle) * radius)).add(up.scale(Mth.sin(angle) * radius)));
            }
            brush.ribbon(Effect.RIBBON, path, along -> width, rgb, along -> strength * Math.min(1, 8 * Math.min(along, 1 - along)), seed + half);
        }
    }

    /** Steam that climbs and widens, with bands of gold that turn around it. */
    private void column(FxBrush brush, Vec3 at, float high, float size, float now, float left) {
        float opens = eased(over(now, 0, 24));
        brush.beam(at, high * 1.15 * opens, 0.9f * size, told.rgb(), 0.45f * left, seed);
        brush.beam(at, high * opens, 0.22f * size, PALE_GOLD, 0.45f * left, seed + 1);
        int puffs = 18;
        for (int i = 0; i < puffs; i++) {
            float life = Mth.frac(now * 0.012f + (float) i / puffs);
            float angle = seed + i * 2.4f + life * 3;
            float far = size * (0.25f + 1.2f * life);
            float shown = Mth.sin(Mth.PI * life) * left * over(now, 50 * life, 12);
            brush.facing(Effect.MIST, at.add(Mth.cos(angle) * far, high * 0.85 * life, Mth.sin(angle) * far), size * (0.7f + 1.7f * life),
                    i % 3 == 0 ? told.rgb() : GOLD, 0.75f * shown, seed + i);
        }
        for (int k = 0; k < 4; k++) {
            float head = Mth.frac(now * 0.014f + k / 4f) * 1.45f;
            boolean isWide = k % 2 == 0;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = Mth.clamp(head - 0.45f * (1 - (float) i / POINTS), 0, 1);
                float angle = Mth.TWO_PI * (k / 4f + (isWide ? 1.6f : -2.2f) * t);
                float far = size * (0.45f + 1.4f * t);
                path.add(at.add(Mth.cos(angle) * far, high * 0.85 * t, Mth.sin(angle) * far));
            }
            brush.ribbon(Effect.RIBBON, path, along -> size * (isWide ? 0.34f : 0.12f) * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), isWide ? GOLD : told.rgb(), along -> 0.9f * along * left, seed + k);
        }
        brush.facing(Effect.SPARKS, at.add(0, high * 0.3, 0), 3 * size, GOLD, 0.9f * left, seed + 2);
        brush.facing(Effect.SPARKS, at.add(0, high * 0.6, 0), 3.4f * size, PALE_GOLD, 0.7f * left, seed + 3);
    }

    // THE SPIRIT

    /** Where things are: the spirit stands behind the pot, for the cook to see it whole. */
    private void legend(FxBrush brush, GuardianKind beast, float now, float left) {
        float yaw = told.yaw() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 ground = told.at().add(ahead.scale(-BEHIND)).add(0, 0.12 - SURFACE, 0);
        float goes = over(now, GOES, LEAP);
        // It gathers itself, then leaps over the cook to the sky
        Vec3 foot = ground.add(0, STANDS, 0).add(ahead.scale(24 * goes * goes)).add(0, -0.5 * Mth.sin(Mth.PI * Math.min(1, 4 * goes)) + 15 * goes * goes, 0);
        Vec3 heart = foot.add(0, beast.height() * GIANT * 0.55, 0);
        float shown = over(now, COMES, 10) * (1 - over(now, GOES + LEAP * 0.55f, LEAP * 0.45f));

        lotus(brush, ground, 5.5f, now - 6, left);
        poured(brush, ground.add(0, STANDS + 1, 0), ahead, right, now);
        column(brush, ground, 24, 2.1f, now, 0.55f * left);
        behind(brush, beast, heart, ahead, right, now, shown);
        if (shown > 0) {
            spirit(brush, beast, foot, now, goes, shown);
            before(brush, beast, foot, heart, ahead, right, now, shown);
            trail(brush, heart, ahead, right, goes, shown);
        }
        rain(brush, told.at().add(ahead.scale(1.5)), now);
    }

    /** The steam of the pot runs to where the spirit will stand. */
    private void poured(FxBrush brush, Vec3 to, Vec3 ahead, Vec3 right, float now) {
        float left = 1 - over(now, ROARS - 20, 30);
        Vec3 from = told.at();
        for (int k = 0; k < 5; k++) {
            float head = Mth.frac(now * 0.022f + k / 5f) * 1.5f;
            float side = k - 2;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = Mth.clamp(head - 0.5f * (1 - (float) i / POINTS), 0, 1);
                float open = Mth.sin(Mth.PI * t);
                path.add(from.lerp(to, t).add(right.scale(open * side * 1.3 + 0.3 * Mth.sin(7 * t + k))).add(0, open * (1.4 + 0.5 * Mth.abs(side)), 0));
            }
            float strong = 0.85f * left * over(now, 2 * k, 10);
            brush.ribbon(Effect.RIBBON, path, along -> 0.3f * Mth.sin(Mth.PI * (0.04f + 0.92f * along * along)), k % 2 == 0 ? GOLD : told.rgb(), along -> strong * along, seed + k);
        }
    }

    private void spirit(FxBrush brush, GuardianKind beast, Vec3 foot, float now, float goes, float shown) {
        float bite = over(now, ROARS - 6, 34);
        float tall = beast.height() * GIANT * 1.6f;
        float formed = over(now, COMES, ROARS - COMES - 14);
        float front = formed >= 1 ? 2 : onScreen(brush, foot.add(0, -0.5 + tall * formed, 0));
        boolean howls = beast == GuardianKind.FROST_WOLF && now > ROARS - 14 && now < GOES;
        float howl = howls ? Mth.sin(Mth.PI * over(now, ROARS - 14, GOES - ROARS + 14)) : 0;
        // The serpent is long: seen from the side, its head would be far from the cook
        float aside = (beast == GuardianKind.JADE_SERPENT ? 0 : ASIDE) * (1 - goes);
        PoseStack pose = brush.pose();
        pose.pushPose();
        Vec3 from = foot.subtract(brush.camera());
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotationDegrees(-told.yaw() + aside));
        pose.mulPose(Axis.XP.rotationDegrees(-32 * Mth.sin(Mth.PI * Math.min(1, goes * 1.2f))));
        pose.scale(GIANT, GIANT, GIANT);
        BeastPainter.Pose stance = new BeastPainter.Pose(now * (goes > 0 ? 0.9f : 0.12f), goes > 0 ? 0.9f : 0, now, -aside, 24 * (1 - goes) - 85 * howl, 0,
                bite < 1 && beast != GuardianKind.FROST_WOLF ? bite : 0);
        // What waits to be drawn must not end up in the picture of the spirit
        brush.flush();
        Hologram.steam(buffers -> new BeastPainter(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).draw(beast, stance), told.rgb(), shown, front);
        pose.popPose();
    }

    /** How high a place is on the screen, from -1 to 1. */
    private static float onScreen(FxBrush brush, Vec3 place) {
        Vector4f at = new Vector4f(brush.local(place), 1);
        brush.pose().last().pose().transform(at);
        RenderSystem.getModelViewMatrix().transform(at);
        RenderSystem.getProjectionMatrix().transform(at);
        return at.w <= 0 ? 2 : at.y / at.w;
    }

    /** Its own element, behind it. */
    private void behind(FxBrush brush, GuardianKind beast, Vec3 heart, Vec3 ahead, Vec3 right, float now, float shown) {
        if (shown <= 0) {
            return;
        }
        float roars = over(now, ROARS, 26);
        if (beast != GuardianKind.FROST_WOLF) {
            brush.facing(Effect.GLOW, heart.add(ahead.scale(-2)), 8, told.rgb(), 0.4f * shown, seed);
        }
        switch (beast) {
            case WHITE_TIGER -> brush.facing(Effect.RAYS, heart.add(ahead.scale(-2)), 9, PALE_GOLD, 0.5f * shown * (0.5f + 0.5f * Mth.sin(Mth.PI * roars)), seed);
            case FROST_WOLF -> moon(brush, heart.add(0, 3.5, 0), shown);
            case EMBER_LION -> {
                for (int i = 0; i < 9; i++) {
                    float angle = Mth.PI * (i / 8f);
                    Vec3 at = heart.add(ahead.scale(-1.5)).add(right.scale(Mth.cos(angle) * 4)).add(0, Mth.sin(angle) * 3.4 - 1, 0);
                    brush.facing(i % 2 == 0 ? Effect.FIRE : Effect.BLAZE, at, 2.4f + Mth.sin(Mth.PI * roars), i % 3 == 0 ? GOLD : told.rgb(), 0.85f * shown, seed + 2 * i);
                }
            }
            case THUNDER_QILIN -> {
                brush.facing(Effect.STORM, heart.add(ahead.scale(-2)), 5.5f, told.rgb(), 0.5f * shown, seed);
                brush.facing(Effect.THREADS, heart, 6, 0xE6DCFF, 0.7f * shown, seed + 1);
            }
            case JADE_SERPENT -> {
                for (int i = 0; i < 3; i++) {
                    float up = Mth.frac(now * 0.012f + i / 3f);
                    ring(brush, heart.add(0, 7 * up - 4, 0), right, ahead, 4.4f - up, 0.3f, i == 0 ? 0xB6F26A : told.rgb(), 0.9f * shown * Mth.sin(Mth.PI * up));
                }
            }
        }
    }

    /** A full moon for the one who howls. */
    private static void moon(FxBrush brush, Vec3 heart, float shown) {
        Vec3 way = heart.subtract(brush.camera()).normalize();
        Vec3 at = heart.add(way.scale(16));
        Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(way);
        brush.facing(Effect.GLOW, at, 17, 0xBFE6FF, 0.3f * shown, 3);
        VertexConsumer out = brush.buffers().getBuffer(RenderType.eyes(MOON));
        int light = Math.round(150 * shown);
        for (int corner = 0; corner < 4; corner++) {
            int u = corner >= 2 ? 1 : 0;
            int v = corner == 1 || corner == 2 ? 1 : 0;
            Vector3f p = brush.local(at.add(side.scale((u * 2 - 1) * MOON_SIZE)).add(up.scale((1 - v * 2) * MOON_SIZE)));
            // The first of the eight phases of the picture
            out.addVertex(brush.pose().last(), p.x, p.y, p.z).setColor(light, light, light, 255).setUv(u * 0.25f, v * 0.5f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(brush.pose().last(), 0, 1, 0);
        }
    }

    /** What comes with its roar, before it. */
    private void before(FxBrush brush, GuardianKind beast, Vec3 foot, Vec3 heart, Vec3 ahead, Vec3 right, float now, float shown) {
        float since = now - ROARS;
        for (int i = 0; i < 12; i++) {                                                      // it stands on clouds
            float angle = Mth.TWO_PI * i / 12 + now * 0.01f;
            float far = 2.2f + 1.2f * (i % 3);
            brush.facing(i % 2 == 0 ? Effect.CUSHION : Effect.MIST, foot.add(Mth.cos(angle) * far, 0.1 + 0.25 * Mth.sin(now * 0.06f + i), Mth.sin(angle) * far), 1.5f, i % 2 == 0 ? told.rgb() : PALE_GOLD, 0.6f * shown, seed + i);
        }
        if (since >= 0) {
            for (int i = 0; i < 3; i++) {
                float part = eased(over(since, 5 * i, 24));
                ring(brush, heart.add(ahead.scale(1 + 5 * part)), right, new Vec3(0, 1, 0), 1.5f + 10 * part, 0.5f * (1 - part) + 0.08f, i == 1 ? told.rgb() : PALE_GOLD, part > 0 ? 1 - part : 0);
            }
        }
        switch (beast) {
            case WHITE_TIGER -> claws(brush, heart.add(ahead.scale(4)), right, since);
            case THUNDER_QILIN -> {
                for (int i = 0; i < 5; i++) {
                    bolt(brush, foot, right, ahead, since - 5 * i, i);
                }
            }
            case EMBER_LION -> {
                brush.facing(Effect.GLOW, heart.add(ahead.scale(3)).add(right.scale(-2.4)).add(0, 2.4, 0), 3.6f, GOLD, 0.45f * shown, seed + 3);
                brush.facing(Effect.SPARKS, heart, 5.5f, GOLD, shown, seed + 1);
                brush.facing(Effect.SPARKS, foot.add(0, 1, 0), 4, told.rgb(), shown, seed + 2);
            }
            case FROST_WOLF -> {
                for (int i = 0; i < 4; i++) {
                    brush.facing(Effect.SPARKS, heart.add(right.scale(3 * (i - 1.5))).add(0, i % 2, 0), 3, 0xE8FAFF, 0.9f * shown, seed + i);
                }
                brush.facing(Effect.FROST, foot.add(0, 0.8, 0), 2.6f, told.rgb(), 0.5f * shown, seed);
            }
            case JADE_SERPENT -> {
                brush.facing(Effect.LIFE, foot.add(0, 1.5, 0), 3, told.rgb(), 0.55f * shown, seed);
                brush.facing(Effect.SPARKS, heart, 5, 0xB6F26A, 0.9f * shown, seed + 1);
            }
        }
    }

    /** Three strokes that tear the air. */
    private void claws(FxBrush brush, Vec3 heart, Vec3 right, float since) {
        if (since < 0 || since > 26) {
            return;
        }
        float left = 1 - over(since, 10, 16);
        for (int k = -1; k <= 1; k++) {
            float head = eased(over(since, 1.5f * (k + 1), 7));
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = head * i / POINTS;
                float bend = Mth.sin(Mth.PI * t);
                path.add(heart.add(right.scale(4.5 - 9 * t + 1.3 * k + bend)).add(0, 4.2 - 7.5 * t - 1.5 * k + bend, 0));
            }
            brush.ribbon(Effect.RIBBON, path, along -> 0.42f * Mth.sin(Mth.PI * (0.03f + 0.94f * along)), GOLD, along -> left, seed + k + 1);
            brush.ribbon(Effect.RIBBON, path, along -> 0.14f * Mth.sin(Mth.PI * (0.03f + 0.94f * along)), 0xFFFFFF, along -> left, seed + k + 4);
        }
    }

    private void bolt(FxBrush brush, Vec3 foot, Vec3 right, Vec3 ahead, float since, int which) {
        if (since < 0 || since > 9) {
            return;
        }
        float left = 1 - since / 9;
        RandomSource random = RandomSource.create(seed * 31L + which * 7L + (int) (since / 2) * 101L);
        Vec3 falls = foot.add(right.scale((which - 2) * 2.6)).add(ahead.scale(which % 2 == 0 ? 2 : -1.5));
        List<Vec3> path = new ArrayList<>();
        double x = 0;
        double z = 0;
        for (int i = 0; i <= 14; i++) {
            path.add(falls.add(x, i * 1.5, z));
            x += (random.nextFloat() - 0.5) * 1.6;
            z += (random.nextFloat() - 0.5) * 1.6;
        }
        brush.ribbon(Effect.BOLT, path, along -> 0.65f, which % 2 == 0 ? 0xE6DCFF : told.rgb(), along -> left, seed + which);
        brush.facing(Effect.GLOW, falls, 2.6f, told.rgb(), left, seed);
        brush.flat(Effect.THREADS, falls.add(0, 0.1, 0), 2.2f, 0xE6DCFF, left, seed + which);
    }

    /** Bands of light stay behind it when it leaps. */
    private void trail(FxBrush brush, Vec3 heart, Vec3 ahead, Vec3 right, float goes, float shown) {
        if (goes <= 0.05f) {
            return;
        }
        for (int k = -2; k <= 2; k++) {
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float back = 1 - (float) i / POINTS;
                float then = Math.max(0, goes - 0.5f * back);
                double drop = goes * goes - then * then;
                path.add(heart.add(ahead.scale(-24 * drop - 3)).add(0, -15 * drop + 0.5 * Mth.sin(6 * back + k), 0).add(right.scale(k * (0.7 + 0.8 * back))));
            }
            brush.ribbon(Effect.RIBBON, path, along -> 0.4f * Mth.sin(Mth.PI * (0.04f + 0.92f * along * along)), k % 2 == 0 ? GOLD : told.rgb(), along -> along * shown, seed + k + 2);
        }
        brush.facing(Effect.SPARKS, heart, 5, PALE_GOLD, shown, seed + 9);
    }

    /** What is left of it comes down on the cook. */
    private void rain(FxBrush brush, Vec3 on, float now) {
        float since = now - GOES - LEAP * 0.5f;
        if (since <= 0) {
            return;
        }
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 90; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float far = 9 * Mth.sqrt(random.nextFloat());
            float part = (since - 22 * random.nextFloat()) / (26 + 14 * random.nextFloat());
            if (part <= 0 || part >= 1) {
                continue;
            }
            double sways = 0.3 * Mth.sin(now * 0.15f + i);
            Vec3 at = on.add(Mth.cos(angle) * far + sways, 11 * (1 - part) - 0.4, Mth.sin(angle) * far + sways);
            brush.facing(Effect.GLOW, at, i % 5 == 0 ? 0.24f : 0.13f, i % 3 == 0 ? told.rgb() : GOLD, Math.min(1, 5 * Math.min(part, 1 - part)), seed + i);
        }
    }
}
