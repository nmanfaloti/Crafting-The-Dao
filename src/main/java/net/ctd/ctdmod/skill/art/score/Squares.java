package net.ctd.ctdmod.skill.art.score;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * All the squares of one ink of a board, within a circle. Someone is on the one their middle is on.
 *
 * @param many  squares from the middle to the edge
 * @param white which ink
 */
public record Squares(Vec3 centre, double radius, int many, boolean white, double high) implements Zone {
    @Override
    public boolean touches(AABB body) {
        Vec3 at = body.getCenter();
        return Zone.isLevel(body, centre.y, high) && Mth.length(at.x - centre.x, at.z - centre.z) <= radius && isWhite(centre, radius, many, at) == white;
    }

    @Override
    public AABB bounds() {
        return Zone.box(centre, radius + 2, high);
    }

    public static boolean isWhite(Vec3 centre, double radius, int many, Vec3 at) {
        double side = radius / many;
        return Math.floorMod(Mth.floor((at.x - centre.x) / side) + Mth.floor((at.z - centre.z) / side), 2) == 0;
    }
}
