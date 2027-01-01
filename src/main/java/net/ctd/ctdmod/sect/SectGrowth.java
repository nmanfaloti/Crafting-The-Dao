package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ctd.ctdmod.sect.SectData.Module;
import net.ctd.ctdmod.sect.SectData.Piece;

/**
 * Fait grandir une secte sur un vrai terrain : noyau spirituel qui glisse, anneaux, besoins, dépendances et feng shui.
 * Aucune classe de Minecraft ici : le calcul tourne dans son propre fil.
 */
public final class SectGrowth {
    /** Une parcelle et son bâtiment. */
    public static final class Plot {
        public Module module;
        public String piece;
        public int x, z, turn, y, level = 1, x0, x1, z0, z1;
        public boolean ruin;
        int portal;
        /** step : case de rue imposée (porche d'une cour), sinon -1. court, slot : sa place dans une cour. */
        int step = -1, slot;
        SectCourts.Court court;
        /** born : jour de fondation. moved : dernier déménagement. idle : inactif jusqu'à ce jour. wait : prochain essai d'agrandissement. */
        double born, moved = -99, idle, wait;

        private int[] where() { return new int[] {x, z, turn, y, level, x0, x1, z0, z1}; }

        private void back(int[] w) { x = w[0]; z = w[1]; turn = w[2]; y = w[3]; level = w[4]; x0 = w[5]; x1 = w[6]; z0 = w[7]; z1 = w[8]; }
    }

    /** Une petite dépendance collée à un bâtiment, ou un espace vert (host vaut null). Elle s'efface quand un bâtiment a besoin de la place. */
    public record Annex(String piece, String title, Plot host, boolean town, int x, int z, int turn, int y, int x0, int x1, int z0, int z1) {}

    /** Une action finie. action : neuf, agrandir, demenager, reparer, ruine, muraille, annexe, attente. */
    public interface Listener { boolean step(String action, String title, int level); }

    private static final int[] BEDS = {0, 10, 16, 22}, PORTAL = {0, 65, 110};
    private static final Map<String, Integer> HOMES = Map.of("maison_a", 4, "maison_b", 6, "maison_c", 5, "auberge", 4);
    private static final int EDGE = 14, ROOM = 345, GATE = 128, TOWN = 120, GAP = 3;
    /** Densité minimale, cible et maximale : coeur, anneau interne, ville, frontière. */
    public static final float[][] DENSITY = {{.35f, .5f, .65f}, {.4f, .6f, .75f}, {.3f, .55f, .7f}, {.1f, .25f, .4f}};

    public final SectData data;
    public final SectData.Sect sect;
    public final int[] height, waterTop, roadY = new int[SIZE];
    public final boolean[] water, taken = new boolean[SIZE], road = new boolean[SIZE], main = new boolean[SIZE], wall = new boolean[SIZE], yard = new boolean[SIZE];
    /** reserved : 1 sur l'axe sacré, 2 dans l'emprise adulte d'une cour. court : sol pavé d'une cour et de son entrée. */
    final byte[] reserved = new byte[SIZE];
    public final boolean[] court = new boolean[SIZE];
    public final Map<Integer, Integer> stairs = new HashMap<>();
    public final List<Plot> plots = new ArrayList<>();
    public final List<Annex> annexes = new ArrayList<>();
    /** Ce que le réseau d'allées a signalé et corrigé depuis la fondation. */
    public final Map<String, Integer> alerts = new java.util.TreeMap<>();
    public int moves;
    public final SectWalls[] walls = new SectWalls[2];
    public final int veinX, veinZ;
    public double centerX, centerZ, radius, day, flux = 1;
    public final Map<String, Double> stats = new HashMap<>();

    private final long seed;
    private final int[] natural, wallLevel = new int[2];
    private final double[] wallDay = new double[2];
    private final float[] energy = new float[SIZE], waterDistance, rough = Grid.noise(3, 5);
    private final SectRoads roads;
    private final SectGardens gardens;
    final SectCourts courts;
    private double lastZoning = 20;
    private final Map<String, Double> retry = new HashMap<>();
    final SectRelief relief;
    private final Map<String, Integer> failures = new HashMap<>();
    private double emptySince;

    /** veinX, veinZ : le centre choisi par le joueur. height : hauteur du sol. water : case couverte d'eau, avec la hauteur de sa surface dans waterTop. */
    public SectGrowth(SectData data, String type, long seed, int veinX, int veinZ, int[] height, boolean[] water, int[] waterTop) {
        this.data = data; this.sect = data.sects.get(type); this.seed = seed;
        this.veinX = veinX; this.veinZ = veinZ; centerX = veinX; centerZ = veinZ;
        relief = new SectRelief(height, water, waterTop);
        relief.choose(height, water, veinX, veinZ);
        this.height = height; this.natural = height.clone(); this.water = water; this.waterTop = waterTop;
        waterDistance = Grid.distance(water);
        roads = new SectRoads(this); gardens = new SectGardens(this, seed); courts = new SectCourts(this);
        java.util.Random r = new java.util.Random(seed);
        double[][] veins = new double[3][];
        veins[0] = new double[] {veinX, veinZ, 1, 58};
        for (int i = 1; i < 3; i++) { double a = r.nextDouble() * Math.PI * 2, d = 76 + r.nextDouble() * 44; veins[i] = new double[] {veinX + d * Math.cos(a), veinZ + d * Math.sin(a), .6, 34}; }
        float[] n = Grid.noise(seed + 61, 30);
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) {
            double e = .25 * (n[at(x, z)] - .5);
            for (double[] v : veins) e += v[2] * Math.exp(-((x - v[0]) * (x - v[0]) + (z - v[1]) * (z - v[1])) / (2 * v[3] * v[3]));
            energy[at(x, z)] = (float) Math.max(0, Math.min(1.1, e));
        }
        stats.putAll(Map.of("qi", 40., "disciples", 6., "habitants", 0., "richesse", 60., "menace", 8., "nourriture", 6., "combat", 0.));
    }

    // ------------------------------------------------------------------ état

    public Plot first(String module) { for (Plot p : plots) if (p.module.name().equals(module)) return p; return null; }

    public int level(String module) { int l = 0; for (Plot p : plots) if (p.module.name().equals(module)) l = Math.max(l, p.level); return l; }

    public int rank() { return Math.max(1, level("hall")); }

    public String piece(String module) { return module.equals("arbre") ? sect.tree() : module; }

    private int count(String module) { int c = 0; for (Plot p : plots) if (p.module.name().equals(module) && p.level > 0 && !p.ruin && p.idle <= day) c++; return c; }

    private int annex(String piece) { int c = 0; for (Annex a : annexes) if (a.piece.equals(piece)) c++; return c; }

    private int sum(String module) { int c = 0; for (Plot p : plots) if (p.module.name().equals(module) && !p.ruin) c += p.level; return c; }

    private double get(String stat) { return stats.get(stat); }

    private int beds() { int c = 0; for (Plot p : plots) if (p.module.name().equals("dortoir")) c += BEDS[p.level]; return c; }

    private int homes() { int c = 0; for (Map.Entry<String, Integer> e : HOMES.entrySet()) c += e.getValue() * count(e.getKey()); return c; }

    private double wantDisciples() { return (8 + .3 * get("qi") + 8 * level("hall")) * Math.min(1, .4 + .6 * flux); }

    private double wantTown() { return (6 + .4 * get("disciples") + 13 * count("marche") + 7 * level("hall")) * Math.min(1, .1 + .9 * flux); }

    private boolean ok(String[] needs) {
        for (String need : needs) {
            int i = need.indexOf(':'), v = Integer.parseInt(need.substring(i + 1));
            String k = need.substring(0, i);
            if (stats.containsKey(k)) { if (get(k) < v) return false; } else if (!sect.without().contains(k) && level(k) < v) return false;
        }
        return true;
    }

    private Module module(String name) { return data.modules.get(name); }

    /** Taille réelle à ce niveau, tournée : x mini, x maxi, z mini, z maxi autour du centre. */
    int[] box(String piece, int level, int turn, int margin) {
        int[][] sizes = data.pieces.get(piece).sizes();
        int[] e = sizes[Math.max(1, Math.min(sizes.length, level)) - 1], out = {999, -999, 999, -999};
        for (int u : new int[] {e[0] - margin, e[1] + margin}) for (int v : new int[] {e[2] - margin, e[3] + margin}) {
            int x = Grid.rotX(turn, u, v), z = Grid.rotZ(turn, u, v);
            out[0] = Math.min(out[0], x); out[1] = Math.max(out[1], x); out[2] = Math.min(out[2], z); out[3] = Math.max(out[3], z);
        }
        return out;
    }

    private final Map<String, int[]> openings = new HashMap<>();

    /** Demi-largeurs d'une porte à ce niveau : jusqu'au bord extérieur de ses piliers, puis passage libre. */
    private int[] opening(Plot p) {
        return openings.computeIfAbsent(p.piece + p.level, q -> {
            SectData.Shape b = data.pieces.get(p.piece).shapes()[Math.max(1, p.level) - 1][0];
            int out = 0, in = 99;
            int[] thick = new int[128];                                    // un vrai pilier a au moins trois blocs d'épaisseur : une lanterne ou un lion ne compte pas
            for (int i = 0; i < b.block().length; i++) {
                if (b.y()[i] < 1 || b.y()[i] > 3 || data.palette[b.block()[i] & 0xffff].endsWith("air")) continue;
                in = Math.min(in, Math.abs(b.x()[i]));
                if (b.y()[i] == 2 && Math.abs(b.z()[i]) <= 5) thick[Math.abs(b.x()[i])]++;
            }
            for (int x = 0; x < 128; x++) if (thick[x] >= 6) out = x;
            out = Math.max(in + 1, out - 3);                               // le mur entre un peu dans le pilier
            return new int[] {out, in - 1};
        });
    }

    int pillars(Plot p) { return p.level == 0 ? 8 : opening(p)[0] + 1; }

    int passage(Plot p) { return p.level == 0 ? 2 : Math.max(1, opening(p)[1]); }

    /** Le point d'entrée : case devant la porte (ou derrière), en décalage depuis le centre du bâtiment. */
    public int[] door(String piece, int level, int turn, boolean back) {
        int[][] sizes = data.pieces.get(piece).sizes();
        int[] e = sizes[Math.max(1, Math.min(sizes.length, level)) - 1];
        int v = back ? e[3] + 2 : e[2] - 2;
        return new int[] {Grid.rotX(turn, 0, v), Grid.rotZ(turn, 0, v)};
    }

    int door(Plot p, boolean back) { if (p.step >= 0) return p.step; int[] d = door(p.piece, p.level, p.turn, back); return at(p.x + d[0], p.z + d[1]); }

    static boolean core(Module m) { return m.ring().equals("coeur"); }

    /** On traverse ces bâtiments par le milieu : la grande allée entre d'un côté et ressort de l'autre. */
    static boolean through(Plot p) { String n = p.module.name(); return n.equals("portail") || n.equals("porte_ville") || n.equals("place"); }

    /** Ceux-là fixent l'axe de la secte et ne bougent jamais. */
    static boolean fixed(Plot p) { String n = p.module.name(); return n.equals("hall") || n.equals("portail") || n.equals("porte_ville"); }

    /** Le temps passe : énergie, population, richesse, menace, puis le noyau glisse vers son nouveau centre. */
    private void time(double dt) {
        day += dt;
        int h = level("hall");
        double k = 1 - Math.pow(.93, dt), qi = 40 * energy[at(veinX, veinZ)];
        for (Plot p : plots) if (!p.ruin) qi += p.module.aura() * p.level;
        qi += .5 * (annex("a_autel") + annex("a_bassin") + annex("a_jardin"));
        stats.put("qi", flux * qi);
        stats.merge("disciples", k * (Math.min(wantDisciples(), Math.max(6, 1.2 * beds())) - get("disciples")), Double::sum);
        stats.merge("habitants", k * (Math.min(wantTown(), 1.1 * homes()) - get("habitants")), Double::sum);
        stats.put("nourriture", 6 + 9 * count("ferme") + 2 * count("jardin") * flux + annex("a_potager") - .25 * (get("disciples") + get("habitants")));
        stats.put("combat", (double) (sum("entrainement") + sum("arene") + sum("caserne") + sum("tour")));
        stats.put("menace", 6 + 11 * h + .02 * Math.min(600, get("richesse")) + 3 * Math.sin(day / 9));
        stats.put("richesse", Math.max(0, get("richesse") + dt * (3 + .25 * get("habitants") + 2 * count("marche") + 3 * count("missions") + 1.5 * (count("forge") + count("alchimie")) + .2 * (annex("a_etal") + annex("a_remise")) - .1 * plots.size())));
        for (Plot p : plots) if (p.module.name().equals("portail")) { p.portal = 0; for (int i = 0; i < p.level; i++) if (get("qi") >= PORTAL[i]) p.portal++; }
        if (h == 0) return;
        double w = data.vein, sx = data.vein * veinX, sz = data.vein * veinZ, aw = 0, ax = 0, az = 0, area = 0;
        for (Plot p : plots) {
            double q = p.module.pull() * p.level, a = p.level > 0 ? p.module.admin() : 0;
            if (!p.ruin) { w += q; sx += q * p.x; sz += q * p.z; }
            aw += a; ax += a * p.x; az += a * p.z;
            if (core(p.module) && !p.module.name().equals("portail")) area += (p.x1 - p.x0 + 1) * (p.z1 - p.z0 + 1);
        }
        double g = 1 - Math.pow(1 - data.glide, dt);
        centerX += g * (.6 * sx / w + .25 * veinX + .15 * ax / aw - centerX);
        centerZ += g * (.6 * sz / w + .25 * veinZ + .15 * az / aw - centerZ);
        radius += (1 - Math.pow(.9, dt)) * (Math.sqrt(area / (Math.PI * DENSITY[0][1])) * (.6 + .4 * flux) - radius);
    }

    /** Une maison vide trop longtemps tombe en ruine. Elle est réparée quand les gens reviennent. */
    private Plot decline() {
        if (get("habitants") >= .72 * homes() || homes() < 9) { emptySince = day; return null; }
        if (day - emptySince <= 20) return null;
        emptySince = day - 14;
        Plot far = null;
        boolean market = count("marche") > 1 && get("habitants") < 30;
        for (Plot p : plots) {
            String n = p.module.name();
            if (market ? !n.equals("marche") : !HOMES.containsKey(n) || n.equals("auberge") || p.level == 0 || p.ruin) continue;
            if (far == null || market || Math.hypot(p.x - centerX, p.z - centerZ) > Math.hypot(far.x - centerX, far.z - centerZ)) far = p;
        }
        if (far != null) far.ruin = true;
        return far;
    }

    // ------------------------------------------------------------------ choix d'une place

    /** Distance au bord de la parcelle la plus proche de ce module, ou null. */
    private float[] distanceTo(String name) {
        float[] out = null;
        for (Plot p : plots) {
            if (!p.module.name().equals(name)) continue;
            if (out == null) { out = new float[SIZE]; Arrays.fill(out, Float.MAX_VALUE); }
            for (int x = 0, i = 0; x < N; x++) {
                float dx = Math.max(0, Math.max(p.x0 - x, x - p.x1));
                for (int z = 0; z < N; z++, i++) { float dz = Math.max(0, Math.max(p.z0 - z, z - p.z1)); out[i] = Math.min(out[i], dx * dx + dz * dz); }
            }
        }
        if (out != null) for (int i = 0; i < SIZE; i++) out[i] = (float) Math.sqrt(out[i]);
        return out;
    }

    /** Écart vide entre deux parcelles. */
    private static double gap(Plot a, Plot b) {
        return Math.hypot(Math.max(0, Math.max(a.x0 - b.x1, b.x0 - a.x1)), Math.max(0, Math.max(a.z0 - b.z1, b.z0 - a.z1)));
    }

    /** Écart vide demandé par le feng shui, bord à bord. Les distances des règles vont de centre à centre. */
    private Map<String, Float> forbidden(Module m) {
        Map<String, Float> out = new LinkedHashMap<>();
        for (Map.Entry<String, Float> e : m.avoid().entrySet()) out.put(e.getKey(), e.getValue() * .42f);
        for (Module o : data.modules.values()) if (o.avoid().containsKey(m.name())) out.merge(o.name(), o.avoid().get(m.name()) * .42f, Math::max);
        return out;
    }

    /** La part de la note qui ne dépend pas de l'orientation. reach : demi-taille moyenne du bâtiment. */
    private float[] common(Module m, float reach) {
        float[] q = Grid.noise(seed + plots.size() * 7L, 6);
        for (int i = 0; i < SIZE; i++) q[i] *= 3;
        Plot hall = first("hall"), gate = first("portail");
        for (Map.Entry<String, Float> e : m.near().entrySet()) {
            float v = e.getValue();
            switch (e.getKey()) {
                case "haut" -> { float a = .5f * v * (sect.high() > 0 ? 1 : .5f); for (int i = 0; i < SIZE; i++) q[i] += a * Math.max(-8, Math.min(26, height[i] - hall.y)); }
                case "veine" -> { for (int i = 0; i < SIZE; i++) q[i] += 16 * v * energy[i]; }
                case "eau" -> { for (int i = 0; i < SIZE; i++) q[i] -= .16f * v * Math.min(waterDistance[i], 90); }
                case "muraille", "devant" -> {}
                case "derriere" -> {
                    int[] b = box(hall.piece, hall.level, 0, 1);
                    double far = b[3] + 5 + reach, cx = hall.x + Grid.rotX(hall.turn, 0, 1) * far, cz = hall.z + Grid.rotZ(hall.turn, 0, 1) * far;
                    for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) q[i] -= (float) (.7 * Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)));
                }
                default -> {                                               // voisin aimé : au plus près, une allée entre les deux
                    float[] d = distanceTo(e.getKey());
                    float ideal = 5 + Math.max(0, v - 55) * .4f;
                    if (d != null) for (int i = 0; i < SIZE; i++) q[i] -= .45f * Math.abs(d[i] - reach - ideal);
                }
            }
        }
        for (Map.Entry<String, Float> e : forbidden(m).entrySet()) {
            float[] d = distanceTo(e.getKey());
            if (d != null) for (int i = 0; i < SIZE; i++) q[i] -= 2.8f * Math.max(0, e.getValue() + reach - d[i]);
        }
        if (sect.water() > 0) for (int i = 0; i < SIZE; i++) q[i] -= .1f * sect.water() * Math.min(waterDistance[i], 70);
        if (gate != null && !m.name().equals("portail") && !m.name().equals("porte_ville")) {
            if (!m.town()) for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) q[i] -= (float) (.12 * Math.sqrt((x - hall.x) * (x - hall.x) + (z - hall.z) * (z - hall.z)));
            // on se colle aux voisins et on bouche les trous : distance au bâti, puis part de bâti autour
            float[] near = Grid.distance(taken);
            float[] around = Grid.share(taken, Math.round(reach) + 12);
            int zone = m.town() ? 2 : core(m) ? 0 : 1;
            boolean full = density()[zone] > DENSITY[zone][2];
            float ideal = m.decor() ? 2 : full ? 8 : 4, pull = m.name().equals("ferme") ? .25f : m.decor() ? 1.2f : .6f;
            for (int i = 0; i < SIZE; i++) q[i] += (m.name().equals("ferme") ? 0 : full ? 8 : 26) * around[i] - pull * Math.min(70, Math.max(0, near[i] - reach - ideal));
            SectWalls w = walls[m.town() ? 1 : 0];                        // la frontière ne s'agrandit que si l'intérieur est assez rempli
            float cost = density()[zone] > DENSITY[zone][2] ? 0 : density()[zone] > DENSITY[zone][1] ? 6 : 14;
            if (w != null && !m.name().equals("ferme")) for (int i = 0; i < SIZE; i++) if (!w.inside[i]) q[i] -= cost;
        }
        if (m.decor()) for (Plot p : plots) if (p.module == m)
            for (int x = Math.max(0, p.x - 90); x < Math.min(N, p.x + 90); x++) for (int z = Math.max(0, p.z - 90); z < Math.min(N, p.z + 90); z++) q[at(x, z)] -= (float) (60 * Math.exp(-Math.hypot(x - p.x, z - p.z) / 16));
        return q;
    }

    private float[] density;
    private double densityDay = -1;

    /** Part de terrain bâti : coeur, anneau interne, ville, frontière. Le terrain compté est celui à moins de 10 blocs d'un bâtiment. */
    public float[] density() {
        if (density != null && densityDay == day) return density;
        density = new float[4];
        Plot a = first("portail"), b = first("porte_ville");
        if (a == null || b == null) return density;
        densityDay = day;
        int fx = Grid.rotX(a.turn, 0, -1), fz = Grid.rotZ(a.turn, 0, -1), d = (b.x - a.x) * fx + (b.z - a.z) * fz;
        int[] near = Grid.steps(taken), all = new int[4], used = new int[4];
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) {
            if (near[i] > 10 || water[i]) continue;
            int av = (x - a.x) * fx + (z - a.z) * fz, k = av > d ? 3 : av > 0 ? 2 : Math.hypot(x - centerX, z - centerZ) <= radius ? 0 : 1;
            all[k]++;
            if (taken[i]) used[k]++;
        }
        for (int k = 0; k < 4; k++) density[k] = used[k] / (float) Math.max(1, all[k]);
        return density;
    }

    /** Une note par case pour cette orientation. Une case interdite vaut -1e9. */
    private float[] score(Module m, int size0, int t, int extra, float[] common, float[] roadDistance, float[] wallDistance, float[] yards) {
        String name = m.name(), piece = piece(name);
        int[] b = box(piece, size0, t, 0), door = door(piece, size0, t, false);
        int hw = Math.max(-b[0], b[1]), hd = Math.max(-b[2], b[3]), margin = m.decor() ? 1 : GAP + 1;
        boolean axis = name.equals("place");
        boolean[] lane = roads.lane();
        int[] lo = Grid.extreme(height, hw, hd, false), hi = Grid.extreme(height, hw, hd, true), busy = new int[SIZE], close = new int[SIZE];
        for (int i = 0; i < SIZE; i++) { busy[i] = taken[i] || court[i] || !m.decor() && !founding(name) && reserved[i] != 0 ? 1 : 0; close[i] = water[i] || wall[i] || (road[i] || lane[i]) && !axis ? 1 : 0; }
        busy = Grid.extreme(busy, hw + margin, hd + margin, true);
        close = Grid.extreme(close, hw + (m.decor() ? 1 : 2), hd + (m.decor() ? 1 : 2), true);
        Plot hall = first("hall"), gate = first("portail"), town = first("porte_ville");
        boolean ringed = radius > 0 && !m.town() && !name.equals("hall") && !name.equals("portail"), zoned = gate != null && !name.equals("portail") && !name.equals("porte_ville");
        int gx = 0, gz = 0, depth = 0;
        if (gate != null) { gx = Grid.rotX(gate.turn, 0, -1); gz = Grid.rotZ(gate.turn, 0, -1); if (town != null) depth = (town.x - gate.x) * gx + (town.z - gate.z) * gz; }
        int half = gz != 0 ? hd : hw, fx = Grid.rotX(t, 0, -1), fz = Grid.rotZ(t, 0, -1), size = Math.max(hw, hd);
        int front = axis ? -box(hall.piece, 3, 0, 1)[2] + 6 + half : 0;     // la place du hall adulte est gardée
        float[] q = new float[SIZE];
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) {
            q[i] = -1e9f;
            int rg = hi[i] - lo[i];
            if (busy[i] + close[i] != 0 || rg > m.slope() + extra || x < EDGE + hw || z < EDGE + hd || x >= N - EDGE - hw || z >= N - EDGE - hd) continue;
            float v = common[i] - 1.6f * (float) Math.pow(rg, 1.25);
            int dx = Math.max(0, Math.min(N - 1, x + door[0])), dz = Math.max(0, Math.min(N - 1, z + door[1]));
            v -= 1.4f * Math.abs(height[at(dx, dz)] - (lo[i] + hi[i]) / 2f) + 10 * yards[i];
            if (roadDistance != null && !axis) { float d = roadDistance[at(dx, dz)]; v -= 1.1f * Math.abs(d - 3) + (d > 58 ? 40 : 0); }
            if (wallDistance != null) v -= .6f * Math.abs(wallDistance[i] - hw - 5);
            if (ringed) {
                double d = Math.sqrt((x - centerX) * (x - centerX) + (z - centerZ) * (z - centerZ));
                if (m.ring().equals("coeur")) v -= 1.1 * Math.max(0, d - radius);
                else if (m.ring().equals("interne")) v -= (name.equals("meditation") || name.equals("arbre") ? .2 : 1.1) * Math.max(0, radius + size * .5 - d) + .35 * Math.max(0, d - radius - 60);
            }
            if (zoned) {                                                   // la ville reste devant le portail, la secte derrière
                int av = (x - gate.x) * gx + (z - gate.z) * gz, la = (x - hall.x) * gz + (z - hall.z) * gx;
                if (name.equals("ferme")) { if (av < depth + 13 + half) continue; }
                else if (name.equals("tour") && walls[0] != null && !walls[0].inside[i]) continue;
                else if (m.town()) { if (av < 14 + half || av > depth - 12 - half) continue; v -= .38f * Math.abs((x - gate.x) * gz + (z - gate.z) * gx); }
                else if (av > -9 - half) continue;
                if (name.equals("tour")) {                                 // la première garde un flanc du portail, la deuxième prend le flanc opposé
                    Plot twin = null;
                    for (Plot o : plots) if (o.module == m) twin = o;
                    if (twin == null) v -= .9f * Math.max(0, 60 - Math.abs(la)) + .25f * Math.max(0, -av - 60);
                    else {
                        int tla = (twin.x - hall.x) * gz + (twin.z - hall.z) * gx, tav = (twin.x - gate.x) * gx + (twin.z - gate.z) * gz;
                        if (la * tla > 0 || Math.abs(la - tla) < 90) v -= 200;
                        v -= .8f * Math.abs(la + tla) + .5f * Math.abs(av - tav);
                    }
                }
                if (axis) {                                                // l'esplanade est sur l'axe, juste devant le grand hall
                    int far = (x - hall.x) * gx + (z - hall.z) * gz;
                    if (t != hall.turn || far < front || Math.abs(la) > Math.min(3, extra) * 6) continue;
                    v -= 3 * (far - front) + 4 * Math.abs(la);
                } else if (!m.decor()) v -= .35f * (Math.floorMod(la, 4) + Math.floorMod(av, 4));   // façades alignées
            }
            int room = fx != 0 ? fx > 0 ? N - x : x : fz > 0 ? N - z : z;
            if (name.equals("hall")) {
                v -= 1.5f * Math.max(0, ROOM - room) + .8f * Math.max(0, (float) Math.hypot(x - veinX, z - veinZ) - 6);
                v += .75f * Math.max(-9, Math.min(9, height[i] - height[at(Math.max(0, Math.min(N - 1, x + door[0] * 3)), Math.max(0, Math.min(N - 1, z + door[1] * 3)))]));
            } else if (name.equals("portail")) {
                double d = Math.hypot(x - hall.x, z - hall.z), along = (x - hall.x) * fx + (z - hall.z) * fz, cos = along / Math.max(d, 1);
                if (t != hall.turn || along < 116) continue;
                v -= 1.5 * Math.max(0, Math.abs(height[i] - hall.y) - 12);     // l'axe sacré garde une pente douce
                v -= .8 * Math.abs(d - GATE) + 90 * (1 - cos) + 1.2 * Math.abs((x - hall.x) * fz + (z - hall.z) * fx) + 3 * Math.max(0, 215 - room);
            } else if (name.equals("porte_ville")) {                       // dans l'axe du portail, sur la même grille de 8 que les murs
                int av = (x - gate.x) * fx + (z - gate.z) * fz, la = (x - gate.x) * Math.abs(fz) + (z - gate.z) * Math.abs(fx);
                if (t != gate.turn || av < 96 || av > 168 || av % 8 != 0 || la % 8 != 0 || Math.abs(la) > 80) continue;
                v -= .8f * Math.abs(av - TOWN) + .9f * Math.abs(Math.abs(la) - 16);   // décalée : la grande allée fait une courbe en ville
            }
            q[i] = v;
        }
        return q;
    }

    private static boolean founding(String n) { return n.equals("hall") || n.equals("portail") || n.equals("place") || n.equals("porte_ville"); }

    private record Spot(float score, int turn, int x, int z) {}

    record Backup(int[] height, boolean[] taken, boolean[] yard, boolean[] water, byte[] reserved, boolean[] court, SectRoads.State roads, List<Plot> plots, List<int[]> where, List<Annex> annexes, List<SectCourts.Court> courts, List<Plot[]> slots) {}

    Backup backup() {
        return new Backup(height.clone(), taken.clone(), yard.clone(), water.clone(), reserved.clone(), court.clone(), roads.save(), new ArrayList<>(plots), plots.stream().map(Plot::where).toList(), new ArrayList<>(annexes),
                new ArrayList<>(courts.list), courts.list.stream().map(c -> c.slots.clone()).toList());
    }

    void restore(Backup b) {
        System.arraycopy(b.height, 0, height, 0, SIZE); System.arraycopy(b.taken, 0, taken, 0, SIZE); System.arraycopy(b.yard, 0, yard, 0, SIZE); System.arraycopy(b.water, 0, water, 0, SIZE);
        System.arraycopy(b.reserved, 0, reserved, 0, SIZE); System.arraycopy(b.court, 0, court, 0, SIZE);
        roads.load(b.roads);
        plots.clear(); plots.addAll(b.plots);
        for (int i = 0; i < b.where.size(); i++) b.plots.get(i).back(b.where.get(i));
        annexes.clear(); annexes.addAll(b.annexes);
        courts.list.clear(); courts.list.addAll(b.courts);
        for (int i = 0; i < b.slots.size(); i++) System.arraycopy(b.slots.get(i), 0, b.courts.get(i).slots, 0, 5);
    }

    public String relief() { return relief.strength + "/" + relief.pond; }

    void drop(List<Annex> list) { gardens.drop(list); }

    boolean[] lane() { return roads.lane(); }

    public List<SectCourts.Court> courts() { return courts.list; }

    void clear(int x0, int x1, int z0, int z1) { gardens.clear(x0, x1, z0, z1); roads.cut(x0, x1, z0, z1); }

    /** Pose un bâtiment de cour déjà cadré et vérifie tout. En cas d'échec, tout revient comme avant. */
    boolean make(Plot p, Backup before) {
        settle(p, false);
        plots.add(p);
        boolean linked = roads.maintain();
        String fault = linked ? SectCheck.first(this) : "chemin impossible";
        if (fault == null) return true;
        restore(before);
        alerts.merge("étape annulée, " + fault, 1, Integer::sum);
        return false;
    }

    /** Les contrôles avant la pose. Un seul raté annule l'étape. */
    private boolean valid() {
        return SectCheck.first(this) == null;
    }

    void frame(Plot p, int level) {
        int[] b = box(p.piece, level, p.turn, p.module.decor() ? 0 : 1);
        p.level = level; p.x0 = p.x + b[0]; p.x1 = p.x + b[1]; p.z0 = p.z + b[2]; p.z1 = p.z + b[3];
    }

    /** Pose la parcelle sur le terrain : elle coupe les routes et enlève les annexes qu'elle recouvre. */
    private void settle(Plot p, boolean median) {
        if (median) {
            int[] h = new int[(p.x1 - p.x0 + 1) * (p.z1 - p.z0 + 1)];
            int n = 0;
            for (int x = p.x0; x <= p.x1; x++) for (int z = p.z0; z <= p.z1; z++) h[n++] = height[at(x, z)];
            p.y = Grid.median(h, n);
            if (p.module.name().equals("portail") && first("hall") != null) p.y = Math.max(first("hall").y - 16, Math.min(first("hall").y + 12, p.y));
            if (p.module.name().equals("place") && first("portail") != null) {   // il faut la place d'un escalier vers le hall et vers le portail
                Plot hall = first("hall"), gate = first("portail");
                int[] big = box(hall.piece, 3, hall.turn, 1);
                Plot adult = new Plot();
                adult.x0 = hall.x + big[0]; adult.x1 = hall.x + big[1]; adult.z0 = hall.z + big[2]; adult.z1 = hall.z + big[3];
                int a = Math.max(1, (int) gap(p, adult) - 3), b = Math.max(1, (int) gap(p, gate) - 11);
                p.y = Math.max(gate.y - b, Math.min(gate.y + b, p.y));
                p.y = Math.max(hall.y - a, Math.min(hall.y + a, p.y));
            }
        }
        gardens.clear(p.x0 - 1, p.x1 + 1, p.z0 - 1, p.z1 + 1);
        roads.cut(p.x0, p.x1, p.z0, p.z1);
        level(p);
    }

    /** Une allée neuve passe ici : les annexes qu'elle touche partent. */
    void gardens(Set<Integer> cells) {
        Set<Annex> hit = new HashSet<>();
        for (int c : cells) if (yard[c]) for (Annex a : annexes) if (c / N >= a.x0() && c / N <= a.x1() && c % N >= a.z0() && c % N <= a.z1()) hit.add(a);
        for (Annex a : hit) gardens.clear(a.x(), a.x(), a.z(), a.z());
    }

    private void lift(Plot p) {
        plots.remove(p);
        for (int x = p.x0; x <= p.x1; x++) Arrays.fill(taken, at(x, p.z0), at(x, p.z1) + 1, false);
    }

    /** Cherche la meilleure place à la taille réelle de ce niveau et y relie une allée. old : bâtiment qui déménage, déjà retiré, ou null. */
    private Plot place(String name, int level, Plot old, Set<Integer> without) {
        Module m = module(name);
        String piece = piece(name);
        boolean first = name.equals("hall"), gate = name.equals("portail"), town = name.equals("porte_ville");
        int[] b0 = box(piece, level, 0, 0);
        float[] common = common(m, (b0[1] - b0[0] + b0[3] - b0[2]) / 4f), near = first || !any(road) ? null : Grid.distance(road), wallsAt = m.near().containsKey("muraille") && any(wall) ? Grid.distance(wall) : null;
        float[] yards = Grid.share(yard, Math.round((b0[1] - b0[0] + b0[3] - b0[2]) / 4f));
        for (int extra : first || gate ? new int[] {0, 3, 8} : m.decor() ? new int[] {0, 3} : name.equals("place") ? new int[] {0, 3, 8, 30} : new int[] {0, 3, 8, 16}) {     // terrain dur : on accepte de plus grandes terrasses
            List<Spot> spots = new ArrayList<>();
            for (int t = 0; t < 4; t++) {
                if (first && without.contains(t) || gate && t != first("hall").turn || town && t != first("portail").turn) continue;
                float[] q = score(m, level, t, extra, common, near, wallsAt, yards);
                for (int k = 0; k < 5; k++) {
                    int best = 0;
                    for (int i = 1; i < SIZE; i++) if (q[i] > q[best]) best = i;
                    if (q[best] < -1e8f) break;
                    int x = best / N, z = best % N;
                    spots.add(new Spot(q[best], t, x, z));
                    for (int a = Math.max(0, x - 6); a <= Math.min(N - 1, x + 6); a++) for (int c = Math.max(0, z - 6); c <= Math.min(N - 1, z + 6); c++) q[at(a, c)] = -1e9f;
                }
            }
            spots.sort((a, c) -> Float.compare(c.score, a.score));
            for (Spot s : spots.subList(0, Math.min(gate ? 14 : 7, spots.size()))) {
                Backup before = backup();
                Plot p = old == null ? new Plot() : old;
                int[] was = p.where();
                p.module = m; p.piece = piece; p.x = s.x; p.z = s.z; p.turn = s.turn;
                frame(p, level);
                if (old == null) { p.born = day; p.wait = day + 6; }
                settle(p, true);
                plots.add(p);
                if (first) return p;
                if (gate) {                                               // la porte de ville fixe tout de suite l'axe de la ville
                    Plot axis = place("porte_ville", 1, null, Set.of());
                    if (axis != null) { axis.level = 0; reserve(first("hall"), p); if (roads.maintain()) return p; }
                } else if (town || roads.maintain() && valid()) return p;
                restore(before);
                p.back(was);
            }
        }
        return null;
    }

    /** Le terrain de l'axe sacré est gardé dès la fondation : hall adulte, esplanade adulte et portail adulte. */
    private void reserve(Plot hall, Plot gate) {
        int[] h = box(hall.piece, 3, hall.turn, 5), g = box(gate.piece, 3, gate.turn, 3);
        int fx = Math.abs(Grid.rotX(hall.turn, 0, 1)), wide = 37;
        for (int x = hall.x + h[0]; x <= hall.x + h[1]; x++) for (int z = hall.z + h[2]; z <= hall.z + h[3]; z++) if (Grid.in(x, z)) reserved[at(x, z)] = 1;
        for (int x = gate.x + g[0]; x <= gate.x + g[1]; x++) for (int z = gate.z + g[2]; z <= gate.z + g[3]; z++) if (Grid.in(x, z)) reserved[at(x, z)] = 1;
        for (int x = Math.min(hall.x, gate.x) - (fx == 0 ? wide : 0); x <= Math.max(hall.x, gate.x) + (fx == 0 ? wide : 0); x++)
            for (int z = Math.min(hall.z, gate.z) - (fx == 0 ? 0 : wide); z <= Math.max(hall.z, gate.z) + (fx == 0 ? 0 : wide); z++) if (Grid.in(x, z)) reserved[at(x, z)] = 1;
    }

    static boolean any(boolean[] m) { for (boolean b : m) if (b) return true; return false; }

    // ------------------------------------------------------------------ conflits et déménagements

    /** Poids dans un conflit : catégorie, niveau, énergie et ancienneté. */
    private double strength(Plot p, int level) {
        return data.categories.get(p.module.category()) * Math.max(1, level) * (1 + Math.max(0, p.module.aura()) / 10) * (1 + (day - p.born) / 300) * p.module.weight() / 60;
    }

    /** Vrai si le voisin doit céder sa place. Le coeur sacré ne cède jamais à l'anneau interne ni à la ville. */
    private boolean yields(Plot o, Plot p) {
        if (fixed(o) || o.court != null || p.module.decor()) return false;
        if (o.module.decor()) return true;
        if (core(o.module) != core(p.module)) return core(p.module);
        return (p.module.name().equals("hall") || day - o.moved > 30) && strength(p, p.level + 1) > strength(o, o.level);
    }

    /** Un site possible pour s'agrandir : décalage et voisins qui doivent céder. */
    private record Site(double cost, int x, int z, List<Plot> losers) {}

    /** Fait passer un bâtiment au niveau suivant : sur place, un peu décalé, en poussant des voisins plus faibles, ou ailleurs. Renvoie null, ou ce qui s'est passé. */
    private String grow(Plot p) {
        int next = p.level + 1, ox = p.x, oz = p.z;
        if (p.level == 0) { p.level = 1; return ""; }
        int[] was = box(p.piece, p.level, p.turn, 0), b = box(p.piece, next, p.turn, p.module.decor() ? 0 : 1);
        if (Arrays.equals(was, box(p.piece, next, p.turn, 0)) && p.court == null) { p.level = next; return ""; }
        if (p.court != null) return inCourt(p, next);
        Plot gate = first("portail"), hall = first("hall"), town = first("porte_ville");
        int gx = Grid.rotX(gate.turn, 0, -1), gz = Grid.rotZ(gate.turn, 0, -1), depth = (town.x - gate.x) * gx + (town.z - gate.z) * gz;
        boolean still = fixed(p), axis = p.module.name().equals("place");
        int limit = p.module.name().equals("hall") ? 9 : still || core(p.module) ? 7 : 3, slide = still ? 0 : axis ? 40 : 14;
        List<Site> sites = new ArrayList<>();
        for (int a = -slide; a <= slide; a += 2) for (int c = -slide; c <= slide; c += 2) {
            if (axis && (gx == 0 ? a != 0 : c != 0)) continue;
            int x = ox + a, z = oz + c, x0 = x + b[0], x1 = x + b[1], z0 = z + b[2], z1 = z + b[3];
            if (x0 < EDGE || z0 < EDGE || x1 >= N - EDGE || z1 >= N - EDGE) continue;
            if (!still) {
                int near = (gx != 0 ? gx > 0 ? x1 - gate.x : gate.x - x0 : gz > 0 ? z1 - gate.z : gate.z - z0), far = (gx != 0 ? gx > 0 ? x0 - gate.x : gate.x - x1 : gz > 0 ? z0 - gate.z : gate.z - z1);
                if (p.module.town() ? far < 12 || near > depth - 10 : near > -9) continue;
            }
            double cost = 3 * Math.hypot(a, c);
            List<Plot> losers = new ArrayList<>();
            boolean ok = true;
            for (Plot o : plots) {
                if (o == p || o.x1 < x0 - GAP || o.x0 > x1 + GAP || o.z1 < z0 - GAP || o.z0 > z1 + GAP) continue;
                if (!yields(o, p)) { ok = false; break; }
                losers.add(o);
                cost += o.module.decor() ? 6 : 28 + strength(o, o.level);
            }
            if (!ok || losers.size() > limit) continue;
            int low = 999, high = -999, wet = 0, cells = 0;
            for (int i = x0; i <= x1; i += 2) for (int j = z0; j <= z1; j += 2) { int q = at(i, j), top = water[q] ? waterTop[q] : height[q]; cells++; low = Math.min(low, top); high = Math.max(high, top); if (water[q]) wet++; if (wall[q]) cost += .15; if (yard[q]) cost += .02; }
            if (wet > (still || axis ? cells * .3 : 0) || high - low > p.module.slope() + (still || axis ? 34 : 14)) continue;
            sites.add(new Site(cost + wet + 1.5 * (high - low), x, z, losers));
        }
        sites.sort((c, d) -> Double.compare(c.cost, d.cost));
        int tries = 0;
        for (int i = 0; i < sites.size() && tries < 5; i += 1 + i * 2) {
            Site s = sites.get(i);
            tries++;
            Backup before = backup();
            List<Plot> losers = new ArrayList<>(s.losers);
            for (Plot o : losers) lift(o);
            boolean moved = s.x != ox || s.z != oz;
            lift(p);
            plots.add(p);
            p.x = s.x; p.z = s.z;
            frame(p, next);
            settle(p, moved);
            boolean good = roads.maintain();
            if (good) good = valid();
            losers.sort((c, d) -> Double.compare(strength(d, d.level), strength(c, c.level)));
            StringBuilder text = new StringBuilder();
            for (Plot o : losers) {
                if (!good) break;
                good = place(o.module.name(), o.level, o, Set.of()) != null || o.module.decor();     // un arbre sans place disparaît
                if (!o.module.decor()) text.append(text.isEmpty() ? " · déménage : " : ", ").append(o.module.title());
            }
            if (!good) { restore(before); continue; }
            for (Plot o : losers) transit(o);
            walled(p);
            return text.toString();
        }
        if (!still && !axis) {                                            // aucune place autour : tout le bâtiment part ailleurs
            Backup before = backup();
            lift(p);
            if (place(p.module.name(), next, p, Set.of()) != null) { transit(p); walled(p); return " · déménage"; }
            restore(before);
        }
        p.wait = day + 12;
        alerts.merge("agrandissement reporté", 1, Integer::sum);
        return null;
    }

    /** Dans une cour, la façade ne bouge pas. Seuls un arbre ou une annexe peuvent gêner, et ils cèdent. */
    private String inCourt(Plot p, int next) {
        Backup before = backup();
        lift(p);
        courts.align(p, next);
        frame(p, next);
        StringBuilder text = new StringBuilder();
        List<Plot> losers = new ArrayList<>();
        for (Plot o : plots) if (o.x1 >= p.x0 && o.x0 <= p.x1 && o.z1 >= p.z0 && o.z0 <= p.z1) losers.add(o);
        for (Plot o : losers) lift(o);
        plots.add(p);
        settle(p, false);
        boolean good = roads.maintain() && valid();
        for (Plot o : losers) { if (good) good = o.court == null && (place(o.module.name(), o.level, o, Set.of()) != null || o.module.decor()); text.append(" · déménage : ").append(o.module.title()); }
        if (!good) { restore(before); p.wait = day + 12; alerts.merge("agrandissement reporté", 1, Integer::sum); return null; }
        for (Plot o : losers) transit(o);
        walled(p);
        return text.toString();
    }

    /** Un déménagement coûte de la richesse et rend le bâtiment inactif quelques jours. */
    private void transit(Plot p) {
        if (!p.module.decor()) moves++;
        p.moved = day;
        p.idle = day + 1 + 2 * p.level;
        stats.put("richesse", Math.max(0, get("richesse") - (p.module.decor() ? 1 : (p.module.town() ? 4 : 8) * p.level)));
    }

    /** Une muraille traversée est retracée tout de suite. */
    private void walled(Plot p) {
        boolean hit = crossed();
        for (int x = p.x0; !hit && x <= p.x1; x++) for (int z = p.z0; z <= p.z1; z++) if (wall[at(x, z)]) { hit = true; break; }
        boolean gate = p.module.name().equals("portail") || p.module.name().equals("porte_ville");
        if (!hit && !gate) return;
        for (int k = 0; k < 2; k++) if (walls[k] != null) buildWall(k == 1, wallLevel[k]);
        if (hit) alerts.merge("muraille retracée", 1, Integer::sum);
    }

    private boolean crossed() { for (int i = 0; i < SIZE; i++) if (wall[i] && (road[i] || court[i] || taken[i])) { Plot a = first("portail"), b = first("porte_ville"); if (!within(a, i) && !within(b, i)) return true; } return false; }

    static boolean within(Plot p, int i) { return i / N >= p.x0 && i / N <= p.x1 && i % N >= p.z0 && i % N <= p.z1; }

    /** Le bâtiment le plus mal placé (feng shui, coeur qui a grandi, tour loin du mur) essaie de déménager. Renvoie null si rien n'a bougé. */
    private Plot rezone() {
        Plot worst = null;
        double most = 0;
        float[] far = walls[0] == null ? null : Grid.distance(wall);
        for (Plot p : plots) {
            if (fixed(p) || p.court != null || core(p.module) || p.module.decor() || p.level == 0 || p.ruin || day - p.moved < 45 || day - p.born < 25) continue;
            double v = trouble(p, far);
            if (v > most) { most = v; worst = p; }
        }
        if (worst == null) return null;
        Backup before = backup();
        lift(worst);
        double old = worst.moved;
        worst.moved = day;
        if (place(worst.module.name(), worst.level, worst, Set.of()) != null && trouble(worst, far) < most * .5) { worst.moved = old; transit(worst); walled(worst); return worst; }
        restore(before);
        return null;
    }

    private double trouble(Plot p, float[] wallDistance) {
        double v = 0;
        for (Map.Entry<String, Float> e : forbidden(p.module).entrySet()) for (Plot o : plots) if (o != p && o.module.name().equals(e.getKey())) v = Math.max(v, e.getValue() * .6 - gap(p, o));
        if (p.module.ring().equals("interne") && !p.module.name().equals("meditation") && !p.module.name().equals("jardin")) v = Math.max(v, radius * .5 - Math.hypot(p.x - centerX, p.z - centerZ));
        if (p.module.name().equals("tour") && wallDistance != null) v = Math.max(v, wallDistance[at(p.x, p.z)] - 24);
        return v;
    }

    /** Aplanit la parcelle et adoucit les bords : talus si c'est bas, mur de pierre si c'est haut. */
    private void level(Plot p) { level(p.x0, p.x1, p.z0, p.z1, p.y, true); }

    void level(int x0, int x1, int z0, int z1, int y, boolean built) {
        for (int x = Math.max(0, x0 - 9); x <= Math.min(N - 1, x1 + 9); x++) for (int z = Math.max(0, z0 - 9); z <= Math.min(N - 1, z1 + 9); z++) {
            int i = at(x, z), d = Math.max(Math.max(x0 - x, x - x1), Math.max(z0 - z, z - z1));
            if (d <= 0) { height[i] = y; if (built) taken[i] = true; water[i] = false; continue; }   // une petite mare est comblée
            if (taken[i] || court[i] || road[i] || water[i] || yard[i]) continue;
            double h = Math.min(height[i], y + (d - 1) * (1.2 + rough[i]));
            if (y - h <= 5 && h < y) h = Math.max(h, y - (d - 1) * (.8 + .5 * rough[i]));
            height[i] = (int) Math.round(h);
        }
    }

    // ------------------------------------------------------------------ décisions

    private record Wish(double urgency, String action, String target, Plot plot, int level) {}

    /** Besoin entre 0 (inutile) et 2 (urgent). */
    private double need(Module m) {
        int d = count("dortoir"), wells = Math.max(1, (d + 1) / 2);
        return switch (m.need()) {
            case "logement" -> wantDisciples() > beds() ? Math.min(2, wantDisciples() / Math.max(beds(), 1)) : 0;
            case "eau" -> count("puits") < wells ? Math.min(2, wells / (double) Math.max(count("puits"), 1)) : 0;
            case "nourriture" -> get("nourriture") < 2 ? 1.8 : get("nourriture") < 8 ? .9 : 0;
            case "maisons" -> wantTown() > .9 * homes() ? Math.min(1.6, wantTown() / Math.max(homes(), 1)) : 0;
            default -> 1;
        };
    }

    private int outside(boolean town) {
        int c = 0;
        SectWalls w = walls[town ? 1 : 0];
        for (Plot p : plots) {
            String n = p.module.name();
            if (p.module.town() == town && p.level > 0 && !n.equals("portail") && !n.equals("porte_ville") && !n.equals("ferme") && !w.inside[at(p.x, p.z)]) c++;
        }
        return c;
    }

    /** Tout ce qui est possible aujourd'hui, du plus urgent au moins urgent. Le grand hall fixe le rang. */
    private List<Wish> wishes() {
        int h = level("hall");
        List<Wish> out = new ArrayList<>();
        double danger = get("menace") / 20;
        for (Module m : data.modules.values()) {
            String n = m.name();
            if (sect.without().contains(n) || retry.getOrDefault(n, -99.) > day - 8) continue;
            List<Plot> mine = plots.stream().filter(p -> p.module == m).toList();
            int limit = (m.max()[Math.max(0, h - 1)] + (piece(n).equals("bassin") ? 1 : 0)) / (piece(n).equals("bassin") ? 2 : 1), levels = Math.min(data.pieces.get(piece(n)).shapes().length, m.levels().length);
            double want = need(m), base = data.categories.get(m.category()) + (m.category().equals("combat") ? danger : m.category().equals("ville") ? count("marche") : 0), plus = m.weight() / 25 + .1 * m.aura();
            Plot ruin = mine.stream().filter(p -> p.ruin).findFirst().orElse(null);
            if (ruin != null && (n.equals("marche") ? get("habitants") > 34 : want > 0)) out.add(new Wish(base * want + plus + 2, "reparer", n, ruin, 0));
            else if (mine.size() < limit && want > 0 && ok(m.levels()[0])) out.add(new Wish(base * want * (1 - .5 * mine.size() / limit) + plus, "neuf", n, null, 0));
            for (int i = 0; i < mine.size(); i++) {
                Plot p = mine.get(i);
                if (p.level < levels && p.wait <= day && ok(m.levels()[p.level]) && (p.level == 0 || !n.equals("dortoir") || want > 0)) { out.add(new Wish(base * (n.equals("hall") ? 1.3 : .8) + plus - .1 * i, "agrandir", n, p, 0)); break; }
            }
        }
        double cat = data.categories.get("murailles") + danger;
        for (int k = 0; k < 2; k++) {
            SectData.Wall[] list = k == 0 ? data.sectWalls : data.townWalls;
            int i = wallLevel[k];
            if (i < list.length && ok(list[i].needs())) out.add(new Wish(cat + list[i].weight() / 25, "muraille", k == 0 ? "secte" : "ville", null, i + 1));
            else if (i > 0 && day - wallDay[k] > 14 && (outside(k == 1) > 0 || crossed())) out.add(new Wish(cat + 1, "muraille", k == 0 ? "secte" : "ville", null, i));
        }
        if (out.isEmpty()) for (int k = 0; k < 2; k++) if (wallLevel[k] > 0 && outside(k == 1) > 0) out.add(new Wish(1, "muraille", k == 0 ? "secte" : "ville", null, wallLevel[k]));
        out.sort((a, b) -> Double.compare(b.urgency, a.urgency));
        return out;
    }

    private void buildWall(boolean town, int level) {
        int k = town ? 1 : 0;
        walls[k] = SectWalls.trace(this, town, level, walls[k]);
        wallLevel[k] = level; wallDay[k] = day;
        if (!town && walls[1] != null) walls[1] = SectWalls.trace(this, true, wallLevel[1], walls[1]);   // la ville s'appuie sur la secte
        Arrays.fill(wall, false);
        for (SectWalls o : walls) if (o != null) for (SectWalls.Stake q : o.stakes) wall[at(q.x(), q.z())] = true;
    }

    /** Le hall et le portail se choisissent ensemble : la ville doit tenir devant. Faux si le terrain ne convient pas. */
    public boolean found() {
        while (!settleAxis() || !roomy()) {
            plots.clear(); annexes.clear(); roads.clear();
            Arrays.fill(taken, false); Arrays.fill(yard, false); Arrays.fill(reserved, (byte) 0);
            if (!relief.soften(height, water)) return false;                // trop raide ou trop d'eau : on adoucit encore
            System.arraycopy(height, 0, natural, 0, SIZE);
        }
        time(2);
        return true;
    }

    /** L'esplanade et une première cour tiennent-elles ? On les pose pour voir, puis on les retire. */
    private boolean roomy() {
        Backup before = backup();
        boolean ok = place("place", 1, null, Set.of()) != null && courts.build("dortoir") != null;
        restore(before);
        return ok;
    }

    private boolean settleAxis() {
        Set<Integer> tried = new HashSet<>();
        while (tried.size() < 4) {
            Plot hall = place("hall", 1, null, tried);
            if (hall == null) return false;
            if (place("portail", 1, null, Set.of()) != null) return true;
            tried.add(hall.turn);
            plots.clear(); annexes.clear(); roads.clear();
            System.arraycopy(natural, 0, height, 0, SIZE);
            Arrays.fill(taken, false); Arrays.fill(yard, false); Arrays.fill(reserved, (byte) 0);
        }
        return false;
    }

    /** Une action à la fois. Si la plus urgente est trop chère, la secte attend d'avoir la richesse. */
    public void live(double end, int patience, Listener listener) {
        double calm = 0;
        while (day < end && calm < patience) {
            boolean done = false;
            for (Wish w : wishes()) {
                double price = 12, days = 2.5;
                int level = w.level;
                String title;
                if (w.action.equals("muraille")) title = "Muraille de la " + w.target;
                else {
                    level = w.plot == null ? 1 : w.plot.level + (w.action.equals("agrandir") ? 1 : 0);
                    Piece piece = data.pieces.get(piece(w.target));
                    int size = piece.shapes()[Math.max(1, level) - 1][0].x().length;
                    price = Math.min(45, size / 90.); days = .5 + Math.min(3, size / 1200.);
                    title = w.target.equals("arbre") ? sect.tree().equals("bassin") ? "Bassin de lotus" : "Prunier" : module(w.target).title();
                }
                if (get("richesse") < price) { time(1); done = true; if (!listener.step("attente", "", 0)) return; break; }
                String more = "";
                switch (w.action) {
                    case "muraille" -> buildWall(w.target.equals("ville"), level);
                    case "neuf" -> {
                        Plot p = SectCourts.has(w.target) ? courts.build(w.target) : null;
                        if (p == null) p = place(w.target, 1, null, Set.of());      // aucune cour ne tient ici : le bâtiment se pose seul
                        if (p == null) {                                  // pas de place : on réessaie de plus en plus rarement
                            int f = failures.merge(w.target, 1, Integer::sum);
                            retry.put(w.target, day + 8 * Math.min(6, f - 1));
                            continue;
                        }
                        if (p.court != null && p.court.count() == 1) { roads.loop(p.court.porch); title += " · " + p.court.title(); }
                        walled(p);
                    }
                    case "reparer" -> { w.plot.ruin = false; if (!roads.maintain()) { w.plot.ruin = true; continue; } }
                    default -> { more = grow(w.plot); if (more == null) continue; }
                }
                stats.merge("richesse", -price, Double::sum);
                time(days);
                done = true; calm = 0;
                if (!listener.step(w.action, title + (level > 1 && w.action.equals("agrandir") ? " niveau " + level : "") + more + gardens.fill(2, 3), level)) return;
                break;
            }
            if (day - lastZoning > 9) {
                lastZoning = day;
                Plot moved = rezone();
                if (moved != null && !listener.step("demenager", moved.module.title(), moved.level)) return;
            }
            if (!done) {
                time(2); calm += 2;
                String more = gardens.fill(4, 6);
                if (!listener.step(more.isEmpty() ? "attente" : "annexe", more.isEmpty() ? "" : more.substring(3), 0)) return;
            }
            Plot ruin = decline();
            if (ruin != null) { roads.maintain(); if (!listener.step("ruine", ruin.module.title(), ruin.level)) return; }
        }
    }
}
