package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.season.StarShardItem;
import net.minecraft.resources.ResourceLocation;

/** What falls from the sky. */
public final class CTDSeasons {
    public static final ItemDefinition<StarShardItem> STAR_SHARD =
            CTDItems.item("Star Shard", ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "star_shard"), StarShardItem::new, CTDCreativeTabIds.ALCHEMY);

    private CTDSeasons() {
    }

    /** To call before the items are registered. */
    public static void register() {
    }
}
