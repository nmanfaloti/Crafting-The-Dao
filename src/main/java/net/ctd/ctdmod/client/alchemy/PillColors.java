package net.ctd.ctdmod.client.alchemy;

import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.alchemy.pill.PillConsumption;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.ItemDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Colours of pill items: layer 0 (the pill) takes the pill's colour from its definition, layer 1
 * (the halo) the colour of its grade.
 */
public final class PillColors {
    private static final int PILL_LAYER = 0;
    private static final int HALO_LAYER = 1;
    private static final int UNKNOWN = 0xFFFFFF;

    private PillColors() {
    }

    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(PillColors::color, CTDItems.pills().stream().map(ItemDefinition::get).toArray(net.minecraft.world.level.ItemLike[]::new));
    }

    private static int color(ItemStack stack, int layer) {
        if (layer == HALO_LAYER) {
            return FastColor.ARGB32.opaque(PillConsumption.gradeOf(stack).haloColor());
        }
        if (layer != PILL_LAYER || Minecraft.getInstance().level == null) {
            return FastColor.ARGB32.opaque(UNKNOWN);
        }
        return FastColor.ARGB32.opaque(Pill.of(Minecraft.getInstance().level.registryAccess(), stack.getItem())
                .map(Pill::color)
                .orElse(UNKNOWN));
    }
}
