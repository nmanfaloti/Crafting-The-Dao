package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import java.util.List;
import net.ctd.ctdmod.sect.SectGrowth.Plot;

/** Les contrôles d'une étape, faits sur le plan avant de poser un bloc. */
public final class SectCheck {
    private SectCheck() {}

    /** Le premier défaut trouvé, ou null si le plan est bon. */
    public static String first(SectGrowth s) {
        List<Plot> plots = s.plots;
        for (int i = 0; i < plots.size(); i++) for (int j = 0; j < i; j++) if (touch(plots.get(i), plots.get(j))) return "deux bâtiments se touchent";
        for (int i = 0; i < SIZE; i++) {
            if (s.taken[i] && (s.road[i] || s.court[i] && !well(s, i))) return "un bâtiment recouvre un chemin";
            if (s.road[i] && s.court[i]) return "une rue traverse une cour";
        }
        for (SectCourts.Court c : s.courts.list) {
            for (Plot p : c.slots) if (p != null && !fronts(s, p)) return "une marche ne touche pas la cour";
            if (!s.road[c.porch.step] || s.roadY[c.porch.step] != c.y) return "une cour n'est pas reliée";
        }
        return null;
    }

    /** Le puits est posé au milieu du sol pavé. */
    private static boolean well(SectGrowth s, int i) { for (SectCourts.Court c : s.courts.list) if (c.slots[SectCourts.CENTER] != null && SectGrowth.within(c.slots[SectCourts.CENTER], i)) return true; return false; }

    private static boolean touch(Plot a, Plot b) { return a.x0 <= b.x1 && b.x0 <= a.x1 && a.z0 <= b.z1 && b.z0 <= a.z1; }

    private static boolean fronts(SectGrowth s, Plot p) {
        int i = s.door(p, false), x = i / N, z = i % N;
        return Grid.in(x, z) && s.court[at(x, z)] && s.height[i] == p.y;
    }

    /** Défauts de la muraille : cases de mur dans une porte, sur une rue, sur une cour ou sur un bâtiment. */
    public static int walls(SectGrowth s) {
        int bad = 0;
        for (int i = 0; i < SIZE; i++) if (s.wall[i] && (s.road[i] || s.court[i] || s.taken[i] && !SectGrowth.within(s.first("portail"), i) && !SectGrowth.within(s.first("porte_ville"), i))) bad++;
        return bad;
    }
}
