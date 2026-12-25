package net.ctd.ctdmod.formation;

import java.util.function.BiConsumer;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.player.Player;

/** What a player can ask a formation from its screen. The server checks who may do it, then does it. */
public enum FormationAction {
    TOGGLE(true, FormationRunner::toggle),
    TAKE_CRYSTALS(true, FormationRunner::takeCrystals),
    TAKE_PLAN(true, FormationRunner::takePlan),
    /** Ends a breach, see {@link FormationRunner#breach}. */
    REPAIR(true, FormationRunner::repair),
    /** What its effect offers, see {@link CenterAction}. */
    EFFECT(true, FormationRunner::act),
    /** The next choice of its effect, see {@link FormationRunner#setting}. */
    SETTING(true, (formation, player) -> formation.changeSetting()),
    ALERTS(true, (formation, player) -> formation.journal().setAlerts(!formation.journal().hasAlerts())),
    MASK(false, (formation, player) -> FormationMask.toggle(player, formation));

    public static final StreamCodec<ByteBuf, FormationAction> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(FormationAction::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            FormationAction::ordinal);

    private final boolean ownerOnly;
    private final BiConsumer<FormationRunner, ServerPlayer> action;

    FormationAction(boolean ownerOnly, BiConsumer<FormationRunner, ServerPlayer> action) {
        this.ownerOnly = ownerOnly;
        this.action = action;
    }

    /** Whether a player may ask it. Works on both sides. */
    public boolean isAllowed(FormationRunner formation, Player player) {
        return ownerOnly ? formation.canBeUsedBy(player) : FormationFriends.isFriend(formation, player);
    }

    public void run(FormationRunner formation, ServerPlayer player) {
        if (isAllowed(formation, player)) {
            action.accept(formation, player);
        }
    }
}
