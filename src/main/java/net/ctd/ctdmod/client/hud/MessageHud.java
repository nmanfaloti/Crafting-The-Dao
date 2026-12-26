package net.ctd.ctdmod.client.hud;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/**
 * Les messages courts du mod, au-dessus de la barre d'objets, dans l'habillage du mod. Il suffit de les envoyer comme
 * d'habitude, avec {@code player.displayClientMessage(message, true)} et une clé de traduction du mod ; ceux de
 * Minecraft et des autres mods ne changent pas.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class MessageHud {

    private static final String CLES = "." + CTDMod.MODID + ".";
    private static final int APPARITION_MS = 300;
    private static final int DISPARITION_MS = 700;
    /** Temps de lecture : une base, et un peu plus par lettre. */
    private static final int LECTURE_MS = 2200;
    private static final int LECTURE_PAR_LETTRE_MS = 35;

    /** Bas du texte au-dessus du bas de l'écran, à la place des messages de Minecraft. */
    private static final int BAS = 67;
    private static final int LARGEUR_MAX = 300;
    private static final int MARGE_ECRAN = 20;
    private static final int INTERLIGNE = 11;
    private static final int VOILE_X = 40;
    private static final int VOILE_Y = 10;

    private static Component message;
    private static String cle;
    private static long debutMs;
    private static long finMs;

    private MessageHud() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMessage(ClientChatReceivedEvent.System event) {
        if (!event.isOverlay()) {
            return;
        }
        // Le dernier arrivé remplace l'autre, qu'il soit du mod ou non.
        if (!(event.getMessage().getContents() instanceof TranslatableContents texte) || !texte.getKey().contains(CLES)) {
            message = null;
            return;
        }
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setOverlayMessage(Component.empty(), false);
        mc.getNarrator().say(event.getMessage());

        long maintenant = Util.getMillis();
        // Un message répété, ou dont seul un nombre change, reste en place sans réapparaître.
        if (message == null || maintenant >= finMs - DISPARITION_MS || !texte.getKey().equals(cle)) {
            debutMs = maintenant;
        }
        message = event.getMessage();
        cle = texte.getKey();
        finMs = maintenant + LECTURE_MS + LECTURE_PAR_LETTRE_MS * message.getString().length() + DISPARITION_MS;
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        long maintenant = Util.getMillis();
        if (message == null || maintenant >= finMs) {
            message = null;
            return;
        }
        float entree = (float) Mth.smoothstep(Mth.clamp((maintenant - debutMs) / (float) APPARITION_MS, 0, 1));
        float sortie = (float) Mth.smoothstep(Mth.clamp((finMs - maintenant) / (float) DISPARITION_MS, 0, 1));
        float alpha = entree * sortie;

        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lignes = font.split(UiSkin.texte(message), Math.min(LARGEUR_MAX, screenWidth - 2 * MARGE_ECRAN));
        int largeur = lignes.stream().mapToInt(font::width).max().orElse(0);
        int hauteur = lignes.size() * INTERLIGNE;

        graphics.pose().pushPose();
        // Il monte à sa place.
        graphics.pose().translate(screenWidth / 2F, screenHeight - BAS - CombatHud.raise() - hauteur + 4 * (1 - entree), 0);
        UiSkin.voile(graphics, -largeur / 2 - VOILE_X, -VOILE_Y, largeur + 2 * VOILE_X, hauteur + 2 * VOILE_Y, alpha);
        float trait = Math.min(largeur, 90) / 2F * entree;
        if (trait > 1) {
            int or = UiSkin.fade(UiTheme.PROGRESS, .7F * alpha);
            UiSkin.fil(graphics, -trait, hauteur + 1, trait, hauteur + 1, 1.5F, or);
        }
        // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
        if (alpha > .05F) {
            for (int i = 0; i < lignes.size(); i++) {
                graphics.drawString(font, lignes.get(i), -font.width(lignes.get(i)) / 2, i * INTERLIGNE,
                    UiSkin.fade(UiTheme.TEXT, alpha), false);
            }
        }
        graphics.pose().popPose();
    }
}
