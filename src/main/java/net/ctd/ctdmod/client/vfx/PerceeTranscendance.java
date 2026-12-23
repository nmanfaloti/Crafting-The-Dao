package net.ctd.ctdmod.client.vfx;

import java.util.Map;
import net.minecraft.world.entity.player.Player;

/** Transition vers Tribulation Transcendence. */
final class PerceeTranscendance extends Percee {

    PerceeTranscendance(Player joueur, long graine) {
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
