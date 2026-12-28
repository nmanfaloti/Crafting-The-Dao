package net.ctd.ctdmod.client.skill;

import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.BodyLight.Skin;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.network.SkillLightPayload.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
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

    /** Ticks life takes to go from one to the other, and how far they must be, in blocks. */
    private static final float GIVES = 18;
    private static final float GIVEN = 0.8f;
    /** Half the width of a link of the chains, in blocks. */
    private static final float LINK = 0.05f;
    /** Ticks a soul takes to rise from its body, and how high, in blocks. */
    private static final float LEAVES = 26;
    private static final float RISES = 1.5f;

    /** Ticks these take to go from the feet to the head. */
    private static final float LIFE_CLIMBS = 14;
    private static final float SEAL_CLIMBS = 7;
    /** What is seen of them on one's own arms, that are near the eyes. */
    private static final float ARM = 0.8f;

    /** Where the thread of a soul ends, from its eye. */
    private static final Vector3f SOUL_END = new Vector3f(0, -0.6f, 0);

    /** What lies on each body now, for the arms its player sees. */
    private static final Map<LivingEntity, SkillLight> ON = new WeakHashMap<>();

    private static final int DIAMOND = 0x9FE8FF, WHITE = 0xF2FCFF;
    private static final int LIFE = 0x5FE39A, LIFE_PALE = 0xE4FFD8;
    private static final int SEAL = 0xE9A93A, SEAL_PALE_GOLD = 0xF2BE58;
    private static final int SHADOW = 0x3A2468, SHADOW_PALE = 0x9A7CF0;
    private static final int SOUL = 0x86C8FF, SOUL_PALE = 0xEAF6FF;

    private final Kind kind;
    @Nullable
    private final LivingEntity body;
    private final Vec3 lit;
    /** What it leaves of a double. */
    @Nullable
    private final Likeness likeness;
    private final int ticks;
    private int age;

    private SkillLight(Kind kind, @Nullable LivingEntity body, Vec3 lit, int ticks, @Nullable Likeness likeness) {
        this.kind = kind;
        this.body = body;
        this.lit = lit;
        this.ticks = ticks;
        this.likeness = likeness;
    }

    public static void show(SkillLightPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        LivingEntity body = minecraft.level.getEntity(told.body()) instanceof LivingEntity living ? living : null;
        if (told.kind() == Kind.DIAMOND && body != null) {
            DiamondShell.wear(body, told.ticks());
        }
        // a double that bursts is no more in the world, or will not be for long
        boolean bursts = told.kind() == Kind.BURST;
        SkillLight light = new SkillLight(told.kind(), bursts ? null : body, told.at(), told.ticks(), bursts ? LikenessKeeper.last(told.body()) : null);
        WorldEffects.add(light);
        if (light.body != null) {
            SkillLight before = ON.put(light.body, light);
            if (before != null && before.kind == Kind.AWAY) {
                // called back before its time
                before.age = before.ticks;
            }
        }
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
        if (kind == Kind.SEAL && age == ticks - (int) GOES) {
            WorldEffects.sound(center(), SoundEvents.CHAIN_BREAK, 1.2f, 0.8f);
        }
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
        skins(foot, now, shown, partialTick);
        LightBrush light = new LightBrush(new Matrix4f());
        switch (kind) {
            case DIAMOND -> diamond(light, foot, wide, high, now);
            case HEAL -> heal(light, foot, fx.local(lit), wide, high, now, shown);
            case SEAL -> seal(light, foot, wide, high, now, shown, partialTick);
            case SHADOW -> smoke(light, foot, now / ticks, 0.7f, false);
            case BURST -> smoke(light, foot, now / ticks, 2.2f, true);
            case AWAY -> away(light, foot, high, now, shown);
            case BACK -> back(light, foot, high, now / ticks);
        }
        light.paint();
    }

    /** What lies on the body itself. */
    private void skins(Vector3f foot, float now, float shown, float partialTick) {
        if (likeness != null) {
            PoseStack stack = new PoseStack();
            stack.translate(foot.x, foot.y, foot.z);
            BodyLight.on(likeness, stack, 1.8f, Skin.INK, 1, now / ticks, 1);
        }
        if (body == null) {
            return;
        }
        switch (kind) {
            case HEAL -> BodyLight.on(body, 0, partialTick, Skin.LIFE, now / LIFE_CLIMBS, 0, shown);
            case SEAL -> BodyLight.on(body, 0, partialTick, Skin.SEAL, now / SEAL_CLIMBS, 0, shown);
            case AWAY -> {
                // the soul must not see the inside of the body it leaves
                float clear = isOwn() ? Mth.clamp(new Vector3f(foot).add(0, body.getEyeHeight(), 0).length() - 1, 0, 1) : 1;
                BodyLight.on(body, 0, partialTick, Skin.SOUL, 1, 0, 0.55f * shown * clear);
                float up = now / LEAVES;
                if (up < 1 && !isOwn()) {
                    BodyLight.on(body, RISES * up * (2 - up), partialTick, Skin.SOUL, 1, Mth.clamp(up * 2, 0, 1), 1 - up * up);
                }
            }
            case BACK -> {
                float left = 1 - Mth.clamp(now / ticks, 0, 1);
                BodyLight.on(body, RISES * left * left, partialTick, Skin.SOUL, 1, left, Mth.clamp(4 * left, 0, 1) * Mth.clamp(now / 2, 0, 1));
            }
            default -> {
                // the others have no skin, or their own
            }
        }
    }

    /** On an arm that the player sees with their own eyes. */
    static void onArm(PoseStack stack, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart arm, float partialTick) {
        SkillLight light = ON.isEmpty() ? null : ON.get(player);
        if (light == null || light.isOver() || light.kind != Kind.HEAL && light.kind != Kind.SEAL) {
            return;
        }
        float now = light.age + partialTick;
        float shown = Mth.clamp(now / APPEARS, 0, 1) * Mth.clamp((light.ticks - now) / GOES, 0, 1);
        BodyLight.onArm(stack, buffers, arm, player.getSkin().texture(), light.kind == Kind.HEAL ? Skin.LIFE : Skin.SEAL, 1, ARM * shown);
    }

    /** The flash of the moment the body hardens, see {@link DiamondShell} for what stays. */
    private void diamond(LightBrush light, Vector3f foot, float wide, float high, float now) {
        float burst = Mth.clamp(1 - now / 11, 0, 1);
        float open = 1 - burst * burst;
        light.ground(Light.SEAL, foot.x, foot.y + 0.03f, foot.z, wide * (1.2f + 1.4f * open), 0.05f * now, DIAMOND, 0.8f * burst, 3);
        Vector3f heart = new Vector3f(foot).add(0, high * 0.55f, 0);
        light.facing(Light.SHOCK, heart, 0.6f + 1.8f * open, 0, WHITE, 0.7f * burst * light.away(heart, NEAR), 2);
    }

    /** A palm opens on the heart, and life climbs in the veins; threads bring it from the one who gives it. */
    private void heal(LightBrush light, Vector3f foot, Vector3f from, float wide, float high, float now, float shown) {
        float open = 1 - (float) Math.pow(1 - Mth.clamp(now / 12, 0, 1), 3);
        light.ground(Light.LOTUS, foot.x, foot.y + 0.04f, foot.z, (0.5f + wide) * (0.4f + 0.9f * open), 0.03f * now, LIFE, shown, 1);
        for (int i = 0; i < 6; i++) {
            float up = (now / 22 + i * 0.37f) % 1;
            float angle = i * 2.4f + now * 0.09f;
            float far = wide * 0.7f + 0.15f;
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), high * 1.1f * up, far * Mth.sin(angle));
            float strength = shown * Mth.sin(up * Mth.PI) * light.away(at, NEAR);
            light.line(Light.SPARK, at, new Vector3f(at).add(0, 0.34f, 0), 0.05f, i % 3 == 0 ? LIFE_PALE : LIFE, strength, i);
        }
        Vector3f heart = new Vector3f(foot).add(0, high * 0.62f, 0);
        Vector3f way = new Vector3f(from.x - foot.x, 0, from.z - foot.z);
        float left = Mth.clamp(1 - now / GIVES, 0, 1);
        if (way.length() < GIVEN || left <= 0) {
            return;
        }
        Vector3f palm = new Vector3f(from).add(0, 1.25f, 0).fma(-0.5f / way.length(), way);
        Vector3f side = new Vector3f(-way.z, 0, way.x).normalize();
        float flows = Mth.clamp(now / 5, 0, 1);
        for (int i = 0; i < 3; i++) {
            Vector3f[] thread = new Vector3f[16];
            for (int k = 0; k < thread.length; k++) {
                float along = flows * k / (thread.length - 1f);
                float bow = Mth.sin(along * Mth.PI) * 0.22f;
                float turn = along * 5 + i * Mth.TWO_PI / 3 - now * 0.35f;
                thread[k] = new Vector3f(palm).lerp(heart, along).fma(bow * Mth.cos(turn), side).add(0, bow * Mth.sin(turn), 0);
            }
            light.ribbon(Light.SPARK, thread, along -> 0.10f, i == 0 ? LIFE_PALE : LIFE, along -> left * light.away(thread[Math.round(along * 15)], 1.2f), true, i);
        }
        Vector3f open_ = new Vector3f(heart).fma((wide * 0.5f + 0.18f) / way.length(), way);
        light.quad(Light.PALM, open_, new Vector3f(side).mul(0.30f + 0.20f * open), new Vector3f(0, 0.30f + 0.20f * open, 0), LIFE_PALE,
                0.85f * left * light.away(open_, 1.2f), 1);
    }

    /** Chains rise from a seal on the ground, close around the body and hold it; a talisman hangs before its face. They fly apart at the end. */
    private void seal(LightBrush light, Vector3f foot, float wide, float high, float now, float shown, float partialTick) {
        float close = 1 - (float) Math.pow(1 - Mth.clamp(now / 7, 0, 1), 3);
        float breaks = Mth.clamp((now - ticks + GOES) / GOES, 0, 1);
        float left = Mth.clamp(now / 3, 0, 1) * (1 - breaks);
        float far = wide * 0.75f + 0.45f;
        light.ground(Light.SEAL, foot.x, foot.y + 0.04f, foot.z, far * (2.2f - 0.7f * close), -0.02f * now, SEAL, shown, 2);

        float round = wide * 0.62f + 0.13f;
        Vector3f heart = new Vector3f(foot).add(0, high * 0.60f, 0);
        for (int i = 0; i < 3; i++) {
            float up = high * (0.34f + 0.20f * i);
            float radius = round * (2.4f - 1.4f * close) * (1 + 1.6f * breaks);
            float tilt = (i % 2 == 0 ? 0.20f : -0.24f) * (1 + breaks);
            float turn = now * 0.012f * (i % 2 == 0 ? 1 : -1) + i;
            Vector3f[] ring = new Vector3f[33];
            for (int k = 0; k < ring.length; k++) {
                float angle = turn + Mth.TWO_PI * k / (ring.length - 1);
                ring[k] = new Vector3f(foot).add(radius * Mth.cos(angle), up + tilt * radius * Mth.cos(angle - turn + i * 2), radius * Mth.sin(angle));
            }
            chain(light, ring, Mth.TWO_PI * radius, left);
        }
        for (int i = 0; i < 4; i++) {
            float angle = Mth.HALF_PI * i + Mth.PI / 4;
            Vector3f out = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
            Vector3f ground = new Vector3f(foot).fma(far * 1.35f, out).add(0, 0.05f, 0);
            Vector3f held = new Vector3f(heart).fma(round * 0.95f, out);
            Vector3f[] tie = new Vector3f[10];
            for (int k = 0; k < tie.length; k++) {
                float along = k / (tie.length - 1f);
                // it hangs until it is tight, then trembles
                float hangs = Mth.sin(along * Mth.PI) * (0.25f * (1 - close) + 0.05f + 0.012f * Mth.sin(now * 2.1f + i * 2));
                tie[k] = new Vector3f(ground).lerp(held, along * close * (1 - breaks)).add(0, -hangs * along, 0);
            }
            chain(light, tie, ground.distance(held), left);
        }
        if (body != null) {
            float yaw = Mth.rotLerp(partialTick, body.yHeadRotO, body.yHeadRot) * Mth.DEG_TO_RAD;
            float tall = Math.min(0.30f, high * 0.17f);
            Vector3f ahead = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vector3f at = new Vector3f(foot).add(0, body.getEyeHeight() + 0.02f - 0.4f * breaks, 0).fma(wide * 0.5f + 0.10f + 0.5f * (1 - close), ahead);
            light.quad(Light.TALISMAN, at, new Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw)).mul(tall * 0.8f), new Vector3f(ahead).mul(0.05f * Mth.sin(now * 0.2f)).add(0, tall, 0),
                    SEAL, left * light.away(at, 1.2f), 1);
        }
    }

    private static void chain(LightBrush light, Vector3f[] points, float length, float strength) {
        int links = Mth.clamp(Math.round(length / (3.2f * LINK)), 2, 63);
        int last = points.length - 1;
        light.ribbon(Light.CHAIN, points, along -> LINK, SEAL_PALE_GOLD, along -> strength * light.away(points[Math.round(along * last)], 1.2f), true, links);
    }

    /** Ink that opens, and goes. */
    private void smoke(LightBrush light, Vector3f foot, float done, float size, boolean bursts) {
        float left = Mth.clamp(1 - done, 0, 1);
        float open = 1 - left * left;
        for (int i = 0; i < 9; i++) {
            float angle = i * 2.4f;
            float far = size * open * (0.4f + 0.07f * i);
            Vector3f at = new Vector3f(foot).add(far * Mth.cos(angle), 0.35f + 0.17f * i, far * Mth.sin(angle));
            // the double itself falls to pieces inside: it must be seen
            float strength = (bursts ? 0.5f : 1) * left * light.away(at, NEAR);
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
        Vector3f[] thread = new Vector3f[24];
        for (int i = 0; i < thread.length; i++) {
            float up = i / (thread.length - 1f);
            if (isOwn() && SoulFlight.isAway()) {
                // the eye is the soul: the thread ends just under it
                float slack = Mth.sin(up * Mth.PI) * Math.min(1, crown.length() * 0.08f);
                thread[i] = new Vector3f(crown).lerp(SOUL_END, up).add(slack * Mth.sin(now * 0.06f + up * 4), -slack, slack * Mth.cos(now * 0.05f + up * 3));
                continue;
            }
            thread[i] = new Vector3f(crown).add(0.16f * up * Mth.sin(now * 0.08f + up * 5), 1.7f * up, 0.16f * up * Mth.cos(now * 0.07f + up * 4));
        }
        light.ribbon(Light.SPARK, thread, up -> 0.12f * (1 - 0.6f * up), SOUL_PALE, up -> shown * (isOwn() ? 0.7f * light.away(thread[Math.round(up * 23)], 4) : 1 - up), true, 1);
        light.ground(Light.LOTUS, foot.x, foot.y + 0.04f, foot.z, 1.1f, 0.012f * now, SOUL, 0.7f * shown, 5);
    }

    private void back(LightBrush light, Vector3f foot, float high, float done) {
        float left = Mth.clamp(1 - done, 0, 1);
        light.ground(Light.SHOCK, foot.x, foot.y + 0.05f, foot.z, 0.5f + 1.4f * (1 - left * left), SOUL, left, 1);
        Vector3f crown = new Vector3f(foot).add(0, high + 1.6f * left, 0);
        light.facing(Light.STAR, crown, 0.5f * left, 0, SOUL_PALE, left * light.away(crown, NEAR), 2);
    }
}
