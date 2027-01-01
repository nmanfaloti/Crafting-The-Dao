package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Le dernier palier : cinq îles volantes derrière la secte. La grande porte la pagode, les autres l'entourent.
 * Elles se placent une seule fois, au-dessus de tout ce qui est déjà construit, puis elles arrivent une par une.
 */
final class SectSky {
    /** Hauteur voulue au-dessus du grand hall, vide gardé au-dessus des toits, et plafond du pont de la grande île (la pagode fait 75 blocs). */
    private static final int RISE = 80, CLEAR = 8, DECK = 240;
    /** Pente d'un chemin : un peu moins d'un demi-bloc par bloc, pour monter sans sauter. */
    private static final double SLOPE = .45;

    /** Les deux îles dessinées ici, sans bâtiment du catalogue. */
    private static final String LAKE = "lac", TRIAL = "épreuve";

    /** u, v : place autour de la grande île (v vers l'arrière). up : hauteur en plus. flat : rayon pavé. */
    private record Model(String title, String piece, int level, int u, int v, int up, int rx, int rz, int depth, int peaks, int flat, int trees) {}

    private static final Model[] MODELS = {
        new Model("La grande île et sa pagode", "pagode", 1, 0, 0, 0, 45, 38, 56, 6, 24, 7),
        new Model("L'île de la méditation", "meditation", 2, 118, -32, -8, 27, 25, 36, 5, 18, 5),
        new Model("L'île du lac et sa cascade", LAKE, 0, -126, -40, -16, 36, 34, 42, 6, 0, 7),
        new Model("L'île de l'épreuve céleste", TRIAL, 0, 76, 62, 24, 30, 29, 38, 5, 22, 5),
        new Model("L'île des formations", "formations", 1, -82, 56, 22, 26, 24, 36, 4, 17, 3)};

    /** Petits rochers qui flottent : île qui les amène, place, hauteur, rayon. */
    private static final int[][] SHARDS = {{0, -66, 27, -14, 5}, {0, 72, 4, -20, 6}, {1, 172, 2, 14, 6}, {1, 89, 14, 20, 4}, {2, -94, -8, 12, 5}, {2, -161, 12, 2, 6}, {3, 22, 88, 46, 5}, {4, -36, 77, 40, 6}};

    private final SectPainter paint;
    private final SectGrowth s;
    private final List<Isle> isles = new ArrayList<>();
    private int raised, turn, side, midX, midZ, deck;
    private int[] top;
    /** Le pied de l'escalier du ciel, pour les contrôles. */
    int foot = -1;

    SectSky(SectPainter paint, SectGrowth s) { this.paint = paint; this.s = s; }

    // ------------------------------------------------------------------ une île

    /** La forme d'une île, dans son propre repère : épaisseur sous le sol et relief du dessus. */
    private final class Isle {
        final Model m;
        final int half;
        final int[] low, crest;
        final float[] rim, fine;
        final float[] coarse;
        int x, y, z;

        Isle(Model m, long seed) {
            this.m = m; half = (int) (Math.max(m.rx, m.rz) * 1.35) + 3;
            int w = 2 * half + 1;
            low = new int[w * w]; crest = new int[w * w]; rim = new float[w * w]; fine = new float[w * w]; coarse = new float[w * w];
            Random q = new Random(seed);
            double[] ph = new double[6];
            for (int i = 0; i < 6; i++) ph[i] = q.nextDouble() * Math.PI * 2;
            double[][] cones = new double[m.peaks][];
            for (int i = 0; i < m.peaks; i++) {
                double a = Math.PI * 2 * i / Math.max(1, m.peaks - 1) + ph[5], e = .36 + .26 * q.nextDouble();
                cones[i] = i == 0 ? new double[] {.06 * m.rx, -.05 * m.rz, m.depth, .40 * m.rx} : new double[] {Math.cos(a) * m.rx * e, Math.sin(a) * m.rz * e, m.depth * (.5 + .3 * q.nextDouble()), m.rx * (.17 + .1 * q.nextDouble())};
            }
            float[] n1 = Grid.noise(seed, 9), n2 = Grid.noise(seed + 1, 4), n3 = Grid.noise(seed + 2, 2);
            for (int a = -half; a <= half; a++) for (int b = -half; b <= half; b++) {
                int i = cell(a, b), k = at(a + half, b + half);
                double g = Math.atan2(b / (double) m.rz, a / (double) m.rx);
                double edge = 1 + .10 * Math.sin(2 * g + ph[0]) + .075 * Math.sin(3 * g + ph[1]) + .05 * Math.sin(5 * g + ph[2]) + .035 * Math.sin(9 * g + ph[3]);
                double r = Math.hypot(a / (double) m.rx, b / (double) m.rz) / edge + .05 * (n2[k] - .5), t = 1 - r;
                rim[i] = (float) t; fine[i] = n2[k]; coarse[i] = n1[k];
                if (t <= 0) continue;
                double o = Math.max(0, (r - .62) / .38);
                crest[i] = (int) Math.round(Math.max(0, n1[k] - .5) * 28 * o * (1 - o) - 1.6 * o * o * o + (n2[k] - .5) * 1.5 * Math.min(1, o * 3));
                double body = .60 * m.depth * Math.pow(t, .62) * (.72 + .56 * n1[k]) * (.82 + .18 * Math.abs(Math.sin(g * 7 + ph[4] + 3 * n1[k]))), cone = 0;
                for (double[] c : cones) cone = Math.max(cone, c[2] * Math.pow(Math.max(0, 1 - Math.hypot(a - c[0], b - c[1]) / c[3] * (.86 + .3 * n2[k])), .72));
                double d = Math.max(body, cone) + 2;
                if (cone <= body) d = Math.floor(d / 5) * 5 + Math.min(d % 5, 2.2);          // gradins de roche
                low[i] = Math.max(2, (int) Math.round(d + n3[k] * 2));
            }
        }

        int cell(int a, int b) { return (a + half) * (2 * half + 1) + b + half; }

        boolean on(int a, int b) { return Math.abs(a) <= half && Math.abs(b) <= half && rim[cell(a, b)] > 0; }

        /** Le dernier endroit solide dans cette direction du monde. */
        int[] edge(double angle) {
            for (double r = half; r > 0; r -= .5) {
                int a = (int) Math.round(Math.cos(angle) * r), b = (int) Math.round(Math.sin(angle) * r);
                if (on(a, b) && rim[cell(a, b)] > .05) return new int[] {a, b};
            }
            return new int[] {0, 0};
        }

        /** Une allée plate et pavée jusqu'au bord. */
        final List<int[]> lanes = new ArrayList<>();

        void lane(int[] to) {
            double n = Math.max(1, Math.hypot(to[0], to[1]) * 2);
            for (int i = 0; i <= n; i++) {
                int a = (int) Math.round(to[0] * i / n), b = (int) Math.round(to[1] * i / n);
                for (int p = -2; p <= 2; p++) for (int q = -2; q <= 2; q++) if (on(a + p, b + q)) { crest[cell(a + p, b + q)] = 0; if (Math.abs(p) < 2 && Math.abs(q) < 2) lanes.add(new int[] {a + p, b + q}); }
            }
        }
    }

    /** La même île quand la secte regarde à l'est ou à l'ouest. */
    private static Model turned(Model m, int turn) { return turn % 2 == 0 ? m : new Model(m.title, m.piece, m.level, m.u, m.v, m.up, m.rz, m.rx, m.depth, m.peaks, m.flat, m.trees); }

    /** La façade d'une petite île regarde la grande. */
    private int facing(Isle i) {
        int dx = isles.get(0).x - i.x, dz = isles.get(0).z - i.z;
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
    }

    private int worldX(int u, int v) { return midX + Grid.rotX(turn, u * side, v); }

    private int worldZ(int u, int v) { return midZ + Grid.rotZ(turn, u * side, v); }

    // ------------------------------------------------------------------ la place

    /** Ce qui dépasse le plus haut dans chaque case : roche, arbres et toits. */
    private int[] skyline() {
        int[] out = paint.crowns();
        paint.each((key, name) -> { if (!name.endsWith("air") && !name.startsWith("minecraft:light")) out[key % SIZE] = Math.max(out[key % SIZE], SectPainter.keyY(key)); });
        return out;
    }

    private boolean choose() {
        top = skyline();
        SectGrowth.Plot hall = s.first("hall");
        turn = hall.turn;
        for (int i = 0; i < MODELS.length; i++) isles.add(new Isle(turned(MODELS[i], turn), 17 + i * 11 + s.veinX * 31L + s.veinZ));
        boolean[] keep = new boolean[SIZE];                                  // jamais au-dessus du grand hall, de l'esplanade ni du portail
        for (String n : new String[] {"hall", "place", "portail"}) {
            SectGrowth.Plot p = s.first(n);
            if (p != null) for (int x = p.x0 - 3; x <= p.x1 + 3; x++) for (int z = p.z0 - 3; z <= p.z1 + 3; z++) if (Grid.in(x, z)) keep[at(x, z)] = true;
        }
        double best = 1e9;
        int[] pick = null;
        for (int far = 110; far <= 330; far += 8) for (int la = -120; la <= 120; la += 12) for (int m = -1; m <= 1; m += 2) {
            side = m; midX = hall.x + Grid.rotX(turn, la, far); midZ = hall.z + Grid.rotZ(turn, la, far);
            int need = hall.y + RISE;
            double cost = Math.abs(la) * .6 + Math.abs(far - 230) * .25;
            for (Isle i : isles) {
                int x = worldX(i.m.u, i.m.v), z = worldZ(i.m.u, i.m.v);
                if (x < i.half || z < i.half || x >= N - i.half || z >= N - i.half) { need = 999; break; }
                for (int a = -i.half; a <= i.half && need < 999; a += 2) for (int b = -i.half; b <= i.half; b += 2) {
                    int c = i.cell(a, b), g = at(x + a, z + b);
                    if (i.rim[c] <= 0) continue;
                    if (keep[g]) { need = 999; break; }
                    need = Math.max(need, top[g] + CLEAR + i.low[c] - i.m.up);
                    if (s.taken[g]) cost += .02;
                }
                if (need == 999) break;
            }
            if (need > DECK) continue;
            cost += need - hall.y - RISE;
            if (cost < best) { best = cost; pick = new int[] {midX, midZ, m, need}; }
        }
        if (pick == null) { isles.clear(); return false; }
        midX = pick[0]; midZ = pick[1]; side = pick[2]; deck = pick[3];
        for (Isle i : isles) { i.x = worldX(i.m.u, i.m.v); i.z = worldZ(i.m.u, i.m.v); i.y = deck + i.m.up; }
        return true;
    }

    /** Fait arriver l'île suivante. Renvoie son nom, ou null quand il n'y en a plus. */
    String raise() {
        if (raised == 0 && (s.rank() < 3 || !choose())) { raised = MODELS.length; s.alerts.merge("pas d'îles volantes ici", 1, Integer::sum); }
        if (raised >= isles.size()) return null;
        Isle i = isles.get(raised), main = isles.get(0);
        if (raised == 0) {
            i.lane(new int[] {0, 0});
            Path stair = stair(main);
            if (stair != null) i.lane(main.edge(stair.angle));
            build(i);
            if (stair != null) { foot = stair.foot; lay(stair, 2, true); } else s.alerts.merge("grande île sans escalier", 1, Integer::sum);
        } else {
            int t = facing(i);
            int[] q = i.edge(Math.atan2(Grid.rotZ(t, 0, -1), Grid.rotX(t, 0, -1)));   // le pont arrive devant la façade
            int[] p = main.edge(Math.atan2(i.z + q[1] - main.z, i.x + q[0] - main.x));
            i.lane(q);
            build(i);
            bridge(main, p);
            Path path = arc(main.x + p[0], main.z + p[1], main.y + 1, i.x + q[0], i.z + q[1], i.y + 1);
            lay(path, 2, i.m.up > 0);
        }
        for (int k = 0; k < SHARDS.length; k++) if (SHARDS[k][0] == raised) shard(SHARDS[k], k);
        return MODELS[raised++].title;
    }

    // ------------------------------------------------------------------ la roche

    private static final String[] BRICKS = {"stone_bricks", "stone_bricks", "polished_andesite", "stone_bricks", "andesite", "mossy_stone_bricks"};

    private void pave(int x, int y, int z) { paint.put(x, y, z, BRICKS[SectPainter.hash(x, z, 11) % BRICKS.length]); }

    private void rock(Isle i, Random r) {
        for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {
            if (!i.on(a, b)) continue;
            int c = i.cell(a, b), x = i.x + a, z = i.z + b, high = i.y + i.crest[c], base = i.y - i.low[c];
            for (int y = base; y <= high; y++) {
                double f = (high - y + (i.fine[c] - .5) * 5 + (i.coarse[c] - .5) * 6) / i.m.depth;
                int g = r.nextInt(100);
                String n;
                if (y == high) n = i.rim[c] > .045 || g < 60 ? "grass_block" : "moss_block";
                else if (y > high - 3) n = g < 75 ? "dirt" : "rooted_dirt";
                else if (f < .16) n = g < 70 ? "stone" : "andesite";
                else if (f < .24) n = g < 20 ? "polished_andesite" : g < 75 ? "andesite" : "stone";
                else if (f < .42) n = g < 75 ? "stone" : g < 90 ? "cobblestone" : "mossy_cobblestone";
                else if (f < .56) n = g < 80 ? "tuff" : "stone";
                else if (f < .72) n = g < 35 ? "deepslate[axis=y]" : "tuff";
                else n = g < 45 ? "deepslate[axis=y]" : g < 70 ? "cobbled_deepslate" : "tuff";
                paint.put(x, y, z, n);
            }
            int g = r.nextInt(100);
            if (i.rim[c] < .09 && g < 11) { int l = 1 + r.nextInt(6); for (int k = 1; k <= l; k++) paint.put(x, base - k, z, k == l ? "cave_vines[age=25,berries=true]" : "cave_vines_plant[berries=" + (r.nextInt(4) == 0) + "]"); }
            else if (g < 15) paint.put(x, base - 1, z, "hanging_roots");
            else if (g < 20 && i.low[c] > i.m.depth / 2) paint.put(x, base - 1, z, "pointed_dripstone[vertical_direction=down,thickness=tip]");
        }
    }

    /** La veine d'énergie : des cristaux clairs accrochés sous l'île, qui éclairent la roche. */
    private void crystals(Isle i, Random r) {
        for (int k = 0; k < Math.max(3, i.m.rx / 6); k++) {
            double g = r.nextDouble() * Math.PI * 2, e = .25 + .45 * r.nextDouble();
            int a = (int) (Math.cos(g) * i.m.rx * e), b = (int) (Math.sin(g) * i.m.rz * e), l = 4 + r.nextInt(3 + i.m.depth / 7);
            if (!i.on(a, b)) continue;
            int base = i.y - i.low[i.cell(a, b)];
            for (int c = -2; c < l; c++) for (int p = -2; p <= 2; p++) for (int q = -2; q <= 2; q++)
                if (Math.hypot(p, q) <= 1.9 * (1 - Math.max(c, 0) / (double) l)) paint.put(i.x + a + p, base - c, i.z + b + q, p == 0 && q == 0 ? "sea_lantern" : r.nextInt(100) < 45 ? "light_blue_stained_glass" : "packed_ice");
        }
    }

    private void shard(int[] d, int k) {
        Isle i = new Isle(new Model("", "", 0, 0, 0, 0, d[4], Math.max(3, d[4] - 1), (int) (d[4] * 2.1), 1, 0, 0), 60 + k);
        i.x = worldX(d[1], d[2]); i.z = worldZ(d[1], d[2]); i.y = deck + d[3];
        if (i.x < 12 || i.z < 12 || i.x >= N - 12 || i.z >= N - 12) return;
        for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) if (i.on(a, b) && top[at(i.x + a, i.z + b)] + 5 > i.y - i.low[i.cell(a, b)]) return;
        rock(i, new Random(k));
        if (d[4] > 4) paint.piece("prunier", 1, i.x, i.y, i.z, 0);
        paint.put(i.x + 1, i.y + 3, i.z + 2, "light[level=15]");
    }

    // ------------------------------------------------------------------ ce qu'elle porte

    private void build(Isle i) {
        Random r = new Random(i.m.rx * 131L + s.veinX);
        boolean lake = i.m.piece.equals(LAKE), trial = i.m.piece.equals(TRIAL);
        Lake water = lake ? new Lake(i) : null;
        rock(i, r);
        crystals(i, r);
        int f = i.m.flat;
        for (int a = -f; a <= f; a++) for (int b = -f; b <= f; b++) {
            double d = Math.hypot(a, b);
            if (d > f + .3 || !i.on(a, b)) continue;
            for (int y = 1; y < 6; y++) paint.put(i.x + a, i.y + y, i.z + b, "air");
            if (d > f - 1) paint.put(i.x + a, i.y, i.z + b, "polished_blackstone_bricks"); else pave(i.x + a, i.y, i.z + b);
        }
        if (!lake) for (int[] l : i.lanes) pave(i.x + l[0], i.y, i.z + l[1]);
        boolean[] busy = new boolean[i.low.length];
        for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) if (f > 0 && (trial ? Math.hypot(a, b) : Math.max(Math.abs(a), Math.abs(b))) <= f + 1) busy[i.cell(a, b)] = true;
        for (int[] l : i.lanes) for (int p = -2; p <= 2; p++) for (int q = -2; q <= 2; q++) if (i.on(l[0] + p, l[1] + q)) busy[i.cell(l[0] + p, l[1] + q)] = true;
        if (lake) water.draw(busy, r);
        else if (trial) trial(i);
        else {
            int t = i == isles.get(0) ? turn : facing(i);
            paint.piece(i.m.piece, i.m.level, i.x, i.y, i.z, t);
        }
        plant(i, busy, r);
        for (int a = -i.half + 4; a <= i.half; a += 7) for (int b = -i.half + 4; b <= i.half; b += 7) if (i.on(a, b)) paint.glow(i.x + a, i.y + i.crest[i.cell(a, b)] + 2, i.z + b);
    }

    private static final String[] STONES = {"stone", "andesite", "stone", "mossy_cobblestone", "tuff", "andesite"};

    /** Un rocher arrondi, posé dans le sol. */
    private void boulder(Isle i, boolean[] busy, int a, int b, double size, Random r) {
        int n = (int) Math.ceil(size), kind = r.nextInt(STONES.length);
        for (int p = -n; p <= n; p++) for (int q = -n; q <= n; q++) {
            double d = Math.hypot(p, q * (.85 + .3 * r.nextDouble())) / size;
            if (d >= 1 || !i.on(a + p, b + q) || busy[i.cell(a + p, b + q)]) continue;
            int c = i.cell(a + p, b + q), high = (int) Math.round(size * 1.15 * Math.sqrt(1 - d * d));
            for (int y = 0; y <= high; y++) paint.put(i.x + a + p, i.y + i.crest[c] + y, i.z + b + q, STONES[(kind + r.nextInt(2)) % STONES.length]);
            if (high > 0 && r.nextInt(3) == 0) paint.put(i.x + a + p, i.y + i.crest[c] + high + 1, i.z + b + q, "moss_carpet");
        }
    }

    /** Jamais un rocher seul : un grand et deux petits serrés contre lui. */
    private void rocks(Isle i, boolean[] busy, int a, int b, double size, Random r) {
        double g = r.nextDouble() * Math.PI * 2;
        boulder(i, busy, a, b, size, r);
        for (int k = 1; k <= 2; k++) { double e = g + k * 1.7; boulder(i, busy, a + (int) Math.round(Math.cos(e) * size * 1.25), b + (int) Math.round(Math.sin(e) * size * 1.25), size * (.45 + .2 * r.nextDouble()), r); }
    }

    private void plant(Isle i, boolean[] busy, Random r) {
        for (int k = 0, n = i.m.rx / 4; k < n; k++) {
            int[] e = i.edge(Math.PI * 2 * (k + .8 * r.nextDouble()) / n);
            double in = .78 + .14 * r.nextDouble();
            rocks(i, busy, (int) (e[0] * in), (int) (e[1] * in), 1.5 + 1.3 * r.nextDouble(), r);
        }
        List<int[]> trees = new ArrayList<>();
        for (int k = 0; k < 1500 && trees.size() < i.m.trees; k++) {
            double g = r.nextDouble() * Math.PI * 2, e = .5 + .4 * r.nextDouble();
            int a = (int) (Math.cos(g) * i.m.rx * e), b = (int) (Math.sin(g) * i.m.rz * e);
            if (!i.on(a, b) || i.rim[i.cell(a, b)] < .1 || busy[i.cell(a, b)] || i.lanes.stream().anyMatch(l -> Math.hypot(l[0] - a, l[1] - b) < 6) || trees.stream().anyMatch(t -> Math.hypot(t[0] - a, t[1] - b) < 9)) continue;
            trees.add(new int[] {a, b});
            paint.piece("prunier", i.m.rx > 20 && trees.size() % 3 == 0 ? 2 : 1, i.x + a, i.y + i.crest[i.cell(a, b)], i.z + b, r.nextInt(4));
        }
        for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {
            int c = i.cell(a, b), y = i.y + i.crest[c] + 1, g = r.nextInt(100);
            if (!i.on(a, b) || busy[c] || paint.solid(i.x + a, y, i.z + b)) continue;
            if (g < 20) paint.put(i.x + a, y, i.z + b, "short_grass");
            else if (g < 23) paint.put(i.x + a, y, i.z + b, "fern");
            else if (g < 26) paint.put(i.x + a, y, i.z + b, "pink_petals[flower_amount=4]");
        }
    }

    // ------------------------------------------------------------------ l'île du lac

    /**
     * Le lac : des rives irrégulières, une source cachée dans une rocaille, un ruisseau qui tourne avec une marche,
     * et une chute qui passe entre deux rochers et s'élargit en tombant. Un pont en zigzag mène au kiosque.
     */
    private final class Lake {
        final Isle i;
        final int[] lane, back;
        /** Profondeur d'eau (0 : sec), distance à l'eau, cases du bas du ruisseau. */
        final int[] deep, near;
        final boolean[] lower, stony;
        int[] way;
        int off, last, step = 999, pool = Integer.MIN_VALUE;
        boolean wide;

        Lake(Isle i) {
            this.i = i;
            int t = facing(i), n = i.low.length;
            deep = new int[n]; near = new int[n]; lower = new boolean[n]; stony = new boolean[n];
            lane = new int[] {Grid.rotX(t, 0, -1), Grid.rotZ(t, 0, -1)};
            outlet();
            back = way != null && way[0] == -lane[0] && way[1] == -lane[1] ? new int[] {lane[1], lane[0]} : new int[] {-lane[0], -lane[1]};
            shape();
        }

        /** Case à q pas dans une direction et k pas de côté. */
        int a(int[] d, int q, int k) { return d[0] * q + d[1] * k; }

        int b(int[] d, int q, int k) { return d[1] * q + d[0] * k; }

        /** Cherche un bord d'où l'eau peut tomber jusqu'à un endroit libre. */
        private void outlet() {
            int[][] ways = {{Grid.rotX(turn, 0, -1), Grid.rotZ(turn, 0, -1)}, {Grid.rotX(turn, -side, 0), Grid.rotZ(turn, -side, 0)}, {Grid.rotX(turn, side, 0), Grid.rotZ(turn, side, 0)}, {Grid.rotX(turn, 0, 1), Grid.rotZ(turn, 0, 1)}};
            for (int size : new int[] {6, 4}) for (int[] w : ways) {
                if (w[0] == lane[0] && w[1] == lane[1]) continue;
                for (int o : new int[] {3, -3, 0, 7, -7, 11, -11}) {
                    int end = 999;
                    for (int k = -3; k <= 6; k++) { int q = i.half; while (q > 0 && (!i.on(a(w, q, o + k), b(w, q, o + k)) || i.rim[i.cell(a(w, q, o + k), b(w, q, o + k))] < .03)) q--; end = Math.min(end, q); }
                    int fx = i.x + a(w, end, o), fz = i.z + b(w, end, o);
                    if (end < 24 || !Grid.in(fx + w[0] * 9, fz + w[1] * 9) || !Grid.in(fx - 9, fz - 9) || !Grid.in(fx + 9, fz + 9)) continue;
                    pool = paint.pool(fx, fz, size);
                    if (pool == Integer.MIN_VALUE) continue;
                    way = w; off = o; last = end - 1; wide = size == 6 && !s.water[at(fx, fz)];
                    return;
                }
            }
            s.alerts.merge("cascade sans place", 1, Integer::sum);
        }

        private boolean room(int a, int b) {
            for (int p = -2; p <= 2; p++) for (int q = -2; q <= 2; q++) if (!i.on(a + p, b + q)) return false;
            return i.low[i.cell(a, b)] >= 5;
        }

        private void shape() {
            // chaque anse est un rond décalé ; la presqu'île enlève de l'eau
            int[] o = way == null ? back : way;
            int turnA = -(lane[0] + back[0]), turnB = -(lane[1] + back[1]);
            if (turnA == 0 && turnB == 0) { turnA = lane[1]; turnB = lane[0]; }
            double[][] coves = {{0, 0, 11}, {back[0] * 8 + back[1] * 4, back[1] * 8 + back[0] * 4, 7.5}, {o[0] * 10, o[1] * 10, 7}, {-turnA * 12, -turnB * 12, 5.5}, {lane[0] * 7 + lane[1] * 9, lane[1] * 7 + lane[0] * 9, 6}};
            double[] land = {lane[0] * 9 - lane[1] * 9, lane[1] * 9 - lane[0] * 9, 5};
            if (way != null) step = Math.max(20, (last + 16) / 2);
            for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {
                if (!i.on(a, b)) continue;
                int c = i.cell(a, b), lq = a * lane[0] + b * lane[1], lk = a * lane[1] + b * lane[0], rq = a * back[0] + b * back[1], rk = a * back[1] + b * back[0];
                double best = -9;
                for (double[] v : coves) best = Math.max(best, v[2] - Math.hypot(a - v[0], b - v[1]));
                best = Math.min(best, Math.hypot(a - land[0], b - land[1]) - land[2]) + (i.fine[c] - .5) * 4.5 + (i.coarse[c] - .5) * 3;
                boolean wet = best > 0 || Math.max(Math.abs(a), Math.abs(b)) <= 5 || rq >= 6 && rq <= 11 && Math.abs(rk) <= 3;
                if (lq >= 13 && Math.abs(lk) <= 3) wet = false;
                if (rq >= 12 && rq <= 22 && crag(rq, rk) > 0) { stony[c] = true; wet = rq == 12 && rk >= -2 && rk <= 0; }
                if (way != null && a * way[0] + b * way[1] >= step - 2) wet = false;
                if (wet && room(a, b)) deep[c] = 1;
            }
            if (way != null) stream();
            distance();
            for (int c = 0; c < deep.length; c++) if (deep[c] > 0 && !lower[c]) { int d = -near[c]; deep[c] = Math.max(1, Math.min(i.low[c] - 3, d < 2 ? 1 : d < 4 ? 2 : d < 6 ? 3 : 4)); }
            for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {                 // le sol ondule, puis descend vers l'eau
                if (!i.on(a, b)) continue;
                int c = i.cell(a, b);
                if (deep[c] > 0) { i.crest[c] = lower[c] ? -1 : 0; continue; }
                if (i.rim[c] > .16) i.crest[c] += (int) Math.round(Math.max(0, i.coarse[c] - .42) * 8 * Math.min(1, (i.rim[c] - .16) * 6) + (i.fine[c] - .5) * 1.6);
                if (near[c] <= 4) i.crest[c] = Math.max(0, Math.min(i.crest[c], near[c] / 2));
                if (stony[c]) i.crest[c] = 0;
                if (near[c] > 4 && i.crest[c] < -2) i.crest[c] = -2;
            }
            for (int[] l : i.lanes) for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) if (i.on(l[0] + p, l[1] + q) && deep[i.cell(l[0] + p, l[1] + q)] == 0) i.crest[i.cell(l[0] + p, l[1] + q)] = 0;
        }

        /** Le ruisseau : largeur changeante, deux courbes, une marche d'un bloc, et l'encoche d'où l'eau tombe. */
        private void stream() {
            for (int q = 8; q <= last; q++) {
                double t = Math.min(1, (q - 8) / (double) (last - 10)), mid = off * t * t * (3 - 2 * t) + 3.4 * Math.sin(Math.PI * 2 * t) * (1 - t * .4), half = 1.1 + .8 * Math.sin(q * .9 + i.x);
                for (int k = -16; k <= 16; k++) {
                    boolean wet = q > last - 3 ? k >= off - 1 && k <= off + (wide ? 4 : 1) && (q < last || k <= off + 1 || k == off + 4) : Math.abs(k - mid) <= half;
                    int a = a(way, q, k), b = b(way, q, k);
                    if (!wet || !i.on(a, b)) continue;
                    int c = i.cell(a, b);
                    deep[c] = 1; stony[c] = false; lower[c] = q >= step; i.low[c] = Math.max(i.low[c], 4);
                    for (int p = -1; p <= 1; p++) for (int h = -1; h <= 1; h++) if (i.on(a + p, b + h)) { int o = i.cell(a + p, b + h); i.low[o] = Math.max(i.low[o], 4); }
                }
            }
            for (int q = last + 1; q <= i.half; q++) for (int k = -1; k <= 4; k++) if (k < 2 || k == 4 && wide) {
                int a = a(way, q, off + k), b = b(way, q, off + k);
                if (i.on(a, b)) i.rim[i.cell(a, b)] = 0;
            }
        }

        /** near : positif au sec, négatif dans l'eau. */
        private void distance() {
            int w = 2 * i.half + 1;
            for (int sign = -1; sign <= 1; sign += 2) {
                java.util.ArrayDeque<Integer> line = new java.util.ArrayDeque<>();
                boolean[] seen = new boolean[deep.length];
                for (int c = 0; c < deep.length; c++) if (deep[c] > 0 == sign > 0) { seen[c] = true; line.add(c); if (sign > 0) near[c] = Math.min(near[c], 0); }
                int[] far = new int[deep.length];
                while (!line.isEmpty()) {
                    int c = line.poll();
                    for (int e : new int[] {c - w, c + w, c - 1, c + 1}) if (e >= 0 && e < deep.length && !seen[e]) { seen[e] = true; far[e] = far[c] + 1; near[e] = sign * far[e]; line.add(e); }
                }
            }
        }

        /** Hauteur de la rocaille : un grand pic, un petit devant, et des creux. */
        private int crag(int q, int k) {
            double n = i.fine[i.cell(a(back, q, k), b(back, q, k))] - .5;
            double h = Math.max(13.5 * Math.exp(-Math.pow((q - 18) / 4.2, 2) - Math.pow((k + 1) / 4.6, 2)), 8.5 * Math.exp(-Math.pow((q - 15.5) / 3, 2) - Math.pow((k - 6.5) / 3, 2)));
            h = Math.max(h, 5.5 * Math.exp(-Math.pow((q - 14) / 2.4, 2) - Math.pow((k + 7) / 2.4, 2)));
            return (int) Math.round(h + n * 5 - .8);
        }

        void draw(boolean[] busy, Random r) {
            for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {
                if (!i.on(a, b)) continue;
                int c = i.cell(a, b), x = i.x + a, z = i.z + b, h = SectPainter.hash(x, z, 3) % 100;
                if (deep[c] > 0) {
                    busy[c] = true;
                    int y = i.y - (lower[c] ? 1 : 0), d = deep[c];
                    for (int k = 0; k < d; k++) paint.put(x, y - k, z, "water");
                    paint.put(x, y - d, z, h < 30 ? "mud" : h < 50 ? "coarse_dirt" : h < 70 ? "gravel" : h < 85 ? "clay" : "granite");
                    paint.put(x, y - d - 1, z, "stone");
                    if (d > 1 && h % 4 == 0) paint.put(x, y - d + 1, z, "seagrass");
                    if (!lower[c] && i.coarse[c] > .56 && h % 10 < 3 && Math.max(Math.abs(a), Math.abs(b)) > 4) paint.put(x, i.y + 1, z, "lily_pad");
                } else if (near[c] <= 2 && !stony[c]) {
                    float f = i.fine[c];
                    String soil = f < .28 ? "mud" : f < .42 ? "coarse_dirt" : f < .62 ? "moss_block" : f < .8 ? "grass_block" : near[c] == 1 ? "gravel" : "moss_block";
                    paint.put(x, i.y + i.crest[c], z, soil);
                    if (near[c] == 1) busy[c] = true;
                }
            }
            path();
            crags(busy, r);
            fall();
            shore(busy, r);
            zigzag();
            paint.piece("a_kiosque", 1, i.x, i.y, i.z, facing(i));
        }

        /** Un sentier de pierres usées, pas une route pavée. */
        private void path() {
            for (int[] l : i.lanes) {
                int c = i.cell(l[0], l[1]), h = SectPainter.hash(i.x + l[0], i.z + l[1], 9) % 10;
                if (deep[c] == 0) paint.put(i.x + l[0], i.y, i.z + l[1], h < 3 ? "andesite" : h < 5 ? "stone" : h < 7 ? "mossy_cobblestone" : h < 9 ? "gravel" : "moss_block");
            }
        }

        private void mark(int[] d, int q, int y, int k, String name) { paint.put(i.x + a(d, q, k), i.y + y, i.z + b(d, q, k), name); }

        /** La rocaille : l'eau sort d'une grotte, remplit une vasque, puis tombe dans le lac. */
        private void crags(boolean[] busy, Random r) {
            for (int q = 12; q <= 22; q++) for (int k = -11; k <= 11; k++) {
                int a = a(back, q, k), b = b(back, q, k);
                if (!i.on(a, b)) continue;
                int c = i.cell(a, b), high = crag(q, k);
                boolean fall = q == 12 && k >= -2 && k <= 0, bowl = (q == 13 || q == 14) && k >= -2 && k <= (q == 13 ? 0 : 1) || q == 15 && (k == -1 || k == 0), spring = (q == 16 || q == 17) && (k == -1 || k == 0);
                if (q <= 16 && k >= -3 && k <= 2) high = Math.max(high, 5 + (q > 14 ? 3 : 0));
                if (q >= 15 && q <= 18 && k >= -2 && k <= 1) high = Math.max(high, 10);
                if (deep[c] > 0 && !fall || high <= 0) continue;
                busy[c] = true;
                if (fall) { for (int y = 1; y <= 4; y++) mark(back, q, y, k, y == 4 ? "water[level=1]" : "water[level=8]"); continue; }
                for (int y = 0; y <= high; y++) {
                    int h = SectPainter.hash(i.x + a + y * 7, i.z + b + y * 3, 13) % 10;
                    String n = h < 4 ? "stone" : h < 7 ? "andesite" : h < 9 ? "tuff" : "mossy_cobblestone";
                    if (bowl) n = y < 4 ? n : y == 4 ? "water" : q == 15 && y < 7 ? "water[level=8]" : q == 15 && y == 7 ? "water[level=1]" : q == 15 && y > 9 ? n : "air";
                    if (spring) n = y < 7 ? n : y == 7 ? "water" : y == 8 ? "air" : n;
                    mark(back, q, y, k, n);
                }
                if (!bowl && r.nextInt(5) < 3) mark(back, q, high, k, "moss_block");
                if (!bowl && r.nextInt(5) == 0) mark(back, q, high + 1, k, r.nextInt(2) == 0 ? "fern" : "azalea");
            }
            paint.glow(i.x + a(back, 14, 0), i.y + 6, i.z + b(back, 14, 0));
        }

        /** La marche du ruisseau, puis la chute : trois filets, un quatrième à côté, et deux autres qui s'ajoutent plus bas. */
        private void fall() {
            if (way == null) return;
            for (int k = -i.half; k <= i.half; k++) {
                int a = a(way, step, k), b = b(way, step, k), c = a(way, step - 1, k), d = b(way, step - 1, k);
                if (i.on(a, b) && lower[i.cell(a, b)] && deep[i.cell(c, d)] > 0) mark(way, step, 0, k, "water[level=1]");
            }
            int top = last >= step ? -1 : 0;
            for (int k = -2; k <= 4; k++) {
                if (k == 3 || k == 4 && !wide) continue;
                int a = a(way, last + 1, off + k), b = b(way, last + 1, off + k);
                int from = k == -2 || k == 2 ? Math.min(top - 7 + k, i.on(a, b) ? -i.low[i.cell(a, b)] - 1 : 0) : top;
                strand(last + 1, off + k, from);
                if (k >= -1 && k <= 1) strand(last + 2, off + k, top - 12 - 4 * Math.abs(k) + k);
            }
        }

        private void strand(int q, int k, int from) {
            if (i.y + from <= pool + 1) return;
            mark(way, q, from, k, "water[level=1]");
            for (int y = i.y + from - 1; y > pool; y--) paint.put(i.x + a(way, q, k), y, i.z + b(way, q, k), "water[level=8]");
        }

        private void shore(boolean[] busy, Random r) {
            if (way != null) { boulder(i, busy, a(way, last - 1, off - 4), b(way, last - 1, off - 4), 2.4, r); boulder(i, busy, a(way, last - 1, off + (wide ? 7 : 4)), b(way, last - 1, off + (wide ? 7 : 4)), 2.1, r); }
            List<int[]> set = new ArrayList<>();
            for (int k = 0; k < 900 && set.size() < 9; k++) {
                int a = r.nextInt(2 * i.half + 1) - i.half, b = r.nextInt(2 * i.half + 1) - i.half;
                if (!i.on(a, b) || near[i.cell(a, b)] < 2 || near[i.cell(a, b)] > 3 || busy[i.cell(a, b)] || set.stream().anyMatch(e -> Math.hypot(e[0] - a, e[1] - b) < 8)) continue;
                set.add(new int[] {a, b});
                rocks(i, busy, a, b, 1.4 + r.nextDouble(), r);
            }
            for (int a = -i.half; a <= i.half; a++) for (int b = -i.half; b <= i.half; b++) {
                if (!i.on(a, b)) continue;
                int c = i.cell(a, b), x = i.x + a, y = i.y + i.crest[c], z = i.z + b;
                if (deep[c] > 0 || stony[c] || near[c] > 3 || a * lane[0] + b * lane[1] > 8 && Math.abs(a * lane[1] + b * lane[0]) < 4 || paint.solid(x, y + 1, z)) continue;
                String soil = paint.name(x, y, z);
                boolean earth = soil.endsWith("mud") || soil.contains("moss_block") || soil.contains("grass_block") || soil.endsWith("dirt"), reed = i.coarse[c] > .5 && near[c] == 1 && !low(a, b);
                if (!earth) continue;
                int g = r.nextInt(100);
                if (reed && g < 60) for (int k = 1 + r.nextInt(3); k > 0; k--) paint.put(x, y + k, z, "sugar_cane");
                else if (g < 14) { paint.put(x, y + 1, z, "tall_grass[half=lower]"); paint.put(x, y + 2, z, "tall_grass[half=upper]"); }
                else if (g < 22) paint.put(x, y + 1, z, "fern");
                else if (g < 25) paint.put(x, y + 1, z, "flowering_azalea");
            }
        }

        /** Le roseau demande de l'eau à la hauteur de son sol. */
        private boolean low(int a, int b) {
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (i.on(a + d[0], b + d[1])) { int c = i.cell(a + d[0], b + d[1]); if (deep[c] > 0 && !lower[c]) return i.crest[i.cell(a, b)] != 0; }
            return true;
        }

        private void zigzag() {
            for (int q = 14; q >= 4; q--) {
                boolean bend = q == 10 || q == 6;
                int mid = q < 10 && q > 6 ? 3 : 0;
                for (int k = bend ? -1 : mid - 1; k <= (bend ? 4 : mid + 1); k++) {
                    int c = i.cell(a(lane, q, k), b(lane, q, k));
                    if (deep[c] == 0 && q > 11) continue;
                    mark(lane, q, 1, k, paint.own("spruce_slab[type=bottom]"));
                    for (int y = 2; y <= 4; y++) mark(lane, q, y, k, "air");
                }
            }
            int[][] posts = {{12, -2}, {12, 2}, {9, 1}, {8, 5}, {5, 2}, {5, -2}};
            for (int n = 0; n < posts.length; n++) {
                int q = posts[n][0], k = posts[n][1];
                for (int y = -2; y <= 1; y++) mark(lane, q, y, k, paint.own("stripped_mangrove_log[axis=y]"));
                mark(lane, q, 2, k, paint.own("mangrove_fence"));
                if (n % 2 == 0) mark(lane, q, 3, k, "lantern[hanging=false]");
            }
        }
    }

    // ------------------------------------------------------------------ l'île de l'épreuve céleste

    private static final String[] SIDES = {"north", "east", "south", "west"};

    /** Là où un disciple attend la foudre pour percer : le nuage tourne au-dessus de l'estrade et l'éclair vise le coussin. */
    private void trial(Isle i) {
        int[] radius = {19, 17, 14};
        for (int a = -19; a <= 19; a++) for (int b = -19; b <= 19; b++) {
            double d = Math.hypot(a, b);
            for (int k = 0; k < 3; k++) if (d <= radius[k] + .3) paint.put(i.x + a, i.y + k + 1, i.z + b, d > radius[k] - .8 ? "polished_blackstone_bricks" : k == 2 ? seal(a, b) : BRICKS[SectPainter.hash(i.x + a, i.z + b, 11) % BRICKS.length]);
        }
        for (int t = 0; t < 4; t++) for (int k = -2; k <= 2; k++) for (int n = 0; n < 3; n++) {               // un escalier de chaque côté
            int q = 1;
            while (Math.hypot(q, k) <= radius[n] + .3) q++;
            paint.put(i.x + Grid.rotX(t, k, -q), i.y + n + 1, i.z + Grid.rotZ(t, k, -q), "stone_brick_stairs[facing=" + SIDES[(t + 2) % 4] + ",half=bottom]");
        }
        for (int k = 0; k < 8; k++) pillar(i, Math.PI / 8 + k * Math.PI / 4);
        int face = facing(i);
        for (int k = -1; k <= 1; k += 2) brazier(i.x + Grid.rotX(face, k * 6, -21), i.y, i.z + Grid.rotZ(face, k * 6, -21));
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) paint.put(i.x + a, i.y + 4, i.z + b, a == 0 && b == 0 ? "crying_obsidian" : "polished_blackstone_brick_slab[type=bottom]");
        paint.put(i.x, i.y + 5, i.z, "ctdmod:meditation_cushion[facing=" + SIDES[face] + "]");
        for (int k = 0; k < 12; k++) { double g = k * Math.PI / 6, r = k % 2 == 0 ? 6 : 12; paint.glow(i.x + (int) Math.round(Math.cos(g) * r), i.y + 5, i.z + (int) Math.round(Math.sin(g) * r)); }
        storm(i);
    }

    /** Le yin et le yang, entourés des huit trigrammes. */
    private static String seal(int a, int b) {
        int r = 7;
        double d = Math.hypot(a, b), g = (Math.toDegrees(Math.atan2(b, a)) + 382.5) % 360, e = g % 45;
        if (d > r + 5.4 || d > r && d <= r + 1.2) return "polished_andesite";
        if (d > r) {
            double line = (d - r - 1.2) / 1.4;
            boolean cut = ((int) (g / 45) >> (int) line & 1) == 1 && Math.abs(e - 22.5) < 4;
            return e > 7 && e < 38 && line % 1 < .72 && !cut ? "polished_deepslate" : "polished_diorite";
        }
        double up = Math.hypot(a, b + r / 2.), down = Math.hypot(a, b - r / 2.);
        boolean dark = up < r / 2. || a > 0 && down >= r / 2.;
        if (up < 1.3 || down < 1.3) dark = !dark;
        return dark ? "polished_deepslate" : "calcite";
    }

    private void pillar(Isle i, double angle) {
        int a = (int) Math.round(Math.cos(angle) * 15.7), b = (int) Math.round(Math.sin(angle) * 15.7), y = i.y + 3;
        for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) {
            int x = i.x + a + p, z = i.z + b + q;
            boolean corner = p != 0 && q != 0;
            for (int k = 0; k < 2; k++) paint.put(x, y + k, z, k == 0 ? "polished_blackstone_bricks" : "chiseled_polished_blackstone");
            if (!corner) for (int k = 2; k < 10; k++) paint.put(x, y + k, z, k == 5 ? "chiseled_deepslate" : p == 0 && q == 0 ? "deepslate_bricks" : "polished_deepslate");
            else paint.put(x, y + 9, z, "polished_blackstone_brick_slab[type=top]");
            paint.put(x, y + 10, z, "waxed_weathered_cut_copper");
            if (p == 0 && q == 0) { paint.put(x, y + 11, z, "waxed_weathered_copper"); paint.put(x, y + 12, z, "lightning_rod[facing=up]"); }
            else paint.put(x, y + 11, z, "waxed_weathered_cut_copper_slab[type=bottom]");
        }
        int x = i.x + (int) Math.round(Math.cos(angle) * 13.2), z = i.z + (int) Math.round(Math.sin(angle) * 13.2);
        paint.put(x, y + 10, z, "waxed_weathered_cut_copper");
        for (int k = 7; k < 10; k++) paint.put(x, y + k, z, "chain[axis=y]");
        paint.put(x, y + 6, z, "soul_lantern[hanging=true]");
    }

    private void brazier(int x, int y, int z) {
        for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) {
            paint.put(x + p, y + 1, z + q, p == 0 && q == 0 ? "polished_blackstone_bricks" : "polished_blackstone_brick_slab[type=bottom]");
            paint.put(x + p, y + 3, z + q, "polished_blackstone_bricks");
        }
        paint.put(x, y + 2, z, "polished_blackstone_bricks");
        paint.put(x, y + 4, z, "soul_campfire[lit=true]");
    }

    /** Le nuage de l'épreuve, enroulé en deux bras, et l'éclair qui en descend. */
    private void storm(Isle i) {
        int high = i.y + 33, half = 17;
        List<double[]> puffs = new ArrayList<>();
        Random r = new Random(i.m.rx + s.veinZ);
        puffs.add(new double[] {0, 0, 0, 3.4});
        for (int arm = 0; arm < 2; arm++) for (int k = 0; k < 9; k++) {                       // des boules de plus en plus petites le long de chaque bras
            double t = k / 8., g = arm * Math.PI + .4 + t * 3.9, d = 2.5 + 11.5 * t;
            puffs.add(new double[] {Math.cos(g) * d + r.nextDouble() - .5, 1.5 * Math.sin(k * 1.9 + arm) + 2.5 * t, Math.sin(g) * d + r.nextDouble() - .5, 3.7 - 2.1 * t + .8 * r.nextDouble()});
        }
        for (int a = -half; a <= half; a++) for (int b = -half; b <= half; b++) {
            int top = -99;
            for (int y = -7; y <= 8; y++) {
                double in = 0;
                for (double[] p : puffs) in = Math.max(in, 1 - Math.hypot(Math.hypot(a - p[0], b - p[2]), (y - p[1]) * 1.45) / p[3]);
                if (in <= .04) continue;
                int h = SectPainter.hash(i.x + a + y * 5, i.z + b, 7) % 10;
                double light = y + h * .25;
                top = y;
                paint.put(i.x + a, high + y, i.z + b, in < .13 && h < 6 ? "light_gray_stained_glass" : light < -.5 ? "gray_concrete" : light < 1.2 ? "cyan_terracotta" : light < 3.2 ? "light_gray_concrete" : "white_concrete");
            }
            if (top > -99 && Math.floorMod(a, 5) == 0 && Math.floorMod(b, 5) == 0) paint.glow(i.x + a, high + top + 2, i.z + b);
        }
        int[][] bolt = {{0, 30, 0}, {3, 25, 1}, {-1, 22, -1}, {3, 17, -2}, {0, 14, 1}, {0, 9, 0}}, left = {{-1, 22, -1}, {-5, 19, 1}, {-6, 16, 0}}, right = {{3, 17, -2}, {6, 15, -4}};
        for (int[][] line : new int[][][] {bolt, left, right}) for (int k = 1; k < line.length; k++) for (int t = 0; t <= 16; t++) {
            int[] p = line[k - 1], q = line[k];
            int x = i.x + (int) Math.round(p[0] + (q[0] - p[0]) * t / 16.), y = i.y + (int) Math.round(p[1] + (q[1] - p[1]) * t / 16.), z = i.z + (int) Math.round(p[2] + (q[2] - p[2]) * t / 16.);
            paint.put(x, y, z, "pearlescent_froglight[axis=y]");
        }
    }

    // ------------------------------------------------------------------ les chemins du ciel

    /** Un chemin : ligne du milieu avec la hauteur où l'on marche. angle : direction d'arrivée vue de l'île. */
    private record Path(List<double[]> line, double angle, int foot) {}

    /** Une courbe assez longue pour que la pente reste douce. */
    private static Path arc(double x0, double z0, double h0, double x1, double z1, double h1) {
        double len = Math.hypot(x1 - x0, z1 - z0), nx = -(z1 - z0) / len, nz = (x1 - x0) / len;
        for (double bend = 0;; bend += 1) {
            List<double[]> line = new ArrayList<>();
            double run = 0, px = x0, pz = z0;
            int n = (int) (len * 8);
            for (int i = 0; i <= n; i++) {
                double t = i / (double) n, x = x0 + (x1 - x0) * t + nx * bend * Math.sin(Math.PI * t), z = z0 + (z1 - z0) * t + nz * bend * Math.sin(Math.PI * t);
                run += Math.hypot(x - px, z - pz); px = x; pz = z;
                line.add(new double[] {x, z, run});
            }
            double spare = run * SLOPE - Math.abs(h1 - h0);
            if (spare < 0 && bend < 60) continue;
            double hump = Math.min(4, spare / 4);
            for (double[] p : line) { double t = p[2] / run; p[2] = h0 + (h1 - h0) * t + hump * 4 * t * (1 - t); }
            return new Path(line, 0, -1);
        }
    }

    /** L'escalier du ciel : une spirale qui part d'un endroit libre relié aux rues et finit au bord de la grande île. */
    private Path stair(Isle i) {
        Path best = null;
        double least = 1e9;
        for (int k = 0; k < 64; k++) {
            double g = k * Math.PI / 32;
            boolean clash = false;
            for (int j = 1; j < isles.size(); j++) { double d = Math.atan2(isles.get(j).z - i.z, isles.get(j).x - i.x) - g; if (Math.abs(Math.atan2(Math.sin(d), Math.cos(d))) < .5) clash = true; }
            if (clash) continue;
            int[] e = i.edge(g);
            double ex = i.x + e[0] + Math.cos(g), ez = i.z + e[1] + Math.sin(g);
            for (int gap = 0; gap <= 120; gap += 8) for (int radius = 9; radius <= 25; radius += 2) for (int dir = -1; dir <= 1; dir += 2) {
                double cx = ex + Math.cos(g) * (radius + gap), cz = ez + Math.sin(g) * (radius + gap), end = g + Math.PI;
                int ground = 0, foot = -1;
                double total = 0;
                for (double run = 0; run < (i.y + 64) / SLOPE; run += .5) {       // on descend en spirale jusqu'à toucher le sol
                    total = run / radius;
                    int x = (int) Math.round(cx + Math.cos(end - dir * total) * radius), z = (int) Math.round(cz + Math.sin(end - dir * total) * radius);
                    if (!Grid.in(x, z)) break;
                    ground = paint.land(at(x, z));
                    double h = i.y - run * SLOPE;
                    if (h > ground + .3) continue;
                    if (h > ground - 1.5) foot = at(x, z);
                    break;
                }
                if (foot < 0) continue;
                int walk = paint.reach(foot);
                if (walk < 0) continue;
                double cost = walk + (s.walls[0] == null || s.walls[0].inside[foot] ? 0 : 60) + radius * .5 + gap * .7 + 6 * (1 + Math.cos(g - Math.atan2(Grid.rotZ(turn, 0, 1), Grid.rotX(turn, 0, 1))));
                if (cost >= least) continue;
                List<double[]> line = new ArrayList<>();
                int n = (int) (total * radius * 4), all = n + gap * 4;
                boolean free = true;
                java.util.Set<Integer> way = paint.way(foot);
                for (int q = 0; q <= all && free; q++) {                      // la spirale, puis une passerelle droite jusqu'à l'île
                    double t = Math.min(1, q / (double) n), a = end - dir * total * (1 - t), more = Math.max(0, q - n) / 4., x = cx + Math.cos(a) * (radius + more), z = cz + Math.sin(a) * (radius + more), h = ground + 1 + (i.y - ground) * t;
                    line.add(new double[] {x, z, h});
                    if (q % 4 != 0) continue;
                    for (int p = -3; p <= 3 && free; p++) {
                        int wx = (int) Math.round(x + (q > n ? -Math.sin(a) : Math.cos(a)) * p), wz = (int) Math.round(z + (q > n ? Math.cos(a) : Math.sin(a)) * p);
                        if (!Grid.in(wx, wz)) { free = false; break; }
                        int c = at(wx, wz);
                        if (way.contains(c) && q > 16 && h < ground + 7) free = false;      // l'escalier ne passe pas juste au-dessus de son propre accès
                        else if (s.court[c] || s.road[c]) free = h > top[c] + 7;
                        else if (s.taken[c] || s.wall[c] || s.yard[c]) free = h > top[c] + 3;
                        else free = s.water[c] ? h > s.waterTop[c] + 2 : h >= paint.land(c) + (h < ground + 4 ? 0 : 1);
                    }
                }
                if (free) { least = cost; best = new Path(line, g, foot); }
            }
        }
        return best;
    }

    /** Pose un chemin. sky : dalles de pierre portées par des rochers, sinon pont de bois avec ses poutres. */
    private void lay(Path path, int half, boolean sky) {
        Map<Integer, List<double[]>> cells = new HashMap<>();
        List<double[]> line = path.line;
        double run = 0;
        for (int q = 0; q < line.size(); q++) {
            double[] p = line.get(q), o = line.get(Math.min(line.size() - 1, q + 1)), b = line.get(Math.max(0, q - 1));
            double dx = o[0] - b[0], dz = o[1] - b[1], l = Math.max(1e-6, Math.hypot(dx, dz));
            if (q > 0) run += Math.hypot(p[0] - b[0], p[1] - b[1]);
            for (double e = -half; e <= half; e += .5) {
                int x = (int) Math.round(p[0] - dz / l * e), z = (int) Math.round(p[1] + dx / l * e);
                if (!Grid.in(x, z)) continue;
                List<double[]> at = cells.computeIfAbsent(at(x, z), c -> new ArrayList<>());
                double[] same = null;
                for (double[] c : at) if (Math.abs(c[0] - p[2]) < 6) same = c;
                if (same == null) at.add(new double[] {p[2], Math.abs(e), run, Math.abs(dx) > Math.abs(dz) ? 0 : 1});
                else if (Math.abs(e) < same[1]) { same[0] = p[2]; same[1] = Math.abs(e); same[2] = run; }
            }
        }
        if (sky) {                                                         // un rocher tous les cinq blocs
            double next = 2;
            run = 0;
            for (int q = 1; q < line.size(); q++) {
                double[] p = line.get(q), b = line.get(q - 1);
                run += Math.hypot(p[0] - b[0], p[1] - b[1]);
                if (run < next) continue;
                next += 5;
                int x = (int) Math.round(p[0]), z = (int) Math.round(p[1]), y = (int) Math.ceil(p[2]) - 2;
                for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) for (int k = 0; k < (2.7 - Math.hypot(a, c)) * 1.8; k++)
                    if (!paint.solid(x + a, y - k, z + c) && Grid.in(x + a, z + c) && y - k > top[at(x + a, z + c)] + 3) paint.put(x + a, y - k, z + c, k < 1 ? "stone" : k < 3 ? "tuff" : "deepslate[axis=y]");
            }
        }
        List<Integer> posts = new ArrayList<>();
        for (Map.Entry<Integer, List<double[]>> e : cells.entrySet()) for (double[] c : e.getValue()) {
            int x = e.getKey() / N, z = e.getKey() % N, w2 = (int) Math.round(c[0] * 2), y = Math.floorDiv(w2 + 1, 2) - 1;
            boolean full = w2 % 2 == 0, rail = c[1] > half - .3;
            for (int k = 1; k <= 3; k++) if (paint.solid(x, y + k, z) || y + k <= top[e.getKey()]) paint.put(x, y + k, z, "air");
            if (rail) {
                paint.put(x, y, z, sky ? "stone_bricks" : paint.own("dark_oak_planks"));
                if (!sky) paint.put(x, y - 1, z, paint.own("stripped_mangrove_log[axis=" + (c[3] == 0 ? "x" : "z") + "]"));
                boolean open = path.foot >= 0 && c[2] < 2;
                if (!open && !joined(x, y, z)) {
                    paint.put(x, y + 1, z, sky ? "stone_brick_wall" : paint.own("mangrove_fence"));
                    int key = SectPainter.key(x, y, z);
                    if (posts.stream().allMatch(o -> Math.abs(o / SIZE - key / SIZE) + Math.abs(o % SIZE / N - x) + Math.abs(o % N - z) > 11)) { posts.add(key); paint.put(x, y + 2, z, sky ? "stone_brick_wall" : paint.own("mangrove_fence")); paint.put(x, y + 3, z, "lantern[hanging=false]"); }
                }
            } else {
                paint.put(x, y, z, (sky ? "stone_brick_slab" : paint.own("spruce_slab")) + "[type=" + (full ? "double" : "bottom") + "]");
                if (!sky && c[1] < .8) paint.put(x, y - 1, z, paint.own("spruce_planks"));
            }
        }
        if (path.foot >= 0) paint.follow(path.foot);
    }

    /** Le bout du chemin touche une île : pas de garde-corps en travers. */
    private boolean joined(int x, int y, int z) {
        for (Isle i : isles) if (i.on(x - i.x, z - i.z) && Math.abs(i.y - y) <= 2) return true;
        return false;
    }

    /** Ouvre l'allée de la grande île vers un nouveau pont. */
    private void bridge(Isle i, int[] to) {
        double n = Math.max(1, Math.hypot(to[0], to[1]) * 2);
        for (int k = (int) (i.m.flat * 2); k <= n; k++) {
            int a = (int) Math.round(to[0] * k / n), b = (int) Math.round(to[1] * k / n);
            for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) {
                if (!i.on(a + p, b + q)) continue;
                int c = i.cell(a + p, b + q);
                pave(i.x + a + p, i.y, i.z + b + q);
                for (int y = i.crest[c]; y < 0; y++) paint.put(i.x + a + p, i.y + y, i.z + b + q, "stone");
                for (int y = 1; y <= 5; y++) if (paint.solid(i.x + a + p, i.y + y, i.z + b + q)) paint.put(i.x + a + p, i.y + y, i.z + b + q, "air");
            }
        }
    }
}
