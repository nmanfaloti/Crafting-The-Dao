package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.minecraft.world.entity.LivingEntity;

/** What a fist leaves behind: two thin lines along its way, soon gone. */
public final class FistTrail extends BladeTrail {
    /** From the middle of the fist to each line, in blocks. */
    private static final float ASIDE = 0.11f;
    private static final float WIDE = 0.022f;
    private static final float STRENGTH = 0.5f;

    public FistTrail(LivingEntity player, CombatAnimation movement) {
        super(player, movement);
    }

    @Override
    void draw(LightBrush light, Sampler sampler, boolean slim, int rgb, float shown) {
        for (int side : movement().fists()) {
            for (int line = -1; line <= 1; line += 2) {
                float up = line * ASIDE;
                Vector3f[] way = sampler.points((Matrix4f body, BodyPose pose) -> body.transformPosition(pose.fistAt(side, slim).add(0, up, 0)));
                light.ribbon(LightBrush.Light.SLASH, way, k -> WIDE * (0.3f + 0.7f * k), rgb, k -> STRENGTH * shown * k, true, 3 + line);
            }
        }
    }
}
