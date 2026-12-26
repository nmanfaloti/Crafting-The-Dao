package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.client.combat.anim.SwordGuide;
import net.ctd.ctdmod.client.forge.weapon.SwordWake;
import net.ctd.ctdmod.skill.effect.FlyingSword;

/** What goes with a sword that flies: its light, the fingers that lead it, and the line around whom it is after. */
public final class FlyingSwordArt {
    private FlyingSwordArt() {
    }

    /** At each tick of a sword, on the client. */
    public static void flies(FlyingSword sword) {
        if (sword.tickCount <= 1) {
            SwordWake.follow(sword);
        }
        if (!sword.isOfQi() && !sword.state().isBack()) {
            SwordGuide.leads(sword.owner());
            TargetOutline.follow(sword);
        }
    }
}
