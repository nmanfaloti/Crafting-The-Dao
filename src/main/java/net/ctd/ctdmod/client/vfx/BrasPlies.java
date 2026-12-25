package net.ctd.ctdmod.client.vfx;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;

/**
 * Bras articulés au coude, sur le principe de {@link JambesPliees} : haut du bras et avant-bras montrent chacun leur
 * moitié de la texture d'origine. Dépliés, ils sont identiques à ceux de Minecraft. Servent pour la peau, les manches
 * et le plastron.
 */
public final class BrasPlies extends Model {

    /** Dans un modèle, y descend : la face du haut est sous la main, celle du bas sur l'épaule. */
    private static final Set<Direction> EPAULE = EnumSet.of(Direction.DOWN);
    private static final Set<Direction> MAIN = EnumSet.of(Direction.UP);
    /** Distance de l'articulation de l'épaule à celle du coude. */
    private static final float COUDE = 4;

    private final ModelPart droit;
    private final ModelPart gauche;
    /** Torse couvert par la même pièce d'armure, ou {@code null}. */
    private ModelPart torse;

    private BrasPlies(ModelPart droit, ModelPart gauche) {
        super(RenderType::entityTranslucent);
        this.droit = droit;
        this.gauche = gauche;
    }

    /** @param fin bras de trois pixels de large, au lieu de quatre */
    public static BrasPlies peau(boolean fin) {
        return creer(40, 16, 32, 48, false, fin ? 3 : 4, 0, 64);
    }

    public static BrasPlies manches(boolean fin) {
        return creer(40, 32, 48, 48, false, fin ? 3 : 4, .25F, 64);
    }

    /**
     * Mêmes proportions que le plastron de Minecraft, dont les manches s'arrêtent au coude : le peu qui descend plus bas
     * ferait une plaque isolée sur l'avant-bras.
     */
    public static BrasPlies armure() {
        return creer(40, 16, 40, 16, true, 4, 1, 32);
    }

    private static BrasPlies creer(int uDroit, int vDroit, int uGauche, int vGauche, boolean miroir, int largeur, float epaisseur, int hauteurTexture) {
        return new BrasPlies(bras(uDroit, vDroit, 1 - largeur, largeur, false, epaisseur, hauteurTexture),
            bras(uGauche, vGauche, -1, largeur, miroir, epaisseur, hauteurTexture));
    }

    private static ModelPart bras(int u, int v, float x, int largeur, boolean miroir, float epaisseur, int hauteurTexture) {
        float axe = x + largeur / 2F;
        float retrait = epaisseur - JambesPliees.RETRAIT;
        // L'avant-bras remonte de deux pixels dans le bras, pour que le coude plié reste plein.
        ModelPart avantBras = new ModelPart(hauteurTexture == 32 ? List.of() : List.of(
            JambesPliees.bloc(u, v + 4, x - axe, -2, largeur, 8, miroir, retrait, hauteurTexture, JambesPliees.COTES),
            // Pointe du coude, visible une fois plié : même texture que l'avant du bras à cette hauteur.
            JambesPliees.bloc(u, v + 8, x - axe, -2, largeur, 8, miroir, retrait, hauteurTexture, EPAULE),
            JambesPliees.bloc(u, v, x - axe, -2, largeur, 8, miroir, retrait, hauteurTexture, MAIN)), Map.of());
        avantBras.setPos(axe, COUDE, 0);
        return new ModelPart(List.of(
            JambesPliees.bloc(u, v, x, -2, largeur, 6, miroir, epaisseur, hauteurTexture, JambesPliees.COTES),
            JambesPliees.bloc(u, v, x, -2, largeur, 6, miroir, epaisseur, hauteurTexture, EPAULE)), Map.of("avant_bras", avantBras));
    }

    /** Reprend la place des bras du modèle, dont l'orientation est celle du haut du bras, et plie les coudes. */
    BrasPlies placer(HumanoidModel<?> modele, float assise) {
        droit.copyFrom(modele.rightArm);
        gauche.copyFrom(modele.leftArm);
        droit.getChild("avant_bras").setRotation(assise * PoseMeditation.COUDE_PLI, -assise * PoseMeditation.COUDE_DEDANS, 0);
        gauche.getChild("avant_bras").setRotation(assise * PoseMeditation.COUDE_PLI, assise * PoseMeditation.COUDE_DEDANS, 0);
        return this;
    }

    /** Bras d'un plastron en cours de rendu, avec son torse. */
    public BrasPlies habiller(HumanoidModel<?> armure, float assise) {
        torse = armure.body.visible ? armure.body : null;
        return placer(armure, assise);
    }

    /** Reprend la place des membres du modèle, et plie chacun à sa façon. */
    public BrasPlies plier(HumanoidModel<?> modele, Quaternionf pliDroit, Quaternionf pliGauche) {
        droit.copyFrom(modele.rightArm);
        gauche.copyFrom(modele.leftArm);
        tourner(droit.getChild("avant_bras"), pliDroit);
        tourner(gauche.getChild("avant_bras"), pliGauche);
        return this;
    }

    private static void tourner(ModelPart partie, Quaternionf rotation) {
        Vector3f angles = rotation.getEulerAnglesZYX(new Vector3f());
        partie.setRotation(angles.x, angles.y, angles.z);
    }

    /** Pour un plastron, avec son torse. */
    public BrasPlies couvrir(HumanoidModel<?> armure) {
        torse = armure.body.visible ? armure.body : null;
        return this;
    }

    public void montrer(boolean montrerDroit, boolean montrerGauche) {
        droit.visible = montrerDroit;
        gauche.visible = montrerGauche;
    }

    @Override
    public void renderToBuffer(PoseStack pile, VertexConsumer tampon, int lumiere, int superposition, int couleur) {
        if (torse != null) {
            torse.render(pile, tampon, lumiere, superposition, couleur);
        }
        droit.render(pile, tampon, lumiere, superposition, couleur);
        gauche.render(pile, tampon, lumiere, superposition, couleur);
    }
}
