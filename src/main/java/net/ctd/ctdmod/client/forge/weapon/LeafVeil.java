package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Someone who slipped between the bamboos: their body is not drawn, and leaves fly where it goes and comes back. */
final class LeafVeil extends BoonLight {
    private static final ArtColor LEAVES = new ArtColor(0x4E7A35, 0xB9D98A);
    private static final int MANY = 34;
    /** Ticks it takes for a body to be seen where it is again, and not on its way there. */
    private static final int LATE = 3;

    private final Petals petals = new Petals(LEAVES, LightBrush.Light.SHARD);
    private boolean back;
    /** Ticks since they are back. */
    private int since;

    LeafVeil(LivingEntity body) {
        super(body);
        scatter();
    }

    private void scatter() {
        for (int i = 0; i < MANY; i++) {
            petals.fling(body.position().add((petals.draw() - 0.5) * 0.7, petals.draw() * body.getBbHeight(), (petals.draw() - 0.5) * 0.7), Vec3.ZERO, 0.22);
        }
        WorldEffects.sound(body.position(), SoundEvents.BAMBOO_BREAK, 2, 0.6f);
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
        petals.tick();
    }

    @Override
    public boolean isOver() {
        return super.isOver() && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        petals.draw(fx, light, partialTick);
        light.paint();
    }
}
