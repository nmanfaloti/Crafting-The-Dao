package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.SourceQi;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/**
 * What a formation asks from a player to act again at once. It is a share of the most Qi they can hold, so that it
 * means the same in every realm. It comes from their reserve, see {@link SourceQi}. A player in creative mode pays nothing.
 */
public record QiPrice(ServerPlayer player, float qi, boolean isCultivation) {
    /** @param share of the most Qi they can hold, before what the runes change */
    public static QiPrice of(ActiveFormation formation, ServerPlayer player, float share) {
        float changed = share * formation.runes().change(RuneValues.QI_COST, 1, 1)
                * formation.protectedValue(RuneValues.LINKED_QI_COST, 1);
        return new QiPrice(player, player.hasInfiniteMaterials() ? 0 : changed * SourceQi.max(player), false);
    }

    /** A price that no formation changes. */
    public static QiPrice fixed(ServerPlayer player, float share) {
        return new QiPrice(player, player.hasInfiniteMaterials() ? 0 : share * SourceQi.max(player), false);
    }

    /**
     * Taken from their cultivation: the reserve fills again in a minute, and what is made with it would cost nothing.
     */
    public static QiPrice ofCultivation(ServerPlayer player, float share) {
        return new QiPrice(player, player.hasInfiniteMaterials() ? 0 : share * player.getData(CTDAttachments.CULTIVATION).maxQi(), true);
    }

    public boolean isPayable() {
        return leaves(0);
    }

    /** Whether the player can pay and still have this share of the most Qi they can hold. */
    public boolean leaves(float share) {
        return player.hasInfiniteMaterials() || left() - qi >= share * most();
    }

    public void pay() {
        if (!isCultivation) {
            SourceQi.prendre(player, qi);
        } else if (qi > 0) {
            CultivationUtil.modifyQi(player, -qi);
        }
    }

    /** Tells the player how much they need. */
    public void refuse() {
        FormationRunner.tell(player, Component.translatable(
                isCultivation ? "message.ctdmod.formation.no_cultivation_qi" : "message.ctdmod.formation.no_qi", Mth.ceil(qi)));
    }

    private float left() {
        return isCultivation ? player.getData(CTDAttachments.CULTIVATION).qi() : SourceQi.valeur(player);
    }

    private float most() {
        return isCultivation ? player.getData(CTDAttachments.CULTIVATION).maxQi() : SourceQi.max(player);
    }
}
