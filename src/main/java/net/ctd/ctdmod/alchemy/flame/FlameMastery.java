package net.ctd.ctdmod.alchemy.flame;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationTier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * How much of its power a flame gives to a player: too low a realm or too little Qi, and only a part comes out. Its
 * effects, its cost and its look all follow this number.
 */
public final class FlameMastery {
    /** Power lost for each realm missing. */
    private static final float LOST_PER_REALM = 0.2f;
    /** Share of the Qi reserve under which the flame weakens. */
    private static final float COMFORTABLE_QI = 0.25f;
    /** However weak the player, the flame gives at least this. */
    public static final float LEAST = 0.1f;

    private FlameMastery() {
    }

    /** Works on both sides; on the client, for the local player only. */
    public static float of(Player player, AlchemyFlame flame) {
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        int missing = flame.carried().map(AlchemyFlame.Carried::fullRealm).orElse(1)
                - CultivationTier.getTierIndexFromSublevel(cultivation.level());
        float realm = 1 - LOST_PER_REALM * Math.max(0, missing);
        float reserve = cultivation.qi() / cultivation.maxQi() / COMFORTABLE_QI;
        return Mth.clamp(Math.min(realm, reserve), LEAST, 1);
    }

    /** For the active flame. */
    public static float of(Player player) {
        return PlayerFlame.of(player).map(flame -> of(player, flame.value())).orElse(LEAST);
    }
}
