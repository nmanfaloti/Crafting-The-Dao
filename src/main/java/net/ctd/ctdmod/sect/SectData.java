package net.ctd.ctdmod.sect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Les règles de croissance (rules.json) et les blocs de chaque bâtiment (pieces.bin). */
public final class SectData {
    /** Un module : ses conditions, sa place dans les anneaux et ses distances idéales. */
    public record Module(String name, String title, boolean town, float weight, int[] max, int slope, String[][] levels,
                         Map<String, Float> near, Map<String, Float> avoid, String category, String ring, float aura, float pull,
                         float admin, String need, boolean decor) {}

    /** Un bâtiment à un niveau et une orientation. */
    public record Shape(byte[] x, byte[] y, byte[] z, short[] block) {}

    /** sizes : pour chaque niveau, u mini, u maxi, v mini, v maxi, toit compris. shapes : [niveau][orientation]. */
    public record Piece(int[][] sizes, Shape[][] shapes) {}

    public record Wall(int style, float weight, String[] needs) {}

    public record Sect(String title, float high, float water, String tree, List<String> without, Map<String, String> blocks) {}

    public final Map<String, Module> modules = new LinkedHashMap<>();
    public final Map<String, Piece> pieces = new HashMap<>();
    public final Map<String, Sect> sects = new LinkedHashMap<>();
    public final Map<String, Float> categories = new HashMap<>();
    public final Wall[] sectWalls, townWalls;
    public String[] palette;
    public final float vein, glide, r0, k;

    private static SectData loaded;

    public static synchronized SectData get() throws IOException {
        if (loaded == null) loaded = new SectData();
        return loaded;
    }

    private SectData() throws IOException {
        JsonObject root;
        try (InputStream in = open("rules.json")) {
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("modules").entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            JsonArray max = o.getAsJsonArray("max"), levels = o.getAsJsonArray("niveaux");
            String[][] needs = new String[levels.size()][];
            for (int i = 0; i < needs.length; i++) needs[i] = strings(levels.get(i).getAsJsonArray());
            modules.put(e.getKey(), new Module(e.getKey(), text(o, "titre", e.getKey()), "ville".equals(text(o, "zone", "")), number(o, "poids"),
                    new int[] {max.get(0).getAsInt(), max.get(1).getAsInt(), max.get(2).getAsInt()}, (int) number(o, "pente"), needs,
                    numbers(o, "ou"), numbers(o, "fuit"), text(o, "categorie", ""), text(o, "anneau", ""), number(o, "aura"), number(o, "tire"),
                    number(o, "admin"), text(o, "besoin", ""), o.has("decor") && o.get("decor").getAsBoolean()));
        }
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("sectes").entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject(), like = o.getAsJsonObject("aime");
            Map<String, String> blocks = new LinkedHashMap<>();
            o.getAsJsonObject("blocs").entrySet().forEach(b -> blocks.put(b.getKey(), b.getValue().getAsString()));
            sects.put(e.getKey(), new Sect(text(o, "titre", e.getKey()), number(like, "haut"), number(like, "eau"), text(o, "arbre", "prunier"),
                    List.of(strings(o.getAsJsonArray("sans"))), blocks));
        }
        categories.putAll(numbers(root, "categories"));
        JsonObject walls = root.getAsJsonObject("murailles"), core = root.getAsJsonObject("noyau");
        sectWalls = walls(walls.getAsJsonArray("secte"));
        townWalls = walls(walls.getAsJsonArray("ville"));
        vein = number(core, "veine"); glide = number(core, "glisse"); r0 = number(core, "r0"); k = number(core, "k");

        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(open("pieces.bin"))))) {
            palette = new String[in.readUnsignedShort()];
            for (int i = 0; i < palette.length; i++) palette[i] = in.readUTF();
            int count = in.readUnsignedShort();
            for (int i = 0; i < count; i++) {
                String name = in.readUTF();
                int[][] sizes = new int[in.readUnsignedByte()][4];
                for (int[] size : sizes) for (int j = 0; j < 4; j++) size[j] = in.readByte();
                Shape[][] shapes = new Shape[sizes.length][4];
                for (Shape[] level : shapes) for (int t = 0; t < 4; t++) {
                    int n = in.readInt();
                    byte[] x = in.readNBytes(n), y = in.readNBytes(n), z = in.readNBytes(n);
                    short[] block = new short[n];
                    for (int j = 0; j < n; j++) block[j] = in.readShort();
                    level[t] = new Shape(x, y, z, block);
                }
                pieces.put(name, new Piece(sizes, shapes));
            }
        }
        doors();
    }

    /** Une ouverture de deux blocs avec un seul battant reçoit son deuxième battant. */
    private void doors() {
        List<String> names = new ArrayList<>(List.of(palette));
        for (Piece piece : pieces.values()) for (Shape[] level : piece.shapes()) for (int t = 0; t < level.length; t++) {
            Shape s = level[t];
            Map<Integer, Integer> at = new HashMap<>();
            for (int i = 0; i < s.block().length; i++) at.put(cell(s.x()[i], s.y()[i], s.z()[i]), i);
            List<int[]> more = new ArrayList<>();
            for (int i = 0; i < s.block().length; i++) {
                String n = names.get(s.block()[i] & 0xffff);
                if (!n.contains("_door[") || !n.contains("half=lower")) continue;
                int x = s.x()[i], y = s.y()[i], z = s.z()[i];
                boolean wide = n.contains("facing=south") || n.contains("facing=north");
                Integer top = at.get(cell(x, y + 1, z));
                if (top == null) continue;
                for (int k = -1; k <= 1; k += 2) {
                    int a = wide ? x + k : x, c = wide ? z : z + k;
                    if (at.containsKey(cell(a, y, c)) || at.containsKey(cell(a, y + 1, c)) || !at.containsKey(cell(a, y + 2, c)) || !at.containsKey(cell(a + (wide ? k : 0), y, c + (wide ? 0 : k)))) continue;
                    // vu dans le sens de la porte, la gauche est : est pour sud, ouest pour nord, sud pour ouest, nord pour est
                    boolean left = n.contains("facing=south") || n.contains("facing=west") ? k > 0 : k < 0;
                    for (int h = 0; h < 2; h++) {
                        int j = h == 0 ? i : top;
                        String old = names.get(s.block()[j] & 0xffff);
                        s.block()[j] = (short) index(names, old.replaceAll("hinge=[a-z]+", "hinge=" + (left ? "right" : "left")));
                        more.add(new int[] {a, y + h, c, index(names, old.replaceAll("hinge=[a-z]+", "hinge=" + (left ? "left" : "right")))});
                    }
                    break;
                }
            }
            if (more.isEmpty()) continue;
            int n = s.block().length, m = n + more.size();
            Shape grown = new Shape(java.util.Arrays.copyOf(s.x(), m), java.util.Arrays.copyOf(s.y(), m), java.util.Arrays.copyOf(s.z(), m), java.util.Arrays.copyOf(s.block(), m));
            for (int q = 0; q < more.size(); q++) { int[] b = more.get(q); grown.x()[n + q] = (byte) b[0]; grown.y()[n + q] = (byte) b[1]; grown.z()[n + q] = (byte) b[2]; grown.block()[n + q] = (short) b[3]; }
            level[t] = grown;
        }
        palette = names.toArray(String[]::new);
    }

    private static int cell(int x, int y, int z) { return (x + 128) << 16 | (y + 128) << 8 | z + 128; }

    private static int index(List<String> names, String name) { int i = names.indexOf(name); if (i < 0) { i = names.size(); names.add(name); } return i; }

    private static InputStream open(String file) throws IOException {
        InputStream in = SectData.class.getResourceAsStream("/data/ctdmod/sect/" + file);
        if (in == null) throw new IOException("fichier absent : data/ctdmod/sect/" + file);
        return in;
    }

    private static Wall[] walls(JsonArray a) {
        List<Wall> out = new ArrayList<>();
        for (JsonElement e : a) { JsonObject o = e.getAsJsonObject(); out.add(new Wall((int) number(o, "style"), number(o, "poids"), strings(o.getAsJsonArray("demande")))); }
        return out.toArray(Wall[]::new);
    }

    private static String[] strings(JsonArray a) {
        String[] out = new String[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsString();
        return out;
    }

    private static String text(JsonObject o, String key, String other) { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : other; }

    private static float number(JsonObject o, String key) { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsFloat() : 0; }

    private static Map<String, Float> numbers(JsonObject o, String key) {
        Map<String, Float> out = new LinkedHashMap<>();
        if (o.has(key) && !o.get(key).isJsonNull())
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(key).entrySet())
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) out.put(e.getKey(), e.getValue().getAsFloat());
        return out;
    }
}
