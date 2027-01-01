package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Someone who goes too fast to be seen: their body is not drawn, and sparks burst where it goes and comes back. */
final class RushVeil extends BoonLight {
    private static final int MANY = 24;
    /** Ticks it takes for a body to be seen where it is again, and not on its way there. */
    private static final int LATE = 3;

    private final Petals sparks = new Petals(new ArtColor(PikeShock.CRIMSON, PikeShock.PALE), LightBrush.Light.SPARK);
    private boolean back;
    /** Ticks since they are back. */
    private int since;

    RushVeil(LivingEntity body) {
        super(body);
        scatter();
    }

    private void scatter() {
        for (int i = 0; i < MANY; i++) {
            sparks.fling(body.position().add((sparks.draw() - 0.5) * 0.7, sparks.draw() * body.getBbHeight(), (sparks.draw() - 0.5) * 0.7), Vec3.ZERO, 0.22);
        }
        WorldEffects.sound(body.position(), SoundEvents.WIND_CHARGE_THROW, 1.2f, 0.8f);
    }

    @Override
    boolean hides() {
        return isOn(body) || since < LATE;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isOn(body)) {
            since++;
        }
        if (!back && since >= LATE) {
            back = true;
            scatter();
        }
        sparks.tick();
    }

    @Override
    public boolean isOver() {
        return super.isOver() && sparks.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        sparks.draw(fx, light, partialTick);
        light.paint();
    }
}
