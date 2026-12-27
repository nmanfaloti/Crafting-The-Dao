package net.ctd.ctdmod.client.skill.art;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.CrescentNewsPayload;
import net.ctd.ctdmod.network.CrescentNewsPayload.News;
import net.ctd.ctdmod.network.CrescentPayload;
import net.ctd.ctdmod.skill.art.shape.GroundPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A crescent of Qi that runs along the ground and leaves petals behind it. It goes by itself; the server tells what it meets. */
public final class CrescentFlight implements WorldEffect {
    /** Half of the arc, in radians. */
    private static final float HALF = 1.25f;
    private static final int PARTS = 12;
    /** Over the ground, in blocks. */
    private static final float LOW = 0.22f;
    /** How much it is raised, in radians: its edge comes first, high enough to be seen from ahead. */
    private static final float RAISED = 0.5f;
    /** Those that follow it, each fainter: how many, how far behind, in blocks, and what is left of the light each time. */
    private static final int ECHOES = 3;
    private static final double BEHIND = 0.55;
    private static final float FAINTER = 0.45f;
    /** The light of each half fades at its very head: it is cut before, or a line would show where the two meet. */
    private static final float HEAD = 0.95f;
    /** Inner edge, as a share of the outer one. */
    private static final float INNER = 0.42f;
    /** Ticks it takes to open, and to fade once it is over. */
    private static final float OPENS = 3;
    private static final int FADES = 7;
    private static final int PETALS = 7;
    /** Of the light it leaves on the ground: how many marks, and how far from each other, in blocks. */
    private static final int MARKS = 6;
    private static final float APART = 0.55f;
    private static final float CUT = 6;
    private static final float SHAKE = 0.22f;

    private static final Map<Integer, CrescentFlight> FLYING = new HashMap<>();

    /** Where someone was reached, and when. */
    private record Cut(Vec3 at, int since) {
    }

    private final Level level;
    private final CrescentPayload told;
    private final Vec3 aside;
    private final CrescentLook look;
    private final Petals petals;
    private Vec3 at;
    private Vec3 before;
    private Cut cut;
    private double gone;
    private int age;
    private int over = -1;

    private CrescentFlight(Level level, CrescentPayload told) {
        this.level = level;
        this.told = told;
        aside = told.way().cross(new Vec3(0, 1, 0)).normalize();
        look = CrescentLook.of(told);
        petals = new Petals(told.color(), look.motes());
        at = told.from();
        before = at;
    }

    public static void leave(Level level, CrescentPayload told) {
        FLYING.values().removeIf(one -> one.level != level || one.isOver());
        CrescentFlight flight = new CrescentFlight(level, told);
        FLYING.put(told.id(), flight);
        WorldEffects.add(flight);
        WorldEffects.sound(told.from(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 0.6f);
        WorldEffects.sound(told.from(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.9f, 1.5f);
        WorldEffects.sound(told.from(), flight.look.sound(), 1.6f, 0.8f);
    }

    public static void hear(CrescentNewsPayload news) {
        CrescentFlight flight = FLYING.get(news.id());
        if (flight != null) {
            flight.learn(news);
        }
    }

    private void learn(CrescentNewsPayload news) {
        if (news.news() == News.CUT || news.news() == News.TURNED) {
            cut = new Cut(news.where(), age);
            petals.burst(news.where(), 16, 0.22);
            WorldEffects.sound(news.where(), news.news() == News.CUT ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2f, 1.1f);
        }
        if (news.news() != News.CUT && over < 0) {
            end();
        }
    }

    /** It comes apart in petals. */
    private void end() {
        over = age;
        float half = told.shape().width() / 2;
        for (int i = 0; i < PETALS * 3; i++) {
            petals.fling(at.add(aside.scale((petals.draw() * 2 - 1) * half)).add(0, LOW, 0), told.way().scale(0.12), 0.12);
        }
    }

    @Override
    public void tick() {
        age++;
        petals.tick();
        before = at;
        if (over >= 0) {
            return;
        }
        Vec3 next = GroundPath.step(level, at, told.way().scale(told.shape().speed()));
        gone += told.shape().speed();
        if (next == null || gone >= told.shape().range()) {
            end();
            return;
        }
        float half = told.shape().width() / 2;
        for (int i = 0; i < PETALS; i++) {
            Vec3 from = at.lerp(next, petals.draw()).add(aside.scale((petals.draw() * 2 - 1) * half)).add(0, LOW + 0.4 * petals.draw(), 0);
            petals.fling(from, told.way().scale(0.16), 0.06);
        }
        at = next;
    }

    @Override
    public boolean isOver() {
        return over >= 0 && age - over > FADES && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        LightBrush light = new LightBrush(new Matrix4f());
        float left = over < 0 ? 1 : Math.max(0, 1 - (time - over) / FADES);
        Vec3 place = before.lerp(at, partialTick);
        wake(fx, light, place, left);
        if (left > 0) {
            float open = Math.min(1, 0.35f + time / OPENS);
            for (int i = ECHOES - 1; i >= 0; i--) {
                if (i * BEHIND <= gone) {
                    blade(light, fx.local(place.add(0, LOW, 0).subtract(told.way().scale(i * BEHIND))), open * (1 + 0.25f * (1 - left)), left * (float) Math.pow(FAINTER, i));
                }
            }
        }
        if (cut != null && time - cut.since < CUT) {
            float strength = 1 - (time - cut.since) / CUT;
            light.facing(LightBrush.Light.STAR, fx.local(cut.at), 1.7f, 0.5f, told.color().bright(), strength, 3);
            light.facing(LightBrush.Light.SHOCK, fx.local(cut.at), 0.5f + 1.3f * (1 - strength), 0, told.color().deep(), strength, 4);
        }
        petals.draw(fx, light, partialTick);
        light.paint();
    }

    /** The glow it leaves on the ground behind it. */
    private void wake(FxBrush fx, LightBrush light, Vec3 place, float left) {
        for (int i = 1; i <= MARKS; i++) {
            double back = i * APART;
            if (back > gone) {
                return;
            }
            Vector3f on = fx.local(place.subtract(told.way().scale(back)));
            light.ground(LightBrush.Light.GROUND, on.x, on.y + 0.04f, on.z, told.shape().width() * 0.5f, look.body(), 0.45f * left * (1 - (float) i / (MARKS + 1)), i);
        }
    }

    /** Two halves, from each tip to the middle, where it is the widest and the brightest. */
    private void blade(LightBrush light, Vector3f tip, float open, float strength) {
        float radius = told.shape().width() / 2 / Mth.sin(HALF) * open;
        Vector3f ahead = told.way().toVector3f().mul(Mth.cos(RAISED)).add(0, Mth.sin(RAISED), 0);
        Vector3f centre = new Vector3f(tip).fma(-radius * Mth.cos(RAISED), told.way().toVector3f());
        for (int side = -1; side <= 1; side += 2) {
            Vector3f across = aside.toVector3f().mul(side);
            Vector3f[] inner = new Vector3f[PARTS + 1];
            Vector3f[] outer = new Vector3f[PARTS + 1];
            for (int i = 0; i <= PARTS; i++) {
                float way = (float) i / PARTS;
                float angle = HALF * (1 - way);
                Vector3f out = new Vector3f(ahead).mul(Mth.cos(angle)).fma(Mth.sin(angle), across);
                outer[i] = new Vector3f(centre).fma(radius, out);
                inner[i] = new Vector3f(centre).fma(radius * Mth.lerp(Mth.sin(way * Mth.HALF_PI), 0.96f, INNER), out);
            }
            light.trail(LightBrush.Light.VEIL, inner, outer, HEAD, look.body(), strength, 0);
            if (look.dark()) {
                light.trail(LightBrush.Light.INK, inner, outer, HEAD, look.edge(), strength, 1);
            }
            light.trail(LightBrush.Light.SLASH, inner, outer, HEAD, look.edge(), strength, 1);
            light.trail(LightBrush.Light.SLASH, inner, outer, HEAD, look.body(), strength, 4);
        }
    }

    @Override
    public float shake(float partialTick) {
        return cut == null ? 0 : SHAKE * Math.max(0, 1 - (age + partialTick - cut.since) / CUT);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 80;
    }
}
