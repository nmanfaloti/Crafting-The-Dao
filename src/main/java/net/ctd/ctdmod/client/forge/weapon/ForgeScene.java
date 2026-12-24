package net.ctd.ctdmod.client.forge.weapon;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.ForgeFxPayload;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.SpiritAnvilBlock;
import net.ctd.ctdmod.forge.SpiritAnvilEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What the world sees while a weapon is forged: a circle of light opens under the anvil, the metals melt into one drop,
 * the piece glows under the hammer, then stands up among the five elements, is quenched, and is born. Everything is drawn
 * from the state of the anvil; it lives as long as someone forges there.
 */
public final class ForgeScene implements WorldEffect {
    private static final Map<BlockPos, ForgeScene> RUNNING = new HashMap<>();
    /** Top of the anvil, and the ground, seen from it. */
    public static final float TOP = 13 / 16f;
    private static final float GROUND = 0.03f - TOP;
    private static final float SEAL = 2.3f;
    private static final int EMBER = 0xFF7A1E;
    private static final int FADE = 12;
    private static final int OPENING = 14;
    private static final int GROWTH = 26;
    private static final float DROP_HEIGHT = 0.62f;
    private static final int EMBERS = 12;

    private final SpiritAnvilEntity anvil;
    private final Vec3 origin;
    private final float yaw;
    private Stage stage;
    private int weapon;
    private int age;
    /** Since the current stage began. */
    private int since;
    private int leaving;
    /** Good gestures in the current stage. */
    private int done;
    private int struck = -100;
    private int color = EMBER;

    private ForgeScene(SpiritAnvilEntity anvil) {
        this.anvil = anvil;
        this.origin = Vec3.atBottomCenterOf(anvil.getBlockPos()).add(0, TOP, 0);
        this.yaw = anvil.getBlockState().getValue(SpiritAnvilBlock.FACING).toYRot();
        this.stage = anvil.stage();
        this.weapon = anvil.weapon();
    }

    /** Called while an anvil where someone forges is seen. */
    public static void watch(SpiritAnvilEntity anvil) {
        if (!RUNNING.containsKey(anvil.getBlockPos())) {
            ForgeScene scene = new ForgeScene(anvil);
            RUNNING.put(anvil.getBlockPos(), scene);
            WorldEffects.add(scene);
        }
    }

    /** A gesture of the smith. */
    public static void onFx(ForgeFxPayload payload) {
        ForgeScene scene = RUNNING.get(payload.pos());
        if (scene != null) {
            scene.color = payload.color();
            scene.struck = scene.age;
            scene.done += payload.event().ordinal() < 2 ? 1 : 0;
        }
    }

    /** Where the work floats in the scene closest to a place, null without any. */
    @Nullable
    public static Vec3 nearest(Vec3 to) {
        return RUNNING.values().stream().min(Comparator.comparingDouble(scene -> scene.origin.distanceToSqr(to)))
                .map(scene -> scene.origin.add(0, scene.stage == Stage.SHAPING || scene.stage == Stage.CHOICE ? 0.15 : 0.75, 0)).orElse(null);
    }

    /** How many metals are melted already. */
    public static int melted(SpiritAnvilEntity anvil) {
        ForgeScene scene = RUNNING.get(anvil.getBlockPos());
        return scene == null || scene.stage != Stage.MELTING ? 0 : scene.done;
    }

    @Override
    public void tick() {
        age++;
        since++;
        if (anvil.isRemoved() || anvil.stage() == null) {
            leaving++;
        } else if (anvil.stage() != stage) {
            stage = anvil.stage();
            weapon = anvil.weapon();
            since = 0;
            done = 0;
        }
        if (isOver()) {
            RUNNING.remove(anvil.getBlockPos(), this);
        }
    }

    @Override
    public boolean isOver() {
        return leaving >= FADE || anvil.getLevel() == null;
    }

    @Override
    public Vec3 center() {
        return origin;
    }

    @Override
    public double reach() {
        return ForgeFxPayload.RADIUS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float t = since + partialTick;
        float shown = Math.min(1, time / OPENING) * Math.max(0, 1 - (leaving + (leaving > 0 ? partialTick : 0)) / FADE);
        float pulse = Math.max(0, 1 - (time - struck) / 12);
        Matrix4f frame = new Matrix4f().translate(fx.local(origin)).rotateY(-yaw * Mth.DEG_TO_RAD);
        LightBrush b = new LightBrush(frame);
        seal(b, time, shown, pulse);
        switch (stage) {
            case MELTING -> melt(b, fx, t, shown, pulse);
            case VEINS -> elements(b, time, t, shown, pulse);
            case QUENCHING -> quench(b, fx, time, shown);
            case OVER -> birth(b, fx, t, shown);
            default -> { }
        }
        weapon(frame, time, t, shown, pulse);
        b.paint();
    }

    /** Opens under the anvil, brighter at each blow, with embers rising from its rim. */
    private void seal(LightBrush b, float time, float shown, float pulse) {
        float open = 1 - (1 - shown) * (1 - shown);
        b.ground(Light.SEAL, 0, GROUND, 0, SEAL * (0.5f + 0.5f * open), color, shown * (0.55f + 0.45f * pulse), 0);
        for (int i = 0; i < EMBERS; i++) {
            float way = Mth.frac(time / 60 + i * 0.382f);
            float angle = i * 2.4f + way * 0.8f;
            Vector3f at = LightBrush.v(Mth.cos(angle) * SEAL * 0.95f, GROUND + 1.9f * way, Mth.sin(angle) * SEAL * 0.95f);
            b.facing(Light.SPARK, at, 0.10f, 0, color, shown * Mth.sin(way * Mth.PI), i);
        }
    }

    /** The drop grows with each metal, fire licking around it. */
    private void melt(LightBrush b, FxBrush fx, float t, float shown, float pulse) {
        Vector3f drop = LightBrush.v(0, DROP_HEIGHT + 0.04f * Mth.sin(t * 0.11f), 0);
        float size = (0.34f + 0.09f * Math.min(5, done) + 0.08f * pulse) * Math.min(1, t / 16);
        for (int i = 0; i < 5; i++) {
            float angle = i * Mth.TWO_PI / 5 + t * 0.02f;
            b.facingUp(Light.FLAME, LightBrush.v(0.22f * Mth.cos(angle), 0.30f, 0.22f * Mth.sin(angle)), 0.26f, 0.34f + 0.05f * Mth.sin(t * 0.3f + i), EMBER, 0.75f * shown);
        }
        fx.facing(Effect.SWIRL, origin.add(0, DROP_HEIGHT, 0), 1.9f, EMBER, 0.45f * shown, 3);
        b.facing(Light.MOLTEN, drop, size, 0, EMBER, shown, 1);
    }

    /** The five elements turn around the weapon; a thread of light joins those already awake. */
    private void elements(LightBrush b, float time, float t, float shown, float pulse) {
        ForgeElement[] all = ForgeElement.values();
        Vector3f[] places = new Vector3f[all.length];
        float far = 0.95f * Math.min(1, t / 14);
        for (int i = 0; i < all.length; i++) {
            float angle = time * 0.05f + i * Mth.TWO_PI / all.length;
            places[i] = LightBrush.v(far * Mth.cos(angle), 0.85f + 0.25f * Mth.sin(angle * 2 + time * 0.03f), far * Mth.sin(angle));
        }
        for (int i = 0; i < all.length; i++) {
            boolean awake = i < done;
            b.facing(Light.STAR, places[i], awake ? 0.42f : 0.24f, time * 0.03f, all[i].color(), shown * (awake ? 1 : 0.55f), i);
            if (awake) {
                b.line(Light.CUT, places[i], LightBrush.v(0, 0.85f, 0), 0.10f, all[i].color(), 0.8f * shown, i);
                b.line(Light.CUT, places[i], places[(i + 1) % all.length], 0.08f, all[i].color(), 0.6f * shown, i);
            }
        }
        b.ground(Light.TAIJI, 0, 0.06f, 0, 0.55f, time * 0.06f, color, 0.8f * shown, 0);
        b.facingUp(Light.PILLAR, LightBrush.v(0, 1.0f, 0), 0.55f, 1.0f, color, (0.35f + 0.5f * pulse) * shown);
    }

    /** Water gathers in a ring, steam runs over the ground. */
    private void quench(LightBrush b, FxBrush fx, float time, float shown) {
        int water = ForgeElement.WATER.color();
        for (int i = 0; i < 2; i++) {
            float turn = time * (0.09f + 0.03f * i);
            Vector3f[] ring = new Vector3f[25];
            for (int k = 0; k < ring.length; k++) {
                float angle = turn + k * 5.2f / (ring.length - 1);
                ring[k] = LightBrush.v(0.62f * Mth.cos(angle), 0.35f + 0.45f * i + 0.10f * Mth.sin(2 * angle + time * 0.1f), 0.62f * Mth.sin(angle));
            }
            b.ribbon(Light.SCALES, ring, along -> 0.09f * Mth.sin(along * Mth.PI), water, along -> 0.8f * shown, false, i);
        }
        for (int i = 0; i < 4; i++) {
            float way = Mth.frac(time / 46 + i * 0.25f);
            fx.facing(Effect.MIST, origin.add(0.5 * Math.cos(i * 2.4), 0.15 + 1.1 * way, 0.5 * Math.sin(i * 2.4)), 0.5f + 0.5f * way, 0xDCEAF2,
                    0.6f * shown * Mth.sin(way * Mth.PI), i);
        }
    }

    /** The finished weapon rises in the light of its rank. */
    private void birth(LightBrush b, FxBrush fx, float t, float shown) {
        float burst = Math.max(0, 1 - t / 16);
        Vector3f middle = LightBrush.v(0, 1.15f, 0);
        b.facingUp(Light.PILLAR, LightBrush.v(0, 2.4f, 0), 0.9f, 2.5f, color, shown * Math.min(1, t / 6));
        b.facing(Light.STAR, middle, 0.8f + 1.4f * burst, 0, color, shown * (0.35f + 0.65f * burst), 2);
        for (int i = 0; i < 2 + weapon % 6; i++) {
            float wave = Mth.clamp((t - 5 * i) / 20, 0, 1);
            b.ground(Light.SHOCK, 0, GROUND + 0.02f * i, 0, 0.4f + (3 + 0.6f * (weapon % 6)) * wave, color, shown * (1 - wave) * (wave > 0 ? 1 : 0), i);
        }
        fx.facing(Effect.RAYS, origin.add(0, 1.15, 0), 3.2f, color, 0.6f * shown, 2);
    }

    private void weapon(Matrix4f frame, float time, float t, float shown, float pulse) {
        float light = WeaponClient.light(origin.add(0, 0.5, 0));
        Matrix4f pose = new Matrix4f(frame);
        switch (stage) {
            case SHAPING, CHOICE -> {                          // lying on the anvil, still glowing
                pose.translate(0, 0.05f, 0).rotateY(Mth.HALF_PI).rotateX(-Mth.HALF_PI).scale(1.35f);
                WeaponMeshes.drawForged(weapon, pose, light, 0.62f + 0.38f * pulse, stage == Stage.SHAPING ? Math.min(1, t / GROWTH) : 1);
            }
            case VEINS -> {
                float up = Mth.clamp(t / 20, 0, 1);
                pose.translate(0, 0.1f + 0.85f * up * (2 - up) + 0.03f * Mth.sin(time * 0.1f), 0).rotateY(time * 0.05f).scale(1.45f);
                WeaponMeshes.drawForged(weapon, pose, light, 0.42f + 0.4f * pulse, 1);
            }
            case QUENCHING -> {
                pose.translate(0, 0.90f - 0.12f * Mth.sin(time * 0.13f), 0).rotateY(time * 0.03f).rotateX(Mth.PI).scale(1.45f);
                WeaponMeshes.drawForged(weapon, pose, light, Math.max(0.08f, 0.75f - t / 260), 1);
            }
            case OVER -> {
                float up = Mth.clamp(t / 16, 0, 1);
                pose.translate(0, 0.75f + 0.4f * up * (2 - up), 0).rotateY(time * 0.12f).scale(1.55f * Math.max(0.01f, shown));
                WeaponMeshes.drawForged(weapon, pose, 1, Math.max(0, 0.5f - t / 30), 1);
            }
            default -> { }
        }
    }
}
