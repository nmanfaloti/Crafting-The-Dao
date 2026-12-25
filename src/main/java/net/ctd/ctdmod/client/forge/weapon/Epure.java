package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Armes des trois hauts rangs, sauf l'épée : une silhouette forte, un ou deux détails. */
final class Epure extends Panoplie {
    private static final float D = Mth.DEG_TO_RAD;
    private static final int DIVIN = 3, IMMORTEL = 4;

    Epure(int arme, int rang) {
        super(rang);
        switch (arme) {
            case 1 -> lance();
            case 2 -> sabre();
            case 3 -> hache();
            case 4 -> dans(new Matrix4f().rotateY(-Mth.HALF_PI), this::arc);
            case 5 -> gant();
            case 6 -> dague();
            case 7 -> eventail();
            default -> faux();
        }
        repere = null;
    }

    // ------------------------------------------------------------------ motifs communs

    /** Lame noire fendue d'un éclair de feu, d'un bout à l'autre ; w : demi-largeur de la fente. */
    private void fendue(Vector3f[] a, Vector3f[] b, float ep, float w) {
        int n = a.length - 1;
        Vector3f[] g = new Vector3f[n + 1], d = new Vector3f[n + 1], feu = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float k = (float) i / n, z = Math.abs((k * 4.5F) % 1 * 2 - 1), u = .40F + .22F * z, l = a[i].distance(b[i]);
            float ici = Math.min(w * Mth.clamp((1 - k) * 6, 0, 1), l * .22F) / Math.max(l, 1e-4F);
            g[i] = new Vector3f(a[i]).lerp(b[i], u - ici);
            d[i] = new Vector3f(a[i]).lerp(b[i], u + ici);
            feu[i] = new Vector3f(a[i]).lerp(b[i], u);
        }
        plaque(NUIT_FER, a, g, ep, ep, .006F, 0);
        plaque(NUIT_FER, d, b, ep, .006F, ep, 0);
        int m = n / 6;
        barre(JOYAU, ligne(m, k -> feu[Math.round(k * .92F * n)]), larges(m, k -> w * (1.05F - .5F * k)), 6);
    }

    private void manche(float bas, float haut, float r, int tours) {
        fusee(rang == IMMORTEL ? TOILE : SANGLE, monture == NUIT_FER ? DORE : monture, monture == NUIT_FER ? DORE : monture, bas, haut, r, tours);
    }

    /** Hampe nue : trois bagues, une prise tressée, un bout. */
    private void hampe(float bas, float haut, float e, float p0, float p1) {
        barre(monture, ligne(8, k -> v(0, Mth.lerp(k, bas, haut), 0)), plein(9, e), 10);
        for (float k : new float[] {.04F, .62F, .96F}) anneau(rang == 5 ? DORE : monture, Mth.lerp(k, bas, haut), e * 1.5F, .022F);
        manche(p0, p1, e * 1.18F, 6);
        picM(monture, v(0, bas, 0), v(0, -1, 0), .20F, e * 1.1F, 6);
        bouleM(JOYAU, 0, bas, 0, e * 1.25F, 1);
    }

    /** Un seul ruban de soie. */
    private void ruban1(double x, float y, float t) {
        soie(TOILE, .030F, 1.2F, v(x, y, 0), v(x + .10 * t, y - .14 * t, 0), v(x + .05 * t, y - .36 * t, 0), v(x + .17 * t, y - .60 * t, 0));
    }

    private void oeilGarde(float y, float t) {
        plaque(NUIT_FER, souple(40, -.24 * t, y + .09 * t, -.15 * t, y - .05 * t, 0, y - .15 * t, .15 * t, y - .05 * t, .24 * t, y + .09 * t), souple(40, -.24 * t, y + .11 * t, -.14 * t, y + .12 * t, 0, y + .22 * t, .14 * t, y + .12 * t, .24 * t, y + .11 * t), .066F * t, .022F * t, .022F * t, 0);
        oeil(DORE, 0, y + .02F * t, .058F * t, .066F * t);
    }

    private void cornes(float y, float t) {
        for (int s = -1; s <= 1; s += 2) corne(NUIT_FER, .062F * t, 9, v(s * .14 * t, y + .03 * t, 0), v(s * .36 * t, y - .02 * t, 0), v(s * .52 * t, y + .16 * t, 0), v(s * .46 * t, y + .46 * t, 0));
    }

    /** Croissant centré en (x, y), ouvert vers l'angle a, en degrés. */
    private void croissant(int m, float x, float y, float r, float large, float a, float demi, float ep) {
        Vector3f[] ou = ligne(90, k -> { float w = (a + 180 + Mth.lerp(k, -demi, demi)) * D; return v(x + r * Mth.cos(w), y + r * Mth.sin(w), 0); });
        Vector3f[] in = ligne(90, k -> { float w = (a + 180 + Mth.lerp(k, -demi, demi)) * D, q = r - large * Mth.sin(Mth.PI * k); return v(x + q * Mth.cos(w), y + q * Mth.sin(w), 0); });
        plaque(m, in, ou, ep, .006F, ep * .9F, 0);
    }

    private void soleilPerce(float x, float y, float t) {
        soleil(SOLEIL, x, y, 0, t, 12);
        rivet(JOYAU, x, y, .010F, t * .58F);
    }

    // ------------------------------------------------------------------ les armes

    private void lance() {
        float h = .52F;
        hampe(-1.15F, h, .031F, -.40F, -.02F);
        switch (rang) {
            case DIVIN -> {
                Vector3f[] g = souple(280, -.075, h, -.165, h + .18, -.155, h + .38, -.090, h + .62, 0, h + .92), d = souple(280, .075, h, .165, h + .18, .155, h + .38, .090, h + .62, 0, h + .92);
                ajouree(DORE, g, d, .034F, .046F, .046F, 0, DORE, .010F, new Trou(.27F, .085F, .085F, 0, ROND));
                soleilPerce(0, h + .27F, .042F);
                for (int s = -1; s <= 1; s += 2) {
                    Vector3f[] dedans = souple(40, s * .05, h + .04, s * .20, h + .02, s * .33, h + .16, s * .34, h + .50), dehors = souple(40, s * .05, h - .08, s * .26, h - .11, s * .45, h + .08, s * .34, h + .50);
                    plaque(DORE, s > 0 ? dehors : dedans, s > 0 ? dedans : dehors, .034F, .018F, .018F, 0);
                }
                bouleM(DORE, 0, h - .03F, 0, .070F, .8F);
                gland(ROUGE, DORE, v(.0, h - .10, .03), .10F, .34F, .034F);
            }
            case IMMORTEL -> {
                Vector3f[][] e = {trait(260, -.058, h + .06, -.046, h + .90, 0, h + 1.10), trait(260, .058, h + .06, .046, h + .90, 0, h + 1.10)};
                plaque(ACIER, e[0], e[1], .026F, .030F, .030F, 0);
                for (int i = 0; i < 5; i++) rivet(JOYAU, 0, h + .24F + .15F * i, .024F, .016F);
                croissant(OS, 0, h + .24F, .30F, .10F, 90, 118, .034F);
                bouleM(JOYAU, 0, h + .02F, 0, .044F, 1);
                ruban1(.02, h - .04F, 1);
            }
            default -> {
                fendue(trait(280, -.10, h + .06, -.19, h + .26, -.14, h + .58, -.17, h + .72, -.004, h + 1.02), trait(280, .10, h + .06, .17, h + .22, .15, h + .52, .18, h + .66, .004, h + 1.16), .040F, .013F);
                cornes(h, .72F);
                oeilGarde(h, .78F);
            }
        }
    }

    private void sabre() {
        float f = 1.36F + .14F * (rang - 3);
        longueur = f;
        largeur = .2F;
        switch (rang) {
            case DIVIN -> {
                double l = .185;
                Vector3f[] dos = souple(360, -l * .50, .05, -l * .62, f * .30, -l * .98, f * .56, -l * .96, f * .72, -l * .40, f * .87, l * .66, f), til = souple(360, l * .50, .05, l * .64, f * .30, l * 1.12, f * .55, l * 1.34, f * .76, l * .68, f + .002);
                Trou t = new Trou(.80F, .110F, .110F, .015F, ROND);
                ajouree(DORE, dos, til, .034F, .014F, .056F, 0, DORE, .012F, t);
                Vector3f c = axe(dos, til, t.s(), t.x());
                soleilPerce(c.x, c.y, .055F);
                for (int i = 0; i < 3; i++) annelet(DORE, new Vector3f(sur(dos, til, .22F + .12F * i, -.80F)).add(-.02F, 0, 0), .062F, .013F, i + 20);
                soleil(DORE, 0, 0, 0, .16F, 16);
                bouleM(DORE, 0, 0, 0, .10F, .6F);
                manche(-.46F, -.09F, .036F, 6);
                bouleM(DORE, 0, -.50F, 0, .050F, .9F);
                gland(ROUGE, DORE, v(.0, -.54, .0), .06F, .30F, .032F);
            }
            case IMMORTEL -> {
                Vector3f[] a = souple(320, -.045, .08, -.075, .46, -.020, .92, .13, 1.28, .40, f + .10), b = souple(320, .055, .08, .060, .46, .155, .90, .285, 1.20, .40, f + .102);
                ajouree(ACIER, a, b, .028F, .012F, .044F, 0, OS, .005F, new Trou(.34F, .075F, .014F, 0, FENTE), new Trou(.60F, .075F, .015F, 0, FENTE), new Trou(.86F, .075F, .015F, 0, FENTE));
                croissant(OS, 0, .16F, .25F, .085F, 90, 105, .032F);
                bouleM(JOYAU, 0, .05F, 0, .040F, 1);
                manche(-.50F, -.12F, .030F, 7);
                bouleM(JOYAU, 0, -.53F, 0, .036F, 1);
                ruban1(0, -.55F, .85F);
            }
            default -> {
                double l = .22;
                Vector3f[] dos = souple(420, -l * .45, .08, -l * .60, f * .26, -l * .98, f * .50, -l * 1.02, f * .68, -l * .52, f * .84, l * .56, f), til = souple(420, l * .48, .08, l * .62, f * .26, l * 1.05, f * .50, l * 1.34, f * .72, l * .60, f + .002);
                for (int i = 0; i < 4; i++) ebrecher(dos, til, -.085F, .034F, .24F + .15F * i);
                fendue(dos, til, .046F, .015F);
                cornes(-.02F, .62F);
                oeilGarde(-.02F, .85F);
                manche(-.58F, -.16F, .038F, 6);
                tore(NUIT_FER, v(0, -.66, 0), v(0, 0, 1), .070F, .020F);
            }
        }
    }

    private void hache() {
        float y = .56F;
        hampe(-.78F, rang == IMMORTEL ? y + .06F : .86F, .034F, -.64F, -.18F);
        switch (rang) {
            case DIVIN -> {
                for (int s = -1; s <= 1; s += 2) {
                    Vector3f[][] f = fer(s, y, .12F, .56F, .44F, .44F);
                    ajouree(DORE, f[0], f[1], .040F, 0, .060F, 0, DORE, .011F, new Trou(.45F, .082F, .082F, .01F, ROND));
                    Vector3f c = axe(f[0], f[1], .45F, .01F);
                    soleilPerce(c.x, c.y, .040F);
                }
                bloc(DORE, 0, y, 0, .072F, .17F, .062F, .95F, 0);
                joyau(0, y, .064F, .048F);
                picM(DORE, v(0, .84, 0), v(0, 1, 0), .30F, .046F, 4);
                gland(ROUGE, DORE, v(.0, .30, .03), .10F, .30F, .032F);
            }
            case IMMORTEL -> {
                for (int s = -1; s <= 1; s += 2) croissant(ACIER, s * .13F, y + .06F, s > 0 ? .50F : .36F, s > 0 ? .19F : .13F, s > 0 ? 180 : 0, 100, .034F);
                bloc(OS, 0, y + .06F, 0, .050F, .10F, .050F, .95F, 0);
                for (int s = -1; s <= 1; s += 2) barre(OS, new Vector3f[] {v(0, y + .06, 0), v(s * .36, y + .06, 0)}, plein(2, .026F), 8);
                bouleM(JOYAU, 0, y + .06F, 0, .082F, 1);
                ruban1(.02, .40F, 1);
            }
            default -> {
                Vector3f[][] f = fer(1, y, .16F, .74F, .62F, .50F);
                for (int i = 0; i < 4; i++) ebrecher(f[1], f[0], -.070F, .035F, .16F + .22F * i);
                fendue(f[0], f[1], .054F, .017F);
                corne(NUIT_FER, .085F, 10, v(-.04, y, 0), v(-.24, y + .04, 0), v(-.42, y - .06, 0), v(-.50, y - .30, 0));
                oeilGarde(y - .02F, .82F);
                picM(NUIT_FER, v(0, .84, 0), v(0, 1, 0), .24F, .044F, 5);
            }
        }
    }

    private void arc() {
        float h = HAUT_ARC[rang];
        for (int s = -1; s <= 1; s += 2) dans(new Matrix4f().scale(1, s, 1), () -> branche(h));
        float xc = CORDE_ARC[rang], yc = h * .97F;
        haut.set(0, yc, xc);
        bas.set(0, -yc, xc);
        manche(-.12F, .12F, .038F, 3);
        switch (rang) {
            case DIVIN -> { soleil(DORE, .07F, 0, -.03F, .16F, 16); bouleM(JOYAU, .07F, 0, .03F, .046F, 1); }
            case IMMORTEL -> bouleM(JOYAU, .06F, 0, 0, .050F, 1);
            default -> dans(en(.09, 0, 0).rotateZ(-Mth.HALF_PI), () -> oeilGarde(0, .70F));
        }
    }

    private void branche(float h) {
        switch (rang) {
            case DIVIN -> {
                Vector3f[] a = souple(200, -.02, .10, .030, h * .30, .020, h * .60, -.09, h * .82, -.25, h), b = souple(200, .09, .10, .16, h * .28, .14, h * .62, .00, h * .90, -.25, h * 1.002);
                plaque(DORE, a, b, .036F, .016F, .034F, 0);
                for (int i = 0; i < 3; i++) {                                                         // trois grandes plumes, comme une aile
                    Vector3f o = sur(a, b, .26F + .20F * i, .6F);
                    float l = .40F - .06F * i;
                    plaque(DORE, souple(24, o.x, o.y - .05, o.x + l * .55, o.y + l * .06, o.x + l, o.y + l * .80), souple(24, o.x, o.y + .07, o.x + l * .42, o.y + .10 + l * .18, o.x + l, o.y + l * .805), .022F, .016F, .016F, 0);
                }
            }
            case IMMORTEL -> {
                Vector3f[] a = souple(200, -.02, .08, .10, h * .30, .06, h * .66, -.23, h), b = souple(200, .035, .06, .175, h * .30, .135, h * .68, -.23, h * 1.002);
                plaque(ACIER, a, b, .026F, .014F, .026F, 0);
                for (int i = 0; i < 3; i++) { Vector3f p = sur(a, b, .28F + .20F * i, 0); rivet(JOYAU, p.x, p.y, .022F, .017F); }
                croissant(OS, -.23F, h + .06F, .085F, .032F, 60, 125, .020F);
            }
            default -> {
                Vector3f[] a = souple(240, -.02, .10, .06, h * .30, .02, h * .62, -.24, h), b = souple(240, .10, .10, .22, h * .30, .16, h * .66, -.24, h * 1.002);
                fendue(a, b, .044F, .013F);
                for (int i = 0; i < 2; i++) { Vector3f p = sur(a, b, .34F + .28F * i, .8F); corne(NUIT_FER, .040F, 8, p, new Vector3f(p).add(.13F, .02F, 0), new Vector3f(p).add(.20F, .18F, 0)); }
            }
        }
    }

    private void gant() {
        int m = rang == DIVIN ? DORE : rang == IMMORTEL ? ACIER : NUIT_FER;
        main(m, monture, rang != IMMORTEL, .004F);
        bloc(m, 0, -.32F, .008F, .150F, .15F, .125F, .86F, 0);
        switch (rang) {
            case DIVIN -> {
                bloc(DORE, 0, -.16F, .010F, .150F, .018F, .124F, 1, 0);
                for (int s = -1; s <= 1; s += 2) {                                                     // une aileron de chaque côté
                    Vector3f[] dehors = souple(40, s * .12, -.46, s * .30, -.34, s * .37, -.12, s * .33, .16), dedans = souple(40, s * .12, -.24, s * .20, -.22, s * .27, -.08, s * .33, .16);
                    plaque(DORE, s > 0 ? dehors : dedans, s > 0 ? dedans : dehors, .034F, .020F, .020F, 0);
                }
                dans(en(0, .015, .080), () -> { soleil(DORE, 0, 0, 0, .085F, 14); bouleM(JOYAU, 0, 0, 0, .046F, 1); });
            }
            case IMMORTEL -> {
                dans(en(0, .015, .070), () -> { croissant(OS, 0, 0, .085F, .046F, 45, 140, .016F); bouleM(JOYAU, .012F, .012F, .004F, .026F, 1); });
                for (int i = 0; i < 16; i++) { float w = Mth.TWO_PI * i / 16; bouleM(i % 8 == 4 ? JOYAU : OS, .152F * Mth.cos(w), -.125F, .120F * Mth.sin(w), i % 8 == 4 ? .030F : .021F, 1); }     // chapelet
                ruban1(.10, -.42F, .8F);
            }
            default -> {
                dans(en(0, 0, .152), () -> barre(JOYAU, new Vector3f[] {v(0, -.47, 0), v(.035, -.40, 0), v(-.035, -.32, -.004), v(.03, -.24, -.010), v(0, -.17, -.020)}, plein(5, .013F), 6));
                dans(en(0, 0, .050), () -> oeilGarde(0, .52F));
                for (int s = -1; s <= 1; s += 2) corne(NUIT_FER, .060F, 9, v(s * .12, -.38, .02), v(s * .28, -.40, .03), v(s * .39, -.24, .02), v(s * .36, .02, 0));
            }
        }
    }

    private void dague() {
        switch (rang) {
            case DIVIN -> {
                Vector3f[] g = souple(220, -.075, .06, -.062, .20, -.105, .38, -.055, .60, 0, .84), d = souple(220, .075, .06, .062, .20, .105, .38, .055, .60, 0, .84);
                ajouree(DORE, g, d, .026F, .032F, .032F, 0, DORE, .007F, new Trou(.30F, .052F, .052F, 0, ROND));
                soleilPerce(0, .36F, .026F);
                croissant(DORE, 0, .16F, .22F, .085F, 90, 98, .034F);
                bouleM(DORE, 0, -.01F, 0, .050F, .8F);
                manche(-.27F, -.05F, .026F, 4);
                bouleM(DORE, 0, -.30F, 0, .034F, .9F);
                gland(ROUGE, DORE, v(0, -.33, 0), .05F, .22F, .024F);
            }
            case IMMORTEL -> {
                plaque(ACIER, trait(160, -.030, .06, -.024, .66, 0, .92), trait(160, .030, .06, .024, .66, 0, .92), .020F, .020F, .020F, 0);
                croissant(OS, 0, .20F, .19F, .070F, 90, 128, .026F);
                bouleM(JOYAU, 0, .03F, 0, .032F, 1);
                manche(-.27F, -.03F, .023F, 5);
                tore(OS, v(0, -.32, 0), v(0, 0, 1), .046F, .011F);
                ruban1(0, -.36F, .55F);
            }
            default -> {
                fendue(ligne(220, k -> v(-.085 * (1 - k * k) + .040 * Mth.sin(k * 11) * (1 - .6 * k), .06 + .86 * k, 0)), ligne(220, k -> v(.085 * (1 - k * k) + .040 * Mth.sin(k * 11) * (1 - .6 * k) + .002, .06 + .86 * k, 0)), .030F, .009F);
                cornes(0, .44F);
                oeilGarde(0, .52F);
                manche(-.31F, -.07F, .028F, 5);
                picM(NUIT_FER, v(0, -.31, 0), v(0, -1, 0), .12F, .032F, 5);
            }
        }
    }

    private void eventail() {
        switch (rang) {
            case DIVIN -> {
                for (int i = 0; i < 9; i++) {
                    float a = -76 + 19 * i, l = .92F * (1 - .10F * Math.abs(a) / 76);
                    dans(en(0, 0, .012 * (i % 2)), () -> brin(a, () -> {
                        plaque(DORE, souple(30, -.018, .10, -.050, l * .55, -.105, l * .80, 0, l), souple(30, .018, .10, .050, l * .55, .105, l * .80, 0, l), .016F, .016F, .016F, 0);
                        rivet(JOYAU, 0, l * .80F, .016F, .024F);
                    }));
                }
                soleil(DORE, 0, .04F, .04F, .15F, 16);
                bouleM(JOYAU, 0, .04F, .05F, .056F, 1);
                gland(ROUGE, DORE, v(0, -.08, .03), .05F, .32F, .032F);
            }
            case IMMORTEL -> {                                                                       // éventail rond : une pleine lune de soie, un croissant dessus
                for (int i = 0; i < 18; i++) {
                    float a = -153 + 17 * i;
                    pan(TOILE, a, a + 17, .06F, .56F, .004F, 0, i, .006F);
                    if (i % 3 == 0) brin(a, () -> filet(OS, .006F, .010F, v(0, .08, 0), v(0, .57, 0)));
                }
                filet(OS, .014F, 0, ligne(90, k -> v(.565 * Mth.sin(Mth.lerp(k, -156, 156) * D), .565 * Mth.cos(Mth.lerp(k, -156, 156) * D), 0)));
                for (int s = -1; s <= 1; s += 2) dans(en(0, 0, s * .022), () -> croissant(OS, .02F, .06F, .34F, .15F, 45, 130, .010F));
                barre(OS, new Vector3f[] {v(0, .06, 0), v(0, -.24, 0)}, plein(2, .018F), 8);
                manche(-.48F, -.20F, .024F, 5);
                bouleM(JOYAU, 0, -.51F, 0, .032F, 1);
                gland(TOILE, OS, v(0, -.54, 0), .05F, .28F, .026F);
            }
            default -> {
                for (int i = 0; i < 9; i++) {
                    float a = -104 + 26 * i;
                    dans(en(0, 0, .014 * (i % 2)), () -> brin(a, () -> fendue(trait(120, -.022, .16, -.075, .56, -.035, .66, -.002, .92), trait(120, .022, .16, .060, .56, .040, .68, .002, .92), .022F, .009F)));
                }
                dans(en(0, 0, .03), () -> oeilGarde(0, .85F));
                tore(NUIT_FER, v(0, 0, 0), v(0, 0, 1), .20F, .022F);
                barre(NUIT_FER, new Vector3f[] {v(0, -.12, 0), v(0, -.30, 0)}, plein(2, .024F), 8);
                manche(-.62F, -.24F, .026F, 5);
                picM(NUIT_FER, v(0, -.62, 0), v(0, -1, 0), .14F, .034F, 5);
            }
        }
    }

    private void faux() {
        float y = .80F;
        hampe(-1.0F, y, .032F, -.72F, -.44F);
        switch (rang) {
            case DIVIN -> {
                Vector3f[] h = souple(340, -.02, y + .14, .34, y + .30, .74, y + .14, 1.10, y - .42), b = souple(340, .02, y - .10, .30, y + .02, .62, y - .08, 1.10, y - .422);
                ajouree(DORE, h, b, .036F, .014F, .056F, 0, DORE, .010F, new Trou(.46F, .080F, .080F, 0, ROND));
                Vector3f c = axe(h, b, .46F, 0);
                soleilPerce(c.x, c.y, .040F);
                plaque(DORE, souple(40, -.02, y - .08, -.22, y - .06, -.38, y + .06, -.42, y + .34), souple(40, -.02, y + .14, -.16, y + .12, -.28, y + .16, -.42, y + .342), .034F, .020F, .020F, 0);
                bloc(DORE, 0, y + .02F, 0, .068F, .13F, .056F, .95F, 0);
                joyau(0, y + .02F, .058F, .044F);
                gland(ROUGE, DORE, v(-.03, y - .14, .03), -.08F, .32F, .032F);
            }
            case IMMORTEL -> {                                                                       // un grand croissant de lune
                croissant(ACIER, .40F, y - .06F, .56F, .20F, -72, 112, .036F);
                bloc(OS, 0, y, 0, .052F, .10F, .050F, .95F, 0);
                bouleM(JOYAU, 0, y, 0, .070F, 1);
                ruban1(-.02, y - .10F, 1);
            }
            default -> {
                Vector3f[] h = souple(380, -.04, y + .18, .38, y + .40, .86, y + .20, 1.24, y - .56), b = souple(380, .04, y - .12, .34, y + .06, .70, y - .06, 1.24, y - .562);
                for (int i = 0; i < 4; i++) ebrecher(h, b, -.090F, .030F, .18F + .18F * i);
                fendue(h, b, .046F, .015F);
                dans(en(.03, y + .05, 0).rotateY(Mth.HALF_PI), () -> crane(.25F));     // la lame lui sort de la gueule
            }
        }
    }
}
