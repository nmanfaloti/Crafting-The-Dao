package net.ctd.ctdmod.client.skill;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.network.SkillLightPayload.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The lights of the skills that belong to no sect: each stays on a body, or where it was lit. */
public final class SkillLight implements WorldEffect {
    private static final double SEEN = 64;
    private static final float APPEARS = 5;
    private static final float GOES = 8;
    /** Light nearer than this to the eye fades: the one who wears it must see. */
    private static final float NEAR = 2.2f;

    /** What is left of the diamond for the one who looks through it. */
    private static final float THROUGH = 0.3f;

    private static final int DIAMOND = 0x9FE8FF, WHITE = 0xF2FCFF;
    private static final int LIFE = 0x5FE39A, LIFE_PALE = 0xE4FFD8;
    private static final int SEAL = 0xE9A93A, SEAL_PALE = 0xFFF0C0;
    private static final int SHADOW = 0x3A2468, SHADOW_PALE = 0x9A7CF0;
    private static final int SOUL = 0x86C8FF, SOUL_PALE = 0xEAF6FF;

    private final Kind kind;
    @Nullable
    private final LivingEntity body;
    private final Vec3 lit;
    private final int ticks;
    private int age;

    private SkillLight(Kind kind, @Nullable LivingEntity body, Vec3 lit, int ticks) {
        this.kind = kind;
        this.body = body;
        this.lit = lit;
        this.ticks = ticks;
    }

    public static void show(SkillLightPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        LivingEntity body = minecraft.level.getEntity(told.body()) instanceof LivingEntity living ? living : null;
        WorldEffects.add(new SkillLight(told.kind(), body, told.at(), told.ticks()));
        switch (told.kind()) {
            case DIAMOND -> {
                WorldEffects.sound(told.at(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.6f);
                WorldEffects.sound(told.at(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), 1.2f, 0.7f);
            }
            case HEAL -> {
                WorldEffects.sound(told.at(), SoundEvents.BEACON_POWER_SELECT, 0.5f, 1.6f);
                WorldEffects.sound(told.at(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
            }
            case SEAL -> {
                WorldEffects.sound(told.at(), SoundEvents.CHAIN_PLACE, 1.4f, 0.6f);
                WorldEffects.sound(told.at(), SoundEvents.BELL_BLOCK, 0.8f, 0.6f);
            }
            case SHADOW -> WorldEffects.sound(told.at(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 0.8f);
            case BURST -> WorldEffects.sound(told.at(), SoundEvents.ILLUSIONER_CAST_SPELL, 1.2f, 0.7f);
            default -> {
                // the soul itself is heard by its own player only, see SoulFlight
            }
        }
    }

    @Override
    public void tick() {
        age++;
        // the light goes with what it tells of
        if (age < ticks && body != null && (body.isRemoved() || kind == Kind.AWAY && isOwn() && !SoulFlight.isAway() && age > APPEARS)) {
            age = ticks;
        }
    }

    private boolean isOwn() {
        return body == Minecraft.getInstance().player;
    }

    @Override
    public boolean isOver() {
        return age >= ticks;
    }

    @Override
    public Vec3 center() {
        return body == null ? lit : body.position();
    }

    @Override
    public double reach() {
        return SEEN;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float now = age + partialTick;
        float shown = Mth.clamp(now / APPEARS, 0, 1) * Mth.clamp((ticks - now) / GOES, 0, 1);
        Vector3f foot = fx.local(body == null ? lit : body.getPosition(partialTick));
        float wide = body == null ? 0.6f : body.getBbWidth();
        float high = body == null ? 1.8f : body.getBbHeight();
        LightBrush light = new LightBrush(new Matrix4f());
        switch (kind) {
            case DIAMOND -> diamond(light, foot, wide, high, now, shown);
            case HEAL -> heal(light, foot, wide, high, now, shown);
            case SEAL -> seal(light, foot, wide, high, now, shown);
            case SHADOW -> smoke(light, foot, now / ticks, 0.7f, false);
            case BURST -> smoke(light, foot, now / ticks, 2.2f, true);
            case AWAY -> away(light, foot, high, now, shown);
            case BACK -> back(light, foot, high, now / ticks);
        }
        light.paint();
    }

    /** Facets that turn slowly round the body, and the flash of the moment it hardens. */
    private void diamond(LightBrush light, Vector3f foot, float wide, float high, float now, float shown) {
        int columns = 6;
        float seen = isOwn() && Minecraft.getInstance().getCameraEntity() == body && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? THROUGH : 1;
        float far = wide * 0.62f + 0.22f;
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < columns; i++) {
                float angle = Mth.TWO_PI * (i + 0.5f * row) / columns + 0.035f * now * (row == 1 ? -1 : 1);
                Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), high * (0.2f + 0.32f * row), far * Mth.sin(angle));
                float half = far * 0.44f;
                float glint = 0.5f + 0.5f * Mth.sin(now * 0.22f + i * 2.1f + row);
                light.quad(Light.SHARD, at, new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle)).mul(half), new Vector3f(0, high * 0.17f, 0),
                        glint > 0.8f ? WHITE : DIAMOND, seen * shown * (0.35f + 0.45f * glint) * light.away(at, NEAR), i + 7 * row);
            }
        }
        light.ground(Light.SEAL, foot.x, foot.y + 0.03f, foot.z, wide * 1.6f, 0.02f * now, DIAMOND, 0.45f * shown, 3);
        float burst = Mth.clamp(1 - now / 9, 0, 1);
        Vector3f heart = new Vector3f(foot).add(0, high * 0.55f, 0);
        light.facing(Light.SHOCK, heart, 0.6f + 1.8f * (1 - burst * burst), 0, WHITE, burst * light.away(heart, NEAR), 2);
    }

    /** A ring that opens at the feet, and threads of life that climb. */
    private void heal(LightBrush light, Vector3f foot, float wide, float high, float now, float shown) {
        float open = 1 - (float) Math.pow(1 - Mth.clamp(now / 12, 0, 1), 3);
        light.ground(Light.LOTUS, foot.x, foot.y + 0.04f, foot.z, (0.5f + wide) * (0.4f + 0.9f * open), 0.03f * now, LIFE, shown, 1);
        for (int i = 0; i < 10; i++) {
            float up = (now / 22 + i * 0.37f) % 1;
            float angle = i * 2.4f + now * 0.09f;
            float far = wide * 0.7f + 0.15f;
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), high * 1.1f * up, far * Mth.sin(angle));
            float strength = shown * Mth.sin(up * Mth.PI) * light.away(at, NEAR);
            light.line(Light.SPARK, at, new Vector3f(at).add(0, 0.34f, 0), 0.05f, i % 3 == 0 ? LIFE_PALE : LIFE, strength, i);
        }
        Vector3f heart = new Vector3f(foot).add(0, high * 0.6f, 0);
        light.facing(Light.STAR, heart, 0.7f * Mth.clamp(1 - now / 14, 0, 1), 0, LIFE_PALE, shown * light.away(heart, NEAR), 1);
    }

    /** A seal on the ground that closes on the feet, and four talismans that stand around. */
    private void seal(LightBrush light, Vector3f foot, float wide, float high, float now, float shown) {
        float close = Mth.clamp(now / 6, 0, 1);
        float far = wide * 0.75f + 0.35f;
        float ring = far * (2.6f - 1.3f * close);
        light.ground(Light.SEAL, foot.x, foot.y + 0.04f, foot.z, ring, -0.02f * now, SEAL, shown, 2);
        light.ground(Light.SIGIL, foot.x, foot.y + 0.05f, foot.z, ring * 0.6f, 0.03f * now, SEAL_PALE, 0.8f * shown, 4);
        float tall = Math.min(0.62f, high * 0.36f);
        for (int i = 0; i < 4; i++) {
            float angle = Mth.HALF_PI * i + Mth.PI / 4;
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), tall + 0.12f + 0.9f * (1 - close) + 0.03f * Mth.sin(now * 0.15f + i), far * Mth.sin(angle));
            light.quad(Light.TALISMAN, at, new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle)).mul(tall * 0.5f), new Vector3f(0, tall, 0),
                    SEAL, shown * light.away(at, 1.2f), i);
            Vector3f next = new Vector3f(foot).add(-far * Mth.sin(angle), at.y - foot.y, far * Mth.cos(angle));
            light.line(Light.SPARK, at, next, 0.035f, SEAL_PALE, 0.7f * shown * close * light.away(at, 1.2f), i);
        }
    }

    /** Ink that opens, and goes. */
    private void smoke(LightBrush light, Vector3f foot, float done, float size, boolean bursts) {
        float left = Mth.clamp(1 - done, 0, 1);
        float open = 1 - left * left;
        for (int i = 0; i < 9; i++) {
            float angle = i * 2.4f;
            float far = size * open * (0.4f + 0.07f * i);
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), 0.35f + 0.17f * i, far * Mth.sin(angle));
            float strength = left * light.away(at, NEAR);
            light.facing(Light.SMOKE, at, size * (0.8f + 0.5f * open), -angle, SHADOW, strength, i + 20);
            light.facing(Light.SMOKE, at, size * (0.6f + 0.5f * open), angle, SHADOW_PALE, strength, i);
        }
        if (bursts) {
            light.ground(Light.SHOCK, foot.x, foot.y + 0.06f, foot.z, size * (0.4f + 1.1f * open), SHADOW_PALE, left, 3);
        }
    }

    /** The body waits: a thread of light goes up from it. */
    private void away(LightBrush light, Vector3f foot, float high, float now, float shown) {
        Vector3f crown = new Vector3f(foot).add(0, high + 0.05f, 0);
        Vector3f[] thread = new Vector3f[12];
        for (int i = 0; i < thread.length; i++) {
            float up = i / (thread.length - 1f);
            thread[i] = new Vector3f(crown).add(0.16f * up * Mth.sin(now * 0.08f + up * 5), 1.7f * up, 0.16f * up * Mth.cos(now * 0.07f + up * 4));
        }
        light.ribbon(Light.SPARK, thread, up -> 0.12f * (1 - 0.6f * up), SOUL_PALE, up -> shown * (1 - up), true, 1);
        light.ground(Light.LOTUS, foot.x, foot.y + 0.04f, foot.z, 1.1f, 0.012f * now, SOUL, 0.7f * shown, 5);
    }

    private void back(LightBrush light, Vector3f foot, float high, float done) {
        float left = Mth.clamp(1 - done, 0, 1);
        light.ground(Light.SHOCK, foot.x, foot.y + 0.05f, foot.z, 0.5f + 1.4f * (1 - left * left), SOUL, left, 1);
        Vector3f crown = new Vector3f(foot).add(0, high + 1.6f * left, 0);
        light.facing(Light.STAR, crown, 0.5f * left, 0, SOUL_PALE, left * light.away(crown, NEAR), 2);
    }
}
