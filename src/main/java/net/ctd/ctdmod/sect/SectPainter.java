package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.sect.SectData.Shape;

/** Traduit l'état d'une secte en blocs, puis donne seulement ce qui change d'une étape à l'autre. */
public final class SectPainter {
    /** Remet le bloc d'origine du monde. */
    public static final int RESTORE = -1;
    private static final int AIR = 0, FLOOR = -64, CEILING = 319;

    /** Les blocs à changer : clé (voir key) et numéro dans la palette, du bas vers le haut. */
    public record Change(int[] keys, int[] blocks, List<String> palette) {}

    private final SectGrowth s;
    private final int[] natural, canopy;
    private final int[] under, below, tree = new int[SIZE];
    private boolean[] felled = new boolean[SIZE];
    private int[] land;
    private final String[] surface;
    private final String wood;
    private final List<String> palette = new ArrayList<>();
    private final Map<String, Integer> ids = new HashMap<>();
    private final Map<String, int[]> themes = new HashMap<>();
    private final float[] grain = Grid.noise(73, 3);
    private final List<Integer> lamps = new ArrayList<>();
    private Int2IntOpenHashMap before = new Int2IntOpenHashMap(), now;

    /** canopy : bloc non vide le plus haut (arbres compris). surface : bloc du dessus de chaque case. */
    public SectPainter(SectGrowth s, int[] canopy, String[] surface, String wood) { this(s, canopy, surface, wood, new boolean[SIZE], null, null); }

    /** trunk : un tronc pose sur le sol ici. under, below : bas de la roche du dessus et sol d'en dessous, quand il y a un vide entre les deux (sinon under vaut Integer.MIN_VALUE). */
    public SectPainter(SectGrowth s, int[] canopy, String[] surface, String wood, boolean[] trunk, int[] under, int[] below) {
        this.under = under; this.below = below;
        this.s = s; this.natural = s.relief.ground(); this.canopy = canopy; this.surface = surface; this.wood = wood;
        id("minecraft:air");
        trees(trunk);
        if (under != null) islands();
    }

    public static int key(int x, int y, int z) { return (y - FLOOR) * SIZE + at(x, z); }

    public static int keyX(int key) { return key % SIZE / N; }

    public static int keyY(int key) { return key / SIZE + FLOOR; }

    public static int keyZ(int key) { return key % SIZE % N; }

    private int id(String state) {
        Integer i = ids.get(state);
        if (i == null) { i = palette.size(); palette.add(state); ids.put(state, i); }
        return i;
    }

    private void put(int x, int y, int z, int block) { if (Grid.in(x, z) && y >= FLOOR && y <= CEILING) now.put(key(x, y, z), block); }

    void put(int x, int y, int z, String name) { put(x, y, z, id(name.indexOf(':') < 0 ? "minecraft:" + name : name)); }

    String name(int x, int y, int z) { int b = now.getOrDefault(key(x, y, z), -1); return b < 0 ? "" : palette.get(b); }

    private String stone(int x, int z) { float f = grain[at(x, z)]; return f < .3 ? "mossy_stone_bricks" : f < .75 ? "stone_bricks" : "andesite"; }

    /** Palette des pièces avec les blocs de la secte ou le bois de la ville. */
    private int[] theme(String key, Map<String, String> swap) {
        return themes.computeIfAbsent(key, q -> {
            int[] out = new int[s.data.palette.length];
            for (int i = 0; i < out.length; i++) {
                String state = s.data.palette[i];
                if (state.startsWith("minecraft:")) state = "minecraft:" + swap(state.substring(10), swap);
                out[i] = id(state);
            }
            return out;
        });
    }

    private void shape(Shape p, int x, int y, int z, int[] theme) {
        for (int i = 0; i < p.block().length; i++) put(x + p.x()[i], y + p.y()[i], z + p.z()[i], theme[p.block()[i] & 0xffff]);
    }

    /** Calcule les blocs de l'état actuel et renvoie la différence avec l'appel précédent. */
    public Change update() {
        now = new Int2IntOpenHashMap(before.size() + 1024);
        ground();
        greens();
        roads();
        courts();
        retaining();
        Map<String, String> town = new java.util.LinkedHashMap<>();
        town.put("stripped_mangrove_log", "stripped_" + wood + "_log"); town.put("stripped_spruce", "stripped_" + wood); town.put("spruce", wood); town.put("mangrove", wood);
        walls(town);
        for (SectGrowth.Annex a : s.annexes) shape(s.data.pieces.get(a.piece()).shapes()[0][a.turn()], a.x(), a.y(), a.z(), a.town() ? theme("ville", town) : theme("secte", s.sect.blocks()));
        trails();
        for (SectGrowth.Plot p : s.plots) forecourt(p);
        for (SectGrowth.Plot p : s.plots) building(p, town);
        doors();
        if (s.rank() > 1) lamps();
        dam();
        lights();
        now.putAll(heaven);
        return difference();
    }

    /** Chaque case de feuillage appartient au tronc le plus proche : un arbre touché part en entier, au lieu de laisser des bouts en l'air. */
    private void trees(boolean[] trunk) {
        int[] queue = new int[SIZE], far = new int[SIZE];
        int head = 0, tail = 0, count = 0;
        for (int i = 0; i < SIZE; i++) {
            if (!trunk[i] || tree[i] != 0) continue;
            tree[i] = ++count; queue[tail++] = i;
            for (int k = tail - 1; k < tail; k++) {                          // un gros tronc compte pour un seul arbre
                int x = queue[k] / N, z = queue[k] % N;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (Grid.in(x + a, z + b) && trunk[at(x + a, z + b)] && tree[at(x + a, z + b)] == 0) { tree[at(x + a, z + b)] = count; queue[tail++] = at(x + a, z + b); }
            }
        }
        while (head < tail) {
            int i = queue[head++], x = i / N, z = i % N;
            if (far[i] >= 10) continue;
            for (int t = 0; t < 4; t++) {
                int a = x + Grid.rotX(t, 0, 1), b = z + Grid.rotZ(t, 0, 1);
                if (!Grid.in(a, b)) continue;
                int j = at(a, b);
                if (tree[j] == 0 && canopy[j] > natural[j] + 1 && Math.abs(canopy[j] - canopy[i]) <= 12) { tree[j] = tree[i]; far[j] = far[i] + 1; queue[tail++] = j; }
            }
        }
    }

    private final boolean[] loose = new boolean[SIZE];

    /** Les rochers sans appui : un morceau du dessus séparé du sol par un vide, et qu'aucune case voisine ne tient. */
    private void islands() {
        boolean[] seen = new boolean[SIZE];
        int[] queue = new int[SIZE];
        for (int s0 = 0; s0 < SIZE; s0++) {
            if (seen[s0] || under[s0] == Integer.MIN_VALUE) continue;
            int head = 0, tail = 0;
            boolean held = false;
            queue[tail++] = s0; seen[s0] = true;
            while (head < tail) {
                int i = queue[head++], x = i / N, z = i % N;
                if (x == 0 || z == 0 || x == N - 1 || z == N - 1) { held = true; continue; }
                for (int j : new int[] {i - N, i + N, i - 1, i + 1}) {
                    if (natural[j] < under[i]) continue;
                    if (under[j] == Integer.MIN_VALUE || below[j] >= under[i]) held = true;
                    else if (under[j] <= natural[i] && !seen[j]) { seen[j] = true; queue[tail++] = j; }
                }
            }
            if (!held) for (int q = 0; q < tail; q++) loose[queue[q]] = true;
        }
    }

    /** Une falaise taillée : roche par taches, jamais par rayures. */
    private static String cliff(int x, int y, int z) {
        int a = hash(Math.floorDiv(x + y / 2, 4), Math.floorDiv(z - y / 3, 4), Math.floorDiv(y, 3)) % 100, b = hash(x, z, y) % 100;
        if (b < 12) return "cobblestone";
        return a < 52 ? "stone" : a < 76 ? "andesite" : a < 88 ? "tuff" : "mossy_cobblestone";
    }

    /** Le soubassement d'une terrasse : contreforts, bandeau de pierre et mousse vers le bas. */
    private static String masonry(int x, int y, int z, int deep) {
        int r = hash(x, z, y) % 100;
        if (deep > 2 && deep % 10 == 3) return "polished_andesite";
        if (Math.floorMod(x + z, 9) < 2) return r < 70 ? "stone_bricks" : "chiseled_stone_bricks";
        int moss = Math.min(40, deep * 2);
        return r < moss ? "mossy_stone_bricks" : r < moss + 10 ? "cracked_stone_bricks" : r < moss + 24 ? "andesite" : "stone_bricks";
    }

    private void ground() {
        boolean[] used = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) used[i] = s.taken[i] || s.yard[i] || s.road[i] && !s.water[i] || s.wall[i] || s.court[i];
        int[] near = Grid.steps(used);
        boolean[] built = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) built[i] = used[i] && !(s.wall[i] && !s.taken[i] && !s.yard[i] && !s.road[i] && !s.court[i]);
        land = s.relief.land(s.height, s.water, near, Grid.steps(built));
        for (int i = 0; i < SIZE; i++) if (loose[i] && near[i] > 2 && near[i] <= 60 && !s.water[i]) land[i] = Math.min(land[i], below[i]);
        boolean[] cut = new boolean[SIZE + 1];
        for (int i = 0; i < SIZE; i++) if (tree[i] != 0 && (used[i] || near[i] <= 3 || land[i] != natural[i] && !s.water[i])) cut[tree[i]] = true;
        felled = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) felled[i] = tree[i] != 0 ? cut[tree[i]] : near[i] <= 6 && canopy[i] - natural[i] > 2;
        int dirt = id("minecraft:dirt"), rock = id("minecraft:stone"), andesite = id("minecraft:andesite");
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) {
            int h = land[i], h0 = natural[i], top = canopy[i];
            if (s.water[i] || s.relief.kept(i, land)) {
                if (felled[i] && tree[i] != 0) for (int y = Math.max(h0, s.waterTop[i]) + 1; y <= top; y++) put(x, y, z, AIR);
                continue;
            }
            if (h != h0 || used[i] || felled[i]) for (int y = h + 1; y <= Math.max(h0, top); y++) put(x, y, z, AIR);
            if (h == h0) continue;
            int drop = 0;
            for (int t = 0; t < 4; t++) { int a = x + Grid.rotX(t, 0, -1), b = z + Grid.rotZ(t, 0, -1); if (Grid.in(a, b)) drop = Math.max(drop, h - land[at(a, b)]); }
            for (int y = h0 + 1; y <= h; y++) { if (y > h - 3 && drop < 3) put(x, y, z, dirt); else if (drop < 3) put(x, y, z, rock); else put(x, y, z, near[i] <= 3 ? masonry(x, y, z, h - y) : cliff(x, y, z)); }
            if (drop < 3 || surface[i].endsWith("sand")) put(x, h, z, Math.abs(h - h0) > 3 || surface[i].endsWith("stone") ? id("minecraft:grass_block") : id(surface[i]));
            else put(x, h, z, near[i] <= 3 ? "stone_bricks" : cliff(x, h, z));
            if (h < h0 && drop < 2) put(x, h - 1, z, dirt);
            if (under != null && h < h0 && under[i] != Integer.MIN_VALUE && h - 2 < under[i])       // la taille a percé un surplomb : la roche descend jusqu'au vrai sol
                for (int y = Math.max(below[i] + 1, h - 60); y < h; y++) if (y < h - 1 || drop >= 2) put(x, y, z, grain[i] > .6 ? andesite : rock);
        }
    }

    /** Le sol des routes change avec le rang et l'endroit : pavé au coeur, pierre autour, terre en ville, sentier dehors. */
    private void roads() {
        SectGrowth.Plot gate = s.first("portail"), town = s.first("porte_ville");
        int fx = Grid.rotX(gate.turn, 0, -1), fz = Grid.rotZ(gate.turn, 0, -1), depth = (town.x - gate.x) * fx + (town.z - gate.z) * fz, rank = s.rank();
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) {
            if (!s.road[i]) continue;
            int y = s.roadY[i], av = (x - gate.x) * fx + (z - gate.z) * fz;
            float f = grain[i];
            for (int q = y + 1; q < y + 6; q++) put(x, q, z, AIR);
            if (s.water[i]) {
                put(x, y, z, wood + "_planks");
                boolean edge = false;
                for (int t = 0; t < 4; t++) { int a = x + Grid.rotX(t, 0, -1), b = z + Grid.rotZ(t, 0, -1); if (Grid.in(a, b) && !s.road[at(a, b)] && land[at(a, b)] < y) edge = true; }
                if (edge) { put(x, y + 1, z, wood + "_fence"); if ((x + z) % 4 == 0) for (int q = Math.max(land[i] + 1, y - 24); q < y; q++) put(x, q, z, wood + "_log[axis=y]"); }
                continue;
            }
            boolean core = av <= 0 && Math.hypot(x - s.centerX, z - s.centerZ) <= s.radius + 4;
            String n;
            if (rank == 1) n = core ? f > .5 ? "gravel" : "cobblestone" : f > .3 ? "dirt_path" : "coarse_dirt";
            else if (core) n = f > .6 ? "polished_andesite" : f > .3 ? "smooth_stone" : "andesite";
            else if (av <= 0) n = f > .66 ? "stone_bricks" : f > .45 ? "andesite" : f > .22 ? "gravel" : "cobblestone";
            else if (av <= depth + 6) n = f > .62 ? "packed_mud" : f > .3 ? "dirt_path" : "gravel";
            else n = f > .36 ? "dirt_path" : "coarse_dirt";
            if (edge(i)) n = rank == 1 ? "coarse_dirt" : av > 0 ? f > .5 ? "cobblestone" : "stone" : rank == 2 ? "cobblestone" : "stone_bricks";
            else if (s.main[i] && rank == 3 && av <= depth + 6) n = "polished_diorite";
            if (rank > 1 && av > depth + 3 && av < depth + 26 && f * .8 > (av - depth - 6) / 20.) n = rank == 2 ? "gravel" : "smooth_stone";   // le dallage de la porte se perd peu à peu dans le chemin
            put(x, y, z, n);
            put(x, y - 1, z, "dirt");
        }
        s.stairs.forEach((c, dir) -> {
            if (!s.road[c]) return;
            String n = s.water[c] ? wood + "_stairs" : rank < 3 ? "cobblestone_stairs" : "stone_brick_stairs";
            put(c / N, s.roadY[c], c % N, n + "[facing=" + new String[] {"east", "west", "south", "north"}[dir] + ",half=bottom]");
        });
    }

    /** Bord d'une rue : une case qui touche le dehors et, de l'autre côté, le milieu du pavage. Un sentier n'a pas de bordure. */
    private boolean edge(int i) { return !whole(i) && (whole(i - N) || whole(i + N) || whole(i - 1) || whole(i + 1)); }

    private boolean whole(int i) { return i >= N && i < SIZE - N && s.road[i] && s.road[i - N] && s.road[i + N] && s.road[i - 1] && s.road[i + 1]; }

    static int hash(int x, int z, int k) { int h = x * 73428767 ^ z * 912931 ^ k * 19349663; h ^= h >>> 13; h *= 1274126177; return (h ^ h >>> 16) & 0xffff; }

    /** Tout le sol libre dans les murs reçoit un rôle : chemin de ronde, bande de service ou jardin planté. */
    private void greens() {
        boolean[] used = new boolean[SIZE], service = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) used[i] = s.taken[i] || s.yard[i] || s.road[i] || s.court[i] || s.water[i] || s.wall[i];
        int[] near = Grid.steps(used), rampart = Grid.steps(s.wall);
        for (SectGrowth.Plot p : s.plots) {
            if (p.module.decor() || p.level == 0 || SectGrowth.through(p)) continue;
            int bx = Grid.rotX(p.turn, 0, 1), bz = Grid.rotZ(p.turn, 0, 1);
            for (int k = 1; k <= 3; k++) for (int q = 0; q <= (bx != 0 ? p.z1 - p.z0 : p.x1 - p.x0); q++) {
                int x = bx > 0 ? p.x1 + k : bx < 0 ? p.x0 - k : p.x0 + q, z = bz > 0 ? p.z1 + k : bz < 0 ? p.z0 - k : p.z0 + q;
                if (Grid.in(x, z)) service[at(x, z)] = true;
            }
        }
        boolean cherry = s.sect.tree().equals("prunier");
        for (int x = 3; x < N - 3; x++) for (int z = 3; z < N - 3; z++) {
            int i = at(x, z), h = land[i];
            boolean in = s.walls[0] != null && s.walls[0].inside[i] || s.walls[1] != null && s.walls[1].inside[i];
            if (used[i] || !in && near[i] > 7 || s.relief.kept(i, land)) continue;
            if (canopy[i] > natural[i] + 1 && !felled[i] && h == natural[i]) continue;   // un arbre d'origine reste
            int r = hash(x, z, 1) % 100;
            float f = grain[i];
            if (in && rampart[i] <= 5) { put(x, h, z, r < 45 ? "gravel" : r < 75 ? "dirt_path" : "coarse_dirt"); continue; }
            if (service[i]) { put(x, h, z, r < 50 ? "coarse_dirt" : r < 80 ? "podzol" : "gravel"); continue; }
            boolean moss = f > .72;
            put(x, h, z, moss ? "moss_block" : "grass_block");
            int cx = Math.floorDiv(x, 6), cz = Math.floorDiv(z, 6), j = hash(cx, cz, 2);
            if (x == cx * 6 + 1 + j % 4 && z == cz * 6 + 1 + j / 7 % 4) {
                int kind = hash(cx, cz, 3) % 10;
                if (near[i] >= 4 && kind < 6) { tree(x, h, z, kind, cherry); continue; }
                if (near[i] >= 2) { bush(x, h, z, kind); continue; }
            }
            if (r < 20) put(x, h + 1, z, "short_grass");
            else if (r < 25) put(x, h + 1, z, "fern");
            else if (r < 28) put(x, h + 1, z, cherry ? "pink_petals[flower_amount=" + (1 + hash(x, z, 4) % 4) + "]" : "blue_orchid");
            else if (r < 30) put(x, h + 1, z, "azure_bluet");
        }
    }

    private void tree(int x, int y, int z, int kind, boolean cherry) {
        String wood = kind < 2 ? cherry ? "cherry" : "mangrove" : kind < 4 ? "spruce" : "oak", leaves = "minecraft:" + (kind == 5 ? "azalea" : wood) + "_leaves[persistent=true]";
        int tall = 3 + hash(x, z, 5) % 3;
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int c = -1; c <= 2; c++) {
            double d = a * a + b * b + (c < 0 ? 1.5 : c * c * 1.4);
            int q = key(x + a, y + tall + c, z + b);
            if (d <= 5.2 - hash(x + a, z + b, c + 9) % 3 * .6) now.putIfAbsent(q, id(leaves));
        }
        for (int c = 1; c <= tall; c++) put(x, y + c, z, wood + "_log[axis=y]");
        put(x, y, z, "dirt");
    }

    private void bush(int x, int y, int z, int kind) {
        if (kind < 3) { put(x, y + 1, z, "azalea"); return; }
        if (kind == 3) { put(x, y + 1, z, "mossy_cobblestone"); return; }
        String n = kind < 6 ? "oak_leaves[persistent=true]" : kind < 8 ? "azalea_leaves[persistent=true]" : "flowering_azalea_leaves[persistent=true]";
        put(x, y + 1, z, n);
        if (kind % 2 == 0 && land[at(x + 1, z)] == y) put(x + 1, y + 1, z, n);
    }

    /** Un bloc avec les matières de la secte. */
    String own(String name) { return swap(name, s.sect.blocks()); }

    private static String swap(String name, Map<String, String> with) {
        for (Map.Entry<String, String> e : with.entrySet()) if (name.startsWith(e.getKey())) { name = e.getValue() + name.substring(e.getKey().length()); break; }
        return name.replace("dark_prismarines", "dark_prismarine").replace("polished_dark_prismarine", "dark_prismarine");
    }

    private static final String[] FACING = {"north", "east", "south", "west"};

    /** Le sol des cours, leur décor, puis la galerie et le porche quand la cour a au moins deux bâtiments. */
    private void courts() {
        for (SectCourts.Court c : s.courts()) {
            int h = c.half(), d = c.depth(), rank = s.rank();
            for (int x = c.x0; x <= c.x1; x++) for (int z = c.z0; z <= c.z1; z++) {
                int i = at(x, z);
                if (!s.court[i]) continue;
                int u = Grid.rotX((4 - c.turn) % 4, x - c.x, z - c.z), v = Grid.rotZ((4 - c.turn) % 4, x - c.x, z - c.z);
                put(x, c.y, z, floor(c.kind(), u, v, h, d, rank, grain[i], hash(x, z, 6) % 100));
                put(x, c.y - 1, z, "dirt");
            }
            if (c.slot(SectCourts.CENTER) == null) center(c);
            if (rank > 1 && c.count() > 1) { if (c.side() == 0) gallery(c); else porch(c); }
        }
    }

    private static String floor(String kind, int u, int v, int h, int d, int rank, float f, int r) {
        boolean rim = Math.abs(u) == h || v == d - 1 || v == 0, path = Math.abs(u) <= 1 && v < d;
        if (rank == 1) return rim ? "cobblestone" : path ? "gravel" : f > .5 ? "coarse_dirt" : "packed_mud";
        if (rim) return "stone_bricks";
        if (path && !kind.equals("martiale")) return "polished_andesite";
        return switch (kind) {
            case "metiers" -> r < 60 ? "gravel" : r < 85 ? "andesite" : "cobblestone";
            case "martiale" -> r < 55 ? "packed_mud" : r < 85 ? "coarse_dirt" : "gravel";
            case "ancetres" -> (u + v) % 6 == 0 || (u - v) % 6 == 0 ? "polished_diorite" : "smooth_stone";
            case "etude", "retraite" -> r < 65 ? "smooth_stone" : r < 85 ? "andesite" : "moss_block";
            case "vie", "intendance" -> r < 55 ? "stone_bricks" : r < 80 ? "andesite" : "mossy_stone_bricks";
            default -> Math.floorMod(u, 4) == 0 || Math.floorMod(v, 4) == 0 ? "andesite" : "smooth_stone";
        };
    }

    private void center(SectCourts.Court c) {
        int v = c.depth() / 2 + 2, far = c.half() - 6;
        switch (c.kind()) {
            case "etude", "retraite" -> { piece("a_bassin", c, -far + 1, v - 6); piece("a_arbre", c, far - 1, v - 6); piece("a_rocaille", c, far - 1, v + 7); }
            case "anciens" -> { piece("a_rocaille", c, -far + 1, v + 5); piece("a_arbre", c, far - 1, v - 6); }
            case "ancetres" -> { piece("a_arbre", c, -far, v); piece("a_arbre", c, far, v); }
            case "accueil" -> { piece("a_banc", c, -far, v); piece("a_banc", c, far, v); }
            default -> {}
        }
    }

    private void piece(String name, SectCourts.Court c, int u, int v) { shape(s.data.pieces.get(name).shapes()[0][c.turn], c.worldX(u, v), c.y, c.worldZ(u, v), theme("secte", s.sect.blocks())); }

    private void set(SectCourts.Court c, int u, int y, int v, String n) { put(c.worldX(u, v), c.y + y, c.worldZ(u, v), own(n)); }

    /** Galerie couverte de trois blocs de profondeur, ouverte sur la cour, avec le porche au milieu. */
    private void gallery(SectCourts.Court c) {
        int h = c.half();
        String back = FACING[(c.turn + 2) % 4], front = FACING[c.turn];
        for (int u = -h; u <= h; u++) {
            if (Math.abs(u) < 5) continue;
            boolean post = (h - Math.abs(u)) % 4 == 0;
            for (int y = 1; y <= 3; y++) {
                if (post) { set(c, u, y, 0, "stripped_mangrove_log[axis=y]"); set(c, u, y, 2, "stripped_mangrove_log[axis=y]"); }
                else set(c, u, y, 0, y == 1 ? "stone_bricks" : y == 2 ? "calcite" : "dark_oak_planks");
            }
            set(c, u, 4, -1, "deepslate_tile_stairs[facing=" + back + ",half=bottom]"); set(c, u, 4, 0, "dark_oak_planks"); set(c, u, 4, 1, "dark_oak_planks"); set(c, u, 4, 2, "dark_oak_planks");
            set(c, u, 4, 3, "deepslate_tile_stairs[facing=" + front + ",half=bottom]");
            set(c, u, 5, 0, "deepslate_tile_stairs[facing=" + back + ",half=bottom]"); set(c, u, 5, 2, "deepslate_tile_stairs[facing=" + front + ",half=bottom]"); set(c, u, 5, 1, "deepslate_tiles"); set(c, u, 6, 1, "deepslate_tile_slab[type=bottom]");
            if (!post && (h - Math.abs(u)) % 4 == 2 && s.rank() > 2) set(c, u, 3, 1, "lantern[hanging=true]");
        }
        arch(c, 0, 1, true);
    }

    private void porch(SectCourts.Court c) { arch(c, c.side() * (c.half() + 1), 2, false); }

    /** Le porche : quatre poteaux rouges, un petit toit et deux lanternes. */
    private void arch(SectCourts.Court c, int u0, int v0, boolean wide) {
        int half = wide ? 4 : 2, deep = wide ? 1 : 2;
        String a = FACING[(c.turn + (wide ? 2 : 3)) % 4], b = FACING[(c.turn + (wide ? 0 : 1)) % 4];     // montée du toit, de chaque côté
        for (int q = -half - 1; q <= half + 1; q++) for (int w = -deep - 1; w <= deep + 1; w++) {
            int u = wide ? u0 + q : u0 + w, v = wide ? v0 + w : v0 + q, m = Math.abs(w);
            if (Math.abs(q) == half && m == deep) for (int y = 1; y <= 5; y++) set(c, u, y, v, y == 1 ? "stone_bricks" : "stripped_mangrove_log[axis=y]");
            if (m == deep + 1) set(c, u, 6, v, "deepslate_tile_stairs[facing=" + (w < 0 ? wide ? a : FACING[(c.turn + 1) % 4] : wide ? b : FACING[(c.turn + 3) % 4]) + ",half=bottom]");
            else { set(c, u, 6, v, "dark_oak_planks"); if (m == 0) set(c, u, 8, v, "deepslate_tile_slab[type=bottom]"); set(c, u, 7, v, m == 0 ? "deepslate_tiles" : "deepslate_tile_stairs[facing=" + (w < 0 ? wide ? a : FACING[(c.turn + 1) % 4] : wide ? b : FACING[(c.turn + 3) % 4]) + ",half=bottom]"); }
            if (Math.abs(q) == half - 1 && m == 0) set(c, u, 5, v, "lantern[hanging=true]");
        }
    }

    /** Chaque petit décor où l'on va (autel, cour, banc, bassin…) est relié à la rue ou à la cour la plus proche par un sentier. */
    private void trails() {
        alone = 0;
        List<SectGrowth.Annex> cut = new ArrayList<>();
        far = new int[SIZE]; back = new int[SIZE];
        int[] queue = new int[SIZE];
        int head = 0, tail = 0;
        for (int i = 0; i < SIZE; i++) if (s.road[i] && !s.water[i] || s.court[i]) { far[i] = 1; back[i] = -1; queue[tail++] = i; }
        for (SectGrowth.Plot p : s.plots) {                                  // le trottoir devant une porte compte aussi
            if (p.module.decor() || p.level == 0) continue;
            int[] d = s.door(p.piece, p.level, p.turn, false);
            int x = p.x + d[0], z = p.z + d[1];
            if (Grid.in(x, z) && far[at(x, z)] == 0 && !s.taken[at(x, z)]) { far[at(x, z)] = 1; back[at(x, z)] = -1; queue[tail++] = at(x, z); }
        }
        while (head < tail) {
            int i = queue[head++];
            if (far[i] > 46) continue;
            int hi = s.road[i] ? s.roadY[i] : land[i];
            for (int j : new int[] {i - 1, i + 1, i - N, i + N}) {
                if (j < N || j >= SIZE - N || far[j] != 0 || s.taken[j] || s.yard[j] || s.wall[j] || s.water[j] || s.relief.kept(j, land) || Math.abs(land[j] - hi) > 1) continue;
                far[j] = far[i] + 1; back[j] = i; queue[tail++] = j;
            }
        }
        for (SectGrowth.Annex a : s.annexes) {
            if (List.of("a_arbre", "a_bosquet", "a_rocaille", "a_bois").contains(a.piece())) continue;
            int best = -1;
            int fx = Grid.rotX(a.turn(), 0, -1), fz = Grid.rotZ(a.turn(), 0, -1);
            for (int x = a.x0() - 1; x <= a.x1() + 1; x++) for (int z = a.z0() - 1; z <= a.z1() + 1; z++) {
                boolean cx = x < a.x0() || x > a.x1(), cz = z < a.z0() || z > a.z1();
                if (cx == cz || !Grid.in(x, z) || far[at(x, z)] == 0 || Math.abs(land[at(x, z)] - a.y()) > 1) continue;
                int side = (x - (a.x0() + a.x1()) / 2) * fx + (z - (a.z0() + a.z1()) / 2) * fz, off = cx ? Math.abs(z - (a.z0() + a.z1()) / 2) : Math.abs(x - (a.x0() + a.x1()) / 2);
                int cost = far[at(x, z)] * 4 + off * 3 - side * 2;
                if (best < 0 || cost < far[best] * 4 + weight(a, best, fx, fz)) best = at(x, z);
            }
            if (best < 0) { alone++; cut.add(a); }
            trail(best, a.town());
        }
        s.drop(cut);
    }

    private int[] far, back;

    private void trail(int from, boolean town) {
        for (int i = from; i >= 0 && back[i] >= 0; i = back[i]) {
            int x = i / N, z = i % N, r = hash(x, z, 7) % 100;
            put(x, land[i], z, town ? r < 60 ? "dirt_path" : "gravel" : r < 45 ? "stone_bricks" : r < 70 ? "andesite" : r < 88 ? "gravel" : "mossy_stone_bricks");
            for (int y = 1; y <= 3; y++) put(x, land[i] + y, z, AIR);
        }
    }

    private static int weight(SectGrowth.Annex a, int i, int fx, int fz) {
        int x = i / N, z = i % N, mx = (a.x0() + a.x1()) / 2, mz = (a.z0() + a.z1()) / 2;
        return (x < a.x0() || x > a.x1() ? Math.abs(z - mz) : Math.abs(x - mx)) * 3 - ((x - mx) * fx + (z - mz) * fz) * 2;
    }

    /** Décors sans accès, pour les contrôles. */
    public int alone;

    private final Map<String, int[]> fronts = new HashMap<>();

    /** Le parvis : le sol est pavé jusqu'à la vraie marche du bâtiment, sous l'avancée du toit. */
    private void forecourt(SectGrowth.Plot p) {
        if (p.module.decor() || p.level == 0) return;
        boolean farm = p.module.name().equals("ferme");
        if (p.module.name().equals("place") || p.module.name().startsWith("puits")) {     // on y arrive de tous les côtés : un trottoir en fait le tour
            Shape b = s.data.pieces.get(p.piece).shapes()[p.level - 1][p.turn];
            boolean[] full = new boolean[SIZE];
            for (int k = 0; k < b.block().length; k++) if (b.y()[k] >= 0 && b.y()[k] <= 1 && Grid.in(p.x + b.x()[k], p.z + b.z()[k])) full[at(p.x + b.x()[k], p.z + b.z()[k])] = true;
            for (int x = p.x0 - 3; x <= p.x1 + 3; x++) for (int z = p.z0 - 3; z <= p.z1 + 3; z++) {
                if (!Grid.in(x, z)) continue;
                int i = at(x, z), d = Math.max(Math.max(p.x0 - x, x - p.x1), Math.max(p.z0 - z, z - p.z1));
                if (full[i] || d > 0 && s.taken[i] || s.road[i] || s.court[i] || s.wall[i] || s.water[i] || Math.abs(land[i] - p.y) > 1) continue;
                put(x, land[i], z, d == 3 ? s.rank() == 1 ? "cobblestone" : "stone_bricks" : p.module.town() || s.rank() == 1 ? "gravel" : grain[i] > .5 ? "smooth_stone" : "andesite");
            }
        }
        if (SectGrowth.through(p)) return;
        int[] f = fronts.computeIfAbsent(p.piece + p.level, q -> {
            Shape b = s.data.pieces.get(p.piece).shapes()[p.level - 1][0];
            int first = 99, start = s.data.pieces.get(p.piece).sizes()[p.level - 1][2];
            for (int i = 0; i < b.block().length; i++) if (Math.abs(b.x()[i]) <= 1 && b.y()[i] >= 0 && b.y()[i] <= 1) first = Math.min(first, b.z()[i]);
            return new int[] {start - 1, first == 99 ? start : Math.min(first, start + 14)};
        });
        int w = p.level > 1 || p.module.levels().length == 1 ? 3 : 2;
        for (int v = f[0]; v < f[1]; v++) for (int u = -w; u <= w; u++) {
            int x = p.x + Grid.rotX(p.turn, u, v), z = p.z + Grid.rotZ(p.turn, u, v);
            put(x, p.y, z, Math.abs(u) == w ? farm ? "coarse_dirt" : p.module.town() ? "cobblestone" : "stone_bricks" : farm ? "dirt_path" : p.module.town() ? "gravel" : s.rank() == 1 ? "gravel" : "polished_andesite");
        }
    }

    /** Murs de soutènement au bord des parcelles et des routes hautes. */
    private void retaining() {
        for (int x = 1, i; x < N - 1; x++) for (int z = 1; z < N - 1; z++) {
            i = at(x, z);
            if (!s.taken[i] && !s.court[i] && (!s.road[i] || s.water[i])) continue;
            int y = s.taken[i] || s.court[i] ? land[i] : s.roadY[i], low = Integer.MAX_VALUE;
            for (int j : new int[] {i - N, i + N, i - 1, i + 1}) low = Math.min(low, land[j]);
            if (y - low < 2) continue;
            for (int q = Math.max(low, y - 40); q < y + (s.road[i] ? 0 : 1); q++) put(x, q, z, stone(x, (z + Math.abs(q) * 5) % N));
            if (y - low >= 3 && s.taken[i]) put(x, y + 1, z, "stone_brick_wall");
        }
    }

    private final Map<String, Map<Integer, List<int[]>>> columns = new HashMap<>();

    /** Les blocs d'une pièce de mur, rangés par colonne : {hauteur, bloc}. */
    private Map<Integer, List<int[]>> columns(String piece, int turn) {
        return columns.computeIfAbsent(piece + turn, q -> {
            Map<Integer, List<int[]>> out = new HashMap<>();
            Shape b = s.data.pieces.get(piece).shapes()[0][turn];
            for (int i = 0; i < b.block().length; i++) out.computeIfAbsent(b.x()[i] * 64 + b.z()[i], k -> new ArrayList<>()).add(new int[] {b.y()[i], b.block()[i] & 0xffff});
            return out;
        });
    }

    private void walls(Map<String, String> town) {
        for (int k = 0; k < 2; k++) {
            SectWalls w = s.walls[k];
            if (w == null) continue;
            boolean wooden = w.style == 1;
            int[] theme = k == 0 ? theme("secte", s.sect.blocks()) : wooden ? theme("ville", town) : theme("pierre", Map.of());
            for (SectWalls.Stake q : w.stakes) {
                String piece = q.u() == 4 && w.style != 2 ? "pilier_" + w.style : "mur_" + w.style;
                int u = q.u() == 4 ? w.style != 2 ? 0 : 3 : q.u();
                List<int[]> column = columns(piece, q.turn()).get(Grid.rotX(q.turn(), u, q.v()) * 64 + Grid.rotZ(q.turn(), u, q.v()));
                if (column != null) { if (Grid.in(q.x(), q.z()) && bridge(at(q.x(), q.z()), q.y())) arch(q, column, theme, wooden); else post(q.x(), q.z(), q.y(), column, theme, wooden); }
            }
            for (SectWalls.Part p : w.posts) for (Map.Entry<Integer, List<int[]>> e : columns(p.piece(), p.turn()).entrySet()) {
                int dx = Math.floorDiv(e.getKey() + 32, 64), dz = e.getKey() - dx * 64;
                post(p.x() + dx, p.z() + dz, p.y(), e.getValue(), theme, false);
            }
        }
    }

    /** Sous l'avancée du toit d'une porte : le mur continue jusqu'aux piliers, puis la porte se pose par-dessus. */
    private boolean gate(int x, int z) {
        for (SectGrowth.Plot p : s.plots) if (SectGrowth.fixed(p) && !p.module.name().equals("hall") && x >= p.x0 && x <= p.x1 && z >= p.z0 && z <= p.z1) return true;
        return false;
    }

    /** Vrai si le mur passe ici au-dessus d'une eau gardée : il devient un pont à arches. */
    private boolean bridge(int i, int y) { return (s.water[i] || s.relief.kept(i, land)) && y - s.waterTop[i] >= 3; }

    /** Un mur sur l'eau : une pile tous les huit blocs, une arche entre deux piles, et une grille jusque dans l'eau. */
    private void arch(SectWalls.Stake q, List<int[]> column, int[] theme, boolean wooden) {
        int i = at(q.x(), q.z()), u = q.u(), off = Math.abs(u), top = q.y() - (off <= 1 ? 1 : off == 2 ? 2 : 3);
        for (int[] c : column) put(q.x(), q.y() + c[0], q.z(), theme[c[1]]);
        boolean pile = u == 4 || u == 3 || u == -3;
        for (int y = q.y(); y > Math.max(land[i], q.y() - 64); y--) {
            if (pile || y >= top) put(q.x(), y, q.z(), masonry(q.x(), y, q.z(), q.y() - y));
            else if (q.v() == 0 && y >= s.waterTop[i] - 2) put(q.x(), y, q.z(), y > s.waterTop[i] ? "iron_bars" : "iron_bars[waterlogged=true]");
        }
    }

    /** Une colonne de mur, qui descend jusqu'au sol. */
    private void post(int x, int z, int y, List<int[]> column, int[] theme, boolean wooden) {
        if (!Grid.in(x, z) || s.taken[at(x, z)] && !gate(x, z) || s.road[at(x, z)] || s.court[at(x, z)]) return;     // une muraille n'entre jamais dans un bâtiment ou une rue
        for (int[] c : column) if (c[0] == 1) for (int q = Math.max(land[at(x, z)] + 1, y - 40); q <= y; q++) put(x, q, z, wooden ? theme[c[1]] : id("minecraft:" + masonry(x, q, z, y - q)));
        for (int[] c : column) if (y + c[0] > land[at(x, z)] || c[0] > 2) put(x, y + c[0], z, theme[c[1]]);
    }

    private void building(SectGrowth.Plot p, Map<String, String> town) {
        if (p.level == 0) { avenue(p, -14, 12); return; }
        Shape shape = s.data.pieces.get(p.piece).shapes()[p.level - 1][p.turn];
        int[] theme = p.module.town() ? theme("ville", town) : theme("secte", s.sect.blocks());
        if (!p.ruin) { shape(shape, p.x, p.y, p.z, theme); return; }
        for (int i = 0; i < shape.block().length; i++) {                      // ruine : le toit et le haut des murs sont tombés, la mousse gagne
            int x = p.x + shape.x()[i], y = p.y + shape.y()[i], z = p.z + shape.z()[i];
            if (!Grid.in(x, z) || shape.y()[i] > Math.max(1, (int) (1 + 6.5 * grain[at(x, z)]))) continue;
            String n = palette.get(theme[shape.block()[i] & 0xffff]);
            if (n.contains("lantern") || n.contains("chain") || n.contains("_door") || n.contains("campfire") || n.contains("button") || n.contains("carpet")) continue;
            boolean moss = Math.floorMod(x * 91 + y * 17 + z * 7, 10) < 6;
            if (moss && n.equals("minecraft:cobblestone")) put(x, y, z, "mossy_cobblestone");
            else if (moss && n.equals("minecraft:stone_bricks")) put(x, y, z, "mossy_stone_bricks");
            else put(x, y, z, theme[shape.block()[i] & 0xffff]);
        }
    }

    /** La route qui passe dans une porte. */
    private void avenue(SectGrowth.Plot p, int from, int to) {
        String n = switch (s.rank()) { case 1 -> "dirt_path"; case 2 -> "gravel"; default -> "smooth_stone"; };
        int half = Math.min(4, s.passage(p));
        for (int i = from; i <= to; i++) for (int k = -half; k <= half; k++) {
            int x = p.x + Grid.rotX(p.turn, k, i), z = p.z + Grid.rotZ(p.turn, k, i);
            if (x < p.x0 || x > p.x1 || z < p.z0 || z > p.z1) continue;
            put(x, p.y, z, n);
            if (name(x, p.y + 1, z).endsWith("stone_brick_wall")) put(x, p.y + 1, z, AIR);
        }
    }

    /** Une clôture de bord ne barre jamais la porte. */
    private void doors() {
        for (SectGrowth.Plot p : s.plots) {
            if (p.module.decor() || p.level == 0) continue;
            boolean gate = p.module.name().equals("portail") || p.module.name().equals("porte_ville");
            for (int b = 0; b < (gate ? 2 : 1); b++) {
                int[] d = s.door(p.piece, p.level, p.turn, b == 1);
                for (int k = -1; k <= 1; k++) for (int i = 1; i < 3; i++) {
                    int x = p.x + d[0] + Grid.rotX(p.turn, k, b == 1 ? -i : i), z = p.z + d[1] + Grid.rotZ(p.turn, k, b == 1 ? -i : i);
                    if (name(x, p.y + 1, z).endsWith("stone_brick_wall")) put(x, p.y + 1, z, AIR);
                }
            }
            if (gate) avenue(p, -14, 11);
        }
    }

    /** Lanternes le long des routes. Une lanterne posée reste à sa place tant que rien ne la gêne. */
    private void lamps() {
        int[] near = Grid.steps(s.road);
        boolean[] busy = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) busy[i] = s.taken[i] || s.wall[i] || s.yard[i] || s.court[i];
        int[] free = Grid.steps(busy);
        lamps.removeIf(i -> near[i] != 1 || free[i] <= 2 || !flat(i));
        for (int i = 0; i < SIZE; i++) {
            if (near[i] != 1 || free[i] <= 2 || s.water[i] || !flat(i)) continue;
            int x = i / N, z = i % N;
            if (lamps.stream().allMatch(q -> Math.abs(q / N - x) + Math.abs(q % N - z) > 15)) lamps.add(i);
        }
        String post = s.rank() < 3 ? wood + "_fence" : "stone_brick_wall";
        for (int i : lamps) {
            int x = i / N, z = i % N, y = land[i];
            put(x, y, z, "stone_bricks"); put(x, y + 1, z, post); put(x, y + 2, z, post); put(x, y + 3, z, "lantern[hanging=false]");
        }
    }

    /** Une source posée par la secte ne touche jamais le vide : sinon l'eau coulerait sur les chemins. */
    private void dam() {
        it.unimi.dsi.fastutil.ints.IntArrayList open = new it.unimi.dsi.fastutil.ints.IntArrayList();
        boolean[] weak = new boolean[palette.size()], water = new boolean[palette.size()];
        for (int i = 0; i < weak.length; i++) {
            String n = palette.get(i);
            water[i] = n.equals("minecraft:water") || n.equals("minecraft:water[level=0]");
            weak[i] = n.endsWith("air") || n.startsWith("minecraft:light[") || n.endsWith("short_grass") || n.endsWith("fern") || n.contains("petals") || n.endsWith("bluet") || n.endsWith("orchid") || n.contains("carpet");
        }
        for (Int2IntMap.Entry e : now.int2IntEntrySet()) {
            if (!water[e.getIntValue()]) continue;
            int k = e.getIntKey(), x = keyX(k), y = keyY(k), z = keyZ(k);
            for (int q = 0; q < 5; q++) {
                int a = x + (q == 0 ? 1 : q == 1 ? -1 : 0), b = z + (q == 2 ? 1 : q == 3 ? -1 : 0), c = q == 4 ? y - 1 : y;
                if (!Grid.in(a, b)) continue;
                int there = now.getOrDefault(key(a, c, b), -1);
                if (there >= 0 ? weak[there] : c > land[at(a, b)] && !(s.water[at(a, b)] && c <= s.waterTop[at(a, b)])) open.add(key(a, c, b));
            }
        }
        for (int k : open) put(keyX(k), keyY(k), keyZ(k), "stone_bricks");
    }

    // ------------------------------------------------------------------ les îles volantes

    /** Les blocs du dernier palier, posés par-dessus le reste. Ils ne changent plus une fois l'île arrivée. */
    private final Int2IntOpenHashMap heaven = new Int2IntOpenHashMap();
    private SectSky sky;

    /** Fait arriver l'île volante suivante. Il faut ensuite appeler update. Renvoie son nom, ou null quand il n'y en a plus. */
    public String raise() {
        if (now == null) return null;
        if (sky == null) sky = new SectSky(this, s);
        now = heaven;
        try { return sky.raise(); } finally { now = before; }
    }

    interface Seen { void block(int key, String name); }

    void each(Seen out) { for (Int2IntMap.Entry e : before.int2IntEntrySet()) out.block(e.getIntKey(), palette.get(e.getIntValue())); }

    /** Le haut de la nature dans chaque case. */
    int[] crowns() { int[] out = new int[SIZE]; for (int i = 0; i < SIZE; i++) out[i] = Math.max(land[i], Math.max(natural[i], felled[i] ? 0 : canopy[i])); return out; }

    int land(int i) { return land[i]; }

    boolean solid(int x, int y, int z) { return now.getOrDefault(key(x, y, z), AIR) != AIR; }

    /** Longueur du sentier entre cette case et la rue la plus proche, ou -1. */
    int reach(int i) { return far[i] == 0 ? -1 : far[i]; }

    void follow(int i) { trail(i, false); }

    java.util.Set<Integer> way(int from) { java.util.Set<Integer> out = new java.util.HashSet<>(); for (int i = from; i >= 0; i = back[i]) out.add(i); return out; }

    void glow(int x, int y, int z) { light(x, y, z, id("minecraft:light[level=15]")); }

    void piece(String name, int level, int x, int y, int z, int turn) {
        shape(s.data.pieces.get(name).shapes()[level - 1][turn], x, y, z, theme("secte", s.sect.blocks()));
        shine(name, level, x, y, z, turn);
    }

    /** Un bassin de roche creusé dans le sol pour recevoir une cascade. Renvoie la hauteur de l'eau, ou Integer.MIN_VALUE quand la place est prise. */
    int pool(int cx, int cz, int r) {
        if (s.water[at(cx, cz)]) {
            for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) if (!s.water[at(x, z)] || s.road[at(x, z)] || s.wall[at(x, z)]) return Integer.MIN_VALUE;
            return s.waterTop[at(cx, cz)];
        }
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = cx - r - 2; x <= cx + r + 2; x++) for (int z = cz - r - 2; z <= cz + r + 2; z++) {
            int i = at(x, z);
            if (s.taken[i] || s.road[i] || s.wall[i] || s.court[i] || s.yard[i] || s.water[i] || s.relief.kept(i, land)) return Integer.MIN_VALUE;
            low = Math.min(low, land[i]); high = Math.max(high, land[i]);
        }
        if (high - low > 14) return Integer.MIN_VALUE;
        for (int x = cx - r - 2; x <= cx + r + 2; x++) for (int z = cz - r - 2; z <= cz + r + 2; z++) {
            double g = Math.atan2(z - cz, x - cx), d = Math.hypot(x - cx, z - cz) + .6 * Math.sin(g * 3 + cx) + .5 * Math.sin(g * 5 + cz);
            int i = at(x, z);
            if (d >= r + 1.6) continue;
            for (int y = low + 1; y <= Math.max(land[i], felled[i] ? 0 : canopy[i]) + 4; y++) put(x, y, z, AIR);
            if (d < r) { put(x, low, z, "water"); put(x, low - 1, z, "water"); put(x, low - 2, z, "clay"); }
            else { int h = hash(x, z, 8) % 10; put(x, low, z, h < 3 ? "mossy_cobblestone" : h < 6 ? "stone" : h < 8 ? "andesite" : "moss_block"); put(x, low - 1, z, "stone"); if (Math.sin(g * 4 + cx) > .55) for (int y = 1; y <= 1 + h % 2; y++) put(x, low + y, z, h < 5 ? "stone" : "andesite"); }
        }
        return low;
    }

    private static final Map<String, List<SectLight.Lamp>> LAMPS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Aucun coin noir : les monstres n'apparaissent ni dans les bâtiments, ni sur les toits, ni sur les murs, ni dans les jardins. */
    private void lights() {
        int glow = id("minecraft:light[level=15]");
        for (SectGrowth.Plot p : s.plots) {
            if (p.level == 0 || p.ruin) continue;
            shine(p.piece, p.level, p.x, p.y, p.z, p.turn);
        }
        for (SectWalls w : s.walls) if (w != null) for (SectWalls.Stake q : w.stakes) {
            if (q.v() != 0 || q.u() != 0 || !Grid.in(q.x(), q.z())) continue;
            int y = q.y() + 14;
            while (y > q.y() && now.getOrDefault(key(q.x(), y, q.z()), AIR) == AIR) y--;
            if (y > q.y()) light(q.x(), y + 1, q.z(), glow);
        }
        for (int x = 5; x < N; x += 10) for (int z = 5; z < N; z += 10) {
            int i = at(x, z);
            if (s.taken[i] || s.water[i] || s.wall[i] || !(s.road[i] || s.court[i] || s.yard[i] || s.walls[0] != null && s.walls[0].inside[i] || s.walls[1] != null && s.walls[1].inside[i])) continue;
            int y = (s.road[i] ? s.roadY[i] : land[i]) + 1;
            for (int k = 0; k < 5; k++) if (now.getOrDefault(key(x, y + k, z), AIR) == AIR) { light(x, y + k, z, glow); break; }
        }
    }

    private void shine(String piece, int level, int x, int y, int z, int turn) {
        for (SectLight.Lamp l : LAMPS.computeIfAbsent(piece + " " + level, q -> SectLight.of(s.data.pieces.get(piece).shapes()[level - 1][0], s.data.palette)))
            light(x + Grid.rotX(turn, l.x(), l.z()), y + l.y(), z + Grid.rotZ(turn, l.x(), l.z()), id(l.lantern() ? "minecraft:lantern[hanging=true]" : "minecraft:light[level=15]"));
    }

    private void light(int x, int y, int z, int block) { if (Grid.in(x, z) && now.getOrDefault(key(x, y, z), AIR) == AIR) put(x, y, z, block); }

    private boolean flat(int i) {
        int x = i / N, z = i % N, y = Integer.MIN_VALUE;
        if (x < 1 || z < 1 || x >= N - 1 || z >= N - 1) return false;
        for (int j : new int[] {i - N, i + N, i - 1, i + 1}) if (s.road[j]) y = Math.max(y, s.roadY[j]);
        return Math.abs(land[i] - y) <= 1 && now.getOrDefault(key(x, land[i] + 1, z), AIR) == AIR;
    }

    private Change difference() {
        it.unimi.dsi.fastutil.longs.LongArrayList out = new it.unimi.dsi.fastutil.longs.LongArrayList();
        for (Int2IntMap.Entry e : now.int2IntEntrySet()) if (before.getOrDefault(e.getIntKey(), -2) != e.getIntValue()) out.add((long) e.getIntKey() << 32 | e.getIntValue());
        for (Int2IntMap.Entry e : before.int2IntEntrySet()) if (!now.containsKey(e.getIntKey())) out.add((long) e.getIntKey() << 32 | 0xffffffffL);
        long[] a = out.toLongArray();
        java.util.Arrays.parallelSort(a);
        int[] keys = new int[a.length], blocks = new int[a.length];
        for (int i = 0; i < a.length; i++) { keys[i] = (int) (a[i] >> 32); blocks[i] = (int) a[i]; }
        before = now;
        return new Change(keys, blocks, List.copyOf(palette));
    }
}
