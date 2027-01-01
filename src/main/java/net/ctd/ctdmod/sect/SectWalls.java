package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.sect.SectGrowth.Plot;

/**
 * Une muraille calme : quelques longs pans droits ou en biais à 45 degrés, tracés bloc par bloc, avec un pilier ou une tour à chaque angle.
 * Le tracé reste toujours dehors des bâtiments, et il s'arrête aux piliers des portes.
 * Repère : l, le long de la façade du portail ; a, vers le dehors (négatif dans la secte, positif en ville).
 */
public final class SectWalls {
    /** Un pilier ou une tour. */
    public record Part(String piece, int x, int z, int turn, int y) {}

    /** Une colonne de mur : u le long du morceau (4 : pilier), v en travers (négatif dehors). */
    public record Stake(int x, int z, int u, int v, int turn, int y) {}

    private static final int CELL = 8, SIDE = 24, EDGE = 8;

    public int style;
    public final List<Stake> stakes = new ArrayList<>();
    public final List<Part> posts = new ArrayList<>();
    public final boolean[] inside = new boolean[SIZE];
    /** Longueur de chaque pan, pour les contrôles. */
    public final List<Integer> sides = new ArrayList<>();

    private final SectGrowth s;
    private final Plot gate, town;
    private final int fx, fz, lx, lz, depth;
    /** Étendue : l mini, l maxi, profondeur. Les encoches et les coins coupés sont à gauche puis à droite. */
    private int l0, l1, far;
    private final int[] notchL = new int[2], notchA = new int[2], cut = new int[2];

    private SectWalls(SectGrowth s) {
        this.s = s;
        gate = s.first("portail"); town = s.first("porte_ville");
        fx = Grid.rotX(gate.turn, 0, -1); fz = Grid.rotZ(gate.turn, 0, -1); lx = Math.abs(fz); lz = Math.abs(fx);
        depth = (town.x - gate.x) * fx + (town.z - gate.z) * fz;
    }

    static SectWalls trace(SectGrowth s, boolean town, int level, SectWalls old) {
        SectWalls sect = new SectWalls(s);
        sect.shape(false, town ? s.walls[0] : old);
        SectWalls w = sect;
        if (town) { w = new SectWalls(s); w.shape(true, old); }
        w.style = (town ? s.data.townWalls : s.data.sectWalls)[level - 1].style();
        w.build(town, sect);
        return w;
    }

    private int x(int l, int a) { return gate.x + l * lx + a * fx; }

    private int z(int l, int a) { return gate.z + l * lz + a * fz; }

    // ------------------------------------------------------------------ forme

    /** Le grand rectangle autour de tout, puis les encoches et les coins coupés là où il n'y a rien. */
    private void shape(boolean city, SectWalls old) {
        boolean[] full = new boolean[SIZE];
        for (Plot p : s.plots) {
            String n = p.module.name();
            if (p.module.town() != city || n.equals("porte_ville") || n.equals("portail") || n.equals("ferme") || p.level == 0) continue;
            fill(full, p.x0, p.x1, p.z0, p.z1);
        }
        if (!city) for (SectCourts.Court c : s.courts.list) fill(full, c.x0, c.x1, c.z0, c.z1);
        for (int i = 0; i < SIZE; i++) if (s.road[i]) full[i] = true;
        List<int[]> cells = new ArrayList<>();
        l0 = -40; l1 = 40; far = 40;
        for (int i = 0; i < SIZE; i++) {
            if (!full[i]) continue;
            int dx = i / N - gate.x, dz = i % N - gate.z, a = dx * fx + dz * fz, l = dx * lx + dz * lz;
            if (city ? a < 6 || a > depth - 6 : a > -6) continue;
            cells.add(new int[] {l, a});
            l0 = Math.min(l0, l - EDGE); l1 = Math.max(l1, l + EDGE);
            if (!city) far = Math.max(far, -a + EDGE);
        }
        if (city) { far = depth; int m = (town.x - gate.x) * lx + (town.z - gate.z) * lz; l0 = Math.min(l0, m - 48); l1 = Math.max(l1, m + 48); }
        l0 = -Math.ceilDiv(-l0, CELL) * CELL; l1 = Math.ceilDiv(l1, CELL) * CELL;
        if (!city) far = Math.ceilDiv(far, CELL) * CELL;
        if (old != null) { l0 = Math.min(l0, old.l0); l1 = Math.max(l1, old.l1); if (!city) far = Math.max(far, old.far); }   // l'enceinte ne recule jamais
        int[][] at = cells.toArray(new int[0][]);
        for (int k = 0; k < 2; k++) {
            boolean left = k == 0;
            int wide = left ? -l0 - SIDE - 8 : l1 - SIDE - 8;
            if (!city) {                                                   // l'encoche : le plus grand coin vide au fond de la secte
                int best = 1500;
                for (int w = SIDE; w <= wide; w += CELL) {
                    int free = far - SIDE - 8;
                    for (int[] c : at) if ((left ? c[0] - l0 : l1 - c[0]) < w + EDGE) free = Math.min(free, far + c[1] - EDGE);
                    free = free / CELL * CELL;
                    if (free >= SIDE && w * free > best) { best = w * free; notchL[k] = w; notchA[k] = free; }
                }
            }
            int far0 = Math.min(40, Math.min(wide - notchL[k], (city ? depth : far) - notchA[k] - 2 * SIDE)), room = far0;
            for (int[] c : at) {                                           // le coin coupé à 45 degrés
                int dl = (left ? c[0] - l0 : l1 - c[0]), da = city ? depth - c[1] : far + c[1];
                if (notchL[k] > 0 && dl < notchL[k]) continue;
                room = Math.min(room, dl - notchL[k] + da - (int) (EDGE * 1.4));
            }
            cut[k] = room >= 18 ? room / 2 * 2 : 0;
        }
    }

    private static void fill(boolean[] full, int x0, int x1, int z0, int z1) {
        for (int x = Math.max(0, x0); x <= Math.min(N - 1, x1); x++) java.util.Arrays.fill(full, at(x, Math.max(0, z0)), at(x, Math.min(N - 1, z1)) + 1, true);
    }

    /** Les angles de l'enceinte, du portail vers la droite puis tout autour. */
    private List<int[]> corners(boolean city, SectWalls sect) {
        List<int[]> p = new ArrayList<>();
        if (city) {
            if (l1 > sect.l1) p.add(new int[] {sect.l1, 0});
            p.add(new int[] {l1, 0});
            if (cut[1] > 0) { p.add(new int[] {l1, depth - cut[1]}); p.add(new int[] {l1 - cut[1], depth}); } else p.add(new int[] {l1, depth});
            if (cut[0] > 0) { p.add(new int[] {l0 + cut[0], depth}); p.add(new int[] {l0, depth - cut[0]}); } else p.add(new int[] {l0, depth});
            p.add(new int[] {l0, 0});
            if (l0 < sect.l0) p.add(new int[] {sect.l0, 0});
            return p;
        }
        p.add(new int[] {l1, 0});
        back(p, 1, l1, -1);
        back(p, 0, l0, 1);
        p.add(new int[] {l0, 0});
        return p;
    }

    private void back(List<int[]> p, int k, int edge, int in) {
        int n = p.size();
        int inner = edge + in * notchL[k];
        if (notchL[k] > 0) { p.add(new int[] {edge, -far + notchA[k]}); p.add(new int[] {inner, -far + notchA[k]}); }
        if (cut[k] > 0) { p.add(new int[] {inner, -far + cut[k]}); p.add(new int[] {inner + in * cut[k], -far}); } else p.add(new int[] {inner, -far});
        if (k == 0) java.util.Collections.reverse(p.subList(n, p.size()));
    }

    private boolean holds(boolean city, int l, int a) {
        if (l < l0 || l > l1 || (city ? a <= 0 || a > depth : a > 0 || a < -far)) return false;
        for (int k = 0; k < 2; k++) {
            int dl = k == 0 ? l - l0 : l1 - l, da = city ? depth - a : far + a;
            if (dl < notchL[k] && da < notchA[k]) return false;
            if (cut[k] > 0 && dl >= notchL[k] && dl - notchL[k] + da < cut[k]) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ tracé

    private void build(boolean city, SectWalls sect) {
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) inside[i] = holds(city, (x - gate.x) * lx + (z - gate.z) * lz, (x - gate.x) * fx + (z - gate.z) * fz);
        List<int[]> p = corners(city, sect);
        Map<Integer, Stake> best = new HashMap<>();
        int n = p.size();
        for (int i = 0; i < (city ? n - 1 : n); i++) side(p.get(i), p.get((i + 1) % n), city, best);
        stakes.addAll(best.values());
        for (int i = city ? 1 : 0; i < (city ? n - 1 : n); i++) {
            int[] c = p.get(i);
            int x = x(c[0], c[1]), z = z(c[0], c[1]);
            if (Grid.in(x, z)) posts.add(new Part(style == 3 ? "tour_3" : "pilier_2", x, z, 0, ground(x, z, 3)));
        }
    }

    private int ground(int x, int z, int r) {
        int[] h = new int[(2 * r + 1) * (2 * r + 1)];
        int n = 0;
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (Grid.in(x + a, z + b)) { int i = at(x + a, z + b); h[n++] = s.water[i] ? s.waterTop[i] : s.height[i]; }
        return n == 0 ? 0 : Grid.median(h, n);
    }

    /** Un pan, morceau par morceau. Une ouverture reste libre entre les piliers de chaque porte. */
    private void side(int[] from, int[] to, boolean city, Map<Integer, Stake> best) {
        double x0 = x(from[0], from[1]), z0 = z(from[0], from[1]), x1 = x(to[0], to[1]), z1 = z(to[0], to[1]), length = Math.hypot(x1 - x0, z1 - z0);
        if (length < 1) return;
        sides.add((int) Math.round(length));
        double ux = (x1 - x0) / length, uz = (z1 - z0) / length, vx = -uz, vz = ux;
        int tx = (int) Math.round((x0 + x1) / 2 + vx * 6), tz = (int) Math.round((z0 + z1) / 2 + vz * 6);
        if (!Grid.in(tx, tz) || !inside[at(tx, tz)]) { vx = -vx; vz = -vz; }          // v positif : vers l'intérieur
        int turn = 0;
        double most = -9;
        for (int t = 0; t < 4; t++) { double d = -vx * Grid.rotX(t, 0, -1) - vz * Grid.rotZ(t, 0, -1); if (d > most + 1e-6) { most = d; turn = t; } }
        int spans = (int) Math.ceil(length / 8) + 1;
        int[] y = new int[spans];
        for (int k = 0; k < spans; k++) { double d = Math.min(length, k * 8 + 3); y[k] = ground((int) Math.round(x0 + ux * d), (int) Math.round(z0 + uz * d), 3); }
        for (int pass = 0; pass < 2; pass++) for (int k = 1; k + 1 < spans; k++) y[k] = (y[k - 1] + 2 * y[k] + y[k + 1] + 2) / 4;   // la crête reste calme
        for (Plot g : new Plot[] {gate, town}) for (int k = 0; k < spans; k++) {   // contre une porte, le mur est à la hauteur de la porte, puis il descend ou monte peu à peu
            double d = Math.min(length, k * 8 + 3), gap = Math.hypot(x0 + ux * d - g.x, z0 + uz * d - g.z) - s.pillars(g) - 8, turnAway = Math.abs((g.x - x0) * vx + (g.z - z0) * vz);
            if (turnAway > 4 || gap > 40) continue;
            int slack = (int) Math.max(0, Math.ceil(gap / 4));
            y[k] = Math.max(g.y - slack, Math.min(g.y + slack, y[k]));
        }
        int reach = style == 3 ? 3 : 1;
        for (int x = (int) Math.min(x0, x1) - 4; x <= Math.max(x0, x1) + 4; x++) for (int z = (int) Math.min(z0, z1) - 4; z <= Math.max(z0, z1) + 4; z++) {
            if (!Grid.in(x, z)) continue;
            double along = (x - x0) * ux + (z - z0) * uz, across = (x - x0) * vx + (z - z0) * vz;
            int d = (int) Math.round(along), v = (int) Math.round(across);
            if (d < 0 || d > Math.round(length) || Math.abs(v) > reach) continue;
            int i = at(x, z), k = Math.min(spans - 1, d / 8), u = d % 8 == 7 ? 4 : d % 8 - 3;
            if (open(x, z)) continue;
            Stake old = best.get(i);
            if (old == null || Math.abs(v) < Math.abs(old.v)) best.put(i, new Stake(x, z, u, v, turn, y[k]));
        }
        if (style == 2) for (int d = 16; d < length - 8; d += 16) {
            int x = (int) Math.round(x0 + ux * d), z = (int) Math.round(z0 + uz * d);
            boolean clear = Grid.in(x, z);
            for (int a = -3; clear && a <= 3; a++) for (int b = -3; b <= 3; b++) if (!Grid.in(x + a, z + b) || open(x + a, z + b)) clear = false;
            if (clear) posts.add(new Part("pilier_2", x, z, turn, y[Math.min(spans - 1, d / 8)]));
        }
    }

    /** Vrai dans l'ouverture d'une porte, piliers compris : le mur s'arrête là où le bâtiment de la porte commence. */
    private boolean open(int x, int z) {
        for (Plot g : new Plot[] {gate, town}) {
            int l = Math.abs((x - g.x) * lx + (z - g.z) * lz), a = Math.abs((x - g.x) * fx + (z - g.z) * fz);
            if (a <= 14 && l < s.pillars(g)) return true;
        }
        return false;
    }
}
