package net.ctd.ctdmod.sect;

import java.util.Arrays;
import java.util.Random;

/** Opérations sur une carte carrée de N x N cases : filtres, distances, bruit. Une case vaut x * N + z. */
public final class Grid {
    public static final int N = 736, SIZE = N * N;

    private Grid() {}

    public static int at(int x, int z) { return x * N + z; }

    public static boolean in(int x, int z) { return x >= 0 && x < N && z >= 0 && z < N; }

    /** Tourne un décalage de t quarts de tour. */
    public static int rotX(int t, int u, int v) { return switch (t) { case 0 -> u; case 1 -> -v; case 2 -> -u; default -> v; }; }

    public static int rotZ(int t, int u, int v) { return switch (t) { case 0 -> v; case 1 -> u; case 2 -> -v; default -> -u; }; }

    public static float[] noise(long seed, int cell) {
        int m = N / cell + 3;
        float[] r = new float[m * m], out = new float[SIZE];
        Random random = new Random(seed * 7919L + cell);
        for (int i = 0; i < r.length; i++) r[i] = random.nextFloat();
        for (int x = 0; x < N; x++) {
            int i = x / cell;
            float u = (float) x / cell - i;
            u = u * u * (3 - 2 * u);
            for (int z = 0; z < N; z++) {
                int j = z / cell;
                float v = (float) z / cell - j;
                v = v * v * (3 - 2 * v);
                float a = r[i * m + j] * (1 - u) + r[(i + 1) * m + j] * u, b = r[i * m + j + 1] * (1 - u) + r[(i + 1) * m + j + 1] * u;
                out[at(x, z)] = a * (1 - v) + b * v;
            }
        }
        return out;
    }

    /** Minimum ou maximum dans une fenêtre de (2 hx + 1) x (2 hz + 1) cases. */
    public static int[] extreme(int[] src, int hx, int hz, boolean max) {
        int[] tmp = new int[SIZE], out = new int[SIZE];
        for (int x = 0; x < N; x++) line(src, x * N, 1, hz, max, tmp);
        for (int z = 0; z < N; z++) line(tmp, z, N, hx, max, out);
        return out;
    }

    private static void line(int[] src, int start, int step, int h, boolean max, int[] out) {
        int[] queue = new int[N];
        int head = 0, tail = 0;
        for (int i = 0; i < N + h; i++) {
            if (i < N) {
                int v = src[start + i * step];
                while (tail > head && (max ? src[start + queue[tail - 1] * step] <= v : src[start + queue[tail - 1] * step] >= v)) tail--;
                queue[tail++] = i;
            }
            int c = i - h;
            if (c >= 0) {
                while (queue[head] < c - h) head++;
                out[start + c * step] = src[start + queue[head] * step];
            }
        }
    }

    /** Somme cumulée, pour compter les cases vraies d'un rectangle en une fois (voir count). */
    public static int[] sums(boolean[] mask) {
        int[] s = new int[(N + 1) * (N + 1)];
        for (int x = 0; x < N; x++) for (int z = 0, row = 0; z < N; z++) { if (mask[at(x, z)]) row++; s[(x + 1) * (N + 1) + z + 1] = s[x * (N + 1) + z + 1] + row; }
        return s;
    }

    public static int count(int[] sums, int x0, int x1, int z0, int z1) {
        x0 = Math.max(0, x0); z0 = Math.max(0, z0); x1 = Math.min(N - 1, x1) + 1; z1 = Math.min(N - 1, z1) + 1;
        return x1 <= x0 || z1 <= z0 ? 0 : sums[x1 * (N + 1) + z1] - sums[x0 * (N + 1) + z1] - sums[x1 * (N + 1) + z0] + sums[x0 * (N + 1) + z0];
    }

    /** Part de cases vraies dans une fenêtre de (2 h + 1) cases de côté. */
    public static float[] share(boolean[] mask, int h) {
        int[] s = sums(mask);
        float[] out = new float[SIZE];
        float area = (2 * h + 1) * (2 * h + 1);
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) out[at(x, z)] = count(s, x - h, x + h, z - h, z + h) / area;
        return out;
    }

    /** Distance euclidienne exacte à la case vraie la plus proche. */
    public static float[] distance(boolean[] mask) {
        float far = 1e9f;
        float[] g = new float[SIZE], out = new float[SIZE];
        for (int x = 0; x < N; x++) {
            float d = 1e5f;
            for (int z = 0; z < N; z++) { d = mask[at(x, z)] ? 0 : d + 1; g[at(x, z)] = d; }
            d = 1e5f;
            for (int z = N - 1; z >= 0; z--) { d = mask[at(x, z)] ? 0 : d + 1; if (d < g[at(x, z)]) g[at(x, z)] = d; }
        }
        int[] v = new int[N];
        double[] b = new double[N + 1];
        double[] f = new double[N];
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) { double q = g[at(x, z)]; f[x] = Math.min(far, q * q); }
            int k = 0;
            v[0] = 0; b[0] = -1e18; b[1] = 1e18;
            for (int q = 1; q < N; q++) {
                double s = cut(f, q, v[k]);
                while (s <= b[k]) { k--; s = cut(f, q, v[k]); }
                k++; v[k] = q; b[k] = s; b[k + 1] = 1e18;
            }
            k = 0;
            for (int q = 0; q < N; q++) {
                while (b[k + 1] < q) k++;
                double d = q - v[k];
                out[at(q, z)] = (float) Math.min(1e5, Math.sqrt(d * d + f[v[k]]));
            }
        }
        return out;
    }

    private static double cut(double[] f, int q, int p) { return ((f[q] + (double) q * q) - (f[p] + (double) p * p)) / (2.0 * (q - p)); }

    /** Distance en pas de 4 directions, avec un plafond. */
    public static int[] steps(boolean[] mask) {
        int[] d = new int[SIZE];
        for (int i = 0; i < SIZE; i++) d[i] = mask[i] ? 0 : 1 << 20;
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) {
            int i = at(x, z);
            if (x > 0) d[i] = Math.min(d[i], d[i - N] + 1);
            if (z > 0) d[i] = Math.min(d[i], d[i - 1] + 1);
        }
        for (int x = N - 1; x >= 0; x--) for (int z = N - 1; z >= 0; z--) {
            int i = at(x, z);
            if (x < N - 1) d[i] = Math.min(d[i], d[i + N] + 1);
            if (z < N - 1) d[i] = Math.min(d[i], d[i + 1] + 1);
        }
        return d;
    }

    /** Composantes de cases voisines pour un petit tableau : garde seulement celle qui contient la graine. */
    public static boolean[] component(boolean[] c, int nx, int nz, int seed) {
        boolean[] out = new boolean[c.length];
        int[] stack = new int[c.length];
        int n = 0;
        stack[n++] = seed; out[seed] = true;
        while (n > 0) {
            int i = stack[--n], x = i / nz, z = i % nz;
            for (int k = 0; k < 4; k++) {
                int a = x + rotX(k, 0, -1), b = z + rotZ(k, 0, -1);
                if (a < 0 || b < 0 || a >= nx || b >= nz) continue;
                int j = a * nz + b;
                if (c[j] && !out[j]) { out[j] = true; stack[n++] = j; }
            }
        }
        return out;
    }

    public static int median(int[] values, int count) {
        Arrays.sort(values, 0, count);
        return values[count / 2];
    }
}
