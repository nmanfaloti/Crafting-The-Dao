package net.ctd.ctdmod.combat.feat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SealedCutPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** The cuts that fighters left on others and that are not open yet, on the server. Those of one author on one target open together, as a single wound. */
public final class SealedCuts {
    /** More than this on someone, and the last ones are only as good as nothing. */
    public static final int MOST = 8;
    private static final double SEEN = 64;
    private static final Map<LivingEntity, Map<LivingEntity, Wound>> ALL = new WeakHashMap<>();

    private SealedCuts() {
    }

    private static final class Wound {
        private StrikeAction blow;
        private int count;
        private int left;
        private float posture;
        private float force;
    }

    /** How many of an author wait on someone. */
    public static int on(LivingEntity author, LivingEntity target) {
        Wound wound = ALL.getOrDefault(author, Map.of()).get(target);
        return wound == null ? 0 : wound.count;
    }

    static void add(Fighter fighter, LivingEntity target, StrikeAction blow, int lasts, float posture, float force) {
        LivingEntity body = fighter.body();
        Map<LivingEntity, Wound> own = ALL.computeIfAbsent(body, one -> new HashMap<>());
        Wound wound = own.get(target);
        boolean first = wound == null;
        if (first) {
            wound = new Wound();
            own.put(target, wound);
        }
        if (wound.count < MOST) {
            wound.count++;
            wound.posture += posture;
            wound.force += force;
        }
        wound.blow = blow;
        wound.left = lasts;
        tell(body, target, wound.count, lasts);
        if (first) {
            Wound waits = wound;
            Ongoing.start(body, () -> {
                if (own.get(target) != waits) {
                    return false;
                }
                if (!target.isAlive() || target.level() != body.level()) {
                    own.remove(target);
                    return false;
                }
                if (--waits.left > 0) {
                    return true;
                }
                open(fighter, target, own.remove(target));
                return false;
            });
        }
    }

    static void openAll(Fighter fighter) {
        Map<LivingEntity, Wound> own = ALL.remove(fighter.body());
        if (own == null) {
            return;
        }
        for (LivingEntity target : List.copyOf(own.keySet())) {
            Wound wound = own.remove(target);
            if (target.isAlive() && target.level() == fighter.body().level()) {
                open(fighter, target, wound);
            }
        }
    }

    private static void open(Fighter fighter, LivingEntity target, Wound wound) {
        tell(fighter.body(), target, wound.count, 0);
        // it opens on whoever was hurt an instant ago as well: the blade itself is long gone
        target.invulnerableTime = 0;
        Blows.shoot(fighter, wound.blow.flying(wound.posture, wound.force), target);
    }

    private static void tell(LivingEntity body, LivingEntity target, int count, int left) {
        CTDNetworking.sendNear((ServerLevel) body.level(), target.position(), SEEN, new SealedCutPayload(body.getId(), target.getId(), count, left));
    }
}
