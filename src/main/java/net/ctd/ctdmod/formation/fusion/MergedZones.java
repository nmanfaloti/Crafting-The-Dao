package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The zones of two merged formations. Both sides know them. */
public record MergedZones(FormationShape first, FormationShape second) {
    /** Only call it while both formations run. */
    public static MergedZones of(FormationRunner one, FormationRunner other) {
        return new MergedZones(one.shape(), other.shape());
    }

    /** Where they meet. */
    public Vec3 middle() {
        double reach = first.reach();
        return centerOf(first).lerp(centerOf(second), reach / (reach + second.reach()));
    }

    /** The ground in the middle of a zone. */
    public static Vec3 centerOf(FormationShape zone) {
        return Vec3.atBottomCenterOf(zone.core());
    }

    public boolean contains(Vec3 place) {
        return first.contains(place) || second.contains(place);
    }

    /** The box around both. */
    public AABB bounds() {
        return first.bounds().minmax(second.bounds());
    }
}
