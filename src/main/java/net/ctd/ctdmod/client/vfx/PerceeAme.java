package net.ctd.ctdmod.client.vfx;

import java.util.Map;
import net.minecraft.world.entity.player.Player;

/** Transition vers le royaume 6 : Nascent Soul. */
final class PerceeAme extends Percee {

    PerceeAme(Player joueur, long graine) {
        super(joueur, graine);
    }

    @Override
    float duree() {
        return 0;
    }

    @Override
    Map<Integer, Son> sons() {
        return Map.of();
    }

    @Override
    void dessiner(float t) {
    }
}
