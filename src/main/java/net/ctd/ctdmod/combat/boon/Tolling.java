package net.ctd.ctdmod.combat.boon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.minecraft.world.entity.LivingEntity;

/** A bell of Qi stands around them: the blows that come do nothing to them, and whoever gives one receives it. */
public final class Tolling extends Boon {
    public static final String KEY = "tolling";

    private final int again;
    private final Consumer<LivingEntity> back;
    /** What was left of it when it last struck each of them. */
    private final Map<Integer, Integer> answered = new HashMap<>();
    private int tolls;

    /** @param again ticks from one answer to the next for the same one: the blows between them are still stopped @param back gives a blow back */
    public Tolling(int ticks, int again, Consumer<LivingEntity> back) {
        super(KEY, ticks);
        this.again = again;
        this.back = back;
    }

    @Override
    public int charge() {
        return tolls;
    }

    /** A golden blow goes through it, as through any guard. */
    @Override
    public boolean absorbs(Incoming blow) {
        return left() > 0 && blow.signal() != Signal.GOLD;
    }

    @Override
    public void absorbed(Fighter fighter, Incoming blow) {
        LivingEntity giver = blow.attacker();
        if (giver == null || answered.containsKey(giver.getId()) && answered.get(giver.getId()) - left() < again) {
            return;
        }
        answered.put(giver.getId(), left());
        tolls++;
        CombatSync.boon(fighter, this);
        back.accept(giver);
    }

    /** It does not come from their weapon: they may put it away. */
    @Override
    public boolean needsStyle() {
        return false;
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }
}
