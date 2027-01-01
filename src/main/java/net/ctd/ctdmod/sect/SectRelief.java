package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

/**
 * Le relief sur lequel la secte travaille. Sur un terrain doux, c'est le vrai sol. Sur un terrain violent, c'est le même sol adouci :
 * les falaises deviennent des pentes et les petites eaux sont comblées. Le monde n'est taillé qu'autour de ce qui est construit (voir land).
 */
final class SectRelief {
    /** Rayon de l'adoucissement et plus grande eau comblée, du plus léger au plus fort. */
    private static final int[] BLUR = {0, 8, 16, 26, 40, 60}, POND = {0, 900, 3000, 9000, 30000, SIZE};
    private static final int RIM = 70;

    private final int[] ground, waterTop;
    private final boolean[] wet;
    private final float[] grain = Grid.noise(19, 5);
    int strength, pond;

    SectRelief(int[] height, boolean[] water, int[] waterTop) { ground = height.clone(); wet = water.clone(); this.waterTop = waterTop; }

    /** Écrit dans height et water le premier relief assez doux pour des cours : d'abord l'eau à combler, puis les pentes à adoucir. */
    void choose(int[] height, boolean[] water, int cx, int cz) {
        while (pond < POND.length - 1) {
            System.arraycopy(wet, 0, water, 0, SIZE);
            fill(water, POND[pond]);
            int dry = 0, all = 0;
            for (int x = Math.max(8, cx - 210); x < Math.min(N - 8, cx + 210); x += 3) for (int z = Math.max(8, cz - 210); z < Math.min(N - 8, cz + 210); z += 3) { all++; if (!water[at(x, z)]) dry++; }
            if (dry > .6 * all) break;
            pond++;
        }
        for (int k = 0; k < BLUR.length; k++) { apply(k, height, water); if (gentle(height, water, cx, cz)) return; }
    }

    /** Un relief encore plus doux, avec moins d'eau. Faux s'il n'y en a plus. */
    boolean soften(int[] height, boolean[] water) {
        if (strength >= BLUR.length - 1 && pond >= POND.length - 1) return false;
        pond = Math.min(POND.length - 1, pond + 1);
        apply(Math.min(BLUR.length - 1, strength + 1), height, water);
        return true;
    }

    void apply(int k, int[] height, boolean[] water) {
        strength = k;
        System.arraycopy(ground, 0, height, 0, SIZE); System.arraycopy(wet, 0, water, 0, SIZE);
        if (k == 0 && pond == 0) return;
        fill(water, POND[pond]);
        float[] h = new float[SIZE];
        for (int i = 0; i < SIZE; i++) h[i] = wet[i] ? waterTop[i] + 1 : ground[i];
        if (k > 0) for (int q = 0; q < 3; q++) h = blur(h, Math.max(3, BLUR[k] * 6 / 10));
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) {
            int i = at(x, z);
            if (water[i]) continue;
            float rim = Math.min(1, Math.max(0, Math.min(Math.min(x, N - 1 - x), Math.min(z, N - 1 - z)) - 6) / (float) RIM);   // au bord de la zone, le vrai sol
            height[i] = Math.round(h[i] * rim + (wet[i] ? waterTop[i] + 1 : ground[i]) * (1 - rim));
        }
    }

    /** Sur la terre ferme, une cour de 90 blocs tient presque partout sans grande terrasse. */
    private boolean gentle(int[] height, boolean[] water, int cx, int cz) {
        int[] top = height.clone();
        for (int i = 0; i < SIZE; i++) if (water[i]) top[i] = waterTop[i];
        int[] lo = Grid.extreme(top, 45, 45, false), hi = Grid.extreme(top, 45, 45, true);
        int good = 0, all = 0;
        for (int x = Math.max(50, cx - 210); x < Math.min(N - 50, cx + 210); x += 3) for (int z = Math.max(50, cz - 210); z < Math.min(N - 50, cz + 210); z += 3) {
            int i = at(x, z);
            if (water[i]) continue;
            all++;
            if (hi[i] - lo[i] <= 26) good++;
        }
        return good > .6 * all;
    }

    /** Les eaux plus petites que most cases sont comblées. */
    private void fill(boolean[] water, int most) {
        boolean[] seen = new boolean[SIZE];
        int[] queue = new int[SIZE];
        for (int s = 0; s < SIZE; s++) {
            if (!water[s] || seen[s]) continue;
            int head = 0, tail = 0;
            queue[tail++] = s; seen[s] = true;
            while (head < tail) {
                int i = queue[head++], x = i / N, z = i % N;
                if (x > 0 && water[i - N] && !seen[i - N]) { seen[i - N] = true; queue[tail++] = i - N; }
                if (x < N - 1 && water[i + N] && !seen[i + N]) { seen[i + N] = true; queue[tail++] = i + N; }
                if (z > 0 && water[i - 1] && !seen[i - 1]) { seen[i - 1] = true; queue[tail++] = i - 1; }
                if (z < N - 1 && water[i + 1] && !seen[i + 1]) { seen[i + 1] = true; queue[tail++] = i + 1; }
            }
            if (tail <= most) for (int q = 0; q < tail; q++) water[queue[q]] = false;
        }
    }

    private static float[] blur(float[] in, int r) { return pass(pass(in, r, N, 1), r, 1, N); }

    private static float[] pass(float[] in, int r, int line, int step) {
        float[] out = new float[SIZE];
        for (int l = 0; l < N; l++) {
            int o = l * line;
            double sum = 0;
            for (int q = -r; q <= r; q++) sum += in[o + Math.max(0, Math.min(N - 1, q)) * step];
            for (int q = 0; q < N; q++) {
                out[o + q * step] = (float) (sum / (2 * r + 1));
                sum += in[o + Math.min(N - 1, q + r + 1) * step] - in[o + Math.max(0, q - r) * step];
            }
        }
        return out;
    }

    int[] ground() { return ground; }

    /** Le sol à montrer : le relief de la secte près de ce qui est construit, puis un talus qui rejoint le vrai sol. */
    int[] land(int[] height, boolean[] water, int[] near, int[] dry) {
        int[] out = height.clone();
        if (strength == 0 && pond == 0) return smooth(out, water, near);
        for (int i = 0; i < SIZE; i++) {
            if (water[i]) continue;
            if (wet[i] && dry[i] > 3) { out[i] = ground[i]; continue; }     // plus loin, l'eau reste
            if (near[i] <= 2) continue;
            double free = (near[i] - 2) * 1.3 + 3 * grain[i];
            if (wet[i]) out[i] = Math.max(waterTop[i] + 1, height[i]);
            else out[i] = (int) Math.round(Math.max(height[i] - free, Math.min(height[i] + free, ground[i])));
        }
        for (int pass = 0; pass < 4; pass++) for (int i = N; i < SIZE - N; i++) {   // une aiguille de roche isolée par la taille est rabotée
            if (near[i] <= 2 || near[i] > 70 || water[i] || wet[i]) continue;
            int lower = 0, top = -999;
            for (int j : new int[] {i - N, i + N, i - 1, i + 1}) if (out[j] < out[i] - 3) { lower++; top = Math.max(top, out[j]); }
            if (lower >= 3) out[i] = top + 1;
        }
        for (int i = N; i < SIZE - N; i++) {                                // on ne creuse pas sous une eau voisine
            if (water[i] || wet[i] || out[i] >= ground[i]) continue;
            for (int j : new int[] {i - N, i + N, i - 1, i + 1}) if (water[j] || wet[j] && out[j] == ground[j]) out[i] = Math.max(out[i], Math.min(ground[i], waterTop[j]));
        }
        return smooth(out, water, near);
    }

    /** Près des constructions, les trous et les bosses d'une case ou deux disparaissent. */
    private int[] smooth(int[] land, boolean[] water, int[] near) {
        for (int pass = 0; pass < 3; pass++) {
            int[] old = land.clone(), seven = new int[9];
            for (int i = N; i < SIZE - N; i++) {
                if (near[i] == 0 || near[i] > 9 || water[i] || kept(i, old) || i % N == 0 || i % N == N - 1) continue;
                int n = 0;
                boolean shore = false;
                for (int a = -N; a <= N; a += N) for (int b = -1; b <= 1; b++) { int j = i + a + b; if (water[j] || kept(j, old)) shore = true; else seven[n++] = old[j]; }
                if (shore) continue;
                int m = Grid.median(seven, n);
                if (Math.abs(m - old[i]) <= 4) land[i] = m;
            }
        }
        return land;
    }

    /** Une eau d'origine laissée telle quelle. */
    boolean kept(int i, int[] land) { return (strength > 0 || pond > 0) && wet[i] && land[i] == ground[i]; }
}
