package net.ctd.ctdmod.client.creature;

import net.minecraft.util.Mth;

/** What a beast is doing, for {@link BeastPainter}. All go from 0 to 1 but where it says so. */
public final class BeastPose {
    /** Pixels between two places its trail is known at, and how many. */
    static final float TRAIL_STEP = 2.5f;
    static final int TRAIL = 26;

    Gait gait = Gait.STILL;
    /** Its time, in ticks, and what makes it differ from the others of its kind. */
    float age;
    float seed;
    /** Where its head looks, in degrees, and how much down. */
    float turn;
    float nod;
    /** How much its back bends as it turns, in degrees. */
    float bend;
    float lying;
    /** How far it is in a blow, and which paw gives it: 1 or -1. */
    float blow;
    int paw = 1;
    /** Its great blow: it gathers its strength, then gives it. */
    float gathers;
    float gives;
    /** Nothing is under it, and how much it goes down, in degrees. */
    float air;
    float falls;
    float hurt;
    float dead;
    boolean isAngry;
    /** How far it went, in pixels, and where its body looked on the way, in degrees from now. */
    float went;
    float[] trail = new float[TRAIL];

    BeastPose() {
    }

    /** One that walks quietly. */
    public static BeastPose walking(float age, float reach) {
        BeastPose pose = new BeastPose();
        pose.age = age;
        pose.gait = new Gait(age * 0.042f, 1, 0, 0, reach);
        pose.went = pose.gait.phase() * reach;
        return pose;
    }

    /** One that stands, or gallops. */
    public static BeastPose spirit(float age, boolean gallops, float turn, float nod, float blow, float howl) {
        BeastPose pose = new BeastPose();
        pose.age = age;
        pose.turn = turn;
        pose.nod = nod;
        pose.blow = blow;
        pose.gives = howl;
        pose.isAngry = true;
        if (gallops) {
            pose.gait = new Gait(age * 0.1f, 1, 1, 1, 46);
            pose.went = pose.gait.phase() * 46;
        }
        return pose;
    }

    /** Where its body looked when it was that far behind, in degrees from now. */
    float trail(float behind) {
        float at = Mth.clamp((behind - went % TRAIL_STEP) / TRAIL_STEP, 0, TRAIL - 1.001f);
        int i = (int) at;
        return Mth.lerp(at - i, trail[i], trail[i + 1]);
    }

    /** From 0 to 1, always the same for the same time. */
    private float chance(int window, int salt) {
        return Mth.frac(Mth.sin(window * 127.1f + salt * 311.7f + seed * 74.7f) * 43758.55f);
    }

    /** It looks aside for a while, then elsewhere: from -1 to 1. */
    float glance(int every, int salt) {
        int window = Mth.floor(age / every);
        float now = glanceAt(window, salt);
        return Mth.lerp(Gait.smooth((age / every - window) * every / 9), glanceAt(window - 1, salt), now);
    }

    private float glanceAt(int window, int salt) {
        return chance(window, salt) < 0.45f ? 0 : 2 * chance(window, salt + 1) - 1;
    }

    /** What it does now and then: how far it is in it, or 0. */
    float sometimes(int every, float lasts, float often, int salt) {
        int window = Mth.floor(age / every);
        float t = (age - window * every) / lasts;
        return t < 1 && chance(window, salt) < often ? t : 0;
    }
}
