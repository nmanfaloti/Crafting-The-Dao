package net.ctd.ctdmod.client.combat.anim;

import java.util.List;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;
import org.joml.Vector3f;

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
 * @param pierces whether the weapon goes in by its point
 * @param grip    for a stance: how the one who takes it sees their weapon, or nothing for the usual way
 * @param left    the same for the other hand, when it wears the weapon too
 * @param fists   the hands that strike with what they wear: -1 for the right one, 1 for the left one
 * @param seen    how much higher the hands are shown to the one who makes the movement, in pixels; empty if they are not
 * @param spin    how far the whole body has turned to the left as one piece, in degrees, and {@code flip} how far it rolled ahead; empty if it does not
 * @param along   how far behind the middle of the weapon the right fist is, in pixels; empty if it is there
 * @param circles whether it turns so around the one it strikes: they stay ahead of the eyes
 * @param sheath how far in its scabbard the blade is, from 0 to 1; empty if it stays out
 * @param away   how much further than usual the one who moves sees their hands, in blocks
 * @param stomps  when a foot falls so hard that the ground flies
 * @param impact  how far ahead of the feet that is, in blocks: a weapon hits the ground there
 * @param shocks  what else it does to the ground and to the air around
 * @param slashes how far go the many cuts that open on whoever it cuts, in blocks; 0 for a mere gash
 * @param string  for a bow, how far its string is; nothing for another weapon
 * @param swings  the other blows, before or after the one from {@code cutFrom} to {@code cutTo}
 * @param legs    whether the legs make it even while the body moves: a leap or a step of its own is no walk
 */
public record CombatAnimation(float rate, boolean loop, float cutFrom, float cutTo, float rest, float hold, boolean pierces, @Nullable Grip grip, @Nullable Grip left, int[] fists, float[] seen, float[] along, float[] spin, float[] flip, boolean circles, float[] sheath, float away, float[] stomps, float impact, List<Shock> shocks, float slashes, @Nullable BowString string, List<Swing> swings, boolean legs, float[][] hips, float[][][] bones) {
    private static final int STEPS = 24;
    /** From the hand to the part of the blade that cuts, in blocks. */
    private static final float TIP = 1;

    static CombatAnimation read(JsonObject json) {
        JsonObject bones = GsonHelper.getAsJsonObject(json, "bones");
        float[][][] turns = new float[Bone.ALL.length][][];
        for (Bone bone : Bone.ALL) {
            turns[bone.ordinal()] = bone == Bone.WEAPON_L && !bones.has(bone.key()) ? null : rows(GsonHelper.getAsJsonArray(bones, bone.key()));
        }
        return new CombatAnimation(GsonHelper.getAsFloat(json, "rate"), GsonHelper.getAsBoolean(json, "loop"), GsonHelper.getAsFloat(json, "cut_from"),
                GsonHelper.getAsFloat(json, "cut_to"), GsonHelper.getAsFloat(json, "rest"), GsonHelper.getAsFloat(json, "hold"), GsonHelper.getAsBoolean(json, "pierces", false),
                json.has("grip") ? grip(GsonHelper.getAsJsonObject(json, "grip")) : null,
                json.has("grip_left") ? grip(GsonHelper.getAsJsonObject(json, "grip_left")) : null, fists(GsonHelper.getAsString(json, "fists", "")), row(GsonHelper.getAsJsonArray(json, "seen", new JsonArray())), row(GsonHelper.getAsJsonArray(json, "along", new JsonArray())),
                row(GsonHelper.getAsJsonArray(json, "spin", new JsonArray())), row(GsonHelper.getAsJsonArray(json, "flip", new JsonArray())), GsonHelper.getAsBoolean(json, "circles", false), row(GsonHelper.getAsJsonArray(json, "sheath", new JsonArray())), GsonHelper.getAsFloat(json, "away", 0),
                row(GsonHelper.getAsJsonArray(json, "stomps", new JsonArray())), GsonHelper.getAsFloat(json, "impact", 0), all(json, "shocks", Shock::read), GsonHelper.getAsFloat(json, "slashes", 0), json.has("pull") ? new BowString(row(GsonHelper.getAsJsonArray(json, "pull")), row(GsonHelper.getAsJsonArray(json, "shots"))) : null, all(json, "swings", Swing::read), GsonHelper.getAsBoolean(json, "legs", false), rows(GsonHelper.getAsJsonArray(json, "hips")), turns);
    }

    /** Told by letters: r, l or both. */
    static int[] fists(String letters) {
        return letters.chars().map(letter -> letter == 'r' ? FirstPersonFight.RIGHT : FirstPersonFight.LEFT).toArray();
    }

    private static <T> List<T> all(JsonObject json, String name, Function<JsonObject, T> read) {
        return GsonHelper.getAsJsonArray(json, name, new JsonArray()).asList().stream().map(one -> read.apply(one.getAsJsonObject())).toList();
    }

    private static Grip grip(JsonObject json) {
        return new Grip(vector(json, "hand"), vector(json, "blade"), vector(json, "edge"), vector(json, "elbow"), GsonHelper.getAsFloat(json, "along", 0), GsonHelper.getAsFloat(json, "apart", 0));
    }

    private static Vector3f vector(JsonObject json, String name) {
        return new Vector3f(row(GsonHelper.getAsJsonArray(json, name)));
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

    /** Whether a blade is out when it is told to cut: what is still in its scabbard then leaves no light. */
    boolean draws() {
        return cutTo > 0 && (sheath.length == 0 || sheath[Math.min(sheath.length - 1, Math.round(cutTo * rate))] < 0.5f);
    }

    /** Whether each hand holds a weapon of its own. */
    public boolean isPaired() {
        return bones[Bone.WEAPON_L.ordinal()] != null;
    }

    /** Which way the weapon passes before who strikes, for their own eyes: x to the right, y up. Nothing if it does not cut: it pierces. */
    @Nullable
    public Vector2f cutWay() {
        return cutWay(FirstPersonFight.RIGHT);
    }

    /** The same for either weapon of a pair. @param side -1 for the right one, 1 for the left one */
    @Nullable
    public Vector2f cutWay(int side) {
        if (cutTo <= 0 || pierces) {
            return null;
        }
        BodyPose pose = new BodyPose();
        Vector3f[] tips = new Vector3f[STEPS + 1];
        int front = 1;
        for (int i = 0; i <= STEPS; i++) {
            sample(Mth.lerp((float) i / STEPS, cutFrom, cutTo), pose);
            tips[i] = pose.weapon(side, false).translate(0, pose.along() / 16, 0).transformPosition(new Vector3f(0, TIP, 0));
            // the enemy is ahead, at -z: they are cut when the tip is the furthest there
            front = i > 0 && i < STEPS && tips[i].z < tips[front].z ? i : front;
        }
        Vector3f way = new Vector3f(tips[front + 1]).sub(tips[front - 1]);
        return new Vector2f(-way.x, -way.y).normalize();
    }

    public void sample(float time, BodyPose out) {
        float at = Mth.clamp(loop ? time % length() : time, 0, length()) * rate;
        int before = Math.min((int) at, hips.length - 1);
        int after = Math.min(before + 1, hips.length - 1);
        float part = at - before;
        for (Bone bone : Bone.ALL) {
            if (bones[bone.ordinal()] == null) {
                out.turn(bone).identity();
                continue;
            }
            float[] a = bones[bone.ordinal()][before];
            float[] b = bones[bone.ordinal()][after];
            out.turn(bone).set(Mth.lerp(part, a[0], b[0]), Mth.lerp(part, a[1], b[1]), Mth.lerp(part, a[2], b[2]), Mth.lerp(part, a[3], b[3])).normalize();
        }
        float[] a = hips[before];
        float[] b = hips[after];
        out.shift().set(Mth.lerp(part, a[0], b[0]), Mth.lerp(part, a[1], b[1]), Mth.lerp(part, a[2], b[2]));
        out.seen(at(seen, before, after, part));
        out.along(at(along, before, after, part));
        out.sheath(at(sheath, before, after, part), leavesSheath(before));
        out.away(away);
        out.string(string == null ? null : string.at(time, before, after, part));
        out.tumble(at(spin, before, after, part), at(flip, before, after, part));
        out.circles(circles);
    }

    /** Whether the blade is being drawn there, until nothing of it is left inside: a guard only shows half of it. */
    private boolean leavesSheath(int from) {
        int i = from;
        while (i + 1 < sheath.length && sheath[i + 1] < sheath[i]) {
            i++;
        }
        return i > from && sheath[i] <= 0;
    }

    private static float at(float[] values, int before, int after, float part) {
        return values.length == 0 ? 0 : Mth.lerp(part, values[before], values[after]);
    }
}
