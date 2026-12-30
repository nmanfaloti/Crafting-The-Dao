package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.SleevePayload;
import net.ctd.ctdmod.network.SleevePayload.Moment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Thin threads between the mouth of a sleeve and someone: they draw them in, slide around them, or set them down. */
public final class SleeveScene implements WorldEffect {
    private static final int PALE = 0xE6F0FF;
    /** Ticks it takes to swallow, to slide around who resists, and to set down. */
    private static final int SWALLOWS = 7;
    private static final int SLIDES = 8;
    private static final int SETS_DOWN = 7;
    private static final int THREADS = 9;
    private static final int BENDS = 24;
    private static final int DAZED = 5;
    /** Beyond this, in blocks, nothing of it is seen. */
    private static final double REACH = 64;
    /** From the fist to the mouth: to the right, up and ahead, in blocks. */
    private static final Vec3 MOUTH = new Vec3(0.08, -0.40, 0.84);
    /** The same from the eyes of its caster, for an angle of view of 70. */
    private static final Vec3 OWN_MOUTH = new Vec3(0.70, -0.60, 1.36);

    private final LivingEntity caster;
    private final Moment moment;
    private final int other;
    private final int lasts;
    /** Where who is swallowed stood, and how tall they are. */
    private Vec3 feet;
    private float tall;
    private float wide;
    @Nullable
    private final Likeness likeness;
    private int age;

    private SleeveScene(LivingEntity caster, SleevePayload told, @Nullable LivingEntity body) {
        this.caster = caster;
        moment = told.moment();
        other = told.other();
        lasts = moment == Moment.SWALLOWED ? SWALLOWS : moment == Moment.RESISTED ? SLIDES : Math.max(SETS_DOWN, told.stun());
        if (body != null) {
            stands(body, 1);
        }
        likeness = body != null && moment == Moment.SWALLOWED ? taken(body) : null;
    }

    private static Likeness taken(LivingEntity body) {
        LikenessKeeper.take(body, body.getId(), 1);
        return LikenessKeeper.last(body.getId());
    }

    private void stands(LivingEntity body, float partialTick) {
        feet = body.getPosition(partialTick);
        tall = body.getBbHeight();
        wide = body.getBbWidth();
    }

    public static void show(SleevePayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(told.caster()) instanceof LivingEntity caster)) {
            return;
        }
        if (told.moment() == Moment.OPENS || told.moment() == Moment.OPENS_AGAIN) {
            if (caster instanceof Player player) {
                SleeveOpening.begins(player, told.moment() == Moment.OPENS_AGAIN);
            }
            WorldEffects.sound(caster.getEyePosition(), SoundEvents.PHANTOM_FLAP, 0.7f, 0.7f);
            return;
        }
        LivingEntity body = minecraft.level.getEntity(told.other()) instanceof LivingEntity living ? living : null;
        if (body != null && body == minecraft.player && moment(told, Moment.SWALLOWED)) {
            // they see it from inside
            return;
        }
        if (body != null || told.moment() == Moment.RELEASED) {
            WorldEffects.add(new SleeveScene(caster, told, body));
        }
    }

    private static boolean moment(SleevePayload told, Moment moment) {
        return told.moment() == moment;
    }

    @Override
    public void tick() {
        age++;
        if (moment == Moment.SWALLOWED && age == SWALLOWS + 1) {
            WorldEffects.sound(caster.getEyePosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.3f, 1.5f);
        }
    }

    @Override
    public boolean isOver() {
        return age > lasts + 1 || caster.isRemoved() || caster.level() != Minecraft.getInstance().level;
    }

    /** Where the mouth of the sleeve is. */
    private Vec3 mouth(float partialTick) {
        boolean own = CombatAnimator.isOnlyHands(caster);
        if (own) {
            Vec3 look = caster.getViewVector(partialTick);
            Vec3 right = Vec3.directionFromRotation(0, caster.getViewYRot(partialTick) + 90);
            double zoom = Math.tan(Minecraft.getInstance().options.fov().get() / 2.0 * Mth.DEG_TO_RAD) / Math.tan(35 * Mth.DEG_TO_RAD);
            return caster.getEyePosition(partialTick).add(right.scale(OWN_MOUTH.x * zoom)).add(right.cross(look).scale(OWN_MOUTH.y * zoom)).add(look.scale(OWN_MOUTH.z));
        }
        float yaw = Mth.rotLerp(partialTick, caster.yBodyRotO, caster.yBodyRot);
        return Hands.at(caster, Hands.RIGHT, partialTick).add(Vec3.directionFromRotation(0, yaw + 90).scale(MOUTH.x)).add(0, MOUTH.y, 0)
                .add(Vec3.directionFromRotation(0, yaw).scale(MOUTH.z));
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        // who was just set down may come a little after the news
        if (moment != Moment.SWALLOWED && caster.level().getEntity(other) instanceof LivingEntity body) {
            stands(body, partialTick);
        }
        if (feet == null) {
            return;
        }
        float now = age + partialTick;
        Vector3f mouth = fx.local(mouth(partialTick));
        Vector3f body = fx.local(feet.add(0, tall * 0.55, 0));
        if (moment == Moment.SWALLOWED && now < SWALLOWS) {
            float gone = now / SWALLOWS;
            if (likeness != null) {
                new SleevePull(fx.local(feet), mouth, tall, (float) Math.pow(gone, 1.5)).draw(likeness, fx.buffers(), LevelRenderer.getLightColor(caster.level(), BlockPos.containing(feet.add(0, tall * 0.5, 0))));
            }
            threads(fx, mouth, body, 0.9f * tall / 2, Math.min(1, 4 * gone) * Math.min(1, 3 * (1 - gone)), now, true);
        } else if (moment == Moment.RESISTED && now < SLIDES) {
            around(fx, mouth, body, now / SLIDES);
        } else if (moment == Moment.RELEASED) {
            if (now < SETS_DOWN) {
                threads(fx, mouth, body, 0.6f * tall / 2, 1 - now / SETS_DOWN, now, false);
            }
            if (lasts > SETS_DOWN && now < lasts) {
                dazed(fx, now);
            }
        }
    }

    /** @param in whether they run to the mouth */
    private void threads(FxBrush fx, Vector3f mouth, Vector3f body, float spread, float strength, float now, boolean in) {
        Vector3f way = new Vector3f(mouth).sub(body);
        if (way.lengthSquared() < 0.01f || strength <= 0) {
            return;
        }
        Vector3f side = new Vector3f(way).cross(0, 1, 0).normalize();
        Vector3f up = new Vector3f(side).cross(way).normalize();
        Veil veil = new Veil(fx.pose(), fx.buffers());
        for (int i = 0; i < THREADS; i++) {
            float turn = Mth.TWO_PI * (i + 0.6f * Mth.frac(i * 0.618f)) / THREADS;
            float far = spread * (0.75f + 0.35f * Mth.frac(i * 0.37f));
            Vector3f off = new Vector3f(side).mul(Mth.cos(turn) * far).fma(Mth.sin(turn) * far, up);
            float start = -0.25f + 0.45f * Mth.frac(i * 0.73f);
            Vector3f[] line = new Vector3f[BENDS + 1];
            int[] paints = new int[BENDS + 1];
            for (int k = 0; k <= BENDS; k++) {
                float along = (float) k / BENDS;
                line[k] = new Vector3f(body).fma(Mth.lerp(along, start, 1), way).fma(1 - 0.85f * (float) Math.pow(along, 1.4), off);
                float flows = 0.55f + 0.45f * Mth.sin(9 * along - (in ? 1 : -1) * 1.6f * now + 2 * i);
                paints[k] = Veil.paint(PALE, 0.9f * strength * flows * Math.min(1, 5 * along));
            }
            veil.line(line, 0.008f, paints);
        }
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
        for (int i = 0; i < THREADS; i += 2) {
            float along = Mth.frac((in ? 1 : -1) * 0.13f * now + i * 0.29f + 8);
            float turn = Mth.TWO_PI * i / THREADS;
            float far = spread * (1 - 0.85f * along);
            Vector3f at = new Vector3f(body).fma(along, way).fma(Mth.cos(turn) * far, side).fma(Mth.sin(turn) * far, up);
            ink.star(at, ink.facing(at), 4, 0.05f * strength, 0, 0, 2, PALE, 1);
        }
    }

    /** They take nothing: they part before the body, follow it, and go on behind. */
    private void around(FxBrush fx, Vector3f mouth, Vector3f body, float gone) {
        Vector3f way = new Vector3f(body).sub(mouth);
        float far = way.length();
        if (far < 0.1f) {
            return;
        }
        way.div(far);
        Vector3f side = new Vector3f(way).cross(0, 1, 0).normalize();
        Vector3f up = new Vector3f(side).cross(way);
        float shown = Math.min(1, 5 * gone) * Math.min(1, 2.5f * (1 - gone));
        Veil veil = new Veil(fx.pose(), fx.buffers());
        for (int i = 0; i < THREADS; i++) {
            float turn = Mth.TWO_PI * i / THREADS + 0.2f;
            Vector3f off = new Vector3f(side).mul(Mth.cos(turn) * (0.5f * wide + 0.12f)).fma(Mth.sin(turn) * (0.5f * tall + 0.08f), up);
            Vector3f[] line = new Vector3f[BENDS + 1];
            int[] paints = new int[BENDS + 1];
            for (int k = 0; k <= BENDS; k++) {
                float along = (float) k / BENDS * (far + 1.1f);
                float opens = 0.16f + 0.84f * Veil.smooth(far - 0.9f * wide - 0.45f, far - 0.3f * wide, along);
                line[k] = new Vector3f(mouth).fma(along, way).fma(opens * (1 - 0.25f * Veil.smooth(far + 0.3f, far + 1.1f, along)), off);
                paints[k] = Veil.paint(PALE, 0.85f * shown * Veil.smooth(-0.1f, 0.35f, 1.35f * Math.min(1, 2.5f * gone) - (float) k / BENDS) * (1 - Veil.smooth(far + 0.5f, far + 1.1f, along)));
            }
            veil.line(line, 0.008f, paints);
        }
    }

    /** Small stars turn over their head. */
    private void dazed(FxBrush fx, float now) {
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
        float shown = Math.min(1, now / 3) * Math.min(1, (lasts - now) / 4);
        for (int i = 0; i < DAZED; i++) {
            float turn = Mth.TWO_PI * i / DAZED + 0.22f * now;
            Vector3f at = fx.local(feet.add(0.36 * Mth.cos(turn), tall + 0.22 + 0.04 * Mth.sin(2 * turn), 0.36 * Mth.sin(turn)));
            ink.star(at, ink.facing(at), 4, 0.085f * shown, 0, 0, 2, 0xFFFFFF, 1);
        }
    }

    @Override
    public Vec3 center() {
        return caster.position();
    }

    @Override
    public double reach() {
        return REACH;
    }
}
