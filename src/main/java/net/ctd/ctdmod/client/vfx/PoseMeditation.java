package net.ctd.ctdmod.client.vfx;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Posture de méditation : assis en tailleur, mains jointes devant le dantian, tête un peu baissée, respiration lente.
 * Toutes les valeurs partent de la pose habituelle du joueur et y reviennent en fondu.
 */
final class PoseMeditation {

    /** Cuisses à l'horizontale, ouvertes vers l'extérieur. */
    static final float CUISSE = -Mth.HALF_PI;
    private static final float OUVERTURE = 50 * Mth.DEG_TO_RAD;
    /** Pli de chaque genou : un pied passe devant l'autre. */
    static final float GENOU_DROIT = 115 * Mth.DEG_TO_RAD;
    static final float GENOU_GAUCHE = 132 * Mth.DEG_TO_RAD;

    /** Haut des bras le long du corps, à peine en avant et écarté. */
    private static final float BRAS_AVANT = -12 * Mth.DEG_TO_RAD;
    private static final float BRAS_ECART = 4 * Mth.DEG_TO_RAD;
    /** Avant-bras à l'horizontale, tournés vers l'intérieur : les mains se rejoignent. */
    static final float COUDE_PLI = -75 * Mth.DEG_TO_RAD;
    static final float COUDE_DEDANS = 55 * Mth.DEG_TO_RAD;
    private static final float TETE = 12 * Mth.DEG_TO_RAD;

    /** Une respiration, en secondes. */
    private static final float RESPIRATION = 5;

    /** Pixels du modèle en blocs. */
    private static final float PIXEL = .9375F / 16;

    private PoseMeditation() {
    }

    /** Respiration, de -1 (poumons vides) à 1 (pleins). */
    static float souffle(float secondes) {
        return Mth.sin(Mth.TWO_PI * secondes / RESPIRATION);
    }

    static void poser(PlayerModel<?> m, float assise, float secondes) {
        float souffle = assise * souffle(secondes);

        tourner(m.head, assise, TETE, 0, 0);
        m.head.y -= .25F * souffle;
        tourner(m.body, assise, 0, 0, 0);
        m.body.zScale = 1 + .04F * souffle;

        tourner(m.rightArm, assise, BRAS_AVANT, 0, BRAS_ECART);
        tourner(m.leftArm, assise, BRAS_AVANT, 0, -BRAS_ECART);
        m.rightArm.y -= .3F * souffle;
        m.leftArm.y -= .3F * souffle;

        tourner(m.rightLeg, assise, CUISSE, OUVERTURE, 0);
        tourner(m.leftLeg, assise, CUISSE, -OUVERTURE, 0);
        Corps.habiller(m);
        // Tracés par CoucheMeditation, avec des coudes et des genoux.
        m.rightArm.visible = false;
        m.leftArm.visible = false;
        m.rightSleeve.visible = false;
        m.leftSleeve.visible = false;
        m.rightLeg.visible = false;
        m.leftLeg.visible = false;
        m.rightPants.visible = false;
        m.leftPants.visible = false;
    }

    private static void tourner(ModelPart p, float assise, float x, float y, float z) {
        p.xRot = Mth.lerp(assise, p.xRot, x);
        p.yRot = Mth.lerp(assise, p.yRot, y);
        p.zRot = Mth.lerp(assise, p.zRot, z);
    }

    /** Hauteur perdue par le bassin, en blocs : les pieds ou les genoux restent posés au sol. */
    static float descente(float assise) {
        float cuisse = Mth.cos(assise * CUISSE);
        float tibia = Math.max(0, Mth.cos(assise * GENOU_DROIT));
        float appui = 6 * cuisse * (1 + tibia) + 2 * Mth.sin(-assise * CUISSE);
        return Math.max(0, 12 - appui) * PIXEL;
    }

    /** Les yeux se ferment une fois le joueur presque assis. */
    static float paupieres(float assise) {
        return Courbe.borne(2.5F * assise - 1.5F);
    }
}
