package net.ctd.ctdmod.village;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Adds the alchemist's house and the herbalist's field to the houses villages can be built with. Pools have no data format to add to them,
 * and replacing the files would undo what other mods add. They come from {@code tools/village}.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class VillageHouses {
    /** Kinds of villages, each with its own structures in {@code structure/village/<style>}. */
    public static final List<String> STYLES = List.of("plains", "desert", "savanna", "snowy", "taiga");
    /** Out of the 70 to 90 of all the houses of a village. */
    private static final int HOUSES = 5;
    /** Larger, so it often does not fit. */
    private static final int FIELDS = 10;

    private VillageHouses() {
    }

    public static ResourceLocation house(String style) {
        return structure(style, "alchemist_house");
    }

    public static ResourceLocation field(String style) {
        return structure(style, "herb_field");
    }

    private static ResourceLocation structure(String style, String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "village/" + style + "/" + name);
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Registry<StructureTemplatePool> pools = event.getServer().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String style : STYLES) {
            StructureTemplatePool pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + style + "/houses"));
            if (pool != null) {
                add(pool, house(style), HOUSES);
                add(pool, field(style), FIELDS);
            }
        }
    }

    private static void add(StructureTemplatePool pool, ResourceLocation structure, int weight) {
        StructurePoolElement house = StructurePoolElement.single(structure.toString()).apply(StructureTemplatePool.Projection.RIGID);
        List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(pool.rawTemplates);
        raw.add(Pair.of(house, weight));
        pool.rawTemplates = raw;
        for (int i = 0; i < weight; i++) {
            pool.templates.add(house);
        }
    }
}
