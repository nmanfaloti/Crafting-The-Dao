package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.effect.SleeveHolds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A sleeve that opens, stays open, then shuts at once. It swallows, or it gives back. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class SleeveOpening {
    private static final String SWALLOWS = "universe_sleeve";
    private static final String GIVES_BACK = "universe_sleeve_open";
    private static final int PALE = 0xE6F0FF;
    private static final float ROOT = 0.205f;
    private static final float OVER_GROUND = 0.06f;

    /**
     * When, in seconds, and how wide, for each of the two gestures.
     *
     * @param born   when it leaves the wrist
     * @param opens  when it begins to open wide
     * @param opened when it is
     * @param shuts  when it begins to shut
     * @param shut   when it is
     * @param gone   when nothing is left of it
     * @param tall   how long it is, in blocks
     * @param rises  how much it goes up, for each block ahead
     */
    private record Times(float born, float opens, float opened, float shuts, float shut, float gone, float tall, float wide, float high, float rises) {
    }

    private static final Times TAKES = new Times(0.04f, 0.12f, 0.25f, 0.60f, 0.68f, 0.86f, 0.86f, 0.34f, 0.62f, 0.02f);
    private static final Times GIVES = new Times(0.02f, 0.08f, 0.19f, 0.36f, 0.43f, 0.55f, 0.74f, 0.33f, 0.55f, 0.24f);

    private static final Map<Integer, SleeveOpening> OPEN = new HashMap<>();

    private final Times times;
    private int age;

    private SleeveOpening(Times times) {
        this.times = times;
    }

    /** Someone else begins the gesture. */
    static void begins(Player caster, boolean givesBack) {
        if (caster != Minecraft.getInstance().player) {
            OPEN.put(caster.getId(), new SleeveOpening(givesBack ? GIVES : TAKES));
        }
    }

    @Nullable
    static SleeveOpening of(Player caster) {
        return OPEN.isEmpty() ? null : OPEN.get(caster.getId());
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            OPEN.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        OPEN.values().removeIf(sleeve -> ++sleeve.age / 20f > sleeve.times.gone);
        // the player of this game does not wait for the server
        SkillCaster caster = SkillCaster.of(minecraft.player);
        String cast = caster.isCasting() ? caster.cue().movement() : "";
        Times own = cast.equals(SWALLOWS) ? TAKES : cast.equals(GIVES_BACK) ? GIVES : null;
        SleeveOpening now = OPEN.get(minecraft.player.getId());
        if (own != null && !own.equals(casting)) {
            OPEN.put(minecraft.player.getId(), new SleeveOpening(own));
        } else if (own == null && now != null && now.age / 20f < now.times.shuts) {
            OPEN.remove(minecraft.player.getId());
        }
        casting = own;
        SleeveInside.tick(SleeveHolds.isIn(minecraft.player));
    }

    /** What the player of this game was casting. */
    @Nullable
    private static Times casting;

    // ------------------------------------------------------------------ how it is now

    private float time(float partialTick) {
        return (age + partialTick) / 20;
    }

    /** Whether there is more of it than a cuff. */
    boolean isSeen(float partialTick) {
        return time(partialTick) > times.born && time(partialTick) < times.gone;
    }

    /** See {@link SleeveShape} for the directions. */
    private SleeveShape shape(Vector3f[] way, float wide, float high, float root, float partialTick) {
        float now = time(partialTick);
        float born = Veil.smooth(times.born, times.opens, now);
        float open = Mth.clamp((now - times.opens) / (times.opened - times.opens), 0, 1);
        open = 1 - (1 - open) * (1 - open);
        float shut = Mth.clamp((now - times.shuts) / (times.shut - times.shuts), 0, 1);
        shut *= shut;
        float left = 1 - Veil.smooth(times.shut, times.gone, now);
        float breath = 1 + 0.03f * Mth.sin(now * 17);
        float across = Mth.lerp(shut, Mth.lerp(open, root, wide * breath), 0.018f);
        float up = Mth.lerp(shut, Mth.lerp(open, root * 1.2f, high / breath), high * 0.75f) * (0.35f + 0.65f * left);
        float narrow = root * (0.8f + 0.2f * born);
        return new SleeveShape(way, across, Math.max(up, narrow), narrow, Mth.lerp(shut, Mth.lerp(open, 0.10f, 0.32f), 0.05f));
    }

    /** How long it is, 0 to 1. */
    private float length(float partialTick) {
        float now = time(partialTick);
        float open = Mth.clamp((now - times.opens) / (times.opened - times.opens), 0, 1);
        return (0.12f + 0.88f * (1 - (1 - open) * (1 - open))) * (1 - Veil.smooth(times.shut, times.gone, now));
    }

    SleeveShape onArm(Vector3f elbow, Vector3f fist, float partialTick) {
        float far = times.tall * length(partialTick);
        Vector3f way = new Vector3f(0.10f, 1, times.rises).normalize();
        Vector3f middle = new Vector3f(fist).fma(0.5f * far, way);
        Vector3f end = new Vector3f(fist).fma(Math.max(0.05f, far), way);
        SleeveShape shape = shape(new Vector3f[] {elbow, fist, middle, end}, times.wide, times.high, ROOT, partialTick);
        // the low lip hangs twice its height under the arm: it stops over the ground
        float most = Math.max(shape.root(), (end.z + shape.root() - OVER_GROUND) / 2);
        return shape.high() <= most ? shape : new SleeveShape(shape.way(), shape.wide(), most, shape.root(), shape.deep());
    }

    void draw(SleeveShape shape, Matrix4f frame, MultiBufferSource buffers, int light, float zoom, float partialTick) {
        float hem = Mth.lerp(length(partialTick), 0.34f, 0.17f);
        new SleevePaint(frame, buffers, light).sleeve(shape, hem, zoom);
    }

    /** The cloth that has just passed when it shuts: fainter the older it is. */
    void drawVeil(SleeveShape shape, Matrix4f frame, MultiBufferSource buffers, float partialTick) {
        float now = time(partialTick);
        float shown = Veil.smooth(times.shuts + 0.03f, times.shut, now) * (1 - Veil.smooth(times.shut + 0.02f, times.gone - 0.02f, now));
        if (shown <= 0) {
            return;
        }
        int rows = 12;
        int bends = 16;
        SleeveShape.Frame end = shape.frame(1);
        Vector3f[] before = null;
        Veil veil = new Veil(new PoseStack(), buffers);
        for (int k = 0; k <= rows; k++) {
            float up = Mth.lerp((float) k / rows, -1.45f, 1.35f);
            Vector3f lip = shape.at(end, up, 1, 0.01f);
            // it came from their left, around
            Vector3f from = new Vector3f(lip).add(-0.72f, 0.62f, 0.25f - 0.2f * k / rows);
            Vector3f around = new Vector3f(lip).add(-0.05f, 0.85f, 0.02f);
            Vector3f[] row = new Vector3f[bends + 1];
            int[] thin = new int[bends + 1];
            for (int i = 0; i <= bends; i++) {
                float q = (float) i / bends;
                row[i] = frame.transformPosition(new Vector3f(from).mul((1 - q) * (1 - q)).fma(2 * q * (1 - q), around).fma(q * q, lip));
                thin[i] = Veil.paint(PALE, 0.85f * shown * Math.min(1, 3 * q));
                if (before != null && i > 0) {
                    int old = Veil.paint(PALE, 0.36f * shown * (float) Math.pow((i - 1f) / bends, 1.6));
                    int young = Veil.paint(PALE, 0.36f * shown * (float) Math.pow(q, 1.6));
                    veil.quad(before[i - 1], old, before[i], young, row[i], young, row[i - 1], old);
                }
            }
            if (k == 0 || k == rows) {
                veil.line(row, k == 0 ? 0.010f : 0.006f, thin);
            }
            before = row;
        }
    }

    /** Before the eyes of its caster: it comes from the right, so that whom it takes stays in view. */
    SleeveShape beforeEyes(float partialTick) {
        float far = length(partialTick);
        Vector3f[] whole = {new Vector3f(1.16f, 0.40f, -0.80f), new Vector3f(1.26f, 1.05f, -0.62f), new Vector3f(1.08f, 1.40f, -0.50f), new Vector3f(0.72f, 1.36f, -0.44f)};
        Vector3f off = new Vector3f(0.55f, -0.10f, -0.35f).mul(1 - far);
        for (Vector3f p : whole) {
            p.add(off);
        }
        return shape(whole, 0.66f * times.wide, 0.56f * times.high, 0.165f, partialTick);
    }
}
