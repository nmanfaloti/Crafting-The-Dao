package net.ctd.ctdmod.village.murim.post;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.minecraft.core.BlockPos;

/** Beside the door of the dojo or a gate of the village, and looks at who comes. */
final class Guard implements Post {
    /** From the middle of the door, in blocks. */
    private static final int ASIDE = 3;

    private record Door(House house, int aside) {
    }

    /** One on each side of the dojo, then of each gate. */
    private static Optional<Door> door(Station at) {
        List<House> doors = new ArrayList<>(Posts.dojo(at.village()).stream().toList());
        at.village().houses(Posts.GATES).forEach(doors::add);
        if (doors.isEmpty()) {
            return Optional.empty();
        }
        int number = at.number() % (2 * doors.size());
        return Optional.of(new Door(doors.get(number % doors.size()), number < doors.size() ? ASIDE : -ASIDE));
    }

    @Override
    public Optional<BlockPos> place(Station at) {
        // Something may be there: a little nearer to the door then
        return door(at).flatMap(door -> IntStream.range(0, ASIDE).mapToObj(nearer -> Rooms.stand(at.level(), door.house().before(door.aside() - nearer * Integer.signum(door.aside())))).flatMap(Optional::stream).findFirst());
    }

    @Override
    public void hold(Station at) {
        door(at).ifPresent(door -> Posts.face(at.one(), door.house().front()));
    }
}
