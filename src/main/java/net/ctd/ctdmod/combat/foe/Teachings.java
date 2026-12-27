package net.ctd.ctdmod.combat.foe;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.skill.Skill;

/** The arts of Qi that someone knows, and how often they use them. */
@FunctionalInterface
public interface Teachings {
    List<Skill> arts();

    /** Their own rhythm, for those whose duel is a fight of its own. */
    default Optional<Flow> flow() {
        return Optional.empty();
    }

    /** Ticks between two. */
    default int rest(DuelSkill skill) {
        return skill.artRest;
    }
}
