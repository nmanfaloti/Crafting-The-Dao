package net.ctd.ctdmod.insight;

import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Grants the insight when the player holds or wears an item of a tag: in the main hand, the off
 * hand or on the head. New insight items only need to be added to the tag.
 */
public class EquippedItemSource implements InsightSource {
    /** Items that grant the insight, e.g. the Discerning Lorgnette. */
    public static final TagKey<Item> GRANTS_INSIGHT =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grants_insight"));

    /** Where an item gives the insight. */
    private static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD);

    private final TagKey<Item> items;

    public EquippedItemSource(TagKey<Item> items) {
        this.items = items;
    }

    @Override
    public boolean grantsInsight(Player player) {
        for (EquipmentSlot slot : SLOTS) {
            if (player.getItemBySlot(slot).is(items)) {
                return true;
            }
        }
        return false;
    }
}
