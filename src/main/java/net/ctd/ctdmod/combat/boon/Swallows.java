package net.ctd.ctdmod.combat.boon;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SwallowPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Swallows of light around someone. Some of them answer each blow avoided at the last moment; at the end, all of them dive. */
public final class Swallows extends Boon {
    public static final String KEY = "swallows";
    /** Ticks for one to reach whom it dives on, and between two of them. */
    public static final int FLIGHT = 6;
    public static final int EACH = 2;
    /** How far they are seen from, in blocks. */
    private static final double SEEN = 64;

    private record Flying(LivingEntity target, StrikeProfile cut, int[] left) {
    }

    private final SwallowsProfile profile;
    private final List<Flying> flying = new ArrayList<>();

    Swallows(SwallowsProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    @Override
    public int charge() {
        return profile.flock();
    }

    @Override
    public void avoided(Fighter fighter, @Nullable LivingEntity attacker) {
        LivingEntity target = attacker != null && attacker.isAlive() ? attacker : Blows.enemies(fighter, profile.reach()).stream().findFirst().orElse(null);
        if (target != null && left() > 0) {
            launch(fighter, List.of(target), profile.volley(), profile.cut());
        }
    }

    @Override
    protected void ends(Fighter fighter) {
        if (decides(fighter)) {
            List<LivingEntity> targets = Blows.enemies(fighter, profile.reach());
            if (!targets.isEmpty()) {
                launch(fighter, targets, profile.flock(), profile.dive());
            }
        }
    }

    /** One after the other, each on the next target. */
    private void launch(Fighter fighter, List<LivingEntity> targets, int count, StrikeProfile cut) {
        LivingEntity body = fighter.body();
        List<Integer> each = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            LivingEntity target = targets.get(i % targets.size());
            flying.add(new Flying(target, cut, new int[] {FLIGHT + i * EACH}));
            each.add(target.getId());
        }
        CTDNetworking.sendNear((ServerLevel) body.level(), body.position(), SEEN, new SwallowPayload(body.getId(), each));
    }

    @Override
    protected void tick(Fighter fighter) {
        for (Flying one : List.copyOf(flying)) {
            if (--one.left[0] <= 0) {
                flying.remove(one);
                Blows.cut(fighter, StrikeAction.sudden(one.cut, Signal.GOLD), one.target);
            }
        }
    }

    @Override
    public boolean isOver() {
        return super.isOver() && flying.isEmpty();
    }
}
