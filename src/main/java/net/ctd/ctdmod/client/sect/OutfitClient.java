package net.ctd.ctdmod.client.sect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.sect.outfit.SectOutfits;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Shows the outfits, and hides the clothes of the skin under them, that are as thick as they are. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class OutfitClient {
    private OutfitClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(OutfitModel::register);
        modEventBus.addListener((RegisterClientExtensionsEvent event) ->
                event.registerItem(new WornOutfit(), SectOutfits.PIECES.values().stream().map(piece -> piece.get()).toArray(Item[]::new)));
    }

    /** Whether this piece of the clothes of their skin is seen: they wear it, and nothing over it. */
    public static boolean shows(Player player, PlayerModelPart clothes) {
        return player.isModelPartShown(clothes) && switch (clothes) {
            case JACKET, LEFT_SLEEVE, RIGHT_SLEEVE -> !wears(player, EquipmentSlot.CHEST);
            case LEFT_PANTS_LEG, RIGHT_PANTS_LEG -> !wears(player, EquipmentSlot.LEGS) && !wears(player, EquipmentSlot.FEET);
            default -> true;
        };
    }

    private static boolean wears(Player player, EquipmentSlot slot) {
        return OutfitItem.outfit(player.getItemBySlot(slot)) != null;
    }

    @SubscribeEvent
    static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        PlayerModel<?> model = event.getRenderer().getModel();
        Player player = event.getEntity();
        model.jacket.visible &= shows(player, PlayerModelPart.JACKET);
        model.rightSleeve.visible &= shows(player, PlayerModelPart.RIGHT_SLEEVE);
        model.leftSleeve.visible &= shows(player, PlayerModelPart.LEFT_SLEEVE);
        model.rightPants.visible &= shows(player, PlayerModelPart.RIGHT_PANTS_LEG);
        model.leftPants.visible &= shows(player, PlayerModelPart.LEFT_PANTS_LEG);
    }
}
