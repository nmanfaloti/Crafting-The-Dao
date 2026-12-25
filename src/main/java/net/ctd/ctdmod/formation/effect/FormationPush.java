package net.ctd.ctdmod.formation.effect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Moves the entities that formations push or draw. Walls stop them as usual. */
public final class FormationPush {
    /** Speed that makes an entity standing on the ground go one block further, in blocks per tick. */
    private static final double PUSH_PER_BLOCK = 0.2;
    /** The same for one that slides on the ground. */
    private static final double SLIDE_PER_BLOCK = 0.45;

    private FormationPush() {
    }

    /** Throws an entity away from a place. */
    public static void away(LivingEntity target, Vec3 from, float blocks) {
        Vec3 inward = from.subtract(target.position());
        target.knockback(blocks * PUSH_PER_BLOCK, inward.x, inward.z);
        target.hurtMarked = true; // Sends its new speed, also to the player who is pushed
    }

    /** Makes an entity slide to a place, without going past it. */
    public static void towards(LivingEntity target, Vec3 to, float blocks) {
        Vec3 way = to.subtract(target.position()).multiply(1, 0, 1);
        double length = Math.min(blocks, way.length())
                * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (length > 0) {
            target.addDeltaMovement(way.normalize().scale(length * SLIDE_PER_BLOCK));
            target.hurtMarked = true;
        }
    }
}
