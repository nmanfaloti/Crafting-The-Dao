package net.ctd.ctdmod.combat.foe;

import net.ctd.ctdmod.combat.Signal;
import net.minecraft.util.RandomSource;

/** All that decides of how a cultivator fights at this moment. @param roused whether they have lit their weapon and hold nothing back: see {@link RouseAction} */
public record DuelTraits(DuelSkill skill, Temperament temperament, boolean roused) {
    /** Someone roused breathes that much less, and announces that many more blows. */
    private static final float BREATH = 0.5f;
    private static final float ANNOUNCES = 1.4f;

    /** Ticks of rest between two attacks, more or less. */
    int rest() {
        return Math.max(1, Math.round(skill.rest * temperament.breath * (roused ? BREATH : 1)));
    }

    int combo(RandomSource random) {
        return skill.combo(random) + temperament.more;
    }

    Signal signal(RandomSource random) {
        return skill.signal(random, roused ? ANNOUNCES : 1);
    }

    float deflects() {
        return skill.deflects * temperament.defends;
    }

    float guards() {
        return skill.guards * temperament.defends;
    }

    float dodges() {
        return skill.dodges * temperament.defends;
    }

    float ripostes() {
        return skill.ripostes + temperament.ripostes;
    }

    float presses() {
        return skill.presses + temperament.presses;
    }
}
