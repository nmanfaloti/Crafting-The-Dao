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
 * Adds the alchemist's house to the houses villages can be built with. Pools have no data format to add to them,
 * and replacing the files would undo what other mods add. The houses come from {@code tools/village/alchemist_house.py}.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class VillageHouses {
    /** Kinds of villages, each with its own {@code structure/village/<style>/alchemist_house.nbt}. */
    public static final List<String> STYLES = List.of("plains", "desert", "savanna", "snowy", "taiga");
    /** Out of the 70 to 90 of all the houses of a village. */
    private static final int WEIGHT = 5;

    private VillageHouses() {
    }

    public static ResourceLocation house(String style) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "village/" + style + "/alchemist_house");
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Registry<StructureTemplatePool> pools = event.getServer().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String style : STYLES) {
            StructureTemplatePool pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + style + "/houses"));
            if (pool != null) {
                add(pool, StructurePoolElement.single(house(style).toString()).apply(StructureTemplatePool.Projection.RIGID));
            }
        }
    }

    private static void add(StructureTemplatePool pool, StructurePoolElement house) {
        List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(pool.rawTemplates);
        raw.add(Pair.of(house, WEIGHT));
        pool.rawTemplates = raw;
        for (int i = 0; i < WEIGHT; i++) {
            pool.templates.add(house);
        }
    }
}
