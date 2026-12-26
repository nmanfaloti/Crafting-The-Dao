package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.client.combat.anim.BannerBearer;
import net.ctd.ctdmod.client.forge.weapon.BannerShade;
import net.ctd.ctdmod.client.forge.weapon.SoulWake;
import net.ctd.ctdmod.skill.effect.LooseSoul;
import net.ctd.ctdmod.skill.effect.PlantedBanner;

/** What goes with a soul banner: the hands that raise it, the dark around it, and the souls themselves. */
public final class SoulArt {
    private SoulArt() {
    }

    /** At each tick of a banner, on the client. */
    public static void stands(PlantedBanner banner) {
        if (banner.tickCount <= 1) {
            BannerShade.follow(banner);
        }
        BannerBearer.bears(banner);
    }

    /** At each tick of a soul, on the client. */
    public static void flies(LooseSoul soul) {
        if (soul.tickCount <= 1) {
            SoulWake.follow(soul);
        }
    }
}
