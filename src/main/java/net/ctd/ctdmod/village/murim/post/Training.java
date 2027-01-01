package net.ctd.ctdmod.village.murim.post;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.minecraft.core.BlockPos;

/** In rows in the court of the dojo, all strike the same blow at the same time. */
final class Training implements Post {
    /** Between two blows, in ticks. */
    private static final int BEAT = 30;
    /** They are not all looked at in the same tick. */
    private static final int TOGETHER = 4;

    @Override
    public Optional<BlockPos> place(Station at) {
        Optional<House> dojo = Posts.dojo(at.village());
        List<BlockPos> court = dojo.map(house -> at.village().watch().rooms(at.level(), house).court()).orElse(List.of());
        return court.isEmpty() ? dojo.flatMap(house -> Rooms.stand(at.level(), house.before(at.number()))) : Optional.of(court.get(at.number() % court.size()));
    }

    @Override
    public void hold(Station at) {
        Posts.dojo(at.village()).ifPresent(dojo -> Posts.face(at.one(), dojo.front()));
        Fighter fighter = Fighter.of(at.one());
        long now = at.level().getGameTime();
        if (now % BEAT < TOGETHER && fighter.action() == null && fighter.isFree()) {
            List<StrikeProfile> strikes = fighter.rules().strikes();
            fighter.begin(StrikeAction.sudden(strikes.get((int) (now / BEAT % strikes.size()))));
        }
    }
}
