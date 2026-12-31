package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;

import net.minecraft.util.Mth;

/** The dragon of the Yang: its colours, and how long and thin it is behind its head. */
final class RedDragon {
    static final int LACQUER = 0xB01412;
    static final int GOLD = 0xFFB648;
    /** It is longer than the model: how much its body is drawn out behind its head, whose length is this, in blocks, and how thin it is there. */
    static final float HEAD = 2.4f;
    private static final float DRAWN_OUT = 2.1f;
    private static final float THIN = 0.62f;

    private RedDragon() {
    }

    /** Where on its way a place of the model is. @param behind its snout, in blocks */
    static float drawn(float behind) {
        return behind < HEAD ? behind : HEAD + (behind - HEAD) * DRAWN_OUT;
    }

    static float thick(float behind) {
        return Mth.lerp(ramp(behind, HEAD * 0.7f, HEAD), 1, THIN);
    }
}
