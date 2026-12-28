package net.ctd.ctdmod.garden;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Two herbs that give a third one, once a spirit bee has brought the pollen of one to the other, whichever comes first. */
public record Crossing(CTDHerbs.Herb one, CTDHerbs.Herb other, CTDHerbs.Herb child) {
    public static final List<Crossing> ALL = List.of(
            new Crossing(CTDHerbs.GINSENG, CTDHerbs.MILLENNIAL_GINGER, CTDHerbs.DAWN_GINSENG),
            new Crossing(CTDHerbs.SPIRIT_DEW_GRASS, CTDHerbs.MOON_DATURA, CTDHerbs.MOON_DEW_LILY),
            new Crossing(CTDHerbs.SHADOW_MUSHROOM, CTDHerbs.HEARTBREAK_GRASS, CTDHerbs.BLOOD_LINGZHI));

    private boolean joins(BlockState pollen, BlockState herb) {
        return pollen.is(one.plant().get()) && herb.is(other.plant().get()) || pollen.is(other.plant().get()) && herb.is(one.plant().get());
    }

    /** Only herbs old enough to flower cross. */
    static boolean flowers(BlockState state) {
        return state.getBlock() instanceof HerbBlock && HerbBlock.years(state) >= HerbStage.MATURE.years();
    }

    static Optional<Crossing> of(BlockState pollen, BlockState herb) {
        return flowers(pollen) && flowers(herb) ? ALL.stream().filter(crossing -> crossing.joins(pollen, herb)).findFirst() : Optional.empty();
    }

    /** The closest herb that this pollen can cross with. */
    public static Optional<BlockPos> mate(BlockGetter level, BlockPos from, BlockState pollen) {
        return flowers(pollen) ? BlockPos.findClosestMatch(from, GardenSettings.REACH, GardenSettings.REACH / 2, near -> of(pollen, level.getBlockState(near)).isPresent())
                : Optional.empty();
    }

    /** Pollen is laid on an herb. The sprout needs a free spirit soil close by, whose Qi it drinks. */
    public static boolean pollinate(ServerLevel level, BlockPos herb, BlockState pollen, RandomSource random) {
        Optional<Crossing> crossing = of(pollen, level.getBlockState(herb));
        if (crossing.isEmpty() || random.nextFloat() >= GardenSettings.CROSSING) {
            return false;
        }
        BlockState sprout = crossing.get().child().plant().get().defaultBlockState();
        List<BlockPos> free = new ArrayList<>();
        int spread = GardenSettings.SPREAD;
        for (BlockPos near : BlockPos.betweenClosed(herb.offset(-spread, -1, -spread), herb.offset(spread, 1, spread))) {
            if (level.getBlockState(near).isAir() && SpiritSoilBlock.qi(level, near.below()) > 0 && sprout.canSurvive(level, near)) {
                free.add(near.immutable());
            }
        }
        if (free.isEmpty()) {
            return false;
        }
        BlockPos spot = free.get(random.nextInt(free.size()));
        level.setBlockAndUpdate(spot, sprout);
        SpiritSoilBlock.drink(level, spot.below());
        level.playSound(null, spot, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 1.3f);
        level.sendParticles(CTDParticles.HERB_MOTE.get(), spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.03);
        return true;
    }
}
