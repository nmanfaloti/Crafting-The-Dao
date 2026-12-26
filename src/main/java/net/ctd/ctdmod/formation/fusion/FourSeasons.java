package net.ctd.ctdmod.formation.fusion;

import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Changes the season of a running {@link FourSeasonsPower}, and lets each one do its work. */
final class FourSeasons implements FusionTicker {
    private final Fusion fusion;
    private final FourSeasonsPower power;
    @Nullable
    private FourSeasonsPower.Now now;
    private FusionTicker work = level -> { };

    FourSeasons(Fusion fusion, FourSeasonsPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void tick(ServerLevel level) {
        if (now == null) { // It goes on with the one that was saved
            now = FourSeasonsPower.nowIn(fusion.data()).orElse(null);
            if (now == null) {
                begin(level, Season.SPRING);
            } else {
                work = workOf(now);
            }
        }
        if (level.getGameTime() - now.since() >= (long) power.seasonSeconds() * SharedConstants.TICKS_PER_SECOND) {
            begin(level, now.season().next());
        }
        work.tick(level);
    }

    private void begin(ServerLevel level, Season season) {
        work.stop();
        now = new FourSeasonsPower.Now(season, level.getGameTime());
        fusion.setData(now.save());
        work = workOf(now);
        Vec3 place = fusion.middle();
        level.playSound(null, place.x, place.y, place.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1,
                0.7f + 0.15f * season.ordinal());
    }

    private FusionTicker workOf(FourSeasonsPower.Now season) {
        return switch (season.season()) {
            case SPRING -> new SpringWave(fusion, power, season.since());
            case SUMMER -> new SummerHeat(fusion, power);
            case AUTUMN -> new AutumnHarvest(fusion, power);
            case WINTER -> new WinterFrost(fusion, power);
        };
    }

    @Override
    public void stop() {
        work.stop();
    }
}
