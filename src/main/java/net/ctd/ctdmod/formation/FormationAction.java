package net.ctd.ctdmod.formation;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.formation.build.CornerPlacer;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.player.Player;

/** What a player can ask a formation from its screen. The server checks who may do it, then does it. */
public enum FormationAction {
    /** Turns it on or off. */
    TOGGLE((formation, player) -> FormationFriends.hasRight(formation, player, GuestRight.COMMAND),
            FormationRunner::toggle),
    TAKE_CRYSTALS(FormationRunner::takeCrystals),
    TAKE_PLAN(FormationRunner::takePlan),
    /** Ends a breach, see {@link FormationRunner#breach}. */
    REPAIR(FormationRunner::repair),
    /** What its effect offers, see {@link CenterAction}. */
    EFFECT(FormationRunner::act),
    /** The next choice of its effect, see {@link FormationRunner#setting}. */
    SETTING((formation, player) -> formation.changeSetting()),
    /** Lets it merge with others or not, see {@link net.ctd.ctdmod.formation.fusion.FusionLink}. */
    FUSION((formation, player) -> formation.fusion().toggle()),
    /** What the power of its fusion offers. */
    FUSION_POWER((formation, player) -> formation.fusion().actOnPower(player)),
    /** The next order, which may depend on where the owner is, see {@link FormationRunner#order}. */
    ORDER(FormationRunner::canBeUsedBy, FormationRunner::changeOrder),
    ALERTS((formation, player) -> formation.journal().setAlerts(!formation.journal().hasAlerts())),
    /** Places its missing corners. */
    PLACE_CORNERS(CornerPlacer::place),
    MASK(FormationFriends::isFriend,
            (FormationRunner formation, ServerPlayer player) -> FormationMask.toggle(player, formation));

    public static final StreamCodec<ByteBuf, FormationAction> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(FormationAction::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            FormationAction::ordinal);

    private final BiPredicate<FormationRunner, Player> access;
    /** Returns what the player has to know, if there is something. */
    private final BiFunction<FormationRunner, ServerPlayer, Optional<Component>> action;

    /** For the owner only. */
    FormationAction(BiConsumer<FormationRunner, ServerPlayer> action) {
        this(FormationRunner::canBeUsedBy, action);
    }

    /** @param access who may ask it, on both sides */
    FormationAction(BiPredicate<FormationRunner, Player> access, BiConsumer<FormationRunner, ServerPlayer> action) {
        this(access, (formation, player) -> {
            action.accept(formation, player);
            return Optional.empty();
        });
    }

    FormationAction(BiPredicate<FormationRunner, Player> access,
            BiFunction<FormationRunner, ServerPlayer, Optional<Component>> action) {
        this.access = access;
        this.action = action;
    }

    /** Whether a player may ask it. Works on both sides. */
    public boolean isAllowed(FormationRunner formation, Player player) {
        return access.test(formation, player);
    }

    /** Does it, if the player may. Returns what they have to know, if there is something. */
    public Optional<Component> run(FormationRunner formation, ServerPlayer player) {
        return isAllowed(formation, player) ? action.apply(formation, player) : Optional.empty();
    }
}
