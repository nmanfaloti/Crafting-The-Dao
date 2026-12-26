package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.effect.HarvestHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/** Autumn: the ripe plants are harvested and put back, with a larger harvest. It looks around all the time. */
final class AutumnHarvest implements FusionTicker {
    /** Ticks between two sections of the zones. */
    private static final int SEARCH_INTERVAL = 5;

    private final Fusion fusion;
    private final FourSeasonsPower power;
    private ZoneSections sections;

    AutumnHarvest(Fusion fusion, FourSeasonsPower power) {
        this.fusion = fusion;
        this.power = power;
        sections = new ZoneSections(fusion.zones());
    }

    @Override
    public void tick(ServerLevel level) {
        if (level.getGameTime() % SEARCH_INTERVAL != 0) {
            return;
        }
        if (sections.left() == 0) {
            sections = new ZoneSections(fusion.zones());
        }
        List<BlockPos> ripe = new ArrayList<>();
        sections.search(level, HarvestHandler::isRipe, ripe::add);
        if (ripe.isEmpty()) {
            return;
        }
        ripe.forEach(pos -> HarvestHandler.harvest(level, pos, power.harvest()));
        level.playSound(null, ripe.getFirst(), SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1, 0.8f);
        fusion.show(level, ripe.get(ripe.size() / 2).getCenter(), FourSeasonsPower.ACT_HARVEST);
        fusion.first().onUsed();
        fusion.second().onUsed();
    }
}
