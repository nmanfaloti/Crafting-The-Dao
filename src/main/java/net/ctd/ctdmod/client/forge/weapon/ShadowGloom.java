package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** The day goes down around someone whose blows leave shadows, a little more with each of them. */
final class ShadowGloom extends BoonLight {
    private static final float FIRST = 0.35f;
    private static final float EACH = 0.06f;

    ShadowGloom(LivingEntity body) {
        super(body);
        WorldEffects.sound(body.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.9f, 0.6f);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
    }

    @Override
    public float gloom(float partialTick) {
        return shown(partialTick) * (FIRST + EACH * charge);
    }
}
