package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.ImpactPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The great instants of a fight, which are felt more than the others. */
public enum Impact {
    GREAT_BLOW,
    BREAK,
    EXECUTION;

    /** How far it is told, in blocks. */
    private static final double TOLD = 32;

    /** Tells it to all around. @param striker who did it, if anyone is to be seen doing it */
    void tell(@Nullable LivingEntity striker, LivingEntity target) {
        CTDNetworking.sendNear((ServerLevel) target.level(), target.position(), TOLD, new ImpactPayload(striker == null ? ImpactPayload.NOBODY : striker.getId(), target.getId(), this));
    }
}
