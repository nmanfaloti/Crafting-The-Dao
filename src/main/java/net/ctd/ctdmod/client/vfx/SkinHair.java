package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.IntBinaryOperator;

import net.minecraft.resources.ResourceLocation;

/** The colour of the hair painted on a skin: what there is most on the top and the back of the head, skin aside. */
public final class SkinHair {
    private static final int SIDE = 8;
    /** The top and the back of the head in a skin, and how far to the right what is worn over them is. */
    private static final int[][] PLACES = {{8, 0}, {24, 8}};
    private static final int OVER = 32;
    private static final int OPAQUE = 127;
    /** Closer than this to the skin, it is skin; closer than this to each other, two pixels are the same hair. From 0 to 1. */
    private static final float SKIN = 0.07f;
    private static final float SAME = 0.09f;
    /** With less hair than this share of the head, the head is bald. */
    private static final float LEAST = 0.3f;

    private static final Map<ResourceLocation, OptionalInt> KNOWN = new HashMap<>();

    private SkinHair() {
    }

    /** In ARGB, or nothing for a bald head. Each skin is read once. To call on the render thread. */
    public static OptionalInt of(ResourceLocation skin) {
        return KNOWN.computeIfAbsent(skin, id -> SkinPixels.read(id, SkinHair::find, OptionalInt.empty()));
    }

    /** @param pixel the ARGB colour of each place of a skin 64 pixels wide */
    static OptionalInt find(IntBinaryOperator pixel) {
        int skin = Yeux.peau(Yeux.visage(pixel));
        List<Integer> hair = new ArrayList<>();
        for (int[] place : PLACES) {
            for (int i = 0; i < SIDE * SIDE; i++) {
                int x = place[0] + i % SIDE;
                int y = place[1] + i / SIDE;
                int over = pixel.applyAsInt(x + OVER, y);
                int seen = over >>> 24 > OPAQUE ? over : pixel.applyAsInt(x, y);
                if (Yeux.ecart(seen, skin) > SKIN) {
                    hair.add(seen);
                }
            }
        }
        if (hair.size() < LEAST * PLACES.length * SIDE * SIDE) {
            return OptionalInt.empty();
        }
        List<Integer> most = List.of();
        for (int one : hair) {
            List<Integer> alike = hair.stream().filter(other -> Yeux.ecart(one, other) < SAME).toList();
            if (alike.size() > most.size()) {
                most = alike;
            }
        }
        return OptionalInt.of(mean(most));
    }

    private static int mean(List<Integer> colours) {
        int mean = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int at = shift;
            mean = mean << 8 | (int) Math.round(colours.stream().mapToInt(colour -> colour >> at & 0xFF).average().orElse(0));
        }
        return mean;
    }
}
