package net.ctd.ctdmod.formation.extermination;

import java.util.List;
import java.util.Locale;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** The gates of the Extermination of Immortals, in the order of {@link FormationShape#runeSlots()}. */
public enum SwordGate {
    /** North: hurts. */
    SLAYING,
    /** East: slows down and keeps from teleporting. */
    TRAPPING,
    /** South: goes through the armour. */
    PIERCING,
    /** West: finishes the wounded. */
    EXECUTING;

    private final String tag = name().toLowerCase(Locale.ROOT);

    public static final List<SwordGate> ALL = List.of(values());

    /** The block under its sword. */
    BlockPos placeIn(FormationShape shape) {
        return shape.runeSlots().get(ordinal());
    }

    /** What the sword went through. */
    public SwordState stateOf(ActiveFormation formation) {
        return SwordState.of(formation, this);
    }

    /** Whether its sword does something to the enemies. Runes can keep it for some time after it fell. */
    boolean isActing(ActiveFormation formation, long time) {
        SwordState state = stateOf(formation);
        return state.isStanding(time) || time < state.fellAt() + CTDMobEffects.ticks(
                formation.runes().change(RuneValues.LINGER, 0, formation.efficiency()));
    }

    Component displayName() {
        return Component.translatable("sword_gate.ctdmod." + tag());
    }

    String tag() {
        return tag;
    }
}
