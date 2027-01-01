package net.ctd.ctdmod.village.murim.notable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/** Where someone is in a building, or before it. */
public enum Spot implements StringRepresentable {
    /** Behind the counter: on the side that is far from the door. */
    COUNTER("counter") {
        @Override
        Optional<Place> in(ServerLevel level, Village village, House house) {
            BlockPos door = house.before(0);
            return village.watch().rooms(level, house).counters().stream().filter(counter -> counter.getY() <= house.ground() + LOW)
                    .flatMap(counter -> Direction.Plane.HORIZONTAL.stream().map(counter::relative).filter(at -> Rooms.isRoom(level, at)).map(at -> new Place(at, Optional.of(Vec3.atCenterOf(counter)), false)))
                    .max(Comparator.<Place>comparingInt(place -> place.at().distManhattan(door)).thenComparing(Place::at));
        }
    },
    /** One that nobody uses, or the first one: they leave it to a player. */
    SEAT("seat") {
        @Override
        Optional<Place> in(ServerLevel level, Village village, House house) {
            List<BlockPos> seats = village.watch().rooms(level, house).seats();
            return seats.stream().filter(seat -> Seat.isFree(level, seat)).findFirst().map(seat -> new Place(seat, Optional.empty(), true)).or(() -> DOOR.in(level, village, house));
        }
    },
    /** Beside the way in, looking at the street. */
    DOOR("door") {
        @Override
        Optional<Place> in(ServerLevel level, Village village, House house) {
            List<BlockPos> places = ASIDES.stream().flatMap(aside -> Rooms.stand(level, house.before(aside)).stream()).toList();
            // not on what the neighbours sell
            return places.stream().filter(at -> village.houses().stream().noneMatch(other -> other.box().isInside(at))).findFirst().or(() -> places.stream().findFirst()).map(there -> new Place(there, Optional.of(Vec3.atCenterOf(there.relative(house.front(), FAR))), false));
        }
    };

    /** How high over the ground the counter for the guests may be. */
    private static final int LOW = 2;
    /** From the middle of the way in, the best first. */
    private static final List<Integer> ASIDES = List.of(3, -3, 4, -4, 2, -2, 5, -5, 0);
    private static final int FAR = 3;
    static final Codec<Spot> CODEC = StringRepresentable.fromEnum(Spot::values);

    /** @param faces what they look at when nobody is there */
    public record Place(BlockPos at, Optional<Vec3> faces, boolean isSeat) {
    }

    private final String name;

    Spot(String name) {
        this.name = name;
    }

    /** Nothing while the building is not all there. */
    abstract Optional<Place> in(ServerLevel level, Village village, House house);

    /** In the first of these buildings that is there. */
    static Optional<Place> of(ServerLevel level, Village village, Notable.Stay stay) {
        return stay.kinds().stream().flatMap(kind -> village.houses(List.of(kind)).findFirst().stream()).findFirst()
                .filter(house -> level.hasChunksAt(house.box().minX(), house.box().minZ(), house.box().maxX(), house.box().maxZ())).flatMap(house -> stay.spot().in(level, village, house));
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
