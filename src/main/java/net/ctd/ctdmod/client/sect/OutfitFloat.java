package net.ctd.ctdmod.client.sect;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

/**
 * Something of an outfit that hovers around its wearer, as {@code Floating} of {@code tools/outfits/sects/tailor.py} describes it: sewn where it goes when they
 * fight, and folded elsewhere the rest of the time.
 *
 * @param middle what it turns around, in blocks from the neck
 * @param rest   how far it is folded, in blocks
 * @param turn   how much it is turned when folded, in radians
 * @param period seconds of a swing
 * @param phase  where it starts in it, from 0 to 1
 * @param bob    how high it goes, in blocks
 * @param sway   how far it leans, in radians
 * @param late   how long after the first ones it leaves, from 0 to 1
 */
record OutfitFloat(Vector3f middle, Vector3f rest, float turn, float period, float phase, float bob, float sway, float late) {
    /** From the ground to the neck, in pixels. */
    private static final float NECK = 24;
    /** The last ones leave after this share of the time the first ones take. */
    private static final float DELAY = 0.6f;
    /** They lean slower than they go up and down, not to repeat themselves. */
    private static final float SLOWER = 0.7f;

    static OutfitFloat read(JsonObject json) {
        Vector3f middle = point(json, "middle");
        Vector3f rest = point(json, "rest");
        // models have their head down
        return new OutfitFloat(new Vector3f(middle.x, NECK - middle.y, middle.z).div(16), new Vector3f(rest.x, -rest.y, rest.z).div(16), -angle(json, "turn"), GsonHelper.getAsFloat(json, "period"),
                GsonHelper.getAsFloat(json, "phase"), GsonHelper.getAsFloat(json, "bob") / 16, angle(json, "sway"), GsonHelper.getAsFloat(json, "late"));
    }

    private static Vector3f point(JsonObject json, String name) {
        JsonArray at = GsonHelper.getAsJsonArray(json, name);
        return new Vector3f(at.get(0).getAsFloat(), at.get(1).getAsFloat(), at.get(2).getAsFloat());
    }

    private static float angle(JsonObject json, String name) {
        return GsonHelper.getAsFloat(json, name) * Mth.DEG_TO_RAD;
    }

    /** Where it has gone from where it is sewn. open: from folded, 0, to where it is sewn, 1. */
    Matrix4f move(float open, float seconds) {
        float folded = 1 - (float) Mth.smoothstep(Mth.clamp(open * (1 + DELAY) - late * DELAY, 0, 1));
        float swing = Mth.TWO_PI * (seconds / period + phase);
        return new Matrix4f().translation(middle.x + rest.x * folded, middle.y + rest.y * folded + bob * Mth.sin(swing), middle.z + rest.z * folded)
                .rotateZ(turn * folded + sway * Mth.sin(swing * SLOWER)).translate(-middle.x, -middle.y, -middle.z);
    }
}
