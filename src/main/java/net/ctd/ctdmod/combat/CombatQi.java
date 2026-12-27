package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.data.ReserveQi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Qi of a fight: a capital one draws on. It comes from the {@link ReserveQi}, never from the cultivation: to fight does not set
 * anyone back. Amounts are shares of all the reserve can hold. Before Qi Gathering there is none to spend, nor to miss: everything
 * is free for them, and for the creatures.
 */
public final class CombatQi {
    /** Under this share, they overheat. */
    private static final float LOW = 0.1f;

    private CombatQi() {
    }

    /** The one who has to pay, or null when it is free. */
    private static Player payer(LivingEntity body) {
        return body instanceof Player player && !player.hasInfiniteMaterials() && ReserveQi.max(player) > 0 ? player : null;
    }

    public static boolean canPay(LivingEntity body, float share) {
        Player payer = payer(body);
        return payer == null || ReserveQi.valeur(payer) >= share * ReserveQi.max(payer);
    }

    /** Takes as much of it as there is. Tells which part of it that was, 0 to 1. The client takes nothing: the server will tell. */
    public static float spend(LivingEntity body, float share) {
        Player payer = payer(body);
        if (share <= 0 || payer == null) {
            return 1;
        }
        float cost = share * ReserveQi.max(payer);
        float paid = Math.min(cost, ReserveQi.valeur(payer));
        if (payer instanceof ServerPlayer player) {
            ReserveQi.prendre(player, paid);
        }
        return paid / cost;
    }

    static void regain(LivingEntity body, float share) {
        if (payer(body) instanceof ServerPlayer player) {
            ReserveQi.rendre(player, share * ReserveQi.max(player));
        }
    }

    /** Someone who drew too much on their Qi hardly stands. */
    public static boolean isOverheated(LivingEntity body) {
        Player payer = payer(body);
        return payer != null && ReserveQi.valeur(payer) < LOW * ReserveQi.max(payer);
    }
}
