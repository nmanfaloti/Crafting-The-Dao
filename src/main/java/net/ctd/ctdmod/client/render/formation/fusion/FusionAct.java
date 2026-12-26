package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Something a power does at a place.
 *
 * @param kind   {@link FusionScenePayload#START} or a number of its own
 * @param subject network id of who it shows, or {@link FusionScenePayload#NOBODY}
 * @param bounds the space it takes, or {@code null} for what is always there
 * @param start  when it began
 * @param end    when it is over
 */
record FusionAct(int kind, Vec3 place, int subject, @Nullable AABB bounds, long start, long end) {
    static FusionAct steady(Vec3 place) {
        return new FusionAct(FusionScenePayload.END, place, FusionScenePayload.NOBODY, null, 0, Long.MAX_VALUE);
    }

    FusionAct until(long time) {
        return new FusionAct(kind, place, subject, bounds, start, time);
    }
}
