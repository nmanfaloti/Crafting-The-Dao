package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.ctd.ctdmod.sect.SectGrowth.Annex;
import net.ctd.ctdmod.sect.SectGrowth.Plot;

/** Remplit les trous : d'abord une dépendance collée à un bâtiment, sinon un espace vert. Le reste du sol est planté par SectPainter. */
final class SectGardens {
    private static final Map<String, String[]> ANNEXES = Map.ofEntries(
            Map.entry("hall", new String[] {"a_autel", "a_arbre"}), Map.entry("dortoir", new String[] {"a_bois", "a_cour", "a_banc"}),
            Map.entry("cuisine", new String[] {"a_potager", "a_bois", "a_remise"}), Map.entry("entrepot", new String[] {"a_remise", "a_abri", "a_bois"}),
            Map.entry("forge", new String[] {"a_remise", "a_bois"}), Map.entry("alchimie", new String[] {"a_potager", "a_rocaille"}),
            Map.entry("jardin", new String[] {"a_potager", "a_remise"}), Map.entry("bibliotheque", new String[] {"a_cour", "a_banc", "a_rocaille"}),
            Map.entry("formations", new String[] {"a_cour", "a_banc"}), Map.entry("meditation", new String[] {"a_autel", "a_rocaille", "a_bassin"}),
            Map.entry("ancetres", new String[] {"a_autel", "a_arbre"}), Map.entry("pagode", new String[] {"a_autel", "a_banc"}),
            Map.entry("maitre", new String[] {"a_bassin", "a_cour", "a_arbre"}), Map.entry("ancien", new String[] {"a_cour", "a_bassin", "a_potager"}),
            Map.entry("missions", new String[] {"a_banc", "a_cour"}), Map.entry("entrainement", new String[] {"a_remise", "a_banc"}),
            Map.entry("arene", new String[] {"a_banc", "a_remise"}), Map.entry("caserne", new String[] {"a_abri", "a_remise"}),
            Map.entry("bains", new String[] {"a_bois", "a_bassin"}), Map.entry("ecurie", new String[] {"a_abri", "a_remise"}),
            Map.entry("auberge", new String[] {"a_abri", "a_cour", "a_etal"}), Map.entry("marche", new String[] {"a_etal", "a_etal", "a_remise"}),
            Map.entry("maison_a", new String[] {"a_potager", "a_bois", "a_cour"}), Map.entry("maison_b", new String[] {"a_cour", "a_potager", "a_remise"}),
            Map.entry("maison_c", new String[] {"a_remise", "a_etal", "a_bois"}), Map.entry("ferme", new String[] {"a_remise", "a_bois"}));
    private static final Map<String, String> NAMES = Map.ofEntries(Map.entry("a_remise", "remise"), Map.entry("a_bois", "tas de bois"), Map.entry("a_potager", "potager"), Map.entry("a_autel", "autel"),
            Map.entry("a_cour", "petite cour"), Map.entry("a_etal", "étal"), Map.entry("a_abri", "abri pour montures"), Map.entry("a_banc", "banc et lanterne"), Map.entry("a_rocaille", "rocaille"),
            Map.entry("a_bassin", "bassin"), Map.entry("a_arbre", "arbre"), Map.entry("a_placette", "placette"), Map.entry("a_jardin", "jardin"), Map.entry("a_bosquet", "bosquet"));
    /** Espaces verts, du plus grand au plus petit. */
    private static final String[] LUNGS = {"a_jardin", "a_bosquet", "a_placette", "a_bassin", "a_arbre", "a_rocaille"};

    private final SectGrowth s;
    private final Random random;

    SectGardens(SectGrowth s, long seed) { this.s = s; random = new Random(seed + 5); }

    private final boolean[] closed = new boolean[SIZE];

    /** Ces décors n'ont pas d'accès : ils partent, et rien ne revient à cet endroit. */
    void drop(List<Annex> list) {
        for (Annex a : list) if (s.annexes.remove(a)) for (int x = a.x0(); x <= a.x1(); x++) for (int z = a.z0(); z <= a.z1(); z++) { s.yard[at(x, z)] = false; closed[at(x, z)] = true; }
    }

    /** Enlève les annexes qui touchent ce rectangle. */
    void clear(int x0, int x1, int z0, int z1) {
        s.annexes.removeIf(a -> {
            if (a.x1() < x0 || a.x0() > x1 || a.z1() < z0 || a.z0() > z1) return false;
            for (int x = a.x0(); x <= a.x1(); x++) Arrays.fill(s.yard, at(x, a.z0()), at(x, a.z1()) + 1, false);
            return true;
        });
    }

    /** Pose au plus ces nombres de dépendances et d'espaces verts. Renvoie leurs noms, ou un texte vide. */
    String fill(int attached, int lungs) {
        StringBuilder text = new StringBuilder();
        s.annexes.removeIf(a -> {                                          // la dépendance suit son bâtiment
            Plot h = a.host();
            if (h == null || s.plots.contains(h) && a.x1() >= h.x0 - 1 && a.x0() <= h.x1 + 1 && a.z1() >= h.z0 - 1 && a.z0() <= h.z1 + 1) return false;
            for (int x = a.x0(); x <= a.x1(); x++) Arrays.fill(s.yard, at(x, a.z0()), at(x, a.z1()) + 1, false);
            return true;
        });
        for (int i = 0; i < attached; i++) if (random.nextFloat() < .8f) say(text, attach());
        for (int i = 0; i < lungs; i++) say(text, green());
        return text.toString();
    }

    private static void say(StringBuilder text, String name) { if (name != null) text.append(text.isEmpty() ? " · " : ", ").append(name); }

    private int[] blocked() {
        boolean[] b = s.lane();
        for (int i = 0; i < SIZE; i++) b[i] |= closed[i] || s.court[i] || s.taken[i] || s.road[i] || s.yard[i] || s.water[i] || s.wall[i];
        return Grid.sums(b);
    }

    private int zone(int x, int z) {
        Plot a = s.first("portail"), b = s.first("porte_ville");
        int fx = Grid.rotX(a.turn, 0, -1), fz = Grid.rotZ(a.turn, 0, -1), d = (b.x - a.x) * fx + (b.z - a.z) * fz, av = (x - a.x) * fx + (z - a.z) * fz;
        return av > d ? 3 : av > 0 ? 2 : Math.hypot(x - s.centerX, z - s.centerZ) <= s.radius ? 0 : 1;
    }

    private String attach() {
        int[] blocked = blocked(), built = Grid.sums(s.taken);
        List<Plot> hosts = new ArrayList<>(s.plots);
        java.util.Collections.shuffle(hosts, random);
        for (Plot h : hosts) {
            String[] kinds = ANNEXES.get(h.module.name());
            if (kinds == null || h.level < 1 || h.ruin || s.annexes.stream().filter(a -> a.host() == h).count() >= 1 + h.level) continue;
            String piece = kinds[random.nextInt(kinds.length)];
            if (s.annexes.stream().anyMatch(a -> a.host() == h && a.piece().equals(piece)) && !piece.equals("a_etal")) continue;
            Annex best = null;
            float most = 0;
            for (int t = 0; t < 4; t++) {                                  // le dos contre le bâtiment, l'ouverture vers le dehors
                int fx = Grid.rotX(t, 0, -1), fz = Grid.rotZ(t, 0, -1);
                int[] b = s.box(piece, 1, t, 0);
                int from = fx != 0 ? h.z0 - b[2] : h.x0 - b[0], to = fx != 0 ? h.z1 - b[3] : h.x1 - b[1];
                int fixed = fx > 0 ? h.x1 + 1 - b[0] : fx < 0 ? h.x0 - 1 - b[1] : fz > 0 ? h.z1 + 1 - b[2] : h.z0 - 1 - b[3];
                for (int q = from; q <= to; q++) {
                    int x = fx != 0 ? fixed : q, z = fx != 0 ? q : fixed;
                    if (Grid.count(blocked, x + b[0], x + b[1], z + b[2], z + b[3]) > 0 || t == h.turn && Math.abs(fx != 0 ? z - h.z : x - h.x) < 6) continue;
                    float v = 1 + Grid.count(built, x + b[0] - 5, x + b[1] + 5, z + b[2] - 5, z + b[3] + 5) + random.nextFloat() * 12;
                    if (v <= most || !flat(x + b[0], x + b[1], z + b[2], z + b[3], h.y)) continue;
                    most = v;
                    best = new Annex(piece, NAMES.get(piece), h, h.module.town(), x, z, t, h.y, x + b[0], x + b[1], z + b[2], z + b[3]);
                }
            }
            if (best != null) { add(best); return best.title() + " (" + h.module.title() + ")"; }
        }
        return null;
    }

    private boolean flat(int x0, int x1, int z0, int z1, int y) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (Math.abs(s.height[at(x, z)] - y) > 2) return false;
        return true;
    }

    private void add(Annex a) {
        s.annexes.add(a);
        for (int x = a.x0(); x <= a.x1(); x++) for (int z = a.z0(); z <= a.z1(); z++) { s.yard[at(x, z)] = true; s.height[at(x, z)] = a.y(); }
    }

    /** Un espace vert dans le trou le mieux entouré de bâtiments. */
    private String green() {
        int[] blocked = blocked(), built = Grid.sums(s.taken);
        int[] near = Grid.steps(s.road);
        for (String piece : LUNGS) {
            if (random.nextFloat() < .35f) continue;                         // on varie
            Annex best = null;
            float most = .12f;
            int t = random.nextInt(4);
            int[] b = s.box(piece, 1, t, 0);
            for (int x = 24; x < N - 24; x += 2) for (int z = 24; z < N - 24; z += 2) {
                if (near[at(x, z)] > (piece.equals("a_placette") ? 8 : 24) || Grid.count(blocked, x + b[0] - 1, x + b[1] + 1, z + b[2] - 1, z + b[3] + 1) > 0) continue;
                float v = Grid.count(built, x - 25, x + 25, z - 25, z + 25) / 2601f + random.nextFloat() * .04f;
                for (Annex a : s.annexes) if (a.piece().equals(piece)) v -= .25f * (float) Math.exp(-(Math.abs(a.x() - x) + Math.abs(a.z() - z)) / 30.);
                if (v <= most || zone(x, z) == 3) continue;
                int[] h = new int[(b[1] - b[0] + 1) * (b[3] - b[2] + 1)];
                int n = 0;
                for (int i = x + b[0]; i <= x + b[1]; i++) for (int j = z + b[2]; j <= z + b[3]; j++) h[n++] = s.height[at(i, j)];
                int y = Grid.median(h, n);
                if (h[n - 1] - h[0] > 3) continue;
                most = v;
                best = new Annex(piece, NAMES.get(piece), null, zone(x, z) == 2, x, z, t, y, x + b[0], x + b[1], z + b[2], z + b[3]);
            }
            if (best != null) { add(best); return best.title(); }
        }
        return null;
    }
}
