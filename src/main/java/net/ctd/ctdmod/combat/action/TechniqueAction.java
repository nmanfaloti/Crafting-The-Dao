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
import net.ctd.ctdmod.combat.style.Tremor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Rushes through whoever stands ahead. They are cut an instant after: it can only be dodged. */
public final class TechniqueAction extends CombatAction {
    private final TechniqueProfile profile;
    private int wait;
    private List<LivingEntity> crossed = List.of();
    /** Whom each of the blows around the rush has touched. */
    private final List<Set<Entity>> struck;
    /** Whom the ground has touched, when no blow follows the rush. */
    private final Set<Entity> shaken = new HashSet<>();

    public TechniqueAction(TechniqueProfile profile) {
        this(profile, 0);
    }

    /** @param wait ticks it is held for, gathered and announced, for the opponent to see it come */
    public TechniqueAction(TechniqueProfile profile, int wait) {
        this.profile = profile;
        this.wait = wait;
        struck = profile.then().stream().<Set<Entity>>map(blow -> new HashSet<>()).toList();
    }

    /** When it first touches, in ticks. */
    public int first() {
        return profile.then().stream().mapToInt(StrikeProfile::from).reduce(profile.blow().from(), Math::min);
    }

    /** How far it is dangerous, in blocks. */
    public float reach() {
        return profile.distance() + profile.blow().reach() / 2;
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(new CombatCue(fighter.style(), profile.blow().movement(), CombatCue.STANCE, wait > 0, wait > 0 ? Signal.GOLD : Signal.NONE), false);
    }

    @Override
    public void tick(Fighter fighter) {
        if (wait > 0 && age + 1 >= first()) {
            if (--wait == 0) {
                fighter.show(CombatCue.release(fighter.style()), false);
            }
            return;
        }
        super.tick(fighter);
        int from = profile.blow().from();
        int to = profile.blow().to();
        boolean decides = !fighter.body().level().isClientSide;
        if (age == from) {
            profile.boon().ifPresent(boon -> fighter.grant(boon.begin()));
        }
        if (age == from && decides) {
            crossed = Blows.across(fighter, profile.distance(), profile.wide(), profile.through());
        }
        if (age >= from && age <= to) {
            fighter.rush(profile.distance() / (to - from + 1), profile.through());
        } else if (age == to + 1) {
            fighter.rush(0, true);
        }
        if (decides) {
            profile.blow().release(fighter, golden(profile.blow()).touching(crossed), age);
            for (int i = 0; i < struck.size(); i++) {
                profile.then().get(i).release(fighter, golden(profile.then().get(i)).touching(struck.get(i)), age);
            }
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
        for (Tremor tremor : profile.tremors()) {
            if (age == tremor.at() && decides) {
                Blows.shake(fighter, golden(profile.blow().with(tremor.posture(), tremor.force())).asTremor(), tremor, struck.isEmpty() ? shaken : struck.getLast());
            }
        }
    }

    private static StrikeAction golden(StrikeProfile blow) {
        return StrikeAction.sudden(blow, Signal.GOLD);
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
