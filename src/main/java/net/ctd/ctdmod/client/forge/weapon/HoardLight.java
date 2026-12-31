package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Balls of ink that turn round them, one for each blow they keep: the more there are, the worse what comes back will be. */
final class HoardLight extends BoonLight {
    private static final float FAR = 1.9f;
    private static final float TURNS = 0.13f;
    /** The tail of what it holds, in blocks. */
    private static final double DRAWN_OUT = 0.9;
    private static final float STRUCK = 9;
    private static final int MOST = 16;

    private float struckAt = -100;

    HoardLight(LivingEntity body) {
        super(body);
    }

    @Override
    protected void grows() {
        struckAt = age;
        WorldEffects.sound(body.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, 0.6f + 0.04f * charge);
        WorldEffects.sound(body.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 0.4f + 0.05f * charge);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float shown = shown(partialTick);
        Vec3 feet = at(partialTick);
        InkBrush ink = new InkBrush(fx);
        int held = Math.min(MOST, charge);
        for (int i = 0; i < held; i++) {
            float angle = -time * TURNS + Mth.TWO_PI * i / held;
            float size = i == held - 1 ? Math.min(1, (time - struckAt) / 5) : 1;
            ink.drop(feet.add(Mth.cos(angle) * FAR, 1.3 + 0.55 * Mth.sin(time * 0.1f + i * 1.7f), Mth.sin(angle) * FAR), new Vec3(Mth.sin(angle), 0.1, -Mth.cos(angle)).scale(DRAWN_OUT * size), 0.20f * size, i % 2, shown, i);
        }
        float since = time - struckAt;
        if (since < STRUCK) {
            ink.splash(feet.add(0, 1.2, 0), 1.8f, charge % 2, since / STRUCK, 1, charge * 5);
            ink.ripples(feet, 5, since / STRUCK, 1);
        }
        ink.paint();
    }
}
