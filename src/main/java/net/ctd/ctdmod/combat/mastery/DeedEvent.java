package net.ctd.ctdmod.combat.mastery;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

/** A player has just done, or suffered, a {@link Deed}. On the server only. */
public final class DeedEvent extends Event {
    private final ServerPlayer player;
    private final Deed deed;
    @Nullable
    private final LivingEntity other;
    @Nullable
    private final Object blow;

    DeedEvent(ServerPlayer player, Deed deed, @Nullable LivingEntity other, @Nullable Object blow) {
        this.player = player;
        this.deed = deed;
        this.other = other;
        this.blow = blow;
    }

    public ServerPlayer player() {
        return player;
    }

    public Deed deed() {
        return deed;
    }

    /** Whom it was done to, or by whom. */
    @Nullable
    public LivingEntity other() {
        return other;
    }

    /** What it was done with: the same object for all those that one blow touches. */
    @Nullable
    public Object blow() {
        return blow;
    }
}
