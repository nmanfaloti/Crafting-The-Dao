package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The gauntlets of Shaolin: linen, then bronze, then gilded bronze where a lotus opens. */
final class ShaolinGauntlet extends PlainGauntlet {
    private static final int OCHRE = dyed(CLOTH, 0x8E6426), SAFFRON = dyed(CLOTH, 0xA2541A), ASH = dyed(CLOTH, 0xA8A294), GILT = dyed(METAL, 0xDDB058), BEAD = dyed(PAINT, 0x5E2A1A), AMBER = dyed(GEM, 0xE88A20), LIVING_AMBER = dyed(SPIRIT_GEM, 0xF0961E);
    private static final float WAIST = -0.150f;
    /** Middle of the plate of the forearm, and how high its keel is. */
    private static final float LOTUS_AT = -0.236f, KEEL = 0.1750f;

    /** What a rank wears on its forearm. */
    private enum Forearm { LINEN, RINGS, LOTUS }

    private ShaolinGauntlet(Map<Integer, Integer> matters, Forearm forearm) {
        super(matters, forearm != Forearm.LINEN);
        switch (forearm) {
            case LINEN -> linen();
            case RINGS -> rings();
            case LOTUS -> lotus();
        }
    }

    static ShaolinGauntlet disciple() {
        return new ShaolinGauntlet(Map.of(LEATHER, OCHRE, STEEL, dyed(METAL, 0xA8988A), BRASS, dyed(METAL, 0x6E655A)), Forearm.LINEN);
    }

    static ShaolinGauntlet expert() {
        return new ShaolinGauntlet(Map.of(LEATHER, SAFFRON, STEEL, dyed(METAL, 0xB08648), BRASS, dyed(METAL, 0x7C5C30)), Forearm.RINGS);
    }

    static ShaolinGauntlet master() {
        return new ShaolinGauntlet(Map.of(LEATHER, dyed(CLOTH, 0x742018), STEEL, dyed(METAL, 0xC8963E), BRASS, dyed(METAL, 0xF0D088)), Forearm.LOTUS);
    }

    /** Long bands of ash linen around the forearm, one turn on the other. */
    private void linen() {
        int turns = 9;
        float[] heights = new float[2 * turns + 1];
        float[] lifts = new float[2 * turns + 1];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = Mth.lerp((i + 0.9f * (i % 2)) / (2 * turns + 0.0f), CUFF + 0.010f, WAIST - 0.004f);
            lifts[i] = i % 2 == 0 ? 0.0060f : 0.0125f;
        }
        surface(ASH, wrap(heights, lifts, 0, 1), true);
        ring(ASH, CUFF + 0.012f, 0.0080f, 0.0090f);
        ring(ASH, WAIST, 0.0070f, 0.0105f);
    }

    /** The three rings of the iron arm. */
    private void rings() {
        for (int i = 0; i < 3; i++) {
            ring(dyed(METAL, 0xD0A050), -0.290f + 0.052f * i, 0.0190f, 0.0115f);
        }
        beads(BEAD);
        stone(AMBER, STEEL, v(0, 0.012, 0.1640), 1, 0.0190f, 0.0230f);
    }

    /** A lotus carved on the forearm around a stone, and another one on the hand. */
    private void lotus() {
        flower(v(0, LOTUS_AT, KEEL), 0.066f, 0.0165f);
        flower(v(0, -0.004, 0.1660), 0.058f, 0.0145f);
        beads(dyed(PAINT, 0x7A3A1C));
    }

    private void flower(Vector3f middle, float radius, float heart) {
        for (int row = 0; row < 2; row++) {
            int petals = 8;
            float far = radius * (1 - 0.30f * row);
            float half = 0.40f * far;
            float lift = 0.0070f * row;
            for (int i = 0; i < petals; i++) {
                float angle = Mth.TWO_PI * (i + 0.5f * row) / petals;
                Vector3f ahead = v(Mth.cos(angle), Mth.sin(angle), 0);
                Vector3f[] line = ligne(12, k -> new Vector3f(middle).add(new Vector3f(ahead).mul(far * (0.15f + 0.85f * k))).add(0, 0, lift - 0.0090f * k * k * Math.abs(ahead.x) + 0.0020f * k));
                round(row == 0 ? STEEL : GILT, line, at -> v(0, 0, 1), k -> half * Mth.sin(Mth.PI * (0.10f + 0.90f * k)), k -> 0.0100f * Mth.sin(Mth.PI * (0.10f + 0.90f * k)), 10);
            }
        }
        stone(LIVING_AMBER, BRASS, new Vector3f(middle).add(0, 0, 0.0150f), 1, heart, heart);
    }

    /** The beads of a monk around the wrist. */
    private void beads(int matter) {
        int count = 26;
        for (int i = 0; i < count; i++) {
            Vector3f at = box(WAIST, (float) i / count, 0.0110f);
            bead(matter, at, 0.0150f, 0.0150f, 0.0150f);
        }
    }
}
