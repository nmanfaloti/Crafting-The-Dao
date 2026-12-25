package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Lance, hache, arc, gants, dague, éventail et faux sur six rangs, au niveau de détail du sabre et de l'épée. */
class Panoplie extends Merveille {
    private static final float D = Mth.DEG_TO_RAD, TAU = Mth.TWO_PI;

    static Relique de(int arme, int rang) { Relique simple = rang == 0 ? simple(arme) : null; return simple != null ? simple : arme == 0 && rang == 5 ? new DemonSword() : rang > 2 && arme > 0 ? new Epure(arme, rang) : arme == 0 || arme == 2 ? new Merveille(arme == 0 ? 0 : 1, rang) : new Panoplie(arme, rang); }

    /** Armes mortelles classiques ; nul pour les autres sortes. */
    private static Relique simple(int arme) { return switch (arme) { case 0 -> new PlainSword(); case 1 -> new PlainSpear(); case 5 -> new PlainGauntlet(); default -> null; }; }

    /** Vide, pour les hauts rangs. */
    Panoplie(int rang) { super(rang); }

    private Panoplie(int arme, int rang) {
        super(rang);
        switch (arme) {
            case 1 -> lance(rang);
            case 3 -> hache(rang);
            case 4 -> dans(new Matrix4f().rotateY(-Mth.HALF_PI), () -> arc(rang));
            case 5 -> gant(rang);
            case 6 -> dague(rang);
            case 7 -> eventail(rang);
            default -> faux(rang);
        }
        repere = null;
    }

    // ------------------------------------------------------------------ motifs communs

    /** Hampe : nœuds de bambou, bagues ou torsade selon le rang. */
    private void hampe(int r, float bas, float haut, float e) {
        int m = r < 2 ? BOIS : ASTRE;
        barre(m, ligne(8, k -> v(0, Mth.lerp(k, bas, haut), 0)), plein(9, e), 10);
        float l = haut - bas;
        if (r == 0) for (int i = 1; i < 7; i++) anneau(BOIS, bas + l * i / 7, e * 1.22F, .012F);
        if (r == 1) for (int i = 1; i < 5; i++) { float y = bas + l * i / 5; anneau(BRONZE, y, e * 1.4F, .020F); for (int d = -1; d <= 1; d += 2) anneau(JADE_VIF, y + d * .034F, e * 1.25F, .010F); }
        if (r == 2) for (int j = 0; j < 2; j++) torsade(CRISTAL, bas, haut, e * 1.15F, 4, j * Mth.PI, e * .28F);
    }

    private void torsade(int m, float bas, float haut, float r, int tours, float ph, float ep) {
        barre(m, ligne(tours * 14, k -> v(r * Mth.cos(k * tours * TAU + ph), Mth.lerp(k, bas, haut), r * Mth.sin(k * tours * TAU + ph))), plein(tours * 14 + 1, ep), 5);
    }

    /** Crinière de crin sous un fer. */
    private void crin(int m, float y, float r, float lg, int n) {
        for (int i = 0; i < n; i++) {
            float w = i * 2.4F, c = Mth.cos(w), s = Mth.sin(w), q = r * (.7F + .5F * alea(i)), l = lg * (.75F + .35F * alea(i + 9));
            corne(m, .013F, 4, v(.03 * c, y, .03 * s), v(q * c, y - l * .18, q * s), v(q * 1.15 * c, y - l * .6, q * 1.1 * s), v(q * .85 * c + .02, y - l, q * .8 * s));
        }
        anneau(monture, y, .050F, .020F);
    }

    private void debris(int m, float x, float y0, float y1, int n, float t) {
        for (int i = 0; i < n; i++) { int s = i % 2 * 2 - 1; float y = Mth.lerp((i + .5F) / n, y0, y1), q = x * (1 + .35F * alea(i)); eclat(m, s * q, y, s * (q + .04 * alea(i + 5)), y + t * (.8 + .5 * alea(i + 9)), t * .20F, t * .13F); }
    }

    /** Bout de hampe. */
    private void talon(int r, float y) {
        switch (r) {
            case 0 -> { picM(FER, v(0, y, 0), v(0, -1, 0), .16F, .036F, 4); anneau(FER, y, .046F, .035F); maillons(FER, v(.03, y + .02, .03), v(.10, y - .16, .02), 0, .014F); }
            case 1 -> { bouleM(JADE_VIF, 0, y - .02F, 0, .055F, 1); anneau(BRONZE, y + .03F, .050F, .020F); picM(BRONZE, v(0, y - .06, 0), v(0, -1, 0), .10F, .024F, 6); gland(ROUGE, JADE_VIF, v(.03, y + .04, .02), .10F, .30F, .030F); }
            default -> { for (int i = 0; i < 7; i++) picM(CRISTAL, v(0, y, 0), v(.75 * Mth.cos(i * 1.05F) * (i > 0 ? 1 : 0), -1, .75 * Mth.sin(i * 1.05F) * (i > 0 ? 1 : 0)), i == 0 ? .24F : .13F, i == 0 ? .034F : .022F, 5); }
        }
    }

    // ------------------------------------------------------------------ lance

    private void lance(int r) {
        float h = .52F;                                                                               // haut de la hampe
        hampe(r, -1.15F, h, .031F);
        talon(r, -1.15F);
        switch (r) {
            case 0 -> {
                Vector3f[] g = souple(200, -.030, h - .02, -.085, h + .14, -.080, h + .30, 0, h + .56), d = souple(200, .030, h - .02, .085, h + .14, .080, h + .30, 0, h + .56);
                ebrecher(d, g, .026F, .016F, .44F); ebrecher(d, g, .012F, .010F, .28F, .68F); ebrecher(g, d, .014F, .010F, .36F, .60F);
                Trou[] t = {new Trou(.14F, .022F, .022F, 0, ROND), new Trou(.30F, .075F, .011F, 0, FENTE)};
                ajouree(FER, g, d, .028F, .030F, .030F, 0, FER, .006F, t);
                plaque(FER, trait(14, -.050, h - .16, -.044, h - .02, 0, h + .06), trait(14, .050, h - .16, .044, h - .02, 0, h + .06), .044F, .010F, .010F, 0);
                for (float y : new float[] {h - .12F, h - .06F}) rivet(FER, 0, y, .044F, .012F);
                for (int s = -1; s <= 1; s += 2) { corne(FER, .026F, 6, v(s * .03, h - .08, 0), v(s * .13, h - .08, 0), v(s * .19, h + .01, 0), v(s * .17, h + .09, 0)); tore(FER, v(s * .12, h - .115, 0), v(0, 0, 1), .040F, .009F); }
                crin(ROUGE, h - .17F, .075F, .26F, 26);
                fusee(SANGLE, CORDE, FER, -.40F, -.02F, .036F, 6);
                soie(ROUGE, .020F, 1.3F, v(.03, -.05, .03), v(.12, -.11, 0), v(.10, -.24, 0), v(.18, -.38, 0));
            }
            case 1 -> {
                Vector3f[] g = souple(240, -.055, h, -.115, h + .16, -.075, h + .34, -.060, h + .50, 0, h + .74), d = souple(240, .055, h, .115, h + .16, .075, h + .34, .060, h + .50, 0, h + .74);
                ajouree(JADE, g, d, .030F, .034F, .034F, 0, BRONZE, .007F, new Trou(.15F, .050F, .030F, 0, LOSANGE), new Trou(.31F, .050F, .018F, 0, LOSANGE), new Trou(.48F, .055F, .010F, 0, FENTE));
                for (int s = -1; s <= 1; s += 2) {
                    plaque(BRONZE, souple(24, s * .06, h + .06, s * .15, h + .08, s * .235, h + .20, s * .20, h + .36), souple(24, s * .06, h - .02, s * .17, h - .02, s * .30, h + .14, s * .20, h + .36), .022F, .012F, .014F, 0);     // ailerons
                    for (int i = 0; i < 2; i++) nuage(JADE_VIF, s * .066F, h + .10F + .11F * i, .018F, s, .030F, .005F);
                    tore(BRONZE, v(s * .20, h - .02, 0), v(0, .2, 1), .042F, .009F);
                }
                dans(en(0, h - .12, 0), () -> dragon(BRONZE, OS, .17F));
                crin(ROUGE, h - .24F, .085F, .30F, 34);
                corpsDragon(JADE_VIF, ligne(120, k -> v(.050 * Mth.cos(k * 19), -.95 + .75 * k, .050 * Mth.sin(k * 19))), .015F, .2F, true);
                fusee(JADE_VIF, BRONZE, BRONZE, -.14F, .10F, .036F, 3);
            }
            default -> {
                eclat(CRISTAL, 0, h + .10, .02, h + .80, .075F, .034F);                              // trident dont aucune dent ne touche la hampe
                eclat(CRISTAL, -.10, h + .06, -.21, h + .54, .050F, .026F);
                eclat(CRISTAL, .11, h + .04, .27, h + .42, .055F, .026F);
                eclat(CRISTAL, .22, h + .44, .23, h + .66, .030F, .020F);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) eclat(CRISTAL, s * .04, h - .04 - .07 * i, s * (.27 - .06 * i), h + .02 - .15 * i, .028F, .020F);
                for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, h, s * .03), v(0, 0, s), .06F, .065F, 6);
                tore(ASTRE, v(0, h, 0), v(0, 0, 1), .082F, .015F); tore(ASTRE, v(0, h + .24, 0), v(.3, 1, .3), .20F, .008F);
                for (int i = 0; i < 5; i++) foudre(v((i % 3 - 1) * .10, h - .02, .02), v((i % 3 - 1) * .20, h + .42 + .06 * i, .02), .08F, i * 11 + 5);
                debris(CRISTAL, .16F, -.95F, -.05F, 9, .13F); debris(CRISTAL, .33F, h, h + .7F, 6, .12F);
                for (int i = 0; i < 5; i++) foudre(v(.05 * (i % 2 * 2 - 1), -1.0 + .28 * i, .03), v(-.06 * (i % 2 * 2 - 1), -.65 + .28 * i, .03), .10F, i * 7 + 1);
            }
        }
    }

    // ------------------------------------------------------------------ hache

    /** Fer : de l'œil au tranchant en arc, sens s ; dessous et dessus : hauteurs du tranchant. */
    Vector3f[][] fer(int s, float y, float col, float portee, float dessous, float dessus) {
        Vector3f[] arc = ligne(220, k -> v(s * portee * (.72F + .28F * Mth.sin(Mth.PI * (.06F + .88F * k))), y + Mth.lerp(k, -dessous, dessus), 0));
        Vector3f[] ici = ligne(220, k -> { float q = 2 * k - 1, p = (float) Math.pow(Math.abs(q), 2.6); return v(s * (.04F + portee * .62F * p), y + (q < 0 ? -1 : 1) * (col * Math.min(1, Math.abs(q) * 2) + ((q < 0 ? dessous : dessus) * .93F - col) * p), 0); });
        return new Vector3f[][] {ici, arc};
    }

    private void hache(int r) {
        float y = .56F;
        hampe(r, -.78F, r == 2 ? .40F : .86F, .034F);
        talon(r, -.78F);
        switch (r) {
            case 0 -> {
                Vector3f[][] f = fer(1, y, .09F, .42F, .36F, .24F);
                ebrecher(f[1], f[0], .034F, .018F, .62F); ebrecher(f[1], f[0], .016F, .012F, .16F, .34F, .48F, .82F);
                ajouree(FER, f[0], f[1], .034F, 0, .050F, 0, FER, .007F, new Trou(.22F, .022F, .022F, -.02F, ROND), new Trou(.33F, .026F, .026F, -.02F, ROND), new Trou(.44F, .022F, .022F, -.02F, ROND));
                annelet(FER, axe(f[0], f[1], .22F, -.02F), .050F, .010F, 3);
                filet(FER, .005F, .034F, v(.24, y + .10, 0), v(.29, y + .06, 0), v(.28, y, 0), v(.34, y - .04, 0));
                bloc(FER, 0, y, 0, .060F, .13F, .060F, 1, 0);
                for (float dy : new float[] {-.085F, 0, .085F}) rivet(FER, 0, y + dy, .060F, .015F);
                bloc(FER, -.13F, y, 0, .075F, .050F, .050F, 1, 0); bloc(FER, -.215F, y, 0, .030F, .070F, .066F, 1, 0);        // marteau au dos
                for (int i = 0; i < 3; i++) for (int z = -1; z <= 1; z += 2) picM(FER, v(-.24, y - .045 + .045 * i, z * .03), v(-1, 0, 0), .035F, .016F, 4);
                picM(FER, v(0, .86, 0), v(0, 1, 0), .15F, .034F, 4);
                for (int i = 0; i < 30; i++) { float w = i * 1.05F, yy = -.10F + .016F * i; dans(en(.045 * Mth.cos(w), yy, .045 * Mth.sin(w)).rotateY(-w + Mth.HALF_PI).rotateZ(1.3F).rotateY(i % 2 * 1.3F).scale(1, 1.5F, 1), () -> { matiere = FER; tube(PIECE, cercle(.017F, 0, 10), plein(11, .0065F), plein(11, .0065F), 5); }); }
                fusee(SANGLE, CORDE, FER, -.66F, -.22F, .039F, 6);
                soie(ROUGE, .022F, 1.3F, v(-.03, .40, .04), v(-.14, .34, 0), v(-.12, .20, 0), v(-.22, .05, 0));
            }
            case 1 -> {
                for (int s = -1; s <= 1; s += 2) {
                    Vector3f[][] f = fer(s, y, .10F, .43F, .33F, .33F);
                    ajouree(JADE, f[0], f[1], .034F, 0, .048F, 0, BRONZE, .008F, new Trou(.17F, .055F, .022F, -.01F, FLAMME), new Trou(.34F, .040F, .040F, .01F, ROND), new Trou(.51F, .055F, .022F, -.01F, FLAMME));
                    lisere(BRONZE, .007F, .033F, f[0], f[1], .10F, .90F, .52F);
                    for (int i = -1; i <= 1; i += 2) { nuage(JADE_VIF, s * .20F, y + i * .075F, .030F, s, .034F, .006F); annelet(BRONZE, v(s * .33, y - i * .25, 0), .045F, .010F, i + 4); }
                    corne(BRONZE, .030F, 8, v(s * .05, y + .15, 0), v(s * .13, y + .20, 0), v(s * .15, y + .30, 0), v(s * .08, y + .37, 0));
                    rivet(JOYAU, s * .038F, y + .035F, .070F, .018F);
                    for (int z = -1; z <= 1; z += 2) corne(OS, .013F, 5, v(s * .035, y - .06, z * .07), v(s * .04, y - .10, z * .08), v(s * .025, y - .14, z * .07));
                    filet(BRONZE, .009F, .070F, v(s * .008, y + .06, 0), v(s * .035, y + .075, 0), v(s * .070, y + .055, 0));
                }
                bloc(JADE_VIF, 0, y, 0, .085F, .15F, .068F, .95F, 0);                                 // masque sur l'œil du fer
                filet(BRONZE, .010F, .070F, v(0, y + .09, 0), v(0, y + .005, 0), v(-.018, y - .02, 0), v(.018, y - .02, 0), v(0, y + .005, 0));
                bouleM(JADE_VIF, 0, .88F, 0, .050F, 1); picM(BRONZE, v(0, .91, 0), v(0, 1, 0), .13F, .026F, 6);
                fusee(JADE_VIF, BRONZE, BRONZE, -.62F, -.20F, .040F, 5);
                gland(ROUGE, JADE_VIF, v(.03, .36, .04), .10F, .30F, .032F);
            }
            default -> {                                                                              // un seul côté, fer éclaté en quatre
                double[][] q = {{.10, .34, .36, .10, .13, .50, .52, .32}, {.13, .54, .55, .37, .14, .70, .58, .62}, {.14, .74, .58, .67, .10, .90, .52, .90}};
                for (double[] a : q) { Vector3f[] b = trait(40, a[0], a[1], a[2], a[3]), h = trait(40, a[4], a[5], a[6], a[7]); plaque(CRISTAL, b, h, .040F, .022F, .022F, 0); filet(CRISTAL, .005F, .040F, sur(b, h, .1F, 0), sur(b, h, .4F, .4F), sur(b, h, .65F, -.3F), sur(b, h, .92F, .2F)); }
                eclat(CRISTAL, .54, .96, .40, 1.24, .050F, .026F); eclat(CRISTAL, .36, .04, .22, -.16, .045F, .024F);
                for (int i = 0; i < 6; i++) eclat(CRISTAL, -.08, .42 + .08 * i, -.24 - .05 * (i % 3), .46 + .12 * i, .034F, .026F);          // pointes au dos
                eclat(CRISTAL, 0, .74, .01, 1.12, .045F, .030F);
                bloc(ASTRE, 0, y, 0, .062F, .15F, .058F, .9F, 0);
                for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, y, s * .045), v(0, 0, s), .06F, .055F, 6);
                tore(ASTRE, v(0, y, 0), v(.4, .3, 1), .13F, .009F);
                for (int i = 0; i < 6; i++) foudre(v(.05, .46 + .05 * i, .05), v(.56, .20 + .14 * i, .05), .10F, i * 13 + 4);
                debris(CRISTAL, .17F, -.60F, .25F, 8, .12F);
                for (int i = 0; i < 7; i++) eclat(CRISTAL, .66 + .06 * alea(i), .12 + .13 * i, .68 + .07 * alea(i + 3), .22 + .13 * i, .020F, .013F);
            }
        }
    }

    /** Crâne de face, une braise dans chaque orbite. */
    void crane(float t) {
        dans(new Matrix4f().scale(1.5F * t), () -> sculpture(Sculpture.SKULL_SMALL, OS, NOIRCI, OS));
        for (int s = -1; s <= 1; s += 2) bouleM(JOYAU, s * .20F * t, -.04F * t, .30F * t, .075F * t, 1);
    }

    // ------------------------------------------------------------------ arc (dessiné à plat : le dos vers +x, la corde vers -x)

    static final float[] HAUT_ARC = {.78F, .84F, .92F, .98F, 1.02F, 1.08F}, CORDE_ARC = {-.20F, -.20F, -.24F, -.24F, -.22F, -.24F};
    /** Course de la corde, arc bandé à fond. */
    private static final float ALLONGE = .42F;

    private void arc(int r) {
        float h = HAUT_ARC[r];
        for (int s = -1; s <= 1; s += 2) {
            int ss = s;
            dans(new Matrix4f().scale(1, s, 1), () -> branche(r, h, ss));
        }
        float xc = CORDE_ARC[r], yc = h * .97F;
        haut.set(0, yc, xc); bas.set(0, -yc, xc);
        if (r != 4 && r != 5) fusee(r == 1 ? JADE_VIF : SANGLE, r == 0 ? CORDE : monture, monture, -.11F, .11F, .040F, 2);
        switch (r) {
            case 0 -> { soie(ROUGE, .020F, 1.3F, v(.02, -.16, .04), v(.12, -.22, 0), v(.10, -.36, 0), v(.19, -.50, 0)); maillons(FER, v(.08, .28, .03), v(.17, .12, .02), 0, .013F); }
            case 1 -> { gland(ROUGE, JADE_VIF, v(.04, -.13, .03), .10F, .32F, .032F); rivet(JOYAU, .02F, 0, .040F, .022F); }
            default -> { for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(.05, 0, s * .03), v(0, 0, s), .06F, .06F, 6); tore(ASTRE, v(.05, 0, 0), v(0, 0, 1), .080F, .013F); tore(ASTRE, v(.05, 0, 0), v(.5, .3, 1), .14F, .008F); }
        }
    }

    /** Corde d'un arc, à part pour pouvoir se tendre : tire va de 0 à 1, une valeur négative la laisse au repos, sans flèche. */
    static Panoplie corde(int rang, float tire) { return new Panoplie(rang, tire); }

    private Panoplie(int r, float tire) {
        super(r);
        repere = new Matrix4f().rotateY(-Mth.HALF_PI);
        float yc = HAUT_ARC[r] * .97F, x = CORDE_ARC[r] - ALLONGE * Math.max(0, tire);
        if (r == 2) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) foudre(v(Mth.lerp(i / 2F, x, CORDE_ARC[r]), s * i * yc / 2, 0), v(Mth.lerp((i + 1) / 2F, x, CORDE_ARC[r]), s * (i + 1) * yc / 2, 0), .05F, i * 7 + 3 + s);
        barre(CORDE, new Vector3f[] {v(CORDE_ARC[r], -yc, 0), v(x, 0, 0), v(CORDE_ARC[r], yc, 0)}, plein(3, .006F), 5);
        for (float y : new float[] {-.03F, .03F}) dans(en(x, y, 0), () -> anneau(ROUGE, 0, .010F, .022F));
        if (tire >= 0) fleche(r, x);
        repere = null;
    }

    private void fleche(int r, float x) {
        int m = new int[] {FER, JADE_VIF, CRISTAL, DORE, ACIER, NUIT_FER}[r];
        dans(en(x, 0, .055).rotateZ(-Mth.HALF_PI), () -> {
            float l = .74F + .05F * r;
            barre(r < 2 ? BOIS : monture, new Vector3f[] {v(0, 0, 0), v(0, l, 0)}, plein(2, .010F), 6);
            plaque(m, souple(14, 0, l - .04, -.045 - .006 * r, l + .02, 0, l + .15 + .02 * r), souple(14, 0, l - .04, .045 + .006 * r, l + .02, 0, l + .15 + .02 * r), .012F, .014F, .014F, 0);
            if (r > 0) for (int c = -1; c <= 1; c += 2) corne(m, .012F, 5, v(0, l - .03, 0), v(c * .05, l - .05, 0), v(c * .065, l - .12, 0));
            for (int c = -1; c <= 1; c += 2) plaque(r < 2 ? ROUGE : PENNE, trait(8, c * .008, .03, c * .010, .20), trait(8, c * .050, .00, c * .012, .20), .005F, 0, 0, 0);
        });
    }

    /** Branche du haut ; celle du bas est la même, retournée. */
    private void branche(int r, float h, int sens) {
        switch (r) {
            case 0 -> {
                Vector3f[] c = souple(60, 0, .04, .075, h * .30, .045, h * .62, -.12, h * .86, -.22, h, -.20, h * 1.13);
                barre(BOIS, c, larges(60, k -> .046F * (1 - .5F * k)), 8);
                for (int i : new int[] {12, 24, 38, 50}) { tore(FER, c[i], new Vector3f(c[i + 1]).sub(c[i]), .048F * (1 - .007F * i), .013F); rivet(FER, c[i].x, c[i].y, .046F * (1 - .006F * i), .010F); }
                for (int i = 0; i < 6; i++) tore(CORDE, c[29 + i], new Vector3f(c[30 + i]).sub(c[29 + i]), .036F, .007F);              // branche fendue, ficelée
                for (int i : new int[] {8, 18, 44}) corne(FER, .022F, 6, c[i], new Vector3f(c[i]).add(.09F, .02F, 0), new Vector3f(c[i]).add(.14F, .07F, 0));
                plaque(FER, trait(20, .015, .16, .060, .26, .070, .36), trait(20, .060, .15, .130, .25, .105, .38), .040F, .010F, .012F, 0);
                corne(FER, .024F, 6, c[56], c[60], v(-.14, h * 1.20, 0));
            }
            case 1 -> {
                Vector3f[] a = souple(160, -.03, .06, .015, h * .28, .000, h * .58, -.10, h * .80), b = souple(160, .05, .06, .125, h * .26, .115, h * .60, -.03, h * .84);
                ajouree(JADE, a, b, .032F, .012F, .014F, 0, BRONZE, .007F, new Trou(.20F, .055F, .026F, 0, LOSANGE), new Trou(.36F, .055F, .026F, 0, LOSANGE), new Trou(.52F, .055F, .024F, 0, LOSANGE));
                for (int i = 0; i < 4; i++) { Vector3f p = sur(a, b, .15F + .22F * i, 0); nuage(JADE_VIF, p.x, p.y, .020F, i % 2 * 2 - 1, .032F, .005F); }
                for (int i = 0; i < 6; i++) { Vector3f p = sur(a, b, .14F + .13F * i, .9F); corne(BRONZE, .016F, 5, p, new Vector3f(p).add(.045F, .01F, 0), new Vector3f(p).add(.060F, .055F, 0)); }
                dans(en(-.075, h * .83, 0).rotateZ(.75F), () -> dragon(BRONZE, OS, .105F));
                corne(JADE_VIF, .022F, 8, v(-.14, h * .90, 0), v(-.20, h * .97, 0), v(-.19, h * 1.10, 0));
                annelet(BRONZE, v(.13, h * .45, 0), .040F, .009F, sens + 3);
            }
            default -> {
                double[][] q = {{.02, .10, .10, h * .34}, {.095, h * .38, .075, h * .62}, {.055, h * .66, -.06, h * .86}, {-.09, h * .88, -.25, h * 1.05}};
                for (int i = 0; i < 4; i++) eclat(CRISTAL, q[i][0], q[i][1], q[i][2], q[i][3], .070F - .010F * i, .036F - .004F * i);
                for (int i = 0; i < 7; i++) { float k = i / 6F, x = .14F + .05F * Mth.sin(k * 3) - .20F * k * k; eclat(CRISTAL, x, .14 + h * .74 * k, x + .13 - .06 * k, .28 + h * .80 * k, .026F, .017F); }
                for (int i = 0; i < 4; i++) foudre(v(.03 + .02 * i, .08 + h * .22 * i, .03), v(.07 - .07 * i, .30 + h * .23 * i, .03), .07F, i * 9 + sens * 3 + 20);
                for (int i = 0; i < 5; i++) eclat(CRISTAL, .30 - .04 * i, .20 + .15 * i, .33 - .05 * i, .30 + .15 * i, .017F, .011F);
            }
        }
    }

    // ------------------------------------------------------------------ gants

    /** Main gantée : coude vers -y, doigts vers +y, dos vers +z. */
    void main(int m, int dessous, boolean griffes, float ecart) {
        bloc(SANGLE, 0, -.24F, 0, .115F, .22F, .100F, .92F, 0);
        bloc(SANGLE, 0, .02F, 0, .118F, .10F, .062F, 1.02F, 0);
        for (int i = 0; i < 4; i++) {
            float x = -.093F + .062F * i, l = new float[] {.88F, 1, .97F, .80F}[i];
            float y = .125F;
            for (int j = 0; j < 3; j++) {                                                             // trois phalanges qui se recouvrent
                float h = (.052F - .007F * j) * l;
                bloc(dessous, x + ecart * (i - 1.5F) * j, y + h, 0, .023F, h, .026F, .95F, 0);
                bloc(m, x + ecart * (i - 1.5F) * j, y + h * .95F, .018F, .029F - .002F * j, h * .92F, .024F, .82F, 0);
                y += 2 * h;
            }
            if (griffes) corne(m, .024F, 5, v(x + ecart * (i - 1.5F) * 2, y - .02, .015), v(x + ecart * (i - 1.5F) * 2.6, y + .05, .012), v(x + ecart * (i - 1.5F) * 2.8, y + .12, -.02));
        }
        dans(en(.125, -.03, .01).rotateZ(-.62F), () -> { bloc(dessous, 0, .05F, 0, .028F, .060F, .030F, .95F, 0); bloc(m, 0, .05F, .016F, .034F, .052F, .026F, .85F, 0); bloc(dessous, 0, .135F, 0, .024F, .040F, .026F, .9F, 0); bloc(m, 0, .135F, .014F, .029F, .036F, .023F, .8F, 0); if (griffes) corne(m, .024F, 5, v(0, .16, .01), v(0, .22, .01), v(-.01, .28, -.02)); });
    }

    private void gant(int r) {
        int m = new int[] {FER, JADE_VIF, CRISTAL, DORE, ACIER, NUIT_FER}[r];
        main(m, r == 0 ? SANGLE : monture, false, r == 2 ? .010F : .004F);
        switch (r) {
            case 0 -> {
                Vector3f[] a = trait(60, -.17, -.46, -.135, -.14), b = trait(60, .17, -.46, .135, -.14);
                ebrecher(b, a, .030F, .05F, .5F);
                dans(en(0, 0, .10), () -> ajouree(FER, a, b, .030F, .014F, .014F, 0, FER, .006F, new Trou(.10F, .020F, .020F, -.07F, ROND), new Trou(.22F, .020F, .020F, .06F, ROND)));
                for (float y : new float[] {-.42F, -.18F}) for (int s = -1; s <= 1; s += 2) bouleM(FER, s * .115F, y, .135F, .016F, 1);
                dans(en(0, .02, .075), () -> plaque(FER, trait(20, -.125, -.09, -.130, .06, -.10, .10), trait(20, .125, -.09, .130, .06, .10, .10), .024F, .014F, .014F, 0));
                for (int i = 0; i < 4; i++) { bloc(FER, -.093F + .062F * i, .115F, .078F, .027F, .024F, .032F, .8F, 0); picM(FER, v(-.093 + .062 * i, .125, .10), v(0, .35, 1), .075F, .022F, 4); }
                for (float y : new float[] {-.115F, -.32F}) { bloc(SANGLE, 0, y, .02F, .150F, .017F, .125F, 1, 0); dans(en(.06, y, .15), () -> { matiere = FER; tube(PIECE, cercle(.026F, 0, 14), plein(15, .006F), plein(15, .006F), 5); }); }
                filet(FER, .004F, .104F, v(-.05, .08, 0), v(-.02, .04, 0), v(-.045, .00, 0), v(.0, -.04, 0));
                maillons(FER, v(-.15, -.40, .11), v(.10, -.52, .12), .06F, .017F); maillons(FER, v(.13, -.44, .11), v(.20, -.66, .10), 0, .015F);
                soie(ROUGE, .022F, 1.3F, v(-.12, -.32, .13), v(-.24, -.36, 0), v(-.22, -.50, 0), v(-.32, -.64, 0));
            }
            case 1 -> {
                bloc(JADE_VIF, 0, -.33F, .012F, .170F, .125F, .140F, .84F, 0);
                for (float y : new float[] {-.46F, -.20F}) bloc(BRONZE, 0, y, .012F, y < -.3F ? .180F : .150F, .018F, y < -.3F ? .150F : .125F, 1, 0);
                dans(en(0, 0, .148), () -> { for (int s = -1; s <= 1; s += 2) { nuage(BRONZE, s * .070F, -.33F, .040F, s, .006F, .008F); nuage(BRONZE, s * .055F, -.26F, .022F, -s, .006F, .006F); } tore(BRONZE, v(0, -.34, 0), v(0, 0, 1), .034F, .009F); bouleM(JOYAU, 0, -.34F, 0, .022F, 1); });
                dans(en(0, .015, .070), () -> {                                                      // gueule de taotie sur le dos de la main
                    plaque(JADE_VIF, souple(24, -.09, -.12, -.15, -.02, -.135, .09), souple(24, .09, -.12, .15, -.02, .135, .09), .034F, .016F, .016F, 0);
                    for (int s = -1; s <= 1; s += 2) { bouleM(JOYAU, s * .060F, .02F, .036F, .022F, 1); barre(BRONZE, new Vector3f[] {v(s * .015, .045, .04), v(s * .06, .062, .044), v(s * .115, .035, .038)}, plein(3, .011F), 6); corne(BRONZE, .024F, 7, v(s * .10, .05, .03), v(s * .18, .06, .05), v(s * .215, .14, .05), v(s * .17, .20, .04)); for (int i = 0; i < 2; i++) corne(OS, .012F, 5, v(s * (.02 + .035 * i), -.05, .036), v(s * (.022 + .035 * i), -.085, .05), v(s * (.018 + .035 * i), -.12, .04)); }
                    barre(BRONZE, new Vector3f[] {v(0, .05, .04), v(0, -.01, .045), v(-.018, -.028, .042)}, plein(3, .010F), 6);
                });
                for (int i = 0; i < 4; i++) { bouleM(BRONZE, -.093F + .062F * i, .115F, .050F, .030F, .8F); tore(BRONZE, v(-.093 + .062 * i, .215, 0), v(0, 1, 0), .034F, .008F); }
                for (int s = -1; s <= 1; s += 2) annelet(BRONZE, v(s * .16 + .035, -.46, .06), .045F, .010F, s + 6);
                gland(ROUGE, JADE_VIF, v(.10, -.46, .13), .10F, .30F, .030F);
            }
            default -> {
                bloc(ASTRE, 0, -.30F, .005F, .128F, .15F, .112F, .9F, 0);
                for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) dans(en(s * .085, -.46 + .10 * i, .15).rotateY(s * .45F).rotateZ(-s * .30F), () -> eclat(CRISTAL, 0, -.05, 0, .13, .055F, .022F));      // écailles qui flottent autour du bras
                for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) eclat(CRISTAL, s * .16, -.48 + .10 * i, s * (.25 + .03 * (i % 2)), -.34 + .12 * i, .030F, .020F);
                dans(en(0, 0, .085), () -> { eclat(CRISTAL, -.055, -.10, -.075, .12, .050F, .026F); eclat(CRISTAL, .055, -.10, .075, .12, .050F, .026F); picM(JOYAU, v(0, 0, .01), v(0, 0, 1), .05F, .050F, 6); });
                for (int i = 0; i < 4; i++) { float x = -.093F + .062F * i; picM(CRISTAL, v(x * 1.05, .12, .05), v(x * 2, .75, .8), .17F - .02F * Math.abs(i - 1), .028F, 5); picM(CRISTAL, v(x * 1.25, .37, .01), v(x * 2, 1, 0), .13F, .020F, 5); }
                tore(ASTRE, v(0, -.13, 0), v(.15, 1, .1), .19F, .010F); tore(ASTRE, v(0, -.40, 0), v(-.2, 1, .15), .24F, .008F);
                for (int i = 0; i < 6; i++) foudre(v(-.10 + .04 * i, -.42 + .06 * i, .13), v(.12 - .05 * i, .06 + .07 * i, .08), .07F, i * 11 + 3);
                debris(CRISTAL, .32F, -.45F, .45F, 10, .085F);
            }
        }
    }

    // ------------------------------------------------------------------ dague

    private void dague(int r) {
        switch (r) {
            case 0 -> {
                Vector3f[] g = trait(160, -.055, .02, -.060, .34, .035, .60), d = trait(160, .055, .02, .062, .30, .036, .602);
                ebrecher(d, g, .020F, .014F, .55F); ebrecher(d, g, .010F, .010F, .25F, .75F); for (int i = 0; i < 4; i++) ebrecher(g, d, .018F, .012F, .22F + .10F * i);    // dos en scie
                ajouree(FER, g, d, .020F, 0, .026F, 0, FER, .005F, new Trou(.12F, .017F, .017F, 0, ROND), new Trou(.20F, .017F, .017F, 0, ROND), new Trou(.28F, .017F, .017F, 0, ROND));
                filet(FER, .003F, .020F, v(.02, .36, 0), v(.0, .40, 0), v(.02, .44, 0));
                plaque(FER, trait(20, -.13, -.030, 0, -.022, .13, -.030), trait(20, -.13, .026, 0, .022, .13, .026), .036F, .010F, .010F, 0);
                for (int s = -1; s <= 1; s += 2) { corne(FER, .024F, 6, v(s * .11, 0, 0), v(s * .16, .02, 0), v(s * .17, .08, 0)); rivet(FER, s * .07F, 0, .036F, .011F); }
                fusee(SANGLE, CORDE, FER, -.24F, -.035F, .024F, 4);
                tore(FER, v(0, -.30, 0), v(0, 0, 1), .044F, .012F); maillons(FER, v(.0, -.34, .01), v(.06, -.50, .01), 0, .011F);
                soie(ROUGE, .015F, 1.4F, v(-.02, -.33, .01), v(-.07, -.38, 0), v(-.05, -.47, 0), v(-.11, -.57, 0));
            }
            case 1 -> {                                                                              // lame ondulée sortie d'un serpent
                Vector3f[] g = ligne(200, k -> v(-.062 * (1 - k * k) + .028 * Mth.sin(k * 14) * (1 - .5 * k), .06 + .64 * k, 0)), d = ligne(200, k -> v(.062 * (1 - k * k) + .028 * Mth.sin(k * 14) * (1 - .5 * k), .06 + .64 * k, 0));
                ajouree(JADE, g, d, .021F, .022F, .022F, 0, BRONZE, .005F, new Trou(.14F, .040F, .017F, 0, LOSANGE), new Trou(.27F, .040F, .015F, 0, LOSANGE), new Trou(.40F, .035F, .010F, 0, LOSANGE));
                lisere(BRONZE, .004F, .021F, g, d, .06F, .85F, .5F); lisere(BRONZE, .004F, .021F, g, d, .06F, .85F, -.5F);
                dans(en(0, .01, 0), () -> dragon(BRONZE, OS, .125F));
                corpsDragon(JADE_VIF, ligne(90, k -> v(.034 * Mth.cos(k * 17), -.30 + .24 * k, .034 * Mth.sin(k * 17))), .011F, .3F, false);
                poignee(BOIS, -.30F, -.05F, .025F);
                tore(JADE_VIF, v(0, -.355, 0), v(0, 0, 1), .040F, .017F); annelet(BRONZE, v(.04, -.36, 0), .036F, .007F, 2);
                gland(ROUGE, JADE_VIF, v(0, -.39, .01), .06F, .24F, .024F);
            }
            default -> {
                eclat(CRISTAL, -.02, .04, -.05, .30, .062F, .028F); eclat(CRISTAL, -.045, .30, .01, .54, .052F, .024F); eclat(CRISTAL, .015, .52, .12, .76, .036F, .018F);
                for (int i = 0; i < 6; i++) eclat(CRISTAL, -.09 + .005 * i * i, .14 + .09 * i, -.19 + .012 * i * i, .24 + .10 * i, .020F, .013F);
                for (int i = 0; i < 4; i++) eclat(CRISTAL, .05 + .02 * i, .16 + .12 * i, .12 + .03 * i, .24 + .13 * i, .017F, .011F);
                for (int i = 0; i < 5; i++) foudre(v(-.06 + .03 * i, .04 + .12 * i, .03), v(.04 - .01 * i, .20 + .13 * i, .03), .06F, i * 9 + 2);
                for (int i = 0; i < 9; i++) { float w = (-20 + 27.5F * i) * D; if (Mth.sin(w) > .6F) continue; picM(i % 3 == 0 ? ASTRE : CRISTAL, v(.02 * Mth.cos(w), 0, 0), v(Mth.cos(w), Mth.sin(w) * .7, .2 * (i % 3 - 1)), .13F + .08F * alea(i), .020F, 5); }
                for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, 0, s * .02), v(0, 0, s), .045F, .042F, 6);
                tore(ASTRE, v(0, 0, 0), v(0, 0, 1), .055F, .010F); tore(ASTRE, v(0, .34, 0), v(.3, 1, .3), .15F, .006F);
                poignee(ASTRE, -.25F, -.04F, .022F); torsade(CRISTAL, -.25F, -.04F, .025F, 2, 0, .006F); torsade(CRISTAL, -.25F, -.04F, .025F, 2, Mth.PI, .006F);
                for (int i = 0; i < 6; i++) picM(CRISTAL, v(0, -.25, 0), v(.75 * Mth.cos(i * 1.257F) * (i > 0 ? 1 : 0), -1, .75 * Mth.sin(i * 1.257F) * (i > 0 ? 1 : 0)), i == 0 ? .16F : .08F, i == 0 ? .024F : .015F, 5);
            }
        }
    }

    // ------------------------------------------------------------------ éventail

    /** Un pan de la feuille entre deux angles (0 : vers le haut), plissé. */
    void pan(int m, float a0, float a1, float r0, float r1, float ep, float z, int g, float dent) {
        for (int c = 0; c < 2; c++) {
            float am = (a0 + a1) / 2, b0 = c == 0 ? a0 : am, b1 = c == 0 ? am : a1;
            int cc = c;
            dans(en(0, 0, z + (c == 0 ? .006 : -.006)), () -> plaque(m, ligne(10, k -> v(Mth.lerp(k, r0, r1 - (cc == 0 ? dent : 0)) * Mth.sin(b0 * D), Mth.lerp(k, r0, r1 - (cc == 0 ? dent : 0)) * Mth.cos(b0 * D), 0)), ligne(10, k -> v(Mth.lerp(k, r0, r1 - (cc == 0 ? 0 : dent)) * Mth.sin(b1 * D), Mth.lerp(k, r0, r1 - (cc == 0 ? 0 : dent)) * Mth.cos(b1 * D), 0)), ep, 0, 0, 0));
        }
    }

    void brin(float angle, Runnable x) { dans(new Matrix4f().rotateZ(-angle * D), x); }

    private void eventail(int r) {
        switch (r) {
            case 0 -> {
                for (int i = 0; i < 9; i++) {
                    float a = -64 + 16 * i; int ii = i;
                    if (i < 8 && i != 5) pan(TOILE, a, a + 16, .26F, i == 2 ? .50F : .60F, .004F, 0, i, i == 2 ? .10F : .02F);              // un pan manque, un autre est déchiré
                    brin(a, () -> {
                        Vector3f[] g = trait(120, -.020, -.05, -.026, .56, 0, .74), d = trait(120, .020, -.05, .026, .56, 0, .74);
                        if (ii % 3 == 1) ebrecher(d, g, .014F, .012F, .7F, .85F);
                        ajouree(FER, g, d, .012F, .006F, .008F, 0, FER, .003F, new Trou(.18F, .030F, .009F, 0, FENTE), new Trou(.30F, .030F, .009F, 0, FENTE));
                        rivet(FER, 0, .54F, .012F, .009F);
                    });
                }
                soie(TOILE, .030F, 1.2F, v(.24, .50, .02), v(.30, .42, 0), v(.27, .32, 0), v(.33, .22, 0));
                rivet(FER, 0, 0, .016F, .026F); tore(FER, v(0, -.075, 0), v(.4, 0, 1), .036F, .008F); maillons(FER, v(0, -.11, 0), v(.05, -.28, 0), 0, .012F);
                soie(ROUGE, .016F, 1.4F, v(-.01, -.10, .01), v(-.07, -.16, 0), v(-.05, -.26, 0), v(-.12, -.38, 0));
            }
            case 1 -> {
                for (int i = 0; i < 11; i++) {
                    float a = -75 + 15 * i; int ii = i;
                    if (i < 10) pan(TOILE, a, a + 15, .32F, .66F, .004F, 0, i, .015F);
                    brin(a, () -> {                                                                   // brins de jade ajourés
                        Vector3f[] g = souple(120, -.014, -.06, -.032, .14, -.022, .30, -.034, .60, 0, .82), d = souple(120, .014, -.06, .032, .14, .022, .30, .034, .60, 0, .82);
                        ajouree(JADE, g, d, .013F, .006F, .006F, 0, BRONZE, .003F, new Trou(.16F, .030F, .014F, 0, LOSANGE), new Trou(.28F, .030F, .010F, 0, LOSANGE), new Trou(.74F, .028F, .009F, 0, LOSANGE));
                        if (ii % 2 == 0) nuage(BRONZE, 0, .56F, .022F, ii % 4 - 1, .014F, .004F); else rivet(BRONZE, 0, .56F, .013F, .012F);
                    });
                }
                for (float q : new float[] {.33F, .66F}) filet(BRONZE, .006F, .016F, ligne(60, k -> v(q * Mth.sin(Mth.lerp(k, -75, 75) * D), q * Mth.cos(Mth.lerp(k, -75, 75) * D), 0)));
                filet(BRONZE, .005F, .018F, souple(60, -.42, .24, -.30, .36, -.16, .40, -.06, .50, .06, .52, .18, .44, .30, .42, .44, .22));     // montagnes peintes
                rivet(BRONZE, 0, 0, .018F, .034F); tore(JADE_VIF, v(0, -.10, 0), v(0, 0, 1), .034F, .013F);
                for (int s = -1; s <= 1; s += 2) corne(BRONZE, .020F, 7, v(0, -.02, 0), v(s * .07, -.05, 0), v(s * .10, -.12, 0), v(s * .05, -.15, 0));
                gland(ROUGE, JADE_VIF, v(0, -.13, .01), .08F, .30F, .028F);
            }
            default -> {                                                                              // aucune toile : des lames de cristal libres, longueurs inégales
                for (int i = 0; i < 11; i++) {
                    float a = -80 + 16 * i; int ii = i;
                    brin(a, () -> { float l = .26F + .20F * alea(ii) + (ii % 2 == 0 ? .12F : 0); eclat(CRISTAL, 0, .20 + .03 * (ii % 3), .01, .28 + l, .054F, .022F); eclat(CRISTAL, .01, .34 + l, .02, .46 + l, .020F, .012F); if (ii % 2 == 1) eclat(CRISTAL, -.02, .10, 0, .19, .020F, .014F); });
                }
                for (int i = 0; i < 10; i++) { float a = (-80 + 16 * i) * D, b = a + 16 * D, q = .40F + .10F * (i % 2); foudre(v(q * Mth.sin(a), q * Mth.cos(a), .03), v((.9F - q) * Mth.sin(b), (.9F - q) * Mth.cos(b), .03), .05F, i * 7 + 2); }
                for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, .04, s * .02), v(0, 0, s), .055F, .060F, 6);
                tore(ASTRE, v(0, .04, 0), v(0, 0, 1), .080F, .013F); tore(ASTRE, v(0, .04, 0), v(.4, .5, 1), .13F, .007F);
                filet(ASTRE, .007F, .0F, ligne(40, k -> v(.24 * Mth.sin((-70 + 140 * k) * D), .24 * Mth.cos((-70 + 140 * k) * D), 0)));
                for (int i = 0; i < 6; i++) picM(CRISTAL, v(0, -.02, 0), v(.5 * (i - 2.5), -1, 0), i == 2 || i == 3 ? .26F : .14F, .022F, 5);
            }
        }
    }

    // ------------------------------------------------------------------ faux

    private void faux(int r) {
        float y = .80F;
        hampe(r, -1.0F, y, .032F);
        talon(r, -1.0F);
        if (r < 2) for (float yy : new float[] {-.35F, .15F}) dans(en(0, yy, 0).rotateZ(-1.25F), () -> { barre(monture, new Vector3f[] {v(0, 0, 0), v(0, .10, 0), v(.02, .16, 0)}, plein(3, .017F), 7); bouleM(monture, .02F, .17F, 0, .026F, 1); });
        switch (r) {
            case 0 -> {
                Vector3f[] h = souple(260, -.06, y + .06, .22, y + .15, .52, y + .06, .82, y - .26), b = souple(260, -.04, y - .06, .20, y + .01, .46, y - .05, .82, y - .262);
                ebrecher(b, h, .030F, .020F, .55F); ebrecher(b, h, .014F, .012F, .25F, .38F, .70F, .82F); ebrecher(h, b, .016F, .014F, .45F, .62F);
                Trou[] t = {new Trou(.18F, .020F, .020F, -.012F, ROND), new Trou(.30F, .020F, .020F, -.012F, ROND), new Trou(.42F, .020F, .020F, -.012F, ROND), new Trou(.54F, .018F, .018F, -.012F, ROND)};
                ajouree(FER, h, b, .026F, 0, .036F, 0, FER, .006F, t);
                for (int i = 0; i < 4; i += 1) if (i != 1) tore(FER, new Vector3f(axe(h, b, t[i].s(), -.012F)).add(0, .045F, 0), v(1, .1, .4), .045F, .009F);
                bloc(FER, 0, y, 0, .058F, .10F, .055F, 1, 0); for (float d : new float[] {-.06F, .06F}) rivet(FER, 0, y + d, .055F, .014F);
                picM(FER, v(-.05, y, 0), v(-1, .1, 0), .16F, .040F, 4); picM(FER, v(0, y + .09, 0), v(0, 1, 0), .12F, .030F, 4);
                for (int i = 0; i < 5; i++) tore(CORDE, v(0, y - .13 - .018 * i, 0), v(.15, 1, 0), .040F, .009F);
                fusee(SANGLE, CORDE, FER, -.70F, -.42F, .037F, 4); soie(TOILE, .030F, 1.3F, v(-.03, y - .16, .03), v(-.16, y - .24, 0), v(-.13, y - .42, 0), v(-.25, y - .60, 0));
            }
            case 1 -> {
                Vector3f[] h = souple(300, .02, y + .10, .28, y + .22, .60, y + .10, .94, y - .30), b = souple(300, .02, y - .05, .26, y + .04, .54, y - .06, .94, y - .302);
                for (int i = 0; i < 6; i++) ebrecher(h, b, -.034F, .026F, .22F + .11F * i);
                Trou[] t = {new Trou(.24F, .055F, .024F, 0, FLAMME), new Trou(.40F, .055F, .026F, 0, FLAMME), new Trou(.56F, .055F, .024F, 0, FLAMME), new Trou(.72F, .050F, .018F, 0, FLAMME)};
                ajouree(JADE, h, b, .030F, .012F, .040F, 0, BRONZE, .007F, t); lisere(BRONZE, .006F, .029F, h, b, .14F, .90F, .52F);
                for (int i = 0; i < 3; i++) { Vector3f p = sur(h, b, .29F + .155F * i, -.35F); nuage(JADE_VIF, p.x, p.y, .020F, 1, .030F, .005F); tore(BRONZE, new Vector3f(sur(h, b, .30F + .16F * i, -1)).add(0, .02F, 0), v(1, .1, .5), .045F, .009F); }
                dans(en(.02, y + .02, 0).rotateZ(-Mth.HALF_PI), () -> dragon(BRONZE, OS, .185F));
                crin(ROUGE, y - .16F, .080F, .28F, 30); fusee(JADE_VIF, BRONZE, BRONZE, -.72F, -.44F, .038F, 3);
                maillons(BRONZE, v(-.05, y - .10, .03), v(-.16, y - .42, .02), .03F, .017F); bouleM(JADE_VIF, -.16F, y - .46F, .02F, .030F, 1);
            }
            default -> {
                double[][] q = {{.06, .92, .08, .74, .30, 1.0, .29, .82}, {.35, .99, .33, .80, .56, .91, .50, .74}, {.62, .87, .55, .70, .79, .70, .69, .56}, {.83, .64, .73, .50, .98, .28, .975, .27}};
                for (double[] a : q) { Vector3f[] g = trait(40, a[0], a[1], a[4], a[5]), d = trait(40, a[2], a[3], a[6], a[7]); plaque(CRISTAL, g, d, .034F, .020F, .042F, 0); filet(CRISTAL, .005F, .034F, sur(g, d, .1F, -.2F), sur(g, d, .45F, .3F), sur(g, d, .9F, -.1F)); }
                for (int i = 0; i < 7; i++) { float w = (108 - 13 * i) * D; eclat(CRISTAL, .30 + .56 * Mth.cos(w) * .95, .44 + .60 * Mth.sin(w), .30 + .82 * Mth.cos(w), .44 + .84 * Mth.sin(w), .028F, .018F); }
                for (int i = 0; i < 6; i++) foudre(v(.05 + .15 * i, .88 + .03 * i - .022 * i * i, .04), v(.24 + .14 * i, .86 + .02 * i - .025 * i * i, .04), .08F, i * 9 + 4);
                for (int i = 0; i < 5; i++) eclat(CRISTAL, -.06, y - .08 + .05 * i, -.24 - .04 * (i % 2), y - .14 + .13 * i, .032F, .022F);
                for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, y, s * .03), v(0, 0, s), .06F, .062F, 6); tore(ASTRE, v(0, y, 0), v(0, 0, 1), .080F, .014F); tore(ASTRE, v(0, y, 0), v(.4, .4, 1), .14F, .008F);
                debris(CRISTAL, .17F, -.85F, .45F, 11, .12F);
                for (int i = 0; i < 4; i++) foudre(v(.05, -.85 + .36 * i, .03), v(-.05, -.45 + .36 * i, .03), .10F, i * 7 + 31);
            }
        }
    }
}
