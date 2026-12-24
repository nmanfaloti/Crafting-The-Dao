package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/**
 * What a formation asks from a player to act again at once. It is a share of the most Qi they can hold, so that it
 * means the same in every realm. A player in creative mode pays nothing.
 */
public record QiPrice(ServerPlayer player, float qi) {
    /** @param share of the most Qi they can hold, before what the runes change */
    public static QiPrice of(ActiveFormation formation, ServerPlayer player, float share) {
        float changed = share * formation.runes().change(RuneValues.QI_COST, 1, 1)
                * formation.protectedValue(RuneValues.LINKED_QI_COST, 1);
        return new QiPrice(player, player.hasInfiniteMaterials() ? 0 : changed * cultivationOf(player).maxQi());
    }

    /** A price that no formation changes. */
    public static QiPrice fixed(ServerPlayer player, float share) {
        return new QiPrice(player, player.hasInfiniteMaterials() ? 0 : share * cultivationOf(player).maxQi());
    }

    public boolean isPayable() {
        return leaves(0);
    }

    /** Whether the player can pay and still have this share of the most Qi they can hold. */
    public boolean leaves(float share) {
        CultivationData cultivation = cultivationOf(player);
        return player.hasInfiniteMaterials() || cultivation.qi() - qi >= share * cultivation.maxQi();
    }

    public void pay() {
        if (qi > 0) {
            CultivationUtil.modifyQi(player, -qi);
        }
    }

    /** Tells the player how much they need. */
    public void refuse() {
        FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.no_qi", Mth.ceil(qi)));
    }

    private static CultivationData cultivationOf(ServerPlayer player) {
        return player.getData(CTDAttachments.CULTIVATION);
    }
}
