package net.ctd.ctdmod.menu;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.IContainerFactory;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The container menus of the mod. To add an inventory screen:
 * <ol>
 * <li>write a {@link CTDMenu} with a constructor {@code (id, playerInventory, buf)} for the client;</li>
 * <li>register it here: {@code public static final ... FORGE = register("forge", ForgeMenu::new);}</li>
 * <li>open it from the block with {@code player.openMenu(provider, pos)};</li>
 * <li>on the client, link it to a {@code CTDContainerScreen} in {@code RegisterMenuScreensEvent}.</li>
 * </ol>
 */
public final class CTDMenus {
    public static final DeferredRegister<MenuType<?>> DR = DeferredRegister.create(Registries.MENU, CTDMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<StorageMenu>> STORAGE =
            register("storage", StorageMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<FormationMenu>> FORMATION =
            register("formation", FormationMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<DestinationMenu>> DESTINATIONS =
            register("destinations", DestinationMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<SecretRoomMenu>> SECRET_ROOMS =
            register("secret_rooms", SecretRoomMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<InventaireAmeMenu>> INVENTAIRE_AME =
            register("inventaire_ame", InventaireAmeMenu::new);

    private CTDMenus() {
    }

    /** Registers a menu type whose client side is built from the data the server sends with it. */
    public static <T extends AbstractContainerMenu> DeferredHolder<MenuType<?>, MenuType<T>> register(String name,
            IContainerFactory<T> factory) {
        return DR.register(name, () -> IMenuTypeExtension.create(factory));
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
