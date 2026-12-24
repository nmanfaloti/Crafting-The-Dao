package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Applies to harvests and farmland what the runes of a formation bring them, and teaches its owner. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HarvestHandler {
    /** Plants that give more once they are grown. Those that can be put back at once would give items for ever. */
    private static final TagKey<Block> HARVESTED = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "harvested_crops"));

    private HarvestHandler() {
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        List<ItemEntity> drops = event.getDrops();
        // Once grown, they do not need random ticks any more
        if (drops.isEmpty() || !event.getState().is(HARVESTED) || event.getState().isRandomlyTicking()) {
            return;
        }
        RandomSource random = event.getLevel().getRandom();
        if (random.nextFloat() < chance(event.getLevel(), event.getPos(), RuneValues.HARVEST_CHANCE)) {
            Util.getRandom(drops, random).getItem().grow(1);
        }
        if (event.getBreaker() instanceof Player) {
            FormationManager.at(event.getLevel(), event.getPos().getCenter()).stream()
                    .filter(formation -> formation.formation().effect() instanceof EternalSpringEffect)
                    .forEach(ActiveFormation::onUsed);
        }
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && level.getRandom().nextFloat() < chance(level, event.getPos(), RuneValues.FARMLAND_CHANCE)) {
            event.setCanceled(true);
        }
    }

    /** The best chance given by the formations of a place. */
    private static float chance(ServerLevel level, BlockPos pos, ResourceLocation value) {
        Optional<ActiveFormation> best = FormationManager.strongestAt(level, pos.getCenter(),
                formation -> chance(formation, value));
        return best.map(formation -> chance(formation, value)).orElse(0f);
    }

    private static float chance(ActiveFormation formation, ResourceLocation value) {
        return formation.runes().change(value, 0, formation.efficiency());
    }
}
