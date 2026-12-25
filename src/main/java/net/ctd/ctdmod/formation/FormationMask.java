package net.ctd.ctdmod.formation;

import java.util.Comparator;
import java.util.Optional;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Lets the friends of a formation mask what it draws, each for themselves. They choose for one formation or for all of
 * them, and the last choice counts: a formation can be shown again while the others stay masked.
 */
public final class FormationMask {
    private static final String MESSAGE = "message.ctdmod.formation.mask.";
    private static final DisplayChoice HIDDEN = new DisplayChoice(true, 0);

    private FormationMask() {
    }

    /** Whether a player masked a formation. It no longer counts once they are a stranger. Works on both sides. */
    public static boolean isMasked(ActiveFormation formation, Player player) {
        return choiceOf(formation, player).masked()
                && (formation.look().hidesCircle() || FormationFriends.isFriend(formation, player));
    }

    private static DisplayChoice choiceOf(ActiveFormation formation, Player player) {
        DisplayChoice forAll = forAll(player);
        DisplayChoice forThis = formation.displayChoiceOf(player);
        if (formation.look().hidesCircle() && forThis.equals(DisplayChoice.NONE)) {
            return HIDDEN; // Until they ask to see this one
        }
        return forThis.time() >= forAll.time() ? forThis : forAll;
    }

    private static DisplayChoice forAll(Player player) {
        return player.getExistingData(CTDAttachments.FORMATION_DISPLAY).orElse(DisplayChoice.NONE);
    }

    /** Masks or shows all the formations of a player and of their friends, also those that are not loaded. */
    public static void toggleAll(ServerPlayer player) {
        boolean masked = !forAll(player).masked();
        player.setData(CTDAttachments.FORMATION_DISPLAY, choose(player, masked));
        FormationRunner.tell(player, Component.translatable(MESSAGE + (masked ? "all_masked" : "all_shown")));
    }

    /** Masks or shows the formation whose centre a player looks at, or else the one they are in. */
    public static void toggle(ServerPlayer player) {
        Optional<FormationRunner> target = FormationCenter.lookedAtBy(player).or(() -> around(player));
        if (target.isEmpty()) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "nothing"));
            return;
        }
        toggle(player, target.get());
    }

    /** Masks or shows a formation for one of its friends. */
    static void toggle(ServerPlayer player, FormationRunner formation) {
        if (!FormationFriends.isFriend(formation, player)) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "stranger"));
            return;
        }
        boolean masked = !choiceOf(formation, player).masked();
        formation.setDisplayChoice(player, choose(player, masked));
        FormationRunner.tell(player, Component.translatable(MESSAGE + (masked ? "masked" : "shown")));
    }

    private static DisplayChoice choose(ServerPlayer player, boolean masked) {
        return new DisplayChoice(masked, player.server.overworld().getGameTime());
    }

    /** The formation of a friend with the closest centre, among those the player is in. */
    private static Optional<FormationRunner> around(ServerPlayer player) {
        return FormationManager.onTheWay(player.level(), player.position(), player.position()).stream()
                .filter(formation -> formation.shape().contains(player.position())
                        && FormationFriends.isFriend(formation, player))
                .map(formation -> formation.shape().core())
                .min(Comparator.comparingDouble(core -> core.distToCenterSqr(player.position())))
                .flatMap(core -> FormationCenter.runnerAt(player.level(), core));
    }
}
