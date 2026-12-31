package net.ctd.ctdmod.skill.art.score;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A whole circle of ground, but for a smaller one. @param hole the radius of the one where nothing happens */
public record Spared(Vec3 centre, double radius, Vec3 spared, double hole, double high) implements Zone {
    @Override
    public boolean touches(AABB body) {
        Vec3 at = body.getCenter();
        return Zone.isLevel(body, centre.y, high) && Mth.length(at.x - centre.x, at.z - centre.z) <= radius && Mth.length(at.x - spared.x, at.z - spared.z) > hole;
    }

    @Override
    public AABB bounds() {
        return Zone.box(centre, radius + 2, high);
    }
}
