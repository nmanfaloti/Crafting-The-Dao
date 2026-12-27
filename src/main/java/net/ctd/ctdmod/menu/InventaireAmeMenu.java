package net.ctd.ctdmod.menu;

import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** L'{@link InventaireAme} du joueur, et son inventaire. */
public class InventaireAmeMenu extends CTDMenu {
    public static final int MARGE = 8;
    public static final int AME_Y = 22;
    public static final int INVENTAIRE_Y = 94;
    private static final int COLONNES = 9;

    /** Côté client : le serveur envoie ensuite le contenu des cases. */
    public InventaireAmeMenu(int id, Inventory inventaire, RegistryFriendlyByteBuf donnees) {
        this(id, inventaire, new ItemStackHandler(InventaireAme.CASES));
    }

    public InventaireAmeMenu(int id, Inventory inventaire, IItemHandler ame) {
        super(CTDMenus.INVENTAIRE_AME.get(), id, ContainerLevelAccess.NULL, null);
        addHandlerSlots(ame, 0, InventaireAme.CASES, MARGE, AME_Y, COLONNES);
        addPlayerInventory(inventaire, MARGE, INVENTAIRE_Y);
    }

    /** Se ferme si le joueur perd ce royaume. */
    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && InventaireAme.estOuvert(player);
    }
}
