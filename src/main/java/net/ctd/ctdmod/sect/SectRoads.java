package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.sect.SectGrowth.Plot;

/**
 * Les allées : une par porte, toutes reliées à la route du dehors. Le coeur de chaque allée est une ligne d'une case (spine),
 * et la largeur se pose autour. Quand un bâtiment coupe une allée, le réseau se répare tout seul et enlève ce qui ne sert plus.
 */
final class SectRoads {
    record State(boolean[] road, int[] y, boolean[] main, byte[] spine, Map<Integer, Integer> stairs, int root, Map<String, Integer> alerts, List<int[]> loops) {}

    private final SectGrowth s;
    private final int[] height, waterTop, roadY;
    private final boolean[] water, taken, road, main, wall, yard;
    private final Map<Integer, Integer> stairs;
    private final byte[] spine = new byte[SIZE];
    private final float[] twist = Grid.noise(11, 7);
    private int root = -1;
    /** Les rues qui ferment une boucle entre deux cours. */
    private final List<int[]> loops = new ArrayList<>();
    /** Hauteur de chaque porte : une autre allée ne la recouvre pas à une autre hauteur. */
    private final Map<Integer, Integer> doors = new HashMap<>();


    SectRoads(SectGrowth s) {
        this.s = s; height = s.height; waterTop = s.waterTop; roadY = s.roadY; water = s.water; taken = s.taken; road = s.road; main = s.main; wall = s.wall; yard = s.yard; stairs = s.stairs;
    }

    State save() { return new State(road.clone(), roadY.clone(), main.clone(), spine.clone(), new HashMap<>(stairs), root, new java.util.TreeMap<>(s.alerts), new ArrayList<>(loops)); }

    void load(State b) {
        System.arraycopy(b.road, 0, road, 0, SIZE); System.arraycopy(b.y, 0, roadY, 0, SIZE); System.arraycopy(b.main, 0, main, 0, SIZE); System.arraycopy(b.spine, 0, spine, 0, SIZE);
        stairs.clear(); stairs.putAll(b.stairs); root = b.root; s.alerts.clear(); s.alerts.putAll(b.alerts); loops.clear(); loops.addAll(b.loops);
    }

    void clear() { Arrays.fill(road, false); Arrays.fill(main, false); Arrays.fill(spine, (byte) 0); stairs.clear(); loops.clear(); root = -1; }

    /** Un bâtiment recouvre ces cases. */
    void cut(int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { int i = at(x, z); if (spine[i] != 0) main[i] = false; spine[i] = 0; road[i] = false; }
    }

    /** Largeur de l'allée d'une porte. La grande allée s'élargit avec le rang de la secte. */
    private int width(Plot p) {
        String n = p.module.name();
        if (p.step >= 0) return 3;
        if (SectGrowth.fixed(p) || n.equals("place")) return avenue();
        return p.module.ring().equals("frontiere") ? 2 : 3;
    }

    int avenue() { return new int[] {5, 7, 9}[Math.min(3, s.rank()) - 1]; }

    /** Cases d'un chemin de cette largeur autour de son milieu : un disque, pour que les courbes restent propres. */
    private static int[][] brush(int w) {
        List<int[]> out = new ArrayList<>();
        if (w % 2 == 0) { for (int a = 0; a < w; a++) for (int b = 0; b < w; b++) out.add(new int[] {a - w / 2 + 1, b - w / 2 + 1}); }
        else for (int a = -w / 2; a <= w / 2; a++) for (int b = -w / 2; b <= w / 2; b++) if (a * a + b * b <= (w == 3 ? 2 : w * w / 4. + .01)) out.add(new int[] {a, b});
        out.sort((p, q) -> Integer.compare(p[0] * p[0] + p[1] * p[1], q[0] * q[0] + q[1] * q[1]));
        return out.toArray(new int[0][]);
    }

    private static final int[][][] BRUSH = new int[10][][];
    static { for (int w = 1; w < 10; w++) BRUSH[w] = brush(w); }

    /** La grande allée adulte et ses deux bandes plantées : aucun bâtiment ne s'y met. */
    boolean[] lane() {
        boolean[] out = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) if (main[i] && spine[i] != 0) for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) if (a * a + b * b <= 40 && Grid.in(i / N + a, i % N + b)) out[at(i / N + a, i % N + b)] = true;
        return out;
    }

    /** Relie chaque porte, supprime les impasses et élargit. Faux si une porte ne peut pas être reliée. */
    boolean maintain() {
        List<Plot> order = new ArrayList<>();
        for (Plot p : s.plots) if (!p.module.decor() && !p.ruin && p.court == null) order.add(p);
        for (SectCourts.Court c : s.courts.list) order.add(c.porch);
        order.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        if (order.stream().noneMatch(p -> p.module.name().equals("porte_ville"))) return true;
        Map<Integer, Integer> links = new HashMap<>(), pads = new HashMap<>();
        for (Plot p : order) if (SectGrowth.through(p)) { int a = s.door(p, false), b = s.door(p, true); links.put(a, b); links.put(b, a); pads.put(a, p.y); pads.put(b, p.y); if (!pad(a, p.y) || !pad(b, p.y)) return false; }
        for (Plot p : order) if (p.level > 0 && !SectGrowth.through(p)) {     // porte et route à deux hauteurs : la route se refait
            int i = s.door(p, false);
            if (road[i] && roadY[i] != p.y) ramp(i, p.y);
        }
        doors.clear();
        for (Plot p : order) if (p.level > 0) doors.put(s.door(p, false), p.y);
        doors.putAll(pads);
        int[] from = new int[SIZE];
        if (root < 0 || spine[root] == 0) {                                // la route vers le dehors passe avant tout
            Plot gate = s.first("porte_ville");
            boolean[] goals = border();
            int[] path = path(s.door(gate, false), goals, avenue(), new int[][] {{s.door(gate, false), gate.turn}}, 2000, null);
            if (path == null || !trace(path, avenue(), gate.y, null)) return false;
            root = path[path.length - 1];
        }
        reach(links, from);
        int[] lost = new int[SIZE];                                        // les bouts isolés partent, les portes seront reliées à neuf
        int bits = 0;
        for (int i = 0; i < SIZE; i++) if (spine[i] != 0 && from[i] == 0 && !links.containsKey(i)) { lost[bits++] = i; spine[i] = 0; }
        for (int i : links.keySet()) if (from[i] == 0) spine[i] = 1;
        rebuild();
        for (Plot p : order) {
            int door = s.door(p, false);
            if (from[door] != 0 && spine[door] != 0 && roadY[door] == p.y) continue;
            if (taken[door]) return false;
            boolean[] side = side(p), goals = new boolean[SIZE], closed = new boolean[SIZE];
                        for (int i = 0; i < SIZE; i++) if (spine[i] != 0 && from[i] != 0 && side[i]) cover(i, goals);
            goals[door] = false;
            for (int i = 0; i < SIZE; i++) if (goals[i] && Math.abs(i / N - door / N) + Math.abs(i % N - door % N) < Math.abs(roadY[i] - p.y) + 1) goals[i] = false;   // trop raide
            for (int i = 0; i < SIZE; i++) closed[i] = !side[i] || road[i] && !goals[i] || s.court[i] || s.reserved[i] == 2;
            for (int i : doors.keySet()) if (!goals[i]) closed[i] = true;
            int width = width(p);
            List<int[]> ways = new ArrayList<>();
            ways.add(new int[] {door, p.turn});
            for (Plot q : order) if (q != p && SectGrowth.through(q)) { ways.add(new int[] {s.door(q, false), q.turn}); ways.add(new int[] {s.door(q, true), (q.turn + 2) % 4}); }
            int[][] exits = ways.toArray(new int[0][]);
            int[] path = path(door, goals, width, exits, width >= 5 ? 900 : 420, closed);
            if (path == null && width > 2) path = path(door, goals, width = 2, exits, 320, closed);
            if (path == null) path = path(door, goals, width = 1, exits, 520, closed);
            if (path == null || !trace(path, width, p.y, roadY[path[path.length - 1]])) return false;
            if (bits > 0 && p.level > 0 && p.born < s.day) s.alerts.merge("allée bloquée, refaite", 1, Integer::sum);
            join(path[path.length - 1], from);
            reach(links, from);
            if (from[door] == 0) return false;
        }
        prune(order, links, from);
        return true;
    }

    private static int rank(Plot p) { return switch (p.module.name()) { case "porte_ville" -> 0; case "portail" -> 1; case "place" -> 2; case "hall" -> 3; default -> p.module.ring().equals("coeur") ? 4 : 5; }; }

    /** Case de porte d'un bâtiment qu'on traverse. */
    private boolean pad(int i, int y) {
        if (taken[i] || s.court[i]) return false;
        if (spine[i] != 0 && roadY[i] == y) return true;
        if (road[i] && roadY[i] != y) ramp(i, y);
        spine[i] = (byte) avenue(); road[i] = true; roadY[i] = y;
        if (!water[i]) height[i] = y;
        return true;
    }

    /** La porte et la route ne sont plus à la même hauteur : on refait la pente devant. */
    private void ramp(int i, int y) {
        int x = i / N, z = i % N, r = 4 + 2 * Math.abs(roadY[i] - y);
        cut(Math.max(0, x - r), Math.min(N - 1, x + r), Math.max(0, z - r), Math.min(N - 1, z + r));
    }

    /** Prolonge une allée jusqu'au coeur de la route qu'elle rejoint, sans marche de plus d'un bloc. */
    private List<Integer> join(int end, int[] from) {
        List<Integer> out = new ArrayList<>();
        if (spine[end] != 0 && from[end] != 0) return out;
        Map<Integer, Integer> back = new HashMap<>();
        List<Integer> queue = new ArrayList<>();
        queue.add(end); back.put(end, -1);
        for (int q = 0; q < queue.size() && q < 200; q++) {
            int i = queue.get(q);
            if (spine[i] != 0 && from[i] != 0) {
                for (int k = back.get(i); k >= 0; k = back.get(k)) { if (spine[k] == 0) spine[k] = 1; out.add(k); }
                out.add(i);
                return out;
            }
            for (int j : new int[] {i - N, i + N, i - 1, i + 1}) if (road[j] && !back.containsKey(j) && Math.abs(roadY[j] - roadY[i]) <= 1) { back.put(j, i); queue.add(j); }
        }
        return out;
    }

    private void cover(int i, boolean[] out) {
        for (int[] d : BRUSH[spine[i]]) {
            int x = i / N + d[0], z = i % N + d[1];
            if (Grid.in(x, z) && road[at(x, z)] && !taken[at(x, z)]) out[at(x, z)] = true;
        }
    }

    /** Parcourt les allées depuis la route du dehors. from : case d'avant + 1, ou 0 si on n'y arrive pas. */
    private void reach(Map<Integer, Integer> links, int[] from) {
        Arrays.fill(from, 0);
        int[] queue = new int[SIZE];
        int head = 0, tail = 0;
        queue[tail++] = root; from[root] = root + 1;
        while (head < tail) {
            int i = queue[head++];
            Integer link = links.get(i);
            if (link != null && from[link] == 0) { from[link] = i + 1; queue[tail++] = link; }
            for (int j : new int[] {i - N, i + N, i - 1, i + 1})
                if (j >= 0 && j < SIZE && spine[j] != 0 && from[j] == 0 && Math.abs(roadY[j] - roadY[i]) <= 1) { from[j] = i + 1; queue[tail++] = j; }
        }
    }

    /** Garde seulement les allées qui mènent à une porte, et les boucles encore entières. Une allée partagée devient une rue. */
    private void prune(List<Plot> order, Map<Integer, Integer> links, int[] from) {
        byte[] keep = new byte[SIZE];
        int[] use = new int[SIZE];
        boolean[] principal = new boolean[SIZE];
        int large = avenue();
        for (Plot p : order) {
            int w = width(p), weight = p.step >= 0 ? 3 : p.module.town() ? 1 : 2;
            boolean avenue = SectGrowth.fixed(p) || p.module.name().equals("place");
            for (int i = s.door(p, false); ; i = from[i] - 1) {
                use[i] += weight;
                keep[i] = (byte) Math.max(keep[i], avenue ? large : use[i] > 3 ? 5 : w);
                if (avenue) principal[i] = true;
                if (i == root) break;
            }
        }
        for (int i : links.keySet()) keep[i] = (byte) large;
        loops.removeIf(l -> { for (int i : l) if (spine[i] == 0) return true; int a = l[0], b = l[l.length - 1]; return keep[a] == 0 || keep[b] == 0; });
        for (int[] l : loops) for (int i : l) keep[i] = (byte) Math.max(keep[i], 5);
        int dead = 0, wide = 0;
        for (int i = 0; i < SIZE; i++) {
            if (spine[i] != 0 && keep[i] == 0) dead++;
            if (keep[i] > spine[i] && spine[i] > 1) wide++;
            spine[i] = keep[i];
        }
        if (dead > 6) s.alerts.merge("impasse supprimée", 1, Integer::sum);
        if (wide > 6) { s.alerts.merge("allée élargie", 1, Integer::sum); }
        System.arraycopy(principal, 0, main, 0, SIZE);
        widen();
        rebuild();
        steps();
    }

    /** Ferme une boucle : une rue directe entre deux porches proches à vol d'oiseau mais loin l'un de l'autre à pied. */
    void loop(Plot porch) {
        List<Plot> others = new ArrayList<>();
        for (SectCourts.Court c : s.courts.list) if (c.porch != porch) others.add(c.porch);
        others.add(s.first("portail"));
        int[] walk = new int[SIZE], queue = new int[SIZE];
        int head = 0, tail = 0;
        queue[tail++] = porch.step; walk[porch.step] = 1;
        while (head < tail) { int i = queue[head++]; for (int j : new int[] {i - N, i + N, i - 1, i + 1}) if (j >= 0 && j < SIZE && spine[j] != 0 && walk[j] == 0) { walk[j] = walk[i] + 1; queue[tail++] = j; } }
        Plot best = null;
        double most = 1.9;
        for (Plot o : others) {
            int d = s.door(o, true);
            double air = Math.abs(d / N - porch.x) + Math.abs(d % N - porch.z), foot = walk[d] == 0 ? air * 3 : walk[d];
            if (air < 45 || air > 190 || foot / air < most) continue;
            most = foot / air; best = o;
        }
        if (best == null) return;
        SectGrowth.Backup before = s.backup();
        boolean[] side = side(porch), goals = new boolean[SIZE], closed = new boolean[SIZE];
        int target = s.door(best, true), tx = target / N, tz = target % N;
        int[] far = new int[SIZE];
        for (int i = 0; i < SIZE; i++) if (spine[i] != 0 && side[i] && Math.abs(i / N - tx) + Math.abs(i % N - tz) < 30 && walk[i] > 60) cover(i, goals);
        if (!SectGrowth.any(goals)) return;
        // on part d'une case de rue à quelques pas du porche, là où il y a de la place
        int start = -1;
        for (int i = 0; i < SIZE; i++) if (spine[i] != 0 && walk[i] > 7 && walk[i] < 30 && !main[i] && (start < 0 || Math.abs(i / N - tx) + Math.abs(i % N - tz) < Math.abs(start / N - tx) + Math.abs(start % N - tz))) start = i;
        if (start < 0 || goals[start]) return;
        boolean[] own = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) { closed[i] = !side[i] || s.court[i] || s.reserved[i] == 2; }
        for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) own[at(start / N + a, start % N + b)] = true;
        for (int i = 0; i < SIZE; i++) if (road[i] && !goals[i] && !own[i]) closed[i] = true;
        int[] path = path(start, goals, 5, new int[0][], 420, closed);
        if (path == null || path.length < 24 || !trace(path, 5, roadY[start], roadY[path[path.length - 1]])) { s.restore(before); return; }
        int[] from = new int[SIZE];
        java.util.Arrays.fill(from, 1);
        List<Integer> cells = new ArrayList<>();
        for (int i : path) cells.add(i);
        int end = path[path.length - 1];
        byte[] old = before.roads().spine();
        for (int i = 0; i < SIZE; i++) if (old[i] == 0) from[i] = 0;
        List<Integer> added = join(end, from);
        cells.addAll(added);
        loops.add(cells.stream().mapToInt(Integer::intValue).toArray());
        if (!maintain() || SectCheck.first(s) != null) { s.restore(before); return; }
        s.alerts.merge("rue en boucle", 1, Integer::sum);
    }

    /** Pose les cases qui manquent autour des allées devenues plus larges. */
    private void widen() {
        for (int i = 0; i < SIZE; i++) {
            if (spine[i] < 2) continue;
            for (int[] d : BRUSH[spine[i]]) {
                int x = i / N + d[0], z = i % N + d[1];
                if (!Grid.in(x, z)) continue;
                int j = at(x, z);
                if (road[j] || taken[j] || s.court[j] || doors.getOrDefault(j, roadY[i]) != roadY[i] || !water[j] && Math.abs(height[j] - roadY[i]) > (main[i] ? 6 : 3)) continue;
                if (yard[j]) s.gardens(java.util.Set.of(j));
                road[j] = true; roadY[j] = roadY[i];
                if (!water[j]) height[j] = roadY[i];
            }
        }
    }

    /** Une marche sur chaque case plus haute d'un bloc que la rue devant elle, tournée vers le haut. */
    private void steps() {
        stairs.clear();
        int[] ahead = {N, -N, 1, -1};
        for (int i = N; i < SIZE - N; i++) {
            if (!road[i]) continue;
            int best = -1, most = 0;
            for (int k = 0; k < 4; k++) {
                int low = i - ahead[k], high = i + ahead[k];
                if (!road[low] || roadY[low] != roadY[i] - 1) continue;
                int v = 1 + (road[high] && roadY[high] >= roadY[i] ? 2 : 0) + (spine[low] != 0 && spine[i] != 0 ? 1 : 0);
                if (v > most) { most = v; best = k; }
            }
            if (best >= 0) stairs.put(i, best);
        }
    }

    /** Une case de route sans allée au milieu redevient de l'herbe. */
    private void rebuild() {
        boolean[] keep = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) if (spine[i] != 0) cover(i, keep);
        for (int i = 0; i < SIZE; i++) if (road[i] && !keep[i]) { road[i] = false; main[i] = false; }
        stairs.keySet().removeIf(i -> !road[i]);
    }

    private boolean[] border() {
        boolean[] b = new boolean[SIZE];
        for (int i = 8; i < N - 8; i++) for (int c : new int[] {at(i, 5), at(i, N - 6), at(5, i), at(N - 6, i)}) b[c] = !water[c];
        return b;
    }

    /** Les portes sont les seuls passages : secte, ville et dehors ont chacun leurs chemins. */
    private boolean[] side(Plot p) {
        Plot a = s.first("portail"), b = s.first("porte_ville");
        int fx = Grid.rotX(a.turn, 0, -1), fz = Grid.rotZ(a.turn, 0, -1), d = (b.x - a.x) * fx + (b.z - a.z) * fz;
        String n = p.module.name();
        boolean out = n.equals("ferme") || n.equals("porte_ville"), town = p.module.town() || n.equals("portail");
        boolean[] side = new boolean[SIZE];
        for (int x = 0, i = 0; x < N; x++) for (int z = 0; z < N; z++, i++) {
            int av = (x - a.x) * fx + (z - a.z) * fz;
            side[i] = out ? av > d + 2 : town ? av > 2 && av < d - 2 : av < -2;
        }
        return side;
    }

    private int ground(int i) { return water[i] ? waterTop[i] : height[i]; }

    /** Route la moins raide jusqu'au but (A*, 4 directions). Les virages et les pentes coûtent cher. doors : {case, orientation}. */
    private int[] path(int start, boolean[] goals, int width, int[][] doors, float max, boolean[] closed) {
        int[] around = Grid.steps(taken), near = Grid.steps(goals);
        boolean[] no = new boolean[SIZE];
        for (int i = 0; i < SIZE; i++) no[i] = around[i] <= width / 2 && !road[i] || closed != null && closed[i] || s.court[i];
        no[start] = false;
        for (int[] d : doors) for (int k = 0; k < 5; k++) {              // couloir devant une porte
            int x = d[0] / N + Grid.rotX(d[1], 0, -1) * k, z = d[0] % N + Grid.rotZ(d[1], 0, -1) * k;
            if (Grid.in(x, z)) no[at(x, z)] = taken[at(x, z)] || closed != null && closed[at(x, z)];
        }
        float[] best = new float[SIZE * 5];
        int[] from = new int[SIZE * 5];
        Arrays.fill(best, Float.MAX_VALUE);
        Heap heap = new Heap();
        int first = start * 5 + 4;
        best[first] = 0; from[first] = -1;
        heap.push(near[start], first);
        while (heap.size > 0) {
            float rank = heap.topKey();
            int s = heap.pop(), i = s / 5, dir = s % 5;
            float c = best[s];
            if (rank > c + near[i] + .01f) continue;
            if (c > max) return null;
            if (goals[i]) {
                int n = 0;
                for (int q = s; q >= 0; q = from[q]) n++;
                int[] out = new int[n];
                for (int q = s; q >= 0; q = from[q]) out[--n] = q / 5;
                return curve(out, no, goals);
            }
            int x = i / N, z = i % N;
            for (int k = 0; k < 4; k++) {
                if (dir < 4 && (k + 2) % 4 == dir) continue;
                int a = x + Grid.rotX(k, 0, -1), b = z + Grid.rotZ(k, 0, -1);
                if (a < 5 || b < 5 || a >= N - 5 || b >= N - 5) continue;
                int j = at(a, b);
                if (no[j] && !goals[j]) continue;
                int dh = Math.abs(ground(j) - ground(i));
                float e = c + 1 + .15f * twist[j] + (yard[j] ? 7 : 0) + (dh < 2 ? 1.5f * dh : 4 * (float) Math.pow(dh, 1.5)) + (water[j] ? 5 : 0) + (wall[j] ? 6 : 0) + (around[j] < 5 ? 2 : 0) + (dir < 4 && k != dir ? 7 : 0);
                int n = j * 5 + k;
                if (e < best[n]) { best[n] = e; from[n] = s; heap.push(e + near[j], n); }
            }
        }
        return null;
    }

    /**
     * Transforme un trajet à angles droits en courbe douce. Les points se rapprochent peu à peu de leurs voisins, sans entrer dans une case interdite.
     * Le début et la fin restent droits : le chemin arrive bien en face des portes.
     */
    private int[] curve(int[] path, boolean[] no, boolean[] goals) {
        int head = 5, tail = 3, step = 6, n = path.length;
        if (n < head + tail + 2 * step) return path;
        List<double[]> points = new ArrayList<>();
        points.add(new double[] {path[head - 1] / N, path[head - 1] % N});
        int inner = Math.max(2, (n - head - tail) / step);
        for (int k = 1; k < inner; k++) { int i = path[head - 1 + (n - tail - head) * k / inner]; points.add(new double[] {i / N, i % N}); }
        points.add(new double[] {path[n - tail] / N, path[n - tail] % N});
        double[][] raw = points.toArray(new double[0][]);
        for (int rounds : new int[] {40, 14, 5, 1}) {
            double[][] q = new double[raw.length][];
            for (int i = 0; i < q.length; i++) q[i] = raw[i].clone();
            for (int t = 0; t < rounds; t++) for (int i = 1; i < q.length - 1; i++) {
                double x = .5 * q[i][0] + .25 * (q[i - 1][0] + q[i + 1][0]), z = .5 * q[i][1] + .25 * (q[i - 1][1] + q[i + 1][1]);
                if (!no[at((int) Math.round(x), (int) Math.round(z))]) { q[i][0] = x; q[i][1] = z; }
            }
            int[] out = draw(path, q, head, tail, no, goals);
            if (out != null) return out;
        }
        return path;
    }

    /** Dessine la courbe (Catmull-Rom) case par case, ou renvoie null si elle touche une case interdite. */
    private int[] draw(int[] path, double[][] q, int head, int tail, boolean[] no, boolean[] goals) {
        List<Integer> cells = new ArrayList<>();
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < head; i++) add(cells, seen, path[i]);
        for (int i = 0; i + 1 < q.length; i++) {
            double[] a = q[Math.max(0, i - 1)], b = q[i], c = q[i + 1], d = q[Math.min(q.length - 1, i + 2)];
            for (int k = 1; k <= 24; k++) {
                double t = k / 24., t2 = t * t, t3 = t2 * t;
                double x = .5 * (2 * b[0] + (c[0] - a[0]) * t + (2 * a[0] - 5 * b[0] + 4 * c[0] - d[0]) * t2 + (3 * b[0] - a[0] - 3 * c[0] + d[0]) * t3);
                double z = .5 * (2 * b[1] + (c[1] - a[1]) * t + (2 * a[1] - 5 * b[1] + 4 * c[1] - d[1]) * t2 + (3 * b[1] - a[1] - 3 * c[1] + d[1]) * t3);
                add(cells, seen, at((int) Math.round(x), (int) Math.round(z)));
            }
        }
        for (int i = path.length - tail; i < path.length; i++) add(cells, seen, path[i]);
        for (int k = 0; k < cells.size(); k++) {
            int i = cells.get(k);
            if (goals[i] && k > 0) { cells = cells.subList(0, k + 1); break; }
            if (k > 0 && no[i]) return null;
            if (k > 0 && !water[i] && !water[cells.get(k - 1)] && Math.abs(ground(i) - ground(cells.get(k - 1))) > 5) return null;
        }
        int[] out = new int[cells.size()];
        for (int k = 0; k < out.length; k++) out[k] = cells.get(k);
        return goals[out[out.length - 1]] ? out : null;
    }

    /** Ajoute une case en ne passant que par des côtés. Un retour en arrière efface la boucle. */
    private static void add(List<Integer> cells, Map<Integer, Integer> seen, int cell) {
        while (!cells.isEmpty() && cells.get(cells.size() - 1) != cell) {
            int last = cells.get(cells.size() - 1), dx = cell / N - last / N, dz = cell % N - last % N;
            push(cells, seen, Math.abs(dx) >= Math.abs(dz) ? last + N * Integer.signum(dx) : last + Integer.signum(dz));
        }
        if (cells.isEmpty()) push(cells, seen, cell);
    }

    private static void push(List<Integer> cells, Map<Integer, Integer> seen, int cell) {
        Integer old = seen.get(cell);
        if (old != null) { for (int k = cells.size() - 1; k > old; k--) seen.remove(cells.remove(k)); return; }
        seen.put(cell, cells.size());
        cells.add(cell);
    }

    private static final class Heap {
        float[] keys = new float[4096];
        int[] values = new int[4096];
        int size;

        float topKey() { return keys[0]; }

        void push(float key, int value) {
            if (size == keys.length) { keys = Arrays.copyOf(keys, size * 2); values = Arrays.copyOf(values, size * 2); }
            int i = size++;
            while (i > 0) { int p = (i - 1) / 2; if (keys[p] <= key) break; keys[i] = keys[p]; values[i] = values[p]; i = p; }
            keys[i] = key; values[i] = value;
        }

        int pop() {
            int out = values[0];
            float key = keys[--size];
            int value = values[size], i = 0;
            while (true) {
                int c = 2 * i + 1;
                if (c >= size) break;
                if (c + 1 < size && keys[c + 1] < keys[c]) c++;
                if (keys[c] >= key) break;
                keys[i] = keys[c]; values[i] = values[c]; i = c;
            }
            keys[i] = key; values[i] = value;
            return out;
        }
    }

    /** Donne une hauteur à la route (jamais plus d'un bloc d'écart) puis l'enregistre. */
    private boolean trace(int[] path, int width, int y0, Integer y1) {
        int n = path.length;
        double[] raw = new double[n], up = new double[n], down = new double[n];
        for (int i = 0; i < n; i++) raw[i] = water[path[i]] ? Math.max(height[path[i]], waterTop[path[i]] + 1) : height[path[i]];
        for (int i = 0; i < n; i++) {
            double v = 0;
            for (int k = -5; k <= 5; k++) v += raw[Math.max(0, Math.min(n - 1, i + k))];
            up[i] = down[i] = v / 11;
        }
        for (int i = 1; i < n; i++) { up[i] = Math.min(up[i], up[i - 1] + 1); down[i] = Math.max(down[i], down[i - 1] - 1); }
        for (int i = n - 2; i >= 0; i--) { up[i] = Math.min(up[i], up[i + 1] + 1); down[i] = Math.max(down[i], down[i + 1] - 1); }
        int[] y = new int[n];
        for (int i = 0; i < n; i++) {
            double h = Math.min(Math.max((up[i] + down[i]) / 2, y0 - i), y0 + i);
            if (y1 != null) h = Math.min(Math.max(h, y1 - (n - 1 - i)), y1 + (n - 1 - i));
            y[i] = (int) Math.floor(h + .5);
        }
        if (y[0] != y0 || y1 != null && y[n - 1] != y1) return false;
        for (int i = 1; i < n; i++) if (Math.abs(y[i] - y[i - 1]) > 1) return false;
        Map<Integer, Integer> fresh = new LinkedHashMap<>();
        for (int[] d : BRUSH[width]) for (int i = 0; i < n; i++) {
            int x = path[i] / N + d[0], z = path[i] % N + d[1];
            if (Grid.in(x, z) && !road[at(x, z)] && !taken[at(x, z)] && !s.court[at(x, z)] && doors.getOrDefault(at(x, z), y[i]) == y[i]) fresh.putIfAbsent(at(x, z), y[i]);
        }
        fresh.forEach((c, v) -> { if (!water[c]) height[c] = v; roadY[c] = v; road[c] = true; });
        for (int c : path) spine[c] = (byte) Math.max(spine[c], width);
        s.gardens(fresh.keySet());
        Map<Integer, int[]> banks = new HashMap<>();                     // le terrain rejoint la route en pente douce
        fresh.forEach((c, v) -> {
            for (int a = -7; a <= 7; a++) for (int b = -7; b <= 7; b++) {
                int x = c / N + a, z = c % N + b, d = Math.max(Math.abs(a), Math.abs(b));
                if (!Grid.in(x, z)) continue;
                int j = at(x, z);
                if (taken[j] || s.court[j] || road[j] || water[j] || yard[j]) continue;
                int[] old = banks.get(j);
                if (old == null) banks.put(j, new int[] {d, v}); else if (d < old[0]) { old[0] = d; old[1] = v; }
            }
        });
        banks.forEach((j, b) -> height[j] = Math.max(b[1] - (int) Math.round(1.2 * b[0]), Math.min(b[1] + Math.max(0, (int) Math.round(1.6 * (b[0] - 1))), height[j])));
        return true;
    }
}
