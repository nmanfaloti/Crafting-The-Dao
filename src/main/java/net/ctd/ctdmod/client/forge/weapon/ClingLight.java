package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The two halves turn slowly before the blade that waits; once another one sticks to it, two threads of ink take it round the body. */
final class ClingLight extends BoonLight {
    private static final float AHEAD = 1.25f;
    private static final float HIGH = 1.15f;
    private static final float SIZE = 0.85f;
    /** Seen from inside, it must not hide the enemy. */
    private static final float OWN = 0.35f;
    private static final double INSIDE = 1.5;
    private static final float WAITS = 0.09f;
    /** The threads: ticks they take to go round, how far they are, how much of a turn is seen, and their points. */
    private static final float ROUND = 14;
    private static final float FAR = 2.1f;
    private static final float SEEN = 4.4f;
    private static final int POINTS = 26;

    private float takenAt = -1;
    private float from;

    ClingLight(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 0.6f, 1.6f);
    }

    @Override
    protected void grows() {
        takenAt = age;
        from = (body.getYRot() + 90) * Mth.DEG_TO_RAD;
        WorldEffects.sound(body.position(), SoundEvents.TRIDENT_RETURN, 1.4f, 0.6f);
        WorldEffects.sound(body.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.8f, 0.8f);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        Vec3 feet = at(partialTick);
        InkBrush ink = new InkBrush(fx);
        if (takenAt < 0) {
            float yaw = body.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
            Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vec3 right = ahead.cross(new Vec3(0, 1, 0));
            float turn = WAITS * time;
            float shown = shown(partialTick) * (fx.camera().distanceTo(feet.add(0, body.getEyeHeight(), 0)) < INSIDE ? OWN : 1);
            Vec3 u = right.scale(Mth.cos(turn)).add(0, Mth.sin(turn), 0).scale(SIZE);
            Vec3 v = right.scale(-Mth.sin(turn)).add(0, Mth.cos(turn), 0).scale(SIZE);
            ink.halves(feet.add(ahead.scale(AHEAD)).add(0, HIGH, 0), u, v, shown);
        } else {
            float gone = time - takenAt;
            thread(ink, feet, gone, InkBrush.BLACK, 0, 0.42f);
            thread(ink, feet, gone, InkBrush.WHITE, 0.5f, 0.20f);
        }
        ink.paint();
    }

    private void thread(InkBrush ink, Vec3 feet, float gone, float tone, float late, float half) {
        float head = Mth.TWO_PI * Math.min(1.15f, (gone - 2 * late) / ROUND);
        float left = 1 - Mth.clamp((gone - ROUND) / 6, 0, 1);
        if (head <= 0.05f) {
            return;
        }
        Vec3[] points = new Vec3[POINTS];
        for (int i = 0; i < POINTS; i++) {
            float along = Math.max(0, head - SEEN * (1 - (float) i / (POINTS - 1)));
            float angle = from - along;
            points[i] = feet.add(Mth.cos(angle) * FAR, 0.95 + 0.35 * Mth.sin(2 * angle + late * 9) + 0.25 * late, Mth.sin(angle) * FAR);
        }
        ink.stroke(points, k -> half * (0.25f + 0.75f * k), tone, 1 - left, left, tone > 0 ? 9 : 4);
    }
}
