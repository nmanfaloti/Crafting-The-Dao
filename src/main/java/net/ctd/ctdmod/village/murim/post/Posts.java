package net.ctd.ctdmod.village.murim.post;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** The posts by their name in {@code village_life}, and who has which one now. */
public final class Posts {
    public static final String DOJO = "dojo";
    public static final List<String> GATES = List.of("gate", "city_gate", "fort_gate", "postern", "fort_postern");
    public static final String VISIT = "visit";

    /** One is out of a gate this far from it, in blocks, and at it from this near. */
    private static final int OUT = 2;
    private static final int THERE = 4;

    private static final Map<String, Post> ALL = Map.of("training", new Training(), "guard", new Guard(), "patrol", new Patrol(), "rest", new Rest(), VISIT, new Visit());

    /** @param post what this one does at their station */
    public record Turn(Post post, Station station) {
    }

    private Posts() {
    }

    public static Optional<Post> get(String name) {
        return Optional.ofNullable(ALL.get(name));
    }

    /** All those who take turns move on by one from a shift to the next: the first post is never left. */
    public static Optional<Turn> of(ServerLevel level, Village village, WanderingCultivator one) {
        VillageLife.Rota rota = VillageLife.of(level.registryAccess()).rota();
        int time = (int) (level.getDayTime() % Level.TICKS_PER_DAY);
        Optional<String> own = one.getData(CTDAttachments.DUTY).post().or(() -> fixed(rota, one));
        List<WanderingCultivator> all = village.members(level);
        List<WanderingCultivator> others = all.stream().filter(member -> fixed(rota, member).isEmpty()).toList();
        if (own.isPresent()) {
            return get(own.get()).map(post -> new Turn(post, new Station(level, village, one, others.size() + Math.max(0, all.indexOf(one)), time)));
        }
        int place = others.indexOf(one);
        if (place < 0) {
            return Optional.empty();
        }
        int shift = rota.shift(time);
        List<String> posts = rota.shifts().get(shift).posts();
        int number = (int) ((place + shift + level.getDayTime() / Level.TICKS_PER_DAY) % others.size());
        return get(posts.get(number % posts.size())).map(post -> new Turn(post, new Station(level, village, one, number, time)));
    }

    private static Optional<String> fixed(VillageLife.Rota rota, WanderingCultivator one) {
        return one.member().map(SectMember::rank).map(rota.fixed()::get);
    }

    public static Optional<House> dojo(Village village) {
        return village.houses(List.of(DOJO)).findFirst();
    }

    /** Its walls are all around it: the way from one side of them to the other is by its gate. @return that, when it still has to be gone through */
    static Optional<BlockPos> gate(Village village, BlockPos from, BlockPos to) {
        Optional<House> dojo = dojo(village);
        if (dojo.isEmpty() || isIn(dojo.get(), from) == isIn(dojo.get(), to)) {
            return Optional.empty();
        }
        BlockPos gate = dojo.get().before(0).relative(dojo.get().front(), OUT);
        return isIn(dojo.get(), to) && gate.closerThan(from, THERE) ? Optional.empty() : Optional.of(gate);
    }

    private static boolean isIn(House house, BlockPos at) {
        return house.box().isInside(at.atY(house.box().getCenter().getY()));
    }

    static void face(WanderingCultivator one, Direction way) {
        one.setYRot(way.toYRot());
        one.setYBodyRot(way.toYRot());
        one.setYHeadRot(way.toYRot());
    }
}
