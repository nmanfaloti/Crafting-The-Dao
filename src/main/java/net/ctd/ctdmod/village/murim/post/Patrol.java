package net.ctd.ctdmod.village.murim.post;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.minecraft.core.BlockPos;

/** From one door to the next, all around the village. */
final class Patrol implements Post {
    /** How long they have from one to the next, in ticks. */
    private static final int LEG = 600;
    /** Two patrols are this far from each other, in doors. */
    private static final int BETWEEN = 5;

    @Override
    public Optional<BlockPos> place(Station at) {
        Optional<BlockPos> middle = at.village().bounds().map(box -> box.getCenter());
        List<BlockPos> doors = at.village().houses().stream().map(house -> house.before(0)).sorted(Comparator.comparingDouble(door -> Math.atan2(door.getZ() - middle.get().getZ(), door.getX() - middle.get().getX()))).toList();
        if (doors.isEmpty()) {
            return Optional.empty();
        }
        int now = (int) ((at.level().getGameTime() / LEG + (long) at.number() * BETWEEN) % doors.size());
        // The next one where one can stand
        return IntStream.range(0, doors.size()).mapToObj(i -> Rooms.stand(at.level(), doors.get((now + i) % doors.size()))).flatMap(Optional::stream).findFirst();
    }

    @Override
    public void hold(Station at) {
    }
}
