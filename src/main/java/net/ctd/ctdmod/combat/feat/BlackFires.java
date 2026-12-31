package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.BlackFirePayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The black fires that fighters left on the ground, on the server. They burn the enemies of their author, until they go out or are claimed. */
public final class BlackFires {
    /** The oldest one goes out when there are more than this. */
    public static final int MOST = 14;
    private static final int EVERY = 10;
    private static final double HIGH = 2.5;
    private static final double SEEN = 64;
    private static final Map<LivingEntity, List<Fire>> ALL = new WeakHashMap<>();
    private static int numbers;

    private BlackFires() {
    }

    private static final class Fire {
        private final int number = numbers++;
        private final Vec3 place;
        private final float radius;
        private final StrikeAction burn;
        private int left;

        private Fire(Vec3 place, float radius, StrikeAction burn, int lasts) {
            this.place = place;
            this.radius = radius;
            this.burn = burn;
            left = lasts;
        }
    }

    /** How many of an author still burn. */
    public static int of(LivingEntity author) {
        return ALL.getOrDefault(author, List.of()).size();
    }

    static void light(Fighter fighter, Vec3 place, float radius, StrikeAction burn, int lasts) {
        LivingEntity body = fighter.body();
        List<Fire> own = ALL.computeIfAbsent(body, one -> new ArrayList<>());
        boolean first = own.isEmpty();
        while (own.size() >= MOST) {
            tell(body, own.removeFirst(), 0);
        }
        Fire fire = new Fire(place, radius, burn, lasts);
        own.add(fire);
        tell(body, fire, lasts);
        if (first) {
            Ongoing.start(body, () -> burn(fighter, own));
        }
    }

    private static boolean burn(Fighter fighter, List<Fire> own) {
        own.removeIf(fire -> --fire.left <= 0);
        // whoever stands in two of them burns once
        Set<LivingEntity> burnt = new HashSet<>();
        for (Fire fire : own) {
            if (fire.left % EVERY == 0) {
                Blows.around(fighter, fire.place, fire.radius, HIGH).stream().filter(burnt::add).forEach(target -> Blows.shoot(fighter, fire.burn, target));
            }
        }
        return !own.isEmpty();
    }

    /** All of them run back to their author, through whoever is on their way. @return how many */
    static int claim(Fighter fighter, StrikeAction blow, float half) {
        LivingEntity body = fighter.body();
        List<Fire> own = ALL.get(body);
        if (own == null) {
            return 0;
        }
        int count = own.size();
        Set<LivingEntity> struck = new HashSet<>();
        for (Fire fire : own) {
            Vec3 line = body.position().subtract(fire.place).multiply(1, 0, 1);
            Vec3 middle = fire.place.lerp(body.position(), 0.5);
            for (LivingEntity target : Blows.near(fighter, middle, line.length() / 2 + half + 1)) {
                if (away(target.position(), fire.place, line) <= half + target.getBbWidth() / 2 && struck.add(target)) {
                    target.invulnerableTime = 0;
                    Blows.shoot(fighter, blow, target);
                }
            }
            tell(body, fire, BlackFirePayload.CLAIMED);
        }
        own.clear();
        return count;
    }

    private static double away(Vec3 at, Vec3 from, Vec3 line) {
        Vec3 off = at.subtract(from).multiply(1, 0, 1);
        double along = line.lengthSqr() < 1e-4 ? 0 : Mth.clamp(off.dot(line) / line.lengthSqr(), 0, 1);
        return off.subtract(line.scale(along)).length();
    }

    private static void tell(LivingEntity body, Fire fire, int left) {
        CTDNetworking.sendNear((ServerLevel) body.level(), fire.place, SEEN, new BlackFirePayload(body.getId(), fire.number, fire.place, fire.radius, left));
    }
}
