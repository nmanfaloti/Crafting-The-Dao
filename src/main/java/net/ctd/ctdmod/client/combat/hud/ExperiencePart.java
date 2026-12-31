package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.network.chat.Component;

/** The level of experience, at the end of its bar: the sign has the place where the game writes it. */
final class ExperiencePart implements HudPart {
    private static final int BESIDE = 95;
    private static final int UP = 30;
    /** The green of the game. */
    private static final int GREEN = 0xFF80FF20;

    @Override
    public void draw(Frame frame) {
        // A mount that jumps has the place of the bar
        if (frame.player().experienceLevel > 0 && frame.player().jumpableVehicle() == null) {
            frame.write(UiSkin.texte(Component.literal(Integer.toString(frame.player().experienceLevel))), frame.middle() + BESIDE, frame.bottom() - UP, GREEN);
        }
    }
}
