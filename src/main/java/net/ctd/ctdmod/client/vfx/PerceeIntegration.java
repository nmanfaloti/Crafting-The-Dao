package net.ctd.ctdmod.client.vfx;

import java.util.Map;
import net.minecraft.world.entity.player.Player;

/** Transition vers Dao Integration. */
final class PerceeIntegration extends Percee {

    PerceeIntegration(Player joueur, long graine) {
        super(joueur, graine);
    }

    @Override
    float duree() {
        return AURA;
    }

    @Override
    Map<Integer, Son> sons() {
        return Map.of();
    }

    @Override
    void dessiner(float t) {
    }
}
