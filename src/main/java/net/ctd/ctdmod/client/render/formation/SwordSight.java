package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How well the player of this client sees the swords of a formation.
 *
 * @param viewer middle of the player, from the centre of the formation
 * @param blocks from how far they are seen, see {@link net.ctd.ctdmod.formation.FormationSight#swordDistance}
 */
record SwordSight(Vec3 viewer, float blocks) {
    /** Hidden swords come out over this many blocks. */
    private static final float FADE = 1;

    static SwordSight from(Vec3 origin, float blocks) {
        return new SwordSight(Minecraft.getInstance().player.getBoundingBox().getCenter().subtract(origin), blocks);
    }

    /** From 0 to 1, for a sword in the air. */
    float of(Vec3 sword) {
        return shown(viewer.distanceTo(sword));
    }

    /** From 0 to 1, for a sword standing over the ground. */
    float ofStanding(Vec3 sword) {
        return shown(viewer.subtract(sword).horizontalDistance());
    }

    private float shown(double distance) {
        return (float) Mth.clamp((blocks - distance) / FADE, 0, 1);
    }
}
