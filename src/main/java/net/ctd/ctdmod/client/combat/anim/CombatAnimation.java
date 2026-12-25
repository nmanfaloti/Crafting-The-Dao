package net.ctd.ctdmod.client.combat.anim;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

/**
 * A movement made by {@code tools/models3d/combat_anims.py}: the rotation of each bone at a steady rate. Times are in seconds.
 *
 * @param cutFrom when the weapon starts to cut, and {@code cutTo} when it stops; both 0 if it does not
 * @param rest    when the body starts to go back to rest: another movement may follow from there
 * @param hold    where the movement may wait, the blow gathered
 * @param seen    how much higher the hands are shown to the one who makes the movement, in pixels; empty if they are not
 */
public record CombatAnimation(float rate, boolean loop, float cutFrom, float cutTo, float rest, float hold, float[] seen, float[][] hips, float[][][] bones) {
    static CombatAnimation read(JsonObject json) {
        JsonObject bones = GsonHelper.getAsJsonObject(json, "bones");
        float[][][] turns = new float[Bone.ALL.length][][];
        for (Bone bone : Bone.ALL) {
            turns[bone.ordinal()] = rows(GsonHelper.getAsJsonArray(bones, bone.key()));
        }
        return new CombatAnimation(GsonHelper.getAsFloat(json, "rate"), GsonHelper.getAsBoolean(json, "loop"), GsonHelper.getAsFloat(json, "cut_from"),
                GsonHelper.getAsFloat(json, "cut_to"), GsonHelper.getAsFloat(json, "rest"), GsonHelper.getAsFloat(json, "hold"), row(GsonHelper.getAsJsonArray(json, "seen", new JsonArray())), rows(GsonHelper.getAsJsonArray(json, "hips")), turns);
    }

    private static float[][] rows(JsonArray array) {
        float[][] rows = new float[array.size()][];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = row(array.get(i).getAsJsonArray());
        }
        return rows;
    }

    private static float[] row(JsonArray array) {
        float[] row = new float[array.size()];
        for (int i = 0; i < row.length; i++) {
            row[i] = array.get(i).getAsFloat();
        }
        return row;
    }

    public float length() {
        return (hips.length - 1) / rate;
    }

    public boolean isCutting(float time) {
        return time >= cutFrom && time <= cutTo && cutTo > 0;
    }

    public void sample(float time, BodyPose out) {
        float at = Mth.clamp(loop ? time % length() : time, 0, length()) * rate;
        int before = Math.min((int) at, hips.length - 1);
        int after = Math.min(before + 1, hips.length - 1);
        float part = at - before;
        for (Bone bone : Bone.ALL) {
            float[] a = bones[bone.ordinal()][before];
            float[] b = bones[bone.ordinal()][after];
            out.turn(bone).set(Mth.lerp(part, a[0], b[0]), Mth.lerp(part, a[1], b[1]), Mth.lerp(part, a[2], b[2]), Mth.lerp(part, a[3], b[3])).normalize();
        }
        float[] a = hips[before];
        float[] b = hips[after];
        out.shift().set(Mth.lerp(part, a[0], b[0]), Mth.lerp(part, a[1], b[1]), Mth.lerp(part, a[2], b[2]));
        out.seen(seen.length == 0 ? 0 : Mth.lerp(part, seen[before], seen[after]));
    }
}
