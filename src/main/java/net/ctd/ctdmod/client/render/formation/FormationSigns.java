package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.formation.FormationLook;
import net.minecraft.resources.ResourceLocation;

/** The lit central rune of a kind of formation, for what shows it elsewhere than on the ground. */
public final class FormationSigns {
    private FormationSigns() {
    }

    public static ResourceLocation texture(FormationLook look) {
        return FormationCircles.of(look).centerRune().sign();
    }
}
