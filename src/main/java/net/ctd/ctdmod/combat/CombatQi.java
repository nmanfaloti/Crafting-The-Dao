package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Qi of a fight: a capital one draws on. Amounts are shares of all the Qi someone can hold. A Mortal has none to spend, nor to
 * miss: everything is free for them, and for the creatures.
 */
public final class CombatQi {
    /** Under this share, they overheat. */
    private static final float LOW = 0.1f;
    /** A gift never fills them up: one does not rise in realm by deflecting blows. */
    private static final float FULLEST = 0.99f;

    private CombatQi() {
    }

    private static boolean spends(LivingEntity body) {
        return body instanceof Player player && !player.hasInfiniteMaterials()
                && CultivationTier.getTierIndexFromSublevel(cultivation(player).level()) > CultivationTier.MORTAL_BODY.getLevel();
    }

    private static CultivationData cultivation(LivingEntity body) {
        return body.getData(CTDAttachments.CULTIVATION);
    }

    public static boolean canPay(LivingEntity body, float share) {
        return !spends(body) || cultivation(body).qi() >= share * cultivation(body).maxQi();
    }

    /** Takes as much of it as there is. Tells which part of it that was, 0 to 1. The client takes nothing: the server will tell. */
    public static float spend(LivingEntity body, float share) {
        if (share <= 0 || !spends(body)) {
            return 1;
        }
        float cost = share * cultivation(body).maxQi();
        float paid = Math.min(cost, cultivation(body).qi());
        if (paid > 0 && body instanceof ServerPlayer player) {
            CultivationUtil.modifyQi(player, -paid);
        }
        return paid / cost;
    }

    static void regain(LivingEntity body, float share) {
        if (body instanceof ServerPlayer player && spends(player)) {
            CultivationData now = cultivation(player);
            float gift = Math.min(share * now.maxQi(), FULLEST * now.maxQi() - now.qi());
            if (gift > 0) {
                CultivationUtil.modifyQi(player, gift);
            }
        }
    }

    /** Someone who drew too much on their Qi hardly stands. */
    public static boolean isOverheated(LivingEntity body) {
        return spends(body) && cultivation(body).qi() < LOW * cultivation(body).maxQi();
    }
}
