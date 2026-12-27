package net.ctd.ctdmod.pouvoir;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationEvent;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.menu.InventaireAmeMenu;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Soul Formation : un inventaire lié à l'âme, ouvert n'importe où avec une touche. Personne d'autre n'y a accès, et ce
 * qu'il contient reste à la mort.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class InventaireAme {

    /** Autant qu'un coffre de l'Ender. */
    public static final int CASES = 27;

    public static final String TOUCHE = "key.ctdmod.inventaire_ame";

    private InventaireAme() {
    }

    public static boolean estOuvert(Player player) {
        return Pouvoirs.aAtteint(player, CultivationTier.SOUL_FORMATION);
    }

    public static void ouvrir(ServerPlayer player) {
        if (!estOuvert(player)) {
            player.displayClientMessage(Component.translatable("message.ctdmod.inventaire_ame.royaume"), true);
        } else if (player.isAlive() && !player.isSpectator() && !player.isSleeping() && !Grip.isStunned(player)
            && !Fighter.of(player).isBroken() && !MiniGameManager.isPlaying(player)) {
            player.openMenu(new SimpleMenuProvider(
                (id, inventaire, joueur) -> new InventaireAmeMenu(id, inventaire, joueur.getData(CTDAttachments.INVENTAIRE_AME)),
                Component.translatable("gui.ctdmod.inventaire_ame")));
        }
    }

    @SubscribeEvent
    public static void onRoyaumeAtteint(CultivationEvent.RoyaumeAtteint event) {
        if (event.getRoyaume() == CultivationTier.SOUL_FORMATION.getLevel()) {
            event.getJoueur().displayClientMessage(
                Component.translatable("message.ctdmod.inventaire_ame.acquis", Component.keybind(TOUCHE)), false);
        }
    }
}
