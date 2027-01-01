package net.ctd.ctdmod.village.murim.post;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;

/** At the dojo: seated by day, asleep at night. */
final class Rest implements Post {
    private static final int DUSK = 13000;
    private static final int DAWN = 23000;

    @Override
    public Optional<BlockPos> place(Station at) {
        Optional<Rooms> rooms = Posts.dojo(at.village()).map(dojo -> at.village().watch().rooms(at.level(), dojo));
        boolean isNight = at.time() >= DUSK && at.time() < DAWN;
        return rooms.map(there -> isNight && !there.beds().isEmpty() ? there.beds() : there.seats()).flatMap(places -> own(places, at.number()));
    }

    private static Optional<BlockPos> own(List<BlockPos> places, int number) {
        return places.isEmpty() ? Optional.empty() : Optional.of(places.get(number % places.size()));
    }

    @Override
    public void hold(Station at) {
        place(at).ifPresent(place -> {
            if (!(at.level().getBlockState(place).getBlock() instanceof BedBlock)) {
                Seat.rest(at.one(), place);
            } else if (!at.one().isSleeping() && !at.level().getBlockState(place).getValue(BedBlock.OCCUPIED)) {
                at.one().startSleeping(place);
            }
        });
    }
}
