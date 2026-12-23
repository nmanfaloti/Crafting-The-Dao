package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Corps du joueur pendant une transition : position de ses membres dans la scène, et silhouettes à son image.
 * Suit la pose, la rotation, l'élévation et le déplacement affichés.
 */
final class Corps {

    enum Membre { TETE, TORSE, BRAS_DROIT, BRAS_GAUCHE, JAMBE_DROITE, JAMBE_GAUCHE }

    final PlayerModel<AbstractClientPlayer> modele;
    private final ResourceLocation peau;
    /** Du modèle (pixels / 16, y vers le bas) vers le monde, relativement aux pieds. */
    private final Matrix4f base = new Matrix4f();
    private final Matrix4f os = new Matrix4f();

    Corps(PlayerModel<AbstractClientPlayer> modele, ResourceLocation peau) {
        this.modele = modele;
        // Un modèle neuf a les proportions d'un bébé.
        modele.young = false;
        this.peau = peau;
    }

    static Corps de(AbstractClientPlayer joueur) {
        PlayerSkin skin = joueur.getSkin();
        boolean fin = skin.model() == PlayerSkin.Model.SLIM;
        ModelPart racine = Minecraft.getInstance().getEntityModels().bakeLayer(fin ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER);
        return new Corps(new PlayerModel<>(racine, fin), skin.texture());
    }

    /** Remet le modèle au repos ; la pose de la transition s'ajoute ensuite. */
    void repos() {
        for (ModelPart p : new ModelPart[] {modele.head, modele.hat, modele.body, modele.jacket, modele.rightArm, modele.rightSleeve,
            modele.leftArm, modele.leftSleeve, modele.rightLeg, modele.rightPants, modele.leftLeg, modele.leftPants}) {
            p.resetPose();
        }
    }

    /** Recopie la pose du corps sur les vêtements. */
    static void habiller(PlayerModel<?> m) {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    /** Place le corps dans le monde, décalé par rapport aux pieds réels du joueur. */
    void placer(float lacet, Vec3 decalage) {
        base.identity().translate((float) decalage.x, (float) decalage.y, (float) decalage.z).rotateY((180 - lacet) * Mth.DEG_TO_RAD)
            .scale(-.9375F, -.9375F, .9375F).translate(0, -1.501F, 0);
    }

    private ModelPart piece(Membre membre) {
        return switch (membre) {
            case TETE -> modele.head;
            case TORSE -> modele.body;
            case BRAS_DROIT -> modele.rightArm;
            case BRAS_GAUCHE -> modele.leftArm;
            case JAMBE_DROITE -> modele.rightLeg;
            case JAMBE_GAUCHE -> modele.leftLeg;
        };
    }

    /**
     * Point d'un membre dans le repère de la scène, en pixels du modèle depuis l'articulation : y vers le bas du membre,
     * z négatif vers l'avant, x vers la gauche du joueur.
     * Repères : yeux (±2, -4, -4.1) sur TETE ; dantian (0, 10, -3) sur TORSE ; paume (∓1, 10, 0) sur les BRAS ;
     * pied (0, 12, 0) sur les JAMBES.
     */
    Vector3f point(Dessin d, Membre membre, float x, float y, float z, Vector3f sortie) {
        ModelPart p = piece(membre);
        os.set(base).translate(p.x / 16, p.y / 16, p.z / 16).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale);
        os.transformPosition(sortie.set(x / 16, y / 16, z / 16));
        return d.scene(sortie);
    }

    /**
     * Silhouette du joueur, plus lumineuse sur les contours. À appeler hors de tout tracé, avec le mélange voulu déjà choisi.
     *
     * @param decalage position de ses pieds dans la scène
     * @param echelle  1 pour la taille du joueur
     * @param avecPeau vrai pour montrer la peau du joueur, faux pour une couleur unie
     */
    void silhouette(Dessin d, Vector3f decalage, float echelle, boolean avecPeau, int couleur) {
        if (couleur >>> 24 == 0) {
            return;
        }
        if (avecPeau) {
            d.debut(peau);
        } else {
            d.debutCouleur();
        }
        Matrix4f m = new Matrix4f().scaling(echelle).mul(base);
        PoseStack pile = new PoseStack();
        pile.mulPose(m);
        // Sans la peau, les vêtements ne feraient qu'un double contour.
        for (ModelPart p : new ModelPart[] {modele.hat, modele.jacket, modele.rightSleeve, modele.leftSleeve, modele.rightPants, modele.leftPants}) {
            p.visible = avecPeau;
        }
        // Une seule face par volume : sinon l'intérieur du modèle se voit par transparence.
        RenderSystem.enableCull();
        modele.renderToBuffer(pile, new Sortie(d, decalage, avecPeau), 0, OverlayTexture.NO_OVERLAY, couleur);
        d.fin();
        RenderSystem.disableCull();
    }

    /** Reçoit les sommets du modèle et les trace dans la scène. */
    private static final class Sortie implements VertexConsumer {

        private final Dessin d;
        private final Vector3f decalage;
        private final boolean texture;
        private final Vector3f p = new Vector3f();
        private final Vector3f n = new Vector3f();
        private final Vector3f vue = new Vector3f();

        Sortie(Dessin d, Vector3f decalage, boolean texture) {
            this.d = d;
            this.decalage = decalage;
            this.texture = texture;
        }

        @Override
        public void addVertex(float x, float y, float z, int c, float u, float v, int overlay, int lumiere, float nx, float ny, float nz) {
            d.scene(p.set(x, y, z)).add(decalage);
            d.scene(n.set(nx, ny, nz));
            vue.set(d.camera).sub(p).normalize();
            float contour = 1 - .6F * Math.abs(n.dot(vue));
            int teinte = (int) ((c >>> 24) * contour) << 24 | c & 0xFFFFFF;
            if (texture) {
                d.point(p.x, p.y, p.z, u, v, teinte);
            } else {
                d.point(p, teinte);
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int v, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
