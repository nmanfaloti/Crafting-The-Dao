package net.ctd.ctdmod.combat.action;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Rushes through whoever stands ahead. They are cut an instant after: it can only be dodged. */
public final class TechniqueAction extends CombatAction {
    private final TechniqueProfile profile;
    private List<LivingEntity> crossed = List.of();
    /** Whom each of the blows around the rush has touched. */
    private final List<Set<Entity>> struck;

    public TechniqueAction(TechniqueProfile profile) {
        this.profile = profile;
        struck = profile.then().stream().<Set<Entity>>map(blow -> new HashSet<>()).toList();
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.once(fighter.style(), profile.blow().movement()), false);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        int from = profile.blow().from();
        int to = profile.blow().to();
        boolean decides = !fighter.body().level().isClientSide;
        if (age == from && decides) {
            crossed = Blows.across(fighter, profile.distance(), profile.wide(), profile.through());
        }
        if (age >= from && age <= to) {
            fighter.rush(profile.distance() / (to - from + 1), profile.through());
        } else if (age == to + 1) {
            fighter.rush(0, true);
        }
        if (age == profile.strike() && decides) {
            StrikeAction blow = golden(profile.blow());
            crossed.forEach(target -> Blows.cut(fighter, blow, target));
        }
        for (int i = 0; i < struck.size(); i++) {
            StrikeProfile blow = profile.then().get(i);
            if (age == blow.from()) {
                fighter.stepAhead(blow.step());
            }
            if (age >= blow.from() && age <= blow.to() && decides) {
                Blows.sweep(fighter, golden(blow), blow.sweepAt(age - blow.from()), blow.sweepAt(age - blow.from() + 1), struck.get(i));
            }
        }
    }

    private static StrikeAction golden(StrikeProfile blow) {
        return new StrikeAction(blow, Signal.GOLD, StrikeAction.Hold.NONE, 1, 0);
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= profile.blow().length();
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return age >= profile.blow().next();
    }

    /** What is asked before the rush is over is the finger that asked for it. */
    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return age > profile.blow().to();
    }

    @Override
    public float pace() {
        return 0;
    }
}
