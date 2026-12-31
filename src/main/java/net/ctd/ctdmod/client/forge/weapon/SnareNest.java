package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.network.SnarePayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Five daggers planted in a ring and the threads between them, that wait for a foot; then all of it closes on whoever came. */
public final class SnareNest implements WorldEffect {
    private static final int BLADES = 5;
    /** Ticks to come out of the smoke, and to be gone once it closed. */
    private static final float OPENS = 5;
    private static final float CLOSES = 10;
    /** Over the ground, where the threads are tied, in blocks. */
    private static final float TIED = 0.38f;
    private static final float LEANS = 0.45f;
    private static final float SIZE = 0.95f;
    /** How high the blades leap when it closes, in blocks. */
    private static final float LEAPS = 1.3f;
    private static final int MOTES = 26;
    private static final float SHAKE = 0.12f;
    /** The one each has left, by who left it. */
    private static final Map<Integer, SnareNest> LEFT = new HashMap<>();

    private final int code;
    private final Vec3 at;
    private final float radius;
    private final Petals motes = new Petals(HiddenBlade.COLOR, LightBrush.Light.STAR);
    private int left;
    private int age;
    private int sprung = -1;

    private SnareNest(SnarePayload told, int code) {
        this.code = code;
        at = told.at();
        radius = told.radius();
        left = told.left();
    }

    public static void tell(Level level, SnarePayload told) {
        if (!told.sprung()) {
            SnareNest nest = new SnareNest(told, level.getEntity(told.author()) instanceof LivingEntity body ? HiddenBlade.code(body) : -1);
            LEFT.put(told.author(), nest);
            WorldEffects.add(nest);
            WorldEffects.sound(told.at(), SoundEvents.TRIPWIRE_ATTACH, 1, 1.2f);
        } else if (LEFT.remove(told.author()) instanceof SnareNest nest) {
            nest.close();
        }
    }

    private void close() {
        sprung = age;
        motes.burst(at.add(0, 0.6, 0), MOTES, 0.35);
        WorldEffects.sound(at, SoundEvents.TRIPWIRE_CLICK_ON, 1.5f, 0.8f);
        WorldEffects.sound(at, SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, 1.5f);
    }

    @Override
    public void tick() {
        age++;
        left--;
        motes.tick();
    }

    @Override
    public boolean isOver() {
        return sprung >= 0 ? age - sprung > CLOSES && motes.isEmpty() : left < 0;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float shut = sprung < 0 ? 0 : Mth.clamp((time - sprung) / CLOSES, 0, 1);
        float shown = Math.min(1, time / OPENS) * (sprung < 0 ? Mth.clamp((left - partialTick) / OPENS, 0, 1) : 1 - shut);
        float far = radius * (1 - 0.8f * Mth.sqrt(shut));
        double up = LEAPS * Mth.sin(Mth.PI * Math.min(1, 1.2f * shut));
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f middle = fx.local(at);
        light.ground(LightBrush.Light.GROUND, middle.x, middle.y + 0.04f, middle.z, radius * 1.15f, HiddenBlade.COLOR.deep(), 0.55f * shown, 3);
        Vector3f[] tops = new Vector3f[BLADES];
        for (int i = 0; i < BLADES; i++) {
            float angle = Mth.TWO_PI * i / BLADES;
            Vector3f out = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
            Vec3 foot = at.add(out.x * far, up, out.z * far);
            // planted: the point is down, the handle leans outwards; it turns over as it leaps
            Vector3f way = new Vector3f(-LEANS * out.x, -1, -LEANS * out.z).normalize().rotateAxis(Mth.PI * shut, out.z, 0, -out.x);
            HiddenBlade.draw(fx, code, foot.add(-way.x * TIED, TIED - 0.12, -way.z * TIED), way, angle, SIZE * Math.min(1, 1.2f * shown));
            tops[i] = fx.local(foot).add(-way.x * TIED, TIED, -way.z * TIED);
        }
        for (int i = 0; i < BLADES; i++) {
            HiddenBlade.thread(light, tops[i], tops[(i + 2) % BLADES], shown, i);
            HiddenBlade.thread(light, tops[i], tops[(i + 1) % BLADES], shown, i + BLADES);
        }
        if (sprung >= 0) {
            light.ground(LightBrush.Light.SHOCK, middle.x, middle.y + 0.06f, middle.z, radius * (0.8f + shut), HiddenBlade.COLOR.bright(), 1 - shut, 4);
            for (int i = 0; i < 4; i++) {
                Vector3f puff = new Vector3f(middle).add(0.6f * Mth.cos(i * 2.4f), 0.5f + 0.7f * shut, 0.6f * Mth.sin(i * 2.4f));
                light.facing(LightBrush.Light.SMOKE, puff, 1 + 1.2f * shut, i, HiddenBlade.COLOR.deep(), 0.8f * (1 - shut), i);
            }
        }
        motes.draw(fx, light, partialTick);
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return sprung < 0 ? 0 : SHAKE * Math.max(0, 1 - (age - sprung + partialTick) / 6);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }
}
