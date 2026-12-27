package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.client.cultivation.PouvoirRoyaume;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class QiHudOverlay
{
  // Dimensions d’affichage de la barre.
  private static final int BAR_WIDTH = 182;
  private static final int BAR_HEIGHT = 2;

  /** Grand panneau de la méditation et de la Tribulation : il remplace alors la petite barre. */
  private final CultivationPanel panel = new CultivationPanel();

  // Derniers états connus pour détecter un changement de Qi côté client.
  private float lastQi = -1.0F;
  private float lastMaxQi = -1.0F;
  private int lastLevel = -1;
  private long lastChangeTimeMs = 0L;

  // Indique si le premier frame a déjà été traité (pour ne pas afficher la barre au chargement).
  private boolean hasSeenFirstFrame = false;

  // Informations d'affichage temporaire pour la notification de montée de niveau.
  private String levelUpTierName = null;
  private long levelUpDisplayUntilMs = 0L;

  // Valeur de Qi affichée (interpolée) pour animer le remplissage de la barre.
  private float displayedQi = -1.0F;

  // État des animations palier / tier.
  private long palierAnimStartMs = 0L;
  private long tierAnimStartMs = 0L;
  private int tierAnimTierColor = 0xFFFFFFFF;

  /**
   * Rendu de la barre de Qi en se basant sur les données de cultivation du joueur local.
   *
   * @param guiGraphics contexte de rendu GUI
   * @param screenWidth largeur de l'écran
   * @param screenHeight hauteur de l'écran
   * @param player joueur client dont on affiche le Qi
   */
  public void render(GuiGraphics guiGraphics, int screenWidth, int screenHeight, LocalPlayer player)
  {
    CultivationData data = player.getData(CTDAttachments.CULTIVATION);

    float currentQi = data.qi();
    float maxQi = data.maxQi();
    int level = data.level();

    if (maxQi <= 0.0F) {
      return;
    }

    long now = System.currentTimeMillis();

    if (!hasSeenFirstFrame) {
      lastQi = currentQi;
      lastMaxQi = maxQi;
      lastLevel = level;
      hasSeenFirstFrame = true;
    } else {
      boolean changed = currentQi != lastQi || maxQi != lastMaxQi || level != lastLevel;
      if (changed) {
        boolean leveledUp = level > lastLevel;

        if (leveledUp) {
          levelUpTierName = CultivationTier.getDisplayNameForSublevel(level);
          levelUpDisplayUntilMs = now + CultivationSettings.LEVEL_UP_DISPLAY_DURATION_MS;

          // Nouveau tier (ex. level 5→6) : animation tier uniquement.
          boolean isTierChange = (level - 1) % CultivationSettings.PALIERS_PER_TIER == 0;
          if (isTierChange) {
            tierAnimStartMs = now;
            int tierIndex = CultivationTier.getTierIndexFromSublevel(level);
            tierAnimTierColor = CultivationTier.getFromLevel(tierIndex).getColor();
            palierAnimStartMs = 0L;
          } else {
            palierAnimStartMs = now;
          }
        }

        // Démarre l'animation du remplissage depuis l'ancienne valeur de Qi.
        displayedQi = lastQi;
        lastQi = currentQi;
        lastMaxQi = maxQi;
        lastLevel = level;
        lastChangeTimeMs = now;
      }
    }

    long elapsedSinceChange = lastChangeTimeMs == 0L ? Long.MAX_VALUE : now - lastChangeTimeMs;
    int x = (screenWidth / 2) - (BAR_WIDTH / 2);
    int y = screenHeight - 50 - CombatHud.raise();
    float barCenterX = screenWidth / 2.0F;
    float barCenterY = y + BAR_HEIGHT / 2.0F;

    // (1) Flash plein écran au passage de tier
    if (tierAnimStartMs > 0L) {
      long tierElapsed = now - tierAnimStartMs;
      if (tierElapsed < CultivationSettings.TIER_SCREEN_FLASH_DURATION_MS) {
        float t = (float) tierElapsed / (float) CultivationSettings.TIER_SCREEN_FLASH_DURATION_MS;
        float flashAlpha = CultivationSettings.TIER_SCREEN_FLASH_ALPHA_MAX * Mth.sin((float) Math.PI * t);
        int flashColor = (tierAnimTierColor & 0x00_FFFFFF) | ((int) (Mth.clamp(flashAlpha, 0.0F, 1.0F) * 255.0F) << 24);
        guiGraphics.fill(0, 0, screenWidth, screenHeight, flashColor);
      }
    }

    // Interpolation du Qi affiché (lerp plus doux pendant la méditation)
    float lerpSpeed = CTDClientState.isMeditating()
        ? CultivationSettings.MEDITATION_QI_LERP_SPEED
        : CultivationSettings.HUD_QI_LERP_SPEED;
    if (displayedQi < 0.0F) {
      displayedQi = currentQi;
    } else {
      displayedQi = Mth.lerp(lerpSpeed, displayedQi, currentQi);
    }

    panel.render(guiGraphics, screenWidth, player);

    boolean showBar = lastChangeTimeMs != 0L && elapsedSinceChange <= CultivationSettings.HUD_DISPLAY_DURATION_MS
        && !CultivationPanel.estActif(player) && !CombatHud.isShown();
    if (showBar) {
      // Fade-in / fade-out alpha
      float alpha = 1.0F;
      if (elapsedSinceChange < CultivationSettings.HUD_FADE_IN_DURATION_MS) {
        alpha = (float) elapsedSinceChange / (float) CultivationSettings.HUD_FADE_IN_DURATION_MS;
      } else {
        long fadeOutStart = CultivationSettings.HUD_DISPLAY_DURATION_MS - CultivationSettings.HUD_FADE_DURATION_MS;
        if (elapsedSinceChange > fadeOutStart) {
          long fadeElapsed = elapsedSinceChange - fadeOutStart;
          alpha = 1.0F - (float) fadeElapsed / (float) CultivationSettings.HUD_FADE_DURATION_MS;
        }
      }
      alpha = Mth.clamp(alpha, 0.0F, 1.0F);

      // Scale de la barre pendant le fade (0.92 → 1.0)
      float barScale = 1.0F;
      if (elapsedSinceChange < CultivationSettings.HUD_FADE_IN_DURATION_MS) {
        barScale = Mth.lerp(alpha, CultivationSettings.HUD_FADE_SCALE_MIN, 1.0F);
      } else {
        long fadeOutStart = CultivationSettings.HUD_DISPLAY_DURATION_MS - CultivationSettings.HUD_FADE_DURATION_MS;
        if (elapsedSinceChange > fadeOutStart) {
          long fadeElapsed = elapsedSinceChange - fadeOutStart;
          float fadeOutAlpha = (float) fadeElapsed / (float) CultivationSettings.HUD_FADE_DURATION_MS;
          barScale = Mth.lerp(1.0F - Mth.clamp(fadeOutAlpha, 0.0F, 1.0F), 1.0F, CultivationSettings.HUD_FADE_SCALE_MIN);
        }
      }

      // Pulse palier (courbe 0 → 1 → 0 sur PALIER_PULSE_DURATION_MS)
      float pulseScale = 1.0F;
      if (palierAnimStartMs > 0L) {
        long palierElapsed = now - palierAnimStartMs;
        if (palierElapsed < CultivationSettings.PALIER_PULSE_DURATION_MS) {
          float t = (float) palierElapsed / (float) CultivationSettings.PALIER_PULSE_DURATION_MS;
          float curve = Mth.sin((float) Math.PI * t);
          pulseScale = 1.0F + (CultivationSettings.PALIER_PULSE_SCALE_MAX - 1.0F) * curve;
        }
      }

      float totalBarScale = barScale * pulseScale;

      float progress = Mth.clamp(displayedQi / maxQi, 0.0f, 1.0f);

      guiGraphics.pose().pushPose();
      guiGraphics.pose().translate(barCenterX, barCenterY, 0.0);
      guiGraphics.pose().scale(totalBarScale, totalBarScale, 1.0F);
      guiGraphics.pose().translate(-barCenterX, -barCenterY, 0.0);

      UiSkin.jauge(guiGraphics, x, y, BAR_WIDTH, BAR_HEIGHT, progress, alpha);
      UiSkin.legende(guiGraphics, Component.translatable("hud.ctdmod.cultivation"),
          Component.literal(CultivationPanel.abreger(currentQi) + " / " + CultivationPanel.abreger(maxQi)), x, y, BAR_WIDTH, UiTheme.TEXT, alpha);

      guiGraphics.pose().popPose();

      // Micro-flash palier (rectangle couleur tier sur la barre)
      if (palierAnimStartMs > 0L) {
        long palierElapsed = now - palierAnimStartMs;
        if (palierElapsed < CultivationSettings.PALIER_FLASH_DURATION_MS) {
          float t = (float) palierElapsed / (float) CultivationSettings.PALIER_FLASH_DURATION_MS;
          float flashAlpha = CultivationSettings.PALIER_FLASH_ALPHA_MAX * Mth.sin((float) Math.PI * t);
          int tierColor = CultivationTier.getFromLevel(CultivationTier.getTierIndexFromSublevel(level)).getColor();
          int flashColor = (tierColor & 0x00_FFFFFF) | ((int) (Mth.clamp(flashAlpha, 0.0F, 1.0F) * 255.0F) << 24);
          guiGraphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, flashColor);
        }
      }
    }

    // (3) Titre montée de niveau (avec scale animé au passage de tier)
    // Pendant la méditation, le panneau fête lui-même un simple palier.
    boolean isTierShown = now - tierAnimStartMs < CultivationSettings.LEVEL_UP_DISPLAY_DURATION_MS;
    if (levelUpTierName != null && now < levelUpDisplayUntilMs && (isTierShown || !CultivationPanel.estActif(player))) {
      Minecraft minecraft = Minecraft.getInstance();
      Font font = minecraft.font;
      int centerX = screenWidth / 2;
      // Au-dessus du viseur, qui reste libre.
      int centerY = screenHeight / 3;

      float titleScale = 1.0F;
      if (tierAnimStartMs > 0L) {
        long tierElapsed = now - tierAnimStartMs;
        if (tierElapsed < CultivationSettings.TIER_TITLE_SCALE_DURATION_MS) {
          float t = (float) tierElapsed / (float) CultivationSettings.TIER_TITLE_SCALE_DURATION_MS;
          if (t < 0.5F) {
            titleScale = Mth.lerp(t * 2.0F, CultivationSettings.TIER_TITLE_SCALE_START, CultivationSettings.TIER_TITLE_SCALE_END);
          } else {
            titleScale = Mth.lerp((t - 0.5F) * 2.0F, CultivationSettings.TIER_TITLE_SCALE_END, 1.0F);
          }
        }
      }

      guiGraphics.pose().pushPose();
      guiGraphics.pose().translate(centerX, centerY, 0.0);
      guiGraphics.pose().scale(titleScale, titleScale, 1.0F);
      guiGraphics.pose().translate(-centerX, -centerY, 0.0);
      float alpha = Mth.clamp((levelUpDisplayUntilMs - now) / (float) CultivationSettings.HUD_FADE_DURATION_MS, 0.0F, 1.0F);
      // Sous une opacité de 4/255, Minecraft dessine le texte opaque.
      if (alpha > 0.05F) {
        Component titre = Component.literal(levelUpTierName);
        titre = isTierShown ? UiSkin.titreDePage(titre) : UiSkin.grandTitre(titre);
        guiGraphics.drawCenteredString(font, titre, centerX, centerY, UiSkin.fade(UiTheme.TEXT_TITLE, alpha));
        if (isTierShown) {
          CultivationTier royaume = CultivationTier.getFromLevel(CultivationTier.getTierIndexFromSublevel(level));
          if (!PouvoirRoyaume.aVenir(royaume)) {
            guiGraphics.drawCenteredString(font, UiSkin.noteDePage(PouvoirRoyaume.nom(royaume)), centerX, centerY + 18, UiSkin.fade(UiTheme.TEXT, alpha));
          }
        }
      }
      guiGraphics.pose().popPose();
    }
  }
}
