package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** What a technique asks: some Qi from a cultivator, and time from everyone. */
final class TechniqueCost {
    private TechniqueCost() {
    }

    private static float qi(LivingEntity body, TechniqueProfile technique) {
        if (!(body instanceof Player player) || player.hasInfiniteMaterials()) {
            return 0;
        }
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        boolean mortal = CultivationTier.getTierIndexFromSublevel(cultivation.level()) <= CultivationTier.MORTAL_BODY.getLevel();
        return mortal ? 0 : technique.qi() * cultivation.maxQi();
    }

    static boolean canPay(LivingEntity body, TechniqueProfile technique) {
        float qi = qi(body, technique);
        return qi == 0 || body.getData(CTDAttachments.CULTIVATION).qi() >= qi;
    }

    /** Takes the Qi, and tells how many ticks to rest. */
    static int pay(LivingEntity body, TechniqueProfile technique) {
        float qi = qi(body, technique);
        if (qi > 0 && body instanceof ServerPlayer player) {
            CultivationUtil.modifyQi(player, -qi);
        }
        return body instanceof Player player && player.hasInfiniteMaterials() ? technique.blow().length() : technique.rest();
    }
}
