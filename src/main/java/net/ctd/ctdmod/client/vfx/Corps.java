package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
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

    private static final int COLONNES_PAUPIERE = 6;

    final PlayerModel<AbstractClientPlayer> modele;
    private final ResourceLocation peau;
    /** Membres articulés d'un joueur assis, ou {@code null} : le modèle cache alors les siens. */
    JambesPliees jambes;
    BrasPlies bras;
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
     * Paupières de la couleur de la peau, éclairées comme elle, bordées de cils. À tracer avant ce qui se pose sur les yeux :
     * elles écrivent la profondeur et cachent donc ce qui est derrière elles (z entre -4 et -4.6).
     *
     * @param fermeture 0 : yeux ouverts, 1 : fermés
     */
    void paupieres(Dessin d, AbstractClientPlayer joueur, float fermeture) {
        if (fermeture <= .01F) {
            return;
        }
        MultiBufferSource.BufferSource source = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderType rendu = RenderType.entityCutoutNoCull(peau);
        VertexConsumer tampon = source.getBuffer(rendu);
        int lumiere = Minecraft.getInstance().getEntityRenderDispatcher().getPackedLightCoords(joueur, 1);
        placerTete();
        Vector3f avant = os.transformDirection(new Vector3f(0, 0, -1)).normalize();
        volets(os, Yeux.de(peau), fermeture, true, (p, u, v, teinte) -> {
            d.versCamera(p);
            tampon.addVertex(p.x, p.y, p.z, teinte, u, v, OverlayTexture.NO_OVERLAY, lumiere, avant.x, avant.y, avant.z);
        });
        // Minecraft ne rétablit pas l'écriture de profondeur, coupée pendant une transition.
        RenderSystem.depthMask(true);
        source.endBatch(rendu);
        RenderSystem.enableBlend();
        Dessin.additif();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
    }

    /** Les mêmes paupières, sur la tête d'un joueur en cours de rendu. */
    static void paupieres(ModelPart tete, Yeux yeux, PoseStack.Pose pose, VertexConsumer tampon, int lumiere, int superposition, float fermeture) {
        if (fermeture <= .01F) {
            return;
        }
        Matrix4f os = new Matrix4f();
        placerTete(os, tete);
        Vector3f avant = os.transformDirection(new Vector3f(0, 0, -1)).normalize();
        volets(os, yeux, fermeture, true, (p, u, v, teinte) -> tampon.addVertex(pose, p).setColor(teinte).setUv(u, v)
            .setOverlay(superposition).setLight(lumiere).setNormal(pose, avant.x, avant.y, avant.z));
    }

    /** Ajoute aux paupières la lumière donnée au reste du corps par {@link #silhouette} avec la peau, en mélange additif. */
    void eclairerPaupieres(Dessin d, float fermeture, int couleur) {
        if (fermeture <= .01F) {
            return;
        }
        // une silhouette vue de face n'a que 40 % de son opacité
        int teinte = Math.round(.4F * (couleur >>> 24)) << 24 | couleur & 0xFFFFFF;
        placerTete();
        Yeux yeux = Yeux.de(peau);
        d.debut(peau);
        volets(os, yeux, fermeture, false, (p, u, v, c) -> {
            d.scene(p);
            d.point(p.x, p.y, p.z, u, v, teinte);
        });
        d.fin();
    }

    private interface Sommet {
        /** @param p position dans le monde, relative aux pieds du joueur */
        void tracer(Vector3f p, float u, float v, int teinte);
    }

    private void placerTete() {
        placerTete(os.set(base), modele.head);
    }

    private static void placerTete(Matrix4f os, ModelPart tete) {
        os.translate(tete.x / 16, tete.y / 16, tete.z / 16).rotateZYX(tete.zRot, tete.yRot, tete.xRot);
    }

    private static void volets(Matrix4f os, Yeux yeux, float fermeture, boolean cils, Sommet sortie) {
        // Les paupières sortent du visage au début de la fermeture.
        float z = Mth.lerp(Math.min(1, 5 * fermeture), -4.01F, cils ? -4.62F : -4.625F);
        float haut = yeux.ligne() - 8;
        float bas = haut + yeux.hauteur();
        Volet volet = new Volet(os, sortie, 3 - yeux.colonne(), (8.5F + yeux.ligne() + yeux.hauteur()) / 64);
        for (int cote = -1; cote <= 1; cote += 2) {
            // Vu de haut ou de bas, l'œil se verrait derrière la paupière.
            volet.rebord(cote, haut - .05F, z);
            volet.rebord(cote, bas + .07F, z);
            for (int bord = -1; bord <= 1; bord += 2) {
                volet.tranche(cote, bord, haut - .05F, Mth.lerp(fermeture, haut, jointure(bas, 1)), z);
                volet.tranche(cote, bord, Mth.lerp(fermeture, bas, jointure(bas, 1)), bas + .07F, z);
            }
            for (int i = 0; i < COLONNES_PAUPIERE; i++) {
                float a = 2F * i / COLONNES_PAUPIERE - 1;
                float b = 2F * (i + 1) / COLONNES_PAUPIERE - 1;
                float basA = Mth.lerp(fermeture, haut, jointure(bas, a));
                float basB = Mth.lerp(fermeture, haut, jointure(bas, b));
                float hautA = Mth.lerp(fermeture, bas, jointure(bas, a));
                float hautB = Mth.lerp(fermeture, bas, jointure(bas, b));
                volet.bande(cote, a, b, haut - .05F, haut - .05F, basA, basB, z, 0xFFF0F0F0);
                volet.bande(cote, a, b, hautA, hautB, bas + .07F, bas + .07F, z, 0xFFFFFFFF);
                if (cils) {
                    volet.bande(cote, a, b, basA - .07F, basB - .07F, basA + .05F, basB + .05F, z - .02F, 0xFF3A302C);
                }
            }
        }
    }

    /** Hauteur où les paupières se rejoignent : une courbe qui descend au milieu de l'œil. */
    private static float jointure(float bas, float x) {
        return bas - .2F - .2F * x * x;
    }

    /**
     * Trace les morceaux d'une paupière, à la teinte de la joue juste sous l'œil.
     *
     * @param centre distance du milieu de l'œil à celui du visage
     * @param joue   ordonnée de cette teinte dans la texture
     */
    private record Volet(Matrix4f os, Sommet sortie, int centre, float joue) {

        private static final int COTE = 0xFFF0F0F0;

        private void point(float x, float y, float z, int teinte) {
            Vector3f p = os.transformPosition(new Vector3f(x / 16, y / 16, z / 16));
            sortie.tracer(p, (12 + Mth.clamp(x, -centre - .99F, centre + .99F)) / 64, joue, teinte);
        }

        /** Côté, de la surface de la paupière jusqu'au visage : de biais, il cache l'œil resté derrière. */
        void tranche(int cote, int bord, float haut, float bas, float z) {
            float x = centre * cote + 1.08F * bord;
            point(x, haut, z, COTE);
            point(x, bas, z, COTE);
            point(x, bas, -4, COTE);
            point(x, haut, -4, COTE);
        }

        /** Dessus ou dessous. */
        void rebord(int cote, float y, float z) {
            float x = centre * cote;
            point(x - 1.08F, y, z, COTE);
            point(x + 1.08F, y, z, COTE);
            point(x + 1.08F, y, -4, COTE);
            point(x - 1.08F, y, -4, COTE);
        }

        /** Bande entre les abscisses {@code a} et {@code b} (-1 à 1 sur la largeur de l'œil). */
        void bande(int cote, float a, float b, float hautA, float hautB, float basA, float basB, float z, int teinte) {
            float x = centre * cote;
            point(x + 1.08F * a, hautA, z, teinte);
            point(x + 1.08F * b, hautB, z, teinte);
            point(x + 1.08F * b, basB, z, teinte);
            point(x + 1.08F * a, basA, z, teinte);
        }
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
        modele.hat.visible = avecPeau;
        modele.jacket.visible = avecPeau;
        // Ceux du modèle ne se plient pas : assis, ils flotteraient à côté des membres.
        modele.rightSleeve.visible = avecPeau && bras == null;
        modele.leftSleeve.visible = avecPeau && bras == null;
        modele.rightPants.visible = avecPeau && jambes == null;
        modele.leftPants.visible = avecPeau && jambes == null;
        // Une seule face par volume : sinon l'intérieur du modèle se voit par transparence.
        RenderSystem.enableCull();
        Sortie sortie = new Sortie(d, decalage, avecPeau);
        modele.renderToBuffer(pile, sortie, 0, OverlayTexture.NO_OVERLAY, couleur);
        if (jambes != null) {
            jambes.renderToBuffer(pile, sortie, 0, OverlayTexture.NO_OVERLAY, couleur);
        }
        if (bras != null) {
            bras.renderToBuffer(pile, sortie, 0, OverlayTexture.NO_OVERLAY, couleur);
        }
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
