package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.ctd.ctdmod.sect.SectGrowth.Plot;

/**
 * Les cours fermées : un bâtiment au fond, deux ailes, parfois un bâtiment en face et un puits au milieu.
 * Repère d'une cour : u vers la droite, v vers le fond. Le sol pavé va de -half à half et de 0 à depth - 1, la rue passe devant (v négatif).
 */
public final class SectCourts {
    public static final int MAIN = 0, LEFT = 1, RIGHT = 2, FRONT = 3, CENTER = 4;
    /** Bande libre au bord de la rue : la galerie, ou le couloir du porche quand un bâtiment ferme la cour. */
    static final int BAND = 6;
    /** Terrain gardé autour d'une cour pour le service, puis pour la moitié d'une rue. */
    private static final int SERVICE = 3, STREET = 4;

    /** slots : fond, aile gauche, aile droite, en face, centre. null : pas de place prévue. */
    record Type(String name, String title, int half, String[] slots) {
        boolean closed() { return slots[FRONT] != null; }
    }

    static final List<Type> TYPES = List.of(
            new Type("vie", "Cour de vie", 18, new String[] {"dortoir", "dortoir", "dortoir", "dortoir", "puits"}),
            new Type("intendance", "Cour d'intendance", 16, new String[] {"cuisine", "entrepot", "bains", null, "puits"}),
            new Type("metiers", "Cour des métiers", 15, new String[] {"alchimie", "jardin", "forge", null, null}),
            new Type("martiale", "Cour martiale", 14, new String[] {"arene", "entrainement", "entrainement", "caserne", null}),
            new Type("accueil", "Cour d'accueil", 15, new String[] {"missions", null, null, null, null}),
            new Type("etude", "Cour d'étude", 16, new String[] {"bibliotheque", "formations", "meditation", null, null}),
            new Type("anciens", "Cour des anciens", 17, new String[] {"maitre", "ancien", "ancien", null, null}),
            new Type("ancetres", "Cour des ancêtres", 19, new String[] {"ancetres", null, null, null, null}),
            new Type("retraite", "Cour de retraite", 14, new String[] {"meditation", "ancien", "jardin", null, null}));

    /** Une cour ouverte. x, z : la case (0, 0) de son repère. y : la hauteur de tout son sol. */
    public static final class Court {
        final Type type;
        final Plot[] slots = new Plot[5];
        /** La porte de la cour sur la rue, vue comme un bâtiment par le réseau d'allées. */
        final Plot porch = new Plot();
        public int x, z, turn, y, x0, x1, z0, z1;
        int depth, side;

        Court(Type type) { this.type = type; }

        public String kind() { return type.name; }

        public String title() { return type.title; }

        public int half() { return type.half; }

        public int depth() { return depth; }

        /** 0 : porche au milieu, sur la rue. 1 ou -1 : porche dans le coin, à droite ou à gauche. */
        public int side() { return side; }

        public int worldX(int u, int v) { return x + Grid.rotX(turn, u, v); }

        public int worldZ(int u, int v) { return z + Grid.rotZ(turn, u, v); }

        public int count() { int c = 0; for (Plot p : slots) if (p != null) c++; return c; }

        public Plot slot(int i) { return slots[i]; }
    }

    private final SectGrowth s;
    final List<Court> list = new ArrayList<>();

    SectCourts(SectGrowth s) { this.s = s; }

    static boolean has(String module) { for (Type t : TYPES) if (Arrays.asList(t.slots).contains(module)) return true; return false; }

    private int[] size(String module, int level) {
        int[][] sizes = s.data.pieces.get(s.piece(module)).sizes();
        return sizes[Math.max(1, Math.min(sizes.length, level)) - 1];
    }

    private int[] adult(String module) { return size(module, 99); }

    private int wide(String module) { int[] e = adult(module); return Math.max(-e[0], e[1]) * 2 + 1; }

    private int deep(String module) { int[] e = adult(module); return e[3] - e[2] + 1; }

    private int depth(Type t) {
        int w = Math.max(t.slots[LEFT] == null ? 0 : wide(t.slots[LEFT]), t.slots[RIGHT] == null ? 0 : wide(t.slots[RIGHT]));
        return Math.max(w == 0 ? 28 : BAND + w + 3, t.slots[CENTER] == null ? 0 : BAND + wide(t.slots[CENTER]) + 16);
    }

    /** Emprise adulte dans le repère de la cour : u mini, u maxi, v mini, v maxi, service compris. */
    private int[] hull(Type t) {
        int d = depth(t), h = t.half, main = wide(t.slots[MAIN]) / 2 + 1 + SERVICE;
        return new int[] {-Math.max(main, h + (t.slots[LEFT] == null ? 0 : deep(t.slots[LEFT]) + 2) + SERVICE), Math.max(main, h + (t.slots[RIGHT] == null ? 0 : deep(t.slots[RIGHT]) + 2) + SERVICE),
                t.closed() ? -deep(t.slots[FRONT]) - 2 - SERVICE : -2, d + deep(t.slots[MAIN]) + 1 + SERVICE};
    }

    /** Centre et orientation d'un bâtiment dans sa place : sa façade reste toujours sur la même ligne. */
    int[] spot(Court c, int slot, String module, int level) {
        int v0 = size(module, level)[2], middle = BAND + (c.depth - BAND) / 2, u = 0, v = 0, t = 0;
        switch (slot) {
            case MAIN -> v = c.depth + 1 - v0;
            case LEFT -> { u = -c.type.half - 2 + v0; v = middle; t = 1; }
            case RIGHT -> { u = c.type.half + 2 - v0; v = middle; t = 3; }
            case FRONT -> { v = -2 + v0; t = 2; }
            default -> v = middle;
        }
        return new int[] {c.worldX(u, v), c.worldZ(u, v), (c.turn + t) % 4};
    }

    /** La place libre de ce module dans une cour déjà ouverte : le fond d'abord, puis les ailes. */
    int free(Court c, String module) { for (int i = 0; i < 5; i++) if (c.slots[i] == null && module.equals(c.type.slots[i])) return i; return -1; }

    /** Pose un bâtiment neuf dans une cour ouverte, ou ouvre une cour. Renvoie null si aucune place ne passe les contrôles. */
    Plot build(String module) {
        for (Court c : new ArrayList<>(list)) { int i = free(c, module); if (i >= 0) { Plot p = put(c, i, module); if (p != null) return p; } }
        for (Type t : TYPES) {
            if (!Arrays.asList(t.slots).contains(module) || list.stream().anyMatch(c -> c.type == t)) continue;
            for (int effort = 0; effort < 2; effort++) { Plot p = open(t, module, effort); if (p != null) return p; }
        }
        return null;
    }

    private Plot put(Court c, int slot, String module) {
        SectGrowth.Backup before = s.backup();
        Plot p = new Plot();
        p.module = s.data.modules.get(module); p.piece = s.piece(module); p.born = s.day; p.wait = s.day + 6; p.court = c; p.slot = slot;
        int[] at = spot(c, slot, module, 1);
        p.x = at[0]; p.z = at[1]; p.turn = at[2]; p.y = c.y;
        s.frame(p, 1);
        c.slots[slot] = p;
        if (s.make(p, before)) return p;
        c.slots[slot] = null;
        return null;
    }

    private record Site(double score, int turn, int x, int z) {}

    /** Cherche le meilleur terrain pour la cour adulte entière, puis pose le premier bâtiment. */
    private Plot open(Type type, String module, int effort) {
        Plot hall = s.first("hall"), gate = s.first("portail");
        int[] h = hull(type);
        boolean[] full = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) full[i] = s.reserved[i] != 0 || s.taken[i] && s.reserved[i] == 0;
        int[] busy = Grid.sums(full), wet = Grid.sums(s.water);
        float[] around = Grid.share(full, 70);
        int gx = Grid.rotX(gate.turn, 0, -1), gz = Grid.rotZ(gate.turn, 0, -1);
        int[] back = size("hall", 99);
        int vein = Integer.signum((s.veinX - hall.x) * gz + (s.veinZ - hall.z) * gx);
        if (vein == 0) vein = 1;
        float[] taste = Grid.noise(s.day == 0 ? 3 : (long) (s.day * 10) + type.name.hashCode(), 24);
        List<Site> sites = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            int twist = (turn - hall.turn + 4) % 4;
            if (twist == 2 || type.name.equals("ancetres") && twist != 0) continue;
            int[] w = turned(turn, h);
            int cx = (w[0] + w[1]) / 2, cz = (w[2] + w[3]) / 2, hw = (w[1] - w[0]) / 2 + 1, hd = (w[3] - w[2]) / 2 + 1, area = (2 * hw + 1) * (2 * hd + 1);
            int[] lo = Grid.extreme(s.height, hw, hd, false), hi = Grid.extreme(s.height, hw, hd, true);
            List<Site> mine = new ArrayList<>();
            for (int x = 14 + hw; x < N - 14 - hw; x += 2) for (int z = 14 + hd; z < N - 14 - hd; z += 2) {
                int near = gx != 0 ? (x - gate.x) * gx + hw : (z - gate.z) * gz + hd;
                if (near > -13) continue;                                     // toute la cour reste derrière le portail
                if (Grid.count(busy, x - hw - STREET, x + hw + STREET, z - hd - STREET, z + hd + STREET) > 0) continue;
                int flood = Grid.count(wet, x - hw, x + hw, z - hd, z + hd), i = at(x, z);
                if (flood > area * (effort == 0 ? .12 : .2)) continue;
                int range = hi[i] - lo[i];
                if (range > (effort == 0 ? 26 : 42)) continue;
                double la = (x - hall.x) * gz + (z - hall.z) * gx, av = (x - hall.x) * gx + (z - hall.z) * gz, far = Math.hypot(x - hall.x, z - hall.z);
                double v = -.55 * far - 1.1 * Math.pow(range, 1.2) - 60. * flood / area + 60 * around[i] + 14 * taste[i] - (twist == 0 ? 0 : 9);
                if (twist == 1 || twist == 3) {                             // de côté : la cour s'ouvre vers l'axe
                    double open = (Grid.rotX(turn, 0, -1) * (hall.x - x) + Grid.rotZ(turn, 0, -1) * (hall.z - z)) / Math.max(1, far);
                    if (open < .3) continue;
                }
                switch (type.name) {
                    case "ancetres" -> v -= 3 * Math.abs(la - 12 * vein) + 1.5 * Math.abs(-av - back[3] - 10 - hw * Math.abs(gx) - hd * Math.abs(gz));
                    case "accueil" -> v -= 1.2 * Math.abs(av - 68) + .5 * Math.abs(Math.abs(la) - 60);
                    case "etude", "anciens", "retraite" -> v += -.35 * Math.max(0, av) + .5 * Math.max(-10, Math.min(24, s.height[i] - hall.y));
                    case "martiale", "metiers" -> v -= .35 * Math.max(0, 40 - av) + .3 * Math.max(0, s.height[i] - hall.y);
                    default -> {}
                }
                for (Court o : list) v -= quarrel(type, o, x, z);
                mine.add(new Site(v, turn, x - cx, z - cz));
            }
            mine.sort((a, b) -> Double.compare(b.score, a.score));
            sites.addAll(spread(mine));
        }
        sites.sort((a, b) -> Double.compare(b.score, a.score));
        for (Site q : sites.subList(0, Math.min(6, sites.size()))) {
            SectGrowth.Backup before = s.backup();
            Court c = new Court(type);
            c.turn = q.turn; c.x = q.x; c.z = q.z; c.depth = depth(type);
            int[] w = turned(q.turn, h);
            c.x0 = c.x + w[0]; c.x1 = c.x + w[1]; c.z0 = c.z + w[2]; c.z1 = c.z + w[3];
            int[] ys = new int[(c.x1 - c.x0 + 1) * (c.z1 - c.z0 + 1)];
            int n = 0;
            for (int x = c.x0; x <= c.x1; x++) for (int z = c.z0; z <= c.z1; z++) if (!s.water[at(x, z)]) ys[n++] = s.height[at(x, z)];
            c.y = Grid.median(ys, n);
            int du = 0, dv = h[2] - 1, t = q.turn;
            if (type.closed()) {                                            // un bâtiment ferme la rue : le porche passe dans le coin, du côté de l'axe
                c.side = (hall.x - c.x) * Grid.rotX(c.turn, 1, 0) + (hall.z - c.z) * Grid.rotZ(c.turn, 1, 0) >= 0 ? 1 : -1;
                du = c.side > 0 ? h[1] + 1 : h[0] - 1; dv = 2; t = (q.turn + (c.side > 0 ? 1 : 3)) % 4;
            }
            c.porch.module = s.data.modules.get(module); c.porch.turn = t; c.porch.y = c.y; c.porch.born = s.day;
            c.porch.x = c.worldX(du, dv); c.porch.z = c.worldZ(du, dv); c.porch.step = at(c.porch.x, c.porch.z);
            if (s.road[c.porch.step] && s.main[c.porch.step]) continue;
            list.add(c);
            pave(c);
            int slot = free(c, module);
            Plot p = put(c, slot, module);
            if (p != null) return p;
            s.restore(before);
        }
        return null;
    }

    private static List<Site> spread(List<Site> in) {
        List<Site> out = new ArrayList<>();
        for (Site a : in) { if (out.stream().allMatch(b -> Math.abs(a.x - b.x) + Math.abs(a.z - b.z) > 16)) out.add(a); if (out.size() == 4) break; }
        return out;
    }

    /** Mauvais voisins : la distance manquante entre les bâtiments des deux cours. */
    private double quarrel(Type type, Court o, int x, int z) {
        double d = Math.hypot(x - (o.x0 + o.x1) / 2., z - (o.z0 + o.z1) / 2.), v = 0;
        for (String a : type.slots) for (String b : o.type.slots) {
            if (a == null || b == null) continue;
            float need = Math.max(s.data.modules.get(a).avoid().getOrDefault(b, 0f), s.data.modules.get(b).avoid().getOrDefault(a, 0f));
            v = Math.max(v, need + 25 - d);
        }
        return 2 * v;
    }

    static int[] turned(int t, int[] h) {
        int ax = Grid.rotX(t, h[0], h[2]), az = Grid.rotZ(t, h[0], h[2]), bx = Grid.rotX(t, h[1], h[3]), bz = Grid.rotZ(t, h[1], h[3]);
        return new int[] {Math.min(ax, bx), Math.max(ax, bx), Math.min(az, bz), Math.max(az, bz)};
    }

    /** Réserve le terrain adulte, puis aplanit la cour, son entrée et le couloir du porche. */
    private void pave(Court c) {
        for (int x = c.x0; x <= c.x1; x++) for (int z = c.z0; z <= c.z1; z++) s.reserved[at(x, z)] = 2;
        s.clear(c.x0, c.x1, c.z0, c.z1);
        int[] h = hull(c.type);
        flat(c, -c.type.half, c.type.half, c.side == 0 ? h[2] : 0, c.depth - 1);
        if (c.side != 0) flat(c, c.side > 0 ? 0 : h[0], c.side > 0 ? h[1] : 0, 1, 3);
    }

    private void flat(Court c, int u0, int u1, int v0, int v1) {
        int[] w = turned(c.turn, new int[] {u0, u1, v0, v1});
        s.level(c.x + w[0], c.x + w[1], c.z + w[2], c.z + w[3], c.y, false);
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++)
            if (v >= 0 || Math.abs(u) <= 2) s.court[at(c.worldX(u, v), c.worldZ(u, v))] = true;
    }

    /** Avance un bâtiment à ce niveau : sa façade ne bouge pas, il grandit vers l'arrière et sur les côtés. */
    void align(Plot p, int level) {
        int[] at = spot(p.court, p.slot, p.module.name(), level);
        p.x = at[0]; p.z = at[1]; p.turn = at[2];
    }
}
