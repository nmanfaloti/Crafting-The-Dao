package net.ctd.ctdmod.sect;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.sect.SectData.Shape;

/**
 * Où éclairer un bâtiment pour qu'aucun monstre n'y apparaisse : toute case où l'on peut se tenir reçoit au moins un peu de lumière.
 * Une pièce reçoit une lanterne suspendue. Un toit ou un comble reçoit une lumière invisible.
 */
final class SectLight {
    /** Une lumière à ajouter, dans le repère de la pièce non tournée. */
    record Lamp(int x, int y, int z, boolean lantern) {}

    private static final int AIR = 0, SOFT = 1, SHAPED = 2, FULL = 3;

    static List<Lamp> of(Shape p, String[] palette) {
        int x0 = 0, x1 = 0, y1 = 0, z0 = 0, z1 = 0, n = p.block().length;
        for (int i = 0; i < n; i++) { x0 = Math.min(x0, p.x()[i]); x1 = Math.max(x1, p.x()[i]); y1 = Math.max(y1, p.y()[i]); z0 = Math.min(z0, p.z()[i]); z1 = Math.max(z1, p.z()[i]); }
        int w = x1 - x0 + 3, h = y1 + 4, d = z1 - z0 + 3, ox = x0 - 1, oz = z0 - 1;     // une case de marge, et y à partir de 0
        byte[] kind = new byte[w * h * d], light = new byte[w * h * d];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) kind[(x * d + z) * h] = FULL;   // le sol, si la pièce n'en pose pas
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (p.y()[i] < 0) continue;
            String name = palette[p.block()[i] & 0xffff];
            int c = ((p.x()[i] - ox) * d + p.z()[i] - oz) * h + p.y()[i];
            kind[c] = (byte) kind(name);
            int glow = glow(name);
            if (glow > 0) { light[c] = (byte) glow; queue.add(c); }
        }
        int[] step = {d * h, -d * h, h, -h, 1, -1};
        spread(light, kind, queue, step, w, h, d);
        List<Lamp> out = new ArrayList<>();
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) {
            int c = (x * d + z) * h + y;
            if (light[c] > 0 || kind[c] > SOFT || kind[c - 1] != FULL) continue;
            int up = 1;
            while (up < 6 && y + up < h && kind[c + up] == AIR) up++;
            boolean lantern = up >= 3 && up < 6 && y + up < h && kind[c + up] == FULL;
            int at = lantern ? c + up - 1 : kind[c] == AIR ? c : kind[c + 1] == AIR ? c + 1 : -1;
            if (at < 0) continue;
            out.add(new Lamp(x + ox, at % h, z + oz, lantern));
            light[at] = 15;
            queue.add(at);
            spread(light, kind, queue, step, w, h, d);
        }
        return out;
    }

    private static void spread(byte[] light, byte[] kind, ArrayDeque<Integer> queue, int[] step, int w, int h, int d) {
        while (!queue.isEmpty()) {
            int c = queue.poll(), l = light[c] - 1, y = c % h, z = c / h % d, x = c / h / d;
            if (l <= 0) continue;
            for (int t = 0; t < 6; t++) {
                if (t == 0 && x == w - 1 || t == 1 && x == 0 || t == 2 && z == d - 1 || t == 3 && z == 0 || t == 4 && y == h - 1 || t == 5 && y == 0) continue;
                int o = c + step[t];
                if (kind[o] > SOFT || light[o] >= l) continue;
                light[o] = (byte) l;
                queue.add(o);
            }
        }
    }

    /** SHAPED : bloque la lumière dans ce calcul, mais aucun monstre n'apparaît dessus. */
    private static int kind(String n) {
        if (n.endsWith("air")) return AIR;
        String b = n.contains("[") ? n.substring(0, n.indexOf('[')) : n;
        for (String s : new String[] {"carpet", "lantern", "chain", "light", "candle", "button", "torch", "banner", "_sign", "petals", "grass", "fern", "ladder", "iron_bars", "fence", "_door", "trapdoor", "flower_pot", "rail", "lever"}) if (b.endsWith(s) && !b.endsWith("grass_block")) return SOFT;
        if (b.startsWith("ctdmod:")) return SOFT;
        if (b.endsWith("_wall") || b.endsWith("stairs") && !n.contains("half=top") || b.endsWith("slab") && !n.contains("type=top") && !n.contains("type=double") || b.endsWith("_bed") || b.endsWith("water") || b.endsWith("leaves")) return SHAPED;
        return FULL;
    }

    private static int glow(String n) {
        if (n.contains("sea_lantern") || n.contains("shroomlight") || n.contains("glowstone") || n.startsWith("minecraft:lantern") || n.startsWith("minecraft:campfire")) return 15;
        if (n.startsWith("minecraft:light[") && n.contains("level=")) { int i = n.indexOf("level=") + 6, j = i; while (j < n.length() && Character.isDigit(n.charAt(j))) j++; return Integer.parseInt(n.substring(i, j)); }
        return 0;
    }
}
