package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.formation.rune.effect.HideSwordsEffect;
import net.minecraft.world.entity.player.Player;

/** What a player sees of what a formation draws around its blocks. */
public enum FormationSight {
    ALL,
    /** Only what warns of a danger or shows an attack: they masked the rest, see {@link FormationMask}. */
    DANGERS,
    /** Runes hide it from strangers, who only see the swords near them: see {@link #swordDistance}. */
    NOTHING;

    /** From how far strangers see the swords of a formation when its circle is hidden, in blocks. */
    private static final float HIDDEN_SWORD_DISTANCE = 8;

    /** Works on both sides. */
    public static FormationSight of(ActiveFormation formation, Player player) {
        if (!FormationFriends.seesCircle(formation, player)) {
            return NOTHING;
        }
        return FormationMask.isMasked(formation, player) ? DANGERS : ALL;
    }

    /**
     * From how far a player sees the swords of a formation, in blocks. Runes may hide them from strangers, but never
     * from close to them: they must know what attacks them. Works on both sides.
     */
    public static float swordDistance(ActiveFormation formation, Player player) {
        if (!FormationFriends.isStranger(formation, player)) {
            return Float.POSITIVE_INFINITY;
        }
        float hidden = FormationFriends.seesCircle(formation, player) ? Float.POSITIVE_INFINITY
                : HIDDEN_SWORD_DISTANCE;
        return formation.runes().effects(HideSwordsEffect.class).findFirst()
                .map(hiding -> hiding.effect().blocks()).orElse(hidden);
    }
}
