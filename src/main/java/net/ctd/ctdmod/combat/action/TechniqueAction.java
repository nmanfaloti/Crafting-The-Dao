package net.ctd.ctdmod.combat.action;

import java.util.List;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.world.entity.LivingEntity;

/** Rushes through whoever stands ahead. They are cut an instant after: it can only be dodged. */
public final class TechniqueAction extends CombatAction {
    private final TechniqueProfile profile;
    private List<LivingEntity> crossed = List.of();

    public TechniqueAction(TechniqueProfile profile) {
        this.profile = profile;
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
            crossed = Blows.across(fighter, profile.distance(), profile.wide());
        }
        if (age >= from && age <= to) {
            fighter.rush(profile.distance() / (to - from + 1));
        } else if (age == to + 1) {
            fighter.rush(0);
        }
        if (age == profile.strike() && decides) {
            StrikeAction blow = new StrikeAction(profile.blow(), Signal.GOLD, StrikeAction.Hold.NONE, 1, 0);
            crossed.forEach(target -> Blows.cut(fighter, blow, target));
        }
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
