package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Drawing with one's own Qi, without a tool: needs some mastery of formations. */
public final class QiRuneCost implements RuneCost {
    public static final QiRuneCost INSTANCE = new QiRuneCost();

    public static final int QI_PER_RUNE = 10;
    private static final FormationLevel MIN_LEVEL = FormationLevel.INTERMEDIATE;

    private QiRuneCost() {
    }

    @Override
    public Optional<Component> problem(ServerPlayer player) {
        if (FormationProgress.levelOf(player).compareTo(MIN_LEVEL) < 0) {
            return Optional.of(
                    Component.translatable("message.ctdmod.formation.rune_qi_level", MIN_LEVEL.displayName()));
        }
        if (!player.hasInfiniteMaterials() && player.getData(CTDAttachments.CULTIVATION).qi() < QI_PER_RUNE) {
            return Optional.of(Component.translatable("message.ctdmod.formation.rune_no_qi", QI_PER_RUNE));
        }
        return Optional.empty();
    }

    @Override
    public void pay(ServerPlayer player) {
        if (!player.hasInfiniteMaterials()) {
            CultivationUtil.modifyQi(player, -QI_PER_RUNE);
        }
    }
}
