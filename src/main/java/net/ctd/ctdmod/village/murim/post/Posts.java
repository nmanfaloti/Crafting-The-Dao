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
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** The posts by their name in {@code village_life}, and who has which one now. */
public final class Posts {
    public static final String DOJO = "dojo";
    public static final List<String> GATES = List.of("gate", "city_gate", "fort_gate", "postern", "fort_postern");
    public static final String VISIT = "visit";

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
        List<WanderingCultivator> others = village.members(level).stream().filter(member -> fixed(rota, member).isEmpty()).toList();
        if (own.isPresent()) {
            return get(own.get()).map(post -> new Turn(post, new Station(level, village, one, others.size() + Math.max(0, village.members(level).indexOf(one)), time)));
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

    static void face(WanderingCultivator one, Direction way) {
        one.setYRot(way.toYRot());
        one.setYBodyRot(way.toYRot());
        one.setYHeadRot(way.toYRot());
    }
}
