package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.ctd.ctdmod.combat.boon.Circle;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A circle drawn on the ground in one stroke, the two halves turning in it. Each blow it takes makes it turn faster and thicker; then all of it leaves as a wave. */
final class CircleLight extends BoonLight {
    private static final float SIZE = 3;
    /** The tail of its drops, in blocks. */
    private static final double DRAWN_OUT = 0.45;
    private static final float DRAWN = 7;
    private static final float TURNS = 0.05f;
    private static final float FASTER = 0.03f;
    private static final float THICK = 0.16f;
    private static final float THICKER = 0.05f;
    private static final float STRUCK = 9;
    private static final int DROPS = 3;

    private float struckAt = -100;
    private float turn;
    private float turnBefore;

    CircleLight(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.4f, 0.6f);
        WorldEffects.sound(body.position(), SoundEvents.AMBIENT_UNDERWATER_ENTER, 1.2f, 0.8f);
    }

    @Override
    protected void grows() {
        struckAt = age;
        WorldEffects.sound(body.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, 0.7f + 0.05f * charge);
        WorldEffects.sound(body.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 0.5f + 0.06f * charge);
    }

    @Override
    protected void ends() {
        WorldEffects.add(new SurgeShock(body.position(), Circle.size(charge), charge));
    }

    @Override
    public void tick() {
        super.tick();
        turnBefore = turn;
        turn += TURNS + FASTER * charge;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float shown = shown(partialTick);
        Vec3 feet = at(partialTick);
        float turned = -Mth.lerp(partialTick, turnBefore, turn);
        InkBrush ink = new InkBrush(fx);
        ink.circle(feet, SIZE, turned * 0.4f, Math.min(1, time / DRAWN), THICK + THICKER * charge, InkBrush.BLACK, shown, 5);
        ink.halves(feet, SIZE * 0.55f * Math.min(1, time / DRAWN), turned, 0, 0, shown);
        // what it holds turns around them
        for (int i = 0; i < Math.min(12, DROPS + charge * 2); i++) {
            float angle = turned * 1.6f + i * 2.4f;
            float high = 0.5f + 1.5f * Mth.frac(i * 0.618f) + 0.15f * Mth.sin(time * 0.2f + i);
            ink.drop(feet.add(Mth.cos(angle) * SIZE * 0.72f, high, Mth.sin(angle) * SIZE * 0.72f), new Vec3(Mth.sin(angle), 0.1, -Mth.cos(angle)).scale(DRAWN_OUT), 0.06f + 0.05f * Mth.frac(i * 0.37f), i % 2, shown, i);
        }
        float since = time - struckAt;
        if (since < STRUCK) {
            ink.ripples(feet.add(0, 0.02, 0), SIZE * 1.6f, since / STRUCK, 1);
            ink.splash(feet.add(0, 1.2, 0), 1.7f, charge % 2, since / STRUCK, 0.9f, charge * 5);
        }
        ink.paint();
    }
}
