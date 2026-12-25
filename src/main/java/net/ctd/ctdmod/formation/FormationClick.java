package net.ctd.ctdmod.formation;

import java.util.function.Predicate;

import net.ctd.ctdmod.menu.FormationMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/** What a right-click on the centre of a formation does, when what is held does nothing by itself. */
public final class FormationClick {
    private FormationClick() {
    }

    /**
     * Sneaking with an empty hand takes back what is inside. Else the effect of the formation may use the click, or it
     * opens the screen of the formation. Works on both sides.
     *
     * @param takeBack gives the player what is inside. Returns whether there was something to do
     */
    public static InteractionResult use(FormationRunner formation, Player player, Predicate<ServerPlayer> takeBack) {
        boolean emptyHand = player.getMainHandItem().isEmpty();
        boolean takesBack = emptyHand && player.isShiftKeyDown() && !formation.opensScreenWhileSneaking();
        if (takesBack && player instanceof ServerPlayer serverPlayer && takeBack.test(serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (!formation.useCenter(player)) {
            if (!emptyHand) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                FormationMenu.open(formation, serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }
}
