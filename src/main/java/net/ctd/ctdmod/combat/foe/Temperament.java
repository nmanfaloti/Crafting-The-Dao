package net.ctd.ctdmod.combat.foe;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import net.minecraft.util.StringRepresentable;

/** How a cultivator likes to fight, whatever they are worth: it bends what their {@link DuelSkill} tells. */
public enum Temperament implements StringRepresentable {
    /** Nothing in particular. */
    EVEN(1, 0, 1, 0, 0, 0, 0, false),
    /** Hardly breathes, and would rather strike than defend. */
    AGGRESSIVE(0.5f, 2, 0.6f, 0, 0.35f, 0, 0, false),
    /** Waits behind their weapon for the mistake of the other. */
    PATIENT(2, 0, 1.2f, 0.35f, 0, 0, 0.7f, true),
    /** Starts blows that never come. */
    CUNNING(1, 0, 1, 0, 0, 0.45f, 0.2f, false);

    public static final EnumCodec<Temperament> CODEC = StringRepresentable.fromEnum(Temperament::values);
    /** Those that chance gives. */
    static final List<Temperament> MARKED = Stream.of(values()).filter(one -> one != EVEN).toList();

    /** How many times longer they rest between two attacks. */
    final float breath;
    /** More blows in a row. */
    final int more;
    /** How many times more often they defend. */
    final float defends;
    /** What they add to the chances of their skill to strike back, and to go on with their own blows. */
    final float ripostes;
    final float presses;
    /** Chance that an attack starts with a blow that never comes. */
    final float feints;
    /** Chance to come at once upon someone who struck the void. */
    final float punishes;
    /** Whether they rest on guard. */
    final boolean waits;

    Temperament(float breath, int more, float defends, float ripostes, float presses, float feints, float punishes, boolean waits) {
        this.breath = breath;
        this.more = more;
        this.defends = defends;
        this.ripostes = ripostes;
        this.presses = presses;
        this.feints = feints;
        this.punishes = punishes;
        this.waits = waits;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
