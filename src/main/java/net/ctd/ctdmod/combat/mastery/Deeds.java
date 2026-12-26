package net.ctd.ctdmod.combat.mastery;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;

/** Where a fight tells what happens in it. It does not know who listens. */
public final class Deeds {
    private Deeds() {
    }

    public static void tell(@Nullable LivingEntity doer, Deed deed, @Nullable LivingEntity other) {
        tell(doer, deed, other, null);
    }

    /** Those who are no player, and what a client sees, are passed over. */
    public static void tell(@Nullable LivingEntity doer, Deed deed, @Nullable LivingEntity other, @Nullable Object blow) {
        if (doer instanceof ServerPlayer player) {
            NeoForge.EVENT_BUS.post(new DeedEvent(player, deed, other, blow));
        }
    }
}
