package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** The day goes down around someone whose blows leave shadows, a little more with each of them, until they strike: it comes back at once. */
final class ShadowGloom extends BoonLight {
    private static final float FIRST = 0.35f;
    private static final float EACH = 0.06f;
    /** While they are on their way. */
    private static final float LAST = 0.95f;
    /** How much of it comes, and goes, in a tick. */
    private static final float FALLS = 0.08f;
    private static final float LIFTS = 0.25f;

    private float dark;
    private float before;

    ShadowGloom(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.9f, 0.6f);
    }

    @Override
    public void tick() {
        super.tick();
        before = dark;
        float wanted = ShadowFigure.stand(body, true) ? LAST : isOn(body) || ShadowFigure.stand(body, false) ? FIRST + EACH * charge : 0;
        dark = Mth.clamp(wanted, dark - LIFTS, dark + FALLS);
    }

    @Override
    public boolean isOver() {
        return super.isOver() && (dark <= 0 || body.isRemoved());
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
    }

    @Override
    public float gloom(float partialTick) {
        return Mth.lerp(partialTick, before, dark);
    }
}
