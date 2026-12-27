package net.ctd.ctdmod.client.cultivation.livre;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Les petits films du livre, tournés dans le jeu. Toutes les images d'un film sont dans une seule, faite par
 * {@code tools/ui/book_clips.py}. En JPEG, trois fois plus léger : le jeu ne sait pas le lire, on le décode ici, hors du
 * fil d'affichage.
 */
enum Film {
    MEDITER(40, 120),
    LIEUX(40, 120),
    TRIBULATION(40, 218),
    BODY_REFINING(40, 150),
    QI_GATHERING(40, 154),
    FOUNDATION_ESTABLISHMENT(22, 44),
    GOLDEN_CORE(40, 100),
    ROYAUMES(40, 250),
    NASCENT_SOUL(23, 46),
    SOUL_FORMATION(40, 292),
    MAHAYANA(40, 302),
    GRAND_ASCENSION(22, 44),
    TRIBULATION_TRANSCENDENCE(25, 50),
    DAO_REFINEMENT(37, 74),
    DAO_INTEGRATION(40, 246),
    DAO_FUSION(40, 294),
    HEAVENLY_DAO(40, 482);

    static final float FORME = 180f / 320;
    private static final int COLONNES = 5;
    private static final int MS_PAR_TICK = 50;
    /** Part du temps d'une image où elle se fond dans la suivante. */
    private static final float FONDU = 0.5f;

    private final int images;
    private final int ticks;
    private final ResourceLocation place;
    private CompletableFuture<NativeImage> lecture;
    private boolean prete;

    /** @param ticks sa durée */
    Film(int images, int ticks) {
        this.images = images;
        this.ticks = ticks;
        place = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/gui/cultivation/film/" + name().toLowerCase(Locale.ROOT) + ".jpg");
    }

    static Optional<Film> de(CultivationTier royaume) {
        for (Film film : values()) {
            if (film.name().equals(royaume.name())) {
                return Optional.of(film);
            }
        }
        return Optional.empty();
    }

    /** Rien tant qu'il n'est pas lu : il commence alors à se lire. */
    void dessiner(GuiGraphics graphics, int x, int y, int largeur, int hauteur) {
        if (!prete()) {
            return;
        }
        float instant = Util.getMillis() % ((long) ticks * MS_PAR_TICK) * images / (float) (ticks * MS_PAR_TICK);
        int image = Math.min((int) instant, images - 1);
        image(graphics, image, x, y, largeur, hauteur, 1);
        float suite = (instant - image - 1 + FONDU) / FONDU;
        if (suite > 0 && image + 1 < images) {
            RenderSystem.enableBlend();
            image(graphics, image + 1, x, y, largeur, hauteur, suite);
            RenderSystem.disableBlend();
        }
    }

    private void image(GuiGraphics graphics, int numero, int x, int y, int largeur, int hauteur, float alpha) {
        int rangees = (images + COLONNES - 1) / COLONNES;
        graphics.setColor(1, 1, 1, alpha);
        graphics.blit(place, x, y, numero % COLONNES * largeur, numero / COLONNES * hauteur, largeur, hauteur, largeur * COLONNES, hauteur * rangees);
        graphics.setColor(1, 1, 1, 1);
    }

    private boolean prete() {
        if (lecture == null) {
            lecture = CompletableFuture.supplyAsync(this::lire, Util.ioPool());
        }
        if (!prete && lecture.isDone() && !lecture.isCompletedExceptionally()) {
            DynamicTexture texture = new DynamicTexture(lecture.join());
            texture.setFilter(true, false);
            Minecraft.getInstance().getTextureManager().register(place, texture);
            prete = true;
        }
        return prete;
    }

    private NativeImage lire() {
        try (InputStream fichier = Minecraft.getInstance().getResourceManager().open(place)) {
            BufferedImage lue = ImageIO.read(fichier);
            int largeur = lue.getWidth();
            int[] ligne = new int[largeur];
            NativeImage image = new NativeImage(largeur, lue.getHeight(), false);
            for (int y = 0; y < lue.getHeight(); y++) {
                lue.getRGB(0, y, largeur, 1, ligne, 0, largeur);
                for (int x = 0; x < largeur; x++) {
                    int couleur = ligne[x];
                    image.setPixelRGBA(x, y, 0xFF000000 | (couleur & 0xFF) << 16 | couleur & 0xFF00 | couleur >> 16 & 0xFF);
                }
            }
            return image;
        } catch (IOException erreur) {
            LogUtils.getLogger().warn("Film du livre illisible : {}", place, erreur);
            throw new IllegalStateException(erreur);
        }
    }

    /** Rend la mémoire de tous, quand le livre se ferme. */
    static void fermer() {
        for (Film film : values()) {
            if (film.prete) {
                Minecraft.getInstance().getTextureManager().release(film.place);
            } else if (film.lecture != null) {
                film.lecture.thenAccept(NativeImage::close);
            }
            film.lecture = null;
            film.prete = false;
        }
    }
}
