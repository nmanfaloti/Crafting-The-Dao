package net.ctd.ctdmod.client.vfx;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Lotus géant : pétales modelés dans Blender ({@code vfx/lotus.json}), ouverts un rang après l'autre. */
final class Lotus {

    private record Petale(float z, float echelle, float azimut, float[] ouverture) {
    }

    private record Rang(int lignes, int colonnes, float[] sommets, List<Petale> petales) {
    }

    private final List<Rang> rangs = new ArrayList<>();

    static Lotus charger() {
        Lotus lotus = new Lotus();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "vfx/lotus.json");
        try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(id)) {
            for (JsonElement e : GsonHelper.parse(r).getAsJsonArray("rangs")) {
                JsonObject o = e.getAsJsonObject();
                List<Petale> petales = new ArrayList<>();
                for (JsonElement q : o.getAsJsonArray("petales")) {
                    JsonObject p = q.getAsJsonObject();
                    JsonArray cles = p.getAsJsonArray("ouverture");
                    float[] c = new float[cles.size() * 2];
                    for (int i = 0; i < cles.size(); i++) {
                        c[2 * i] = cles.get(i).getAsJsonArray().get(0).getAsFloat() + 240;
                        c[2 * i + 1] = cles.get(i).getAsJsonArray().get(1).getAsFloat();
                    }
                    petales.add(new Petale(p.get("z").getAsFloat(), p.get("s").getAsFloat(), p.get("azimut").getAsFloat(), c));
                }
                JsonArray s = o.getAsJsonArray("sommets");
                float[] sommets = new float[s.size()];
                for (int i = 0; i < sommets.length; i++) {
                    sommets[i] = s.get(i).getAsFloat();
                }
                lotus.rangs.add(new Rang(o.get("lignes").getAsInt(), o.get("colonnes").getAsInt(), sommets, petales));
            }
        } catch (Exception e) {
            CTDMod.LOGGER.error("Lotus de la Tribulation illisible : {}", id, e);
        }
        return lotus;
    }

    void dessiner(Dessin d, float f, float z, float rotation, float echelle, float alpha) {
        Vector3f p = new Vector3f();
        Vector3f n = new Vector3f();
        for (Rang r : rangs) {
            int nb = r.lignes * r.colonnes;
            float[] xyz = new float[nb * 3];
            int[] col = new int[nb];
            for (Petale q : r.petales) {
                Matrix4f m = new Matrix4f().translate(0, 0, z).rotateZ(rotation).scale(echelle)
                    .translate(0, 0, q.z).rotateZ(q.azimut).rotateX(Courbe.doux(f, q.ouverture)).scale(q.echelle);
                for (int i = 0; i < nb; i++) {
                    int s = i * 6;
                    m.transformPosition(r.sommets[s], r.sommets[s + 1], r.sommets[s + 2], p);
                    m.transformDirection(r.sommets[s + 3], r.sommets[s + 4], r.sommets[s + 5], n).normalize();
                    xyz[3 * i] = p.x;
                    xyz[3 * i + 1] = p.y;
                    xyz[3 * i + 2] = p.z;
                    int l = (int) (255 * Math.min(1, .66F + .34F * Math.abs(n.z * .8F - n.y * .5F)));
                    col[i] = Dessin.argb(l << 16 | l << 8 | l, alpha);
                }
                for (int i = 1; i < r.lignes; i++) {
                    for (int j = 1; j < r.colonnes; j++) {
                        sommet(d, r, xyz, col, i - 1, j - 1);
                        sommet(d, r, xyz, col, i - 1, j);
                        sommet(d, r, xyz, col, i, j);
                        sommet(d, r, xyz, col, i, j - 1);
                    }
                }
            }
        }
    }

    private static void sommet(Dessin d, Rang r, float[] xyz, int[] col, int i, int j) {
        int k = i * r.colonnes + j;
        d.point(xyz[3 * k], xyz[3 * k + 1], xyz[3 * k + 2], .01F + .98F * j / (r.colonnes - 1), .99F - .98F * i / (r.lignes - 1), col[k]);
    }
}
