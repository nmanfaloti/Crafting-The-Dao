package net.ctd.ctdmod.skill.effect;

import org.joml.Vector3f;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where a point of light is on a body: the server and the pictures count it the same way.
 *
 * @param place aside to the left and ahead as shares of the width of the body, up as one of its height
 * @param turn  the side of the body it is on, in degrees from its front
 */
public record SealSpot(Vector3f place, float turn) {
    public static final StreamCodec<FriendlyByteBuf, SealSpot> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VECTOR3F, SealSpot::place, ByteBufCodecs.FLOAT, SealSpot::turn, SealSpot::new);

    private static final float USUAL_WIDTH = 0.6f;
    private static final float SMALLEST = 0.8f;
    private static final float LARGEST = 2.5f;

    /** How much larger than on a player all is drawn, and aimed at. */
    public static float size(LivingEntity body) {
        return Mth.clamp(body.getBbWidth() / USUAL_WIDTH, SMALLEST, LARGEST);
    }

    /** Which way someone looks to see a place from another, in degrees. */
    public static float bearing(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90;
    }

    /** From the feet of a body. @param yaw where its front is, in degrees */
    public Vector3f from(LivingEntity body, float yaw) {
        return new Vector3f(place.x * body.getBbWidth(), place.y * body.getBbHeight(), place.z * body.getBbWidth()).rotateY(-(yaw + turn) * Mth.DEG_TO_RAD);
    }
}
