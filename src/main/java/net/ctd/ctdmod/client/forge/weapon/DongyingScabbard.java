package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The scabbards of Dongying: from bare dark wood to white lacquer, where waves rise from the end towards the moon. */
final class DongyingScabbard extends PlainScabbard {
    private static final int SILVER = dyed(METAL, 0xD4DAE6), FOAM = dyed(METAL, 0xEEF2F8), INDIGO = dyed(PAINT, 0x2C4684);
    private static final int CRESTS = 3;

    private DongyingScabbard(int wood, int metal, int cord) {
        super(Map.of(LACQUER, wood, BRASS, metal, CORD, cord));
    }

    static DongyingScabbard disciple() {
        return new DongyingScabbard(dyed(TIMBER, 0x3A2E2C), dyed(METAL, 0x4A4C54), dyed(SILK, 0x8A8F9C));
    }

    static DongyingScabbard expert() {
        DongyingScabbard scabbard = new DongyingScabbard(dyed(PAINT, 0x22356E), SILVER, dyed(SILK, 0xDDE2EA));
        scabbard.sea(SILVER, 0.985f, 5, 0.0018f);
        return scabbard;
    }

    static DongyingScabbard master() {
        DongyingScabbard scabbard = new DongyingScabbard(dyed(PAINT, 0xE4E8F0), SILVER, dyed(SILK, 0xA82C38));
        scabbard.sea(INDIGO, 0.985f, 11, 0.0021f);
        scabbard.moon(SILVER, dyed(SPIRIT_GEM, 0x5C9CF0), 0.40f);
        return scabbard;
    }

    /** Deep blue lacquer that the foam covers from end to end. */
    static DongyingScabbard leader() {
        DongyingScabbard scabbard = new DongyingScabbard(dyed(PAINT, 0x18285C), dyed(METAL, 0xDDB04A), dyed(SILK, 0xE6EAF2));
        scabbard.sea(FOAM, 0.985f, 17, 0.0021f);
        scabbard.moon(dyed(METAL, 0xDDB04A), dyed(SPIRIT_GEM, 0x5C9CF0), 0.36f);
        return scabbard;
    }

    /** A place on one of its flats, from the back at -1 to the edge at 1. */
    private static Vector3f on(float y, float aside, int front, float above) {
        return around(y, front * (float) Math.acos(Mth.clamp(aside, -1, 1)) / Mth.TWO_PI, above);
    }

    /** Rows of crests from the end up, each row over the hollows of the one before. */
    private void sea(int matter, float from, int rows, float half) {
        float tall = 0.036f;
        for (int row = 0; row < rows; row++) {
            float y = 1.130f - row * tall;
            int count = CRESTS - row % 2;
            for (int i = 0; i < count; i++) {
                float middle = (2 * i - (count - 1)) * from / CRESTS;
                for (int inside = 0; inside < 2; inside++) {
                    float part = 1 - 0.45f * inside;
                    for (int face = -1; face <= 1; face += 2) {
                        int front = face;
                        round(matter, ligne(16, k -> on(y - 0.034f * part * Mth.sin(Mth.PI * k), middle + (2 * k - 1) * part * from / CRESTS, front, 0.0004f)), at -> v(0, 0, front), k -> half, k -> half, 8);
                    }
                }
            }
        }
    }

    private void moon(int band, int stone, float y) {
        for (int front = -1; front <= 1; front += 2) {
            Vector3f at = on(y, 0, front, 0);
            stone(stone, band, at, front, 0.0230f, 0.0230f);
        }
    }
}
