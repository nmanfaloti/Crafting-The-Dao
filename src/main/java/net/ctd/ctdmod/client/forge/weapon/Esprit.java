package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Formes géantes des pouvoirs, tracées en lumière (voir forge_spirit). Hautes d'environ un bloc. */
final class Esprit extends Panoplie {
    static final int POING = 0, MONTAGNE = 1, MAIN = 2, COUNT = 3;

    Esprit(int forme) {
        super(5);
        switch (forme) {
            case POING -> poing();
            case MONTAGNE -> montagne();
            default -> paume();
        }
    }

    /** Poing fermé qui avance vers +z, le pouce vers +x. */
    private void poing() {
        bloc(FER, 0, 0, -.30F, .30F, .27F, .24F, .96F, 0);
        for (int i = 0; i < 4; i++) {
            float x = -.235F + .157F * i, h = .02F - .015F * Math.abs(i - 1);
            bloc(FER, x, .13F + h, .06F, .073F, .10F, .16F, .92F, 0);
            bloc(FER, x, -.07F + h, .14F, .070F, .11F, .09F, .95F, 0);
            bouleM(FER, x, .16F + h, .20F, .080F, .9F);
        }
        bloc(FER, .15F, -.17F, .16F, .17F, .065F, .085F, .9F, 0);
        bloc(FER, 0, 0, -.72F, .24F, .22F, .22F, .95F, 0);
    }

    /** Main ouverte, doigts vers +y, la paume vers -z. */
    private void paume() {
        bloc(FER, 0, 0, 0, .27F, .27F, .085F, 1.05F, 0);
        for (int i = 0; i < 4; i++) {
            float x = -.215F + .143F * i, l = new float[] {.27F, .33F, .31F, .23F}[i];
            float penche = -.10F + .067F * i;
            dans(en(x, .27, 0).rotateZ(-penche), () -> { bloc(FER, 0, l * .5F, 0, .062F, l * .5F, .062F, .92F, 0); bloc(FER, 0, l * 1.4F, -.01F, .056F, l * .42F, .055F, .85F, 0); });
        }
        dans(en(.27, -.10, 0).rotateZ(-.85F), () -> { bloc(FER, 0, .13F, 0, .070F, .15F, .070F, .92F, 0); bloc(FER, 0, .38F, 0, .060F, .12F, .060F, .85F, 0); });
        bloc(FER, 0, -.42F, 0, .19F, .17F, .095F, 1.1F, 0);
    }

    /** Montagne renversée : le sommet vers -y. */
    private void montagne() {
        Vector3f bas = v(0, -1, 0);
        picM(FER, v(0, .5, 0), bas, 1.0F, .42F, 9);
        for (int i = 0; i < 9; i++) { float w = i * .698F, r = .30F + .08F * alea(i); picM(FER, v(r * Mth.cos(w), .5, r * Mth.sin(w)), v(-.12 * Mth.cos(w), -1, -.12 * Mth.sin(w)), .45F + .35F * alea(i + 4), .17F, 7); }
        for (int i = 0; i < 12; i++) { float w = i * .5236F, r = .52F; picM(FER, v(r * Mth.cos(w), .48, r * Mth.sin(w)), v(.25 * Mth.cos(w), .8 * alea(i) - .5, .25 * Mth.sin(w)), .22F + .15F * alea(i + 30), .12F, 6); }
    }
}
