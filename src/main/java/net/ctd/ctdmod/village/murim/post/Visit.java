package net.ctd.ctdmod.village.murim.post;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.minecraft.core.BlockPos;

/** Of someone passing by: at the inn until the morning, then away. */
final class Visit implements Post {
    private static final List<String> INNS = List.of("inn", "large_inn", "great_inn");

    @Override
    public Optional<BlockPos> place(Station at) {
        if (!isOver(at)) {
            return at.village().houses(INNS).findFirst().flatMap(inn -> {
                List<BlockPos> seats = at.village().watch().rooms(at.level(), inn).seats();
                BlockPos own = at.one().getVehicle() instanceof Seat seat ? seat.blockPosition() : null;
                return Optional.ofNullable(own).or(() -> seats.stream().filter(seat -> Seat.isFree(at.level(), seat)).findFirst()).or(() -> Rooms.stand(at.level(), inn.before(0)));
            });
        }
        if (Newcomers.isUnseen(at.level(), at.one().blockPosition(), VillageLife.of(at.level().registryAccess()).newcomers().unseen())) {
            at.one().discard();
            return Optional.empty();
        }
        return at.village().houses(Posts.GATES).findFirst().flatMap(gate -> Rooms.stand(at.level(), gate.before(0)));
    }

    private static boolean isOver(Station at) {
        return !VillageLife.of(at.level().registryAccess()).guests().isTime(at.time());
    }

    @Override
    public void hold(Station at) {
        if (!isOver(at)) {
            place(at).ifPresent(seat -> Seat.rest(at.one(), seat));
        }
    }
}
