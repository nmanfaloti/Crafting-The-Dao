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
 * Jambes articulées au genou, aux textures des jambes d'origine : cuisse et tibia en montrent chacun leur moitié.
 * Dépliées, elles sont identiques à celles de Minecraft. Servent pour la peau, le pantalon et l'armure.
 */
public final class JambesPliees extends Model {

    static final Set<Direction> COTES = EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
    /** Dans un modèle, y descend : la face du haut est sous le pied. */
    private static final Set<Direction> SEMELLE = EnumSet.of(Direction.UP);
    /** Le tibia est un rien plus fin : au genou, ses faces ne se confondent pas avec celles de la cuisse. */
    static final float RETRAIT = .03F;

    private final ModelPart droite;
    private final ModelPart gauche;
    /** Partie du corps couverte par la même pièce d'armure, ou {@code null}. */
    private ModelPart bassin;

    private JambesPliees(ModelPart droite, ModelPart gauche) {
        super(RenderType::entityTranslucent);
        this.droite = droite;
        this.gauche = gauche;
    }

    public static JambesPliees peau() {
        return creer(0, 16, 16, 48, false, 0, 64);
    }

    public static JambesPliees pantalon() {
        return creer(0, 32, 0, 48, false, .25F, 64);
    }

    /** @param epaisseur 0,4 pour des jambières, 0,9 pour des bottes, comme dans le modèle d'armure de Minecraft */
    public static JambesPliees armure(float epaisseur) {
        return creer(0, 16, 0, 16, true, epaisseur, 32);
    }

    private static JambesPliees creer(int uDroite, int vDroite, int uGauche, int vGauche, boolean miroir, float epaisseur, int hauteurTexture) {
        return new JambesPliees(jambe(uDroite, vDroite, false, epaisseur, hauteurTexture), jambe(uGauche, vGauche, miroir, epaisseur, hauteurTexture));
    }

    private static ModelPart jambe(int u, int v, boolean miroir, float epaisseur, int hauteurTexture) {
        // Le tibia remonte de deux pixels dans la cuisse, pour que le genou plié reste plein.
        ModelPart tibia = new ModelPart(List.of(
            bloc(u, v + 4, -2, -2, 4, 8, miroir, epaisseur - RETRAIT, hauteurTexture, COTES),
            bloc(u, v, -2, -2, 4, 8, miroir, epaisseur - RETRAIT, hauteurTexture, SEMELLE)), Map.of());
        tibia.setPos(0, 6, 0);
        return new ModelPart(List.of(bloc(u, v, -2, 0, 4, 6, miroir, epaisseur, hauteurTexture, COTES)), Map.of("tibia", tibia));
    }

    /** Pavé de quatre pixels de profondeur, réduit à certaines de ses faces. */
    static ModelPart.Cube bloc(int u, int v, float x, float y, float largeur, float hauteur, boolean miroir, float epaisseur,
                               int hauteurTexture, Set<Direction> faces) {
        return new ModelPart.Cube(u, v, x, y, -2, largeur, hauteur, 4, epaisseur, epaisseur, epaisseur, miroir, 64, hauteurTexture, faces);
    }

    /** Reprend la place des jambes du modèle, dont l'orientation est celle des cuisses, et plie les genoux. */
    JambesPliees placer(HumanoidModel<?> modele, float assise) {
        droite.copyFrom(modele.rightLeg);
        gauche.copyFrom(modele.leftLeg);
        droite.getChild("tibia").zRot = -assise * PoseMeditation.GENOU_DROIT;
        gauche.getChild("tibia").zRot = assise * PoseMeditation.GENOU_GAUCHE;
        return this;
    }

    /** Jambes d'un modèle d'armure en cours de rendu ; les jambières couvrent aussi le bassin. */
    public JambesPliees habiller(HumanoidModel<?> armure, float assise) {
        bassin = armure.body.visible ? armure.body : null;
        return placer(armure, assise);
    }

    /** Reprend la place des membres du modèle, et plie chacun à sa façon. */
    public JambesPliees plier(HumanoidModel<?> modele, Quaternionf pliDroit, Quaternionf pliGauche) {
        droite.copyFrom(modele.rightLeg);
        gauche.copyFrom(modele.leftLeg);
        tourner(droite.getChild("tibia"), pliDroit);
        tourner(gauche.getChild("tibia"), pliGauche);
        return this;
    }

    private static void tourner(ModelPart partie, Quaternionf rotation) {
        Vector3f angles = rotation.getEulerAnglesZYX(new Vector3f());
        partie.setRotation(angles.x, angles.y, angles.z);
    }

    /** Pour une pièce d'armure, avec ce qu'elle couvre du corps. */
    public JambesPliees couvrir(HumanoidModel<?> armure) {
        bassin = armure.body.visible ? armure.body : null;
        return this;
    }

    public void montrer(boolean montrerDroite, boolean montrerGauche) {
        droite.visible = montrerDroite;
        gauche.visible = montrerGauche;
    }

    @Override
    public void renderToBuffer(PoseStack pile, VertexConsumer tampon, int lumiere, int superposition, int couleur) {
        if (bassin != null) {
            bassin.render(pile, tampon, lumiere, superposition, couleur);
        }
        droite.render(pile, tampon, lumiere, superposition, couleur);
        gauche.render(pile, tampon, lumiere, superposition, couleur);
    }
}
