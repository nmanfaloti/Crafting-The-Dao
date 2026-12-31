package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The katanas of Dongying: the slender curved blade of the island in the East, a round guard, the moon and the waves of the sea. */
final class DongyingKatana extends SectWeapon {
    private static final int IRON_BLACK = dyed(METAL, 0x4A4C54), SILVER = dyed(METAL, 0xD4DAE6), NIGHT = dyed(PAINT, 0x18203C), INDIGO = dyed(PAINT, 0x2C4684), FOAM = dyed(METAL, 0xEEF2F8), MOON = dyed(GEM, 0x8FB8F0),
            LIVING_MOON = dyed(SPIRIT_GEM, 0x5C9CF0), GOLD = dyed(METAL, 0xDDB04A);
    private static final float LOW = PlainKatana.LOW, TIP = PlainKatana.TIP;
    /** The guard lies across the blade between these heights. */
    private static final float ABOVE = 0.002f, BELOW = -0.016f;
    private static final float HANDLE_LOW = -0.405f, HANDLE_HIGH = -0.058f;

    private DongyingKatana(int threads, int steel, Function<Float, Float> temper) {
        super(Map.of(HAIR, threads, STEEL, steel));
        sabre(LOW, TIP, 0.0125f, 0.34f, temper, DongyingKatana::back, k -> back(k) + PlainKatana.width(k));
    }

    private static float back(float k) {
        return PlainKatana.back(k).x;
    }

    /** A place of the blade: how high, and how far from its back to its edge. */
    private static Vector3f on(float k, float part) {
        return v(back(k) + part * PlainKatana.width(k), Mth.lerp(k, LOW, TIP), 0);
    }

    /** Dark iron, a straight temper line, cotton laces on dark wood. */
    static DongyingKatana disciple() {
        DongyingKatana katana = new DongyingKatana(dyed(TRESS, 0x3A5290), dyed(METAL, 0xB4B8C2), k -> 0.72f + 0.014f * Mth.sin(k * 60));
        katana.habaki(IRON_BLACK);
        katana.guard(IRON_BLACK, IRON_BLACK, angle -> 0.074f, 0.0045f);
        katana.ferrules(IRON_BLACK);
        katana.laces(dyed(PAINT, 0x4A3A34), dyed(SILK, 0x2C3E6E), HANDLE_LOW, HANDLE_HIGH);
        katana.cap(IRON_BLACK);
        return katana;
    }

    /** Silver, a groove along the back, waves on the guard and in the temper line. */
    static DongyingKatana expert() {
        DongyingKatana katana = new DongyingKatana(dyed(TRESS, 0xA8323A), dyed(METAL, 0xBCC4D2), k -> 0.68f + 0.055f * Mth.abs(Mth.sin(k * 40)));
        katana.habaki(SILVER);
        katana.groove(NIGHT, 0.135f, 0.74f);
        katana.moon(SILVER, 0.085f);
        katana.guard(NIGHT, SILVER, angle -> 0.082f * (1 - 0.05f * Mth.abs(Mth.sin(4 * angle))), 0.0055f);
        katana.sea(SILVER, 8);
        katana.ferrules(SILVER);
        katana.laces(dyed(PAINT, 0xD8DCE4), dyed(SILK, 0x24387A), HANDLE_LOW, HANDLE_HIGH);
        katana.cap(SILVER);
        katana.tassel(v(0, -0.462, 0), v(0.012, -0.512, 0.004), 0.110f, 28);
        return katana;
    }

    /** Steel blue as the night, the tide engraved along it under a moon, white laces, and a stone where the light of the moon moves. */
    static DongyingKatana master() {
        DongyingKatana katana = new DongyingKatana(dyed(TRESS, 0xB02C38), dyed(METAL, 0x6C7EA6), k -> 0.63f + 0.085f * Mth.abs(Mth.sin(k * 30)) + 0.02f * Mth.sin(k * 93));
        katana.habaki(SILVER);
        katana.moon(FOAM, 0.085f);
        katana.tide(FOAM);
        katana.guard(NIGHT, SILVER, angle -> 0.092f * (1 - 0.09f * Mth.abs(Mth.sin(3 * angle))), 0.0062f);
        katana.sea(FOAM, 6);
        for (int side = -1; side <= 1; side += 2) {
            katana.stone(LIVING_MOON, SILVER, v(0, -0.034, side * 0.034f), side, 0.0125f, 0.0135f);
        }
        katana.ferrules(SILVER);
        katana.laces(dyed(PAINT, 0x1E2C5C), dyed(SILK, 0xE6EAF2), HANDLE_LOW, HANDLE_HIGH);
        katana.cap(SILVER);
        katana.jewel(LIVING_MOON, SILVER, 0, -0.432f, 0.0300f, 0.0120f, 0.0135f);
        katana.tassel(v(0, -0.462, 0), v(0.012, -0.516, 0.004), 0.150f, 38);
        return katana;
    }

    /** The great wave: steel as deep water, high foam along the edge, and a guard whose crests break all around it. */
    static DongyingKatana leader() {
        DongyingKatana katana = new DongyingKatana(dyed(TRESS, 0xE6EAF2), dyed(METAL, 0x2C4A8C), k -> 0.52f + 0.170f * (float) Math.pow(Mth.abs(Mth.sin(k * 21)), 0.6) + 0.02f * Mth.sin(k * 97));
        katana.habaki(GOLD);
        katana.moon(GOLD, 0.085f);
        katana.tide(FOAM);
        katana.guard(NIGHT, FOAM, angle -> {
            float turn = 5 * angle / Mth.TWO_PI;
            float crest = turn - Mth.floor(turn);
            return 0.080f + 0.034f * crest * crest;
        }, 0.0068f);
        katana.sea(GOLD, 5);
        for (int side = -1; side <= 1; side += 2) {
            katana.stone(LIVING_MOON, GOLD, v(0, -0.034, side * 0.034f), side, 0.0140f, 0.0150f);
        }
        katana.ferrules(GOLD);
        katana.laces(dyed(PAINT, 0xE6EAF2), dyed(SILK, 0x1E3470), HANDLE_LOW, HANDLE_HIGH);
        katana.cap(GOLD);
        katana.jewel(LIVING_MOON, GOLD, 0, -0.432f, 0.0300f, 0.0140f, 0.0160f);
        katana.tassel(v(0, -0.462, 0), v(0.012, -0.516, 0.004), 0.190f, 46);
        return katana;
    }

    /** The collar that holds the blade in its scabbard. */
    private void habaki(int matter) {
        collar(matter, PlainKatana.width(0) / 2, 0.050f, 0, 0.95f);
    }

    private void groove(int matter, float from, float to) {
        drawn(matter, k -> 0.0042f * Mth.sqrt(Math.min(1, 14 * Math.min(k, 1 - k))), 0, ligne(12, k -> on(Mth.lerp(k, from, to), 0.20f)));
    }

    /** A crescent near the guard. */
    private void moon(int matter, float at) {
        Vector3f middle = on(at, 0.42f);
        engraved(matter, 0.0080f, 0.0002f, ligne(24, k -> {
            float angle = Mth.lerp(k, 0.75f, Mth.TWO_PI - 0.75f);
            return v(middle.x + 0.0135f * Mth.cos(angle), middle.y + 0.0135f * Mth.sin(angle), 0);
        }));
    }

    /** Waves that run after each other towards the point, smaller and smaller. */
    private void tide(int matter) {
        int count = 11;
        for (int i = 0; i < count; i++) {
            float size = Mth.lerp(i / (count - 1f), 1, 0.45f);
            float k = 0.135f + 0.052f * i;
            Vector3f at = on(k, 0.34f);
            engraved(matter, 0.0034f * size, 0.0003f, volute(at.x + 0.004f * size, at.y + 0.022f * size, 0.0115f * size, -Mth.HALF_PI, 1.15f, at.x - 0.013f * size, at.y - 0.036f * size, at.x - 0.004f * size, at.y - 0.002f * size));
        }
    }

    /** A round plate across the blade, with a raised rim. */
    private void guard(int matter, int rim, Function<Float, Float> radius, float thick) {
        surface(matter, grid(3, 72, (k, across) -> {
            float angle = Mth.TWO_PI * across;
            int row = Math.round(3 * k);
            return across(angle, (row % 3 == 0 ? 0.25f : 1) * radius.apply(angle), row < 2 ? ABOVE : BELOW);
        }), true);
        float middle = (ABOVE + BELOW) / 2;
        round(rim, ligne(72, k -> across(Mth.TWO_PI * k, radius.apply(Mth.TWO_PI * k), middle)), at -> v(0, 1, 0), k -> thick, k -> (ABOVE - BELOW) / 2 + 0.003f, 12);
    }

    private static Vector3f across(float angle, float radius, float y) {
        return v(radius * Mth.cos(angle), y, 0.94f * radius * Mth.sin(angle));
    }

    /** Crests around both faces of the guard, each one with a smaller one inside. */
    private void sea(int matter, int count) {
        for (int i = 0; i < count; i++) {
            float middle = Mth.TWO_PI * (i + 0.5f) / count;
            for (int inside = 0; inside < 3; inside++) {
                float part = 1 - 0.32f * inside;
                for (int face = -1; face <= 1; face += 2) {
                    int up = face;
                    round(matter, ligne(16, k -> across(middle + (k - 0.5f) * part * Mth.TWO_PI / count, 0.043f + 0.026f * part * Mth.sin(Mth.PI * k), up > 0 ? ABOVE : BELOW)), at -> v(0, up, 0), k -> 0.0017f, k -> 0.0021f, 8);
                }
            }
        }
    }

    private void ferrules(int matter) {
        turned(matter, SIDES, FLAT, BELOW - 0.002f, 0.022f, BELOW - 0.002f, 0.0345f, BELOW - 0.008f, 0.0355f, HANDLE_HIGH + 0.004f, 0.0335f, HANDLE_HIGH, 0.0320f, HANDLE_HIGH, 0.020f);
    }

    private void cap(int matter) {
        turned(matter, SIDES, FLAT, -0.398f, 0.020f, -0.398f, 0.0325f, -0.404f, 0.0345f, -0.444f, 0.0340f, -0.456f, 0.0290f, -0.463f, 0.0180f, -0.465f, 0);
    }
}
