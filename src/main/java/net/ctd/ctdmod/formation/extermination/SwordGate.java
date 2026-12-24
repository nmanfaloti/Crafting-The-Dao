package net.ctd.ctdmod.formation.extermination;

import java.util.List;
import java.util.Locale;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationShape;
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

    public static final List<SwordGate> ALL = List.of(values());

    /** The block under its sword. */
    BlockPos placeIn(FormationShape shape) {
        return shape.runeSlots().get(ordinal());
    }

    /** What the sword went through. */
    public SwordState stateOf(ActiveFormation formation) {
        return SwordState.of(formation, this);
    }

    Component displayName() {
        return Component.translatable("sword_gate.ctdmod." + tag());
    }

    String tag() {
        return name().toLowerCase(Locale.ROOT);
    }
}
