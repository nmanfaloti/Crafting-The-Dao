package net.ctd.ctdmod.combat.foe;

import java.util.Locale;

import net.ctd.ctdmod.combat.Signal;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** How well a cultivator fights: what they see coming, and how much they let their opponent breathe. Chances go from 0 to 1. */
public enum DuelSkill implements StringRepresentable {
    DISCIPLE(30, 1, 4, 30, 0.30f, 0.35f, 0.20f, 0, 0, 0.30f, 0.20f, 0.35f, 12, false),
    EXPERT(40, 1, 6, 16, 0.50f, 0.25f, 0.20f, 0.20f, 0.15f, 0.35f, 0.25f, 0.6f, 10, true),
    MASTER(60, 4, 8, 8, 0.62f, 0.14f, 0.22f, 0.85f, 0.75f, 0.35f, 0.25f, 0.8f, 8, true);

    public static final EnumCodec<DuelSkill> CODEC = StringRepresentable.fromEnum(DuelSkill::values);

    final int health;
    /** The fewest and the most blows in a row. */
    private final int least;
    private final int most;
    /** Ticks of rest between two attacks, more or less. */
    final int rest;
    final float deflects;
    final float guards;
    final float dodges;
    /** To strike back at once after a blow deflected or dodged. */
    final float ripostes;
    /** To go on with their own blows rather than defend. */
    final float presses;
    private final float reds;
    private final float golds;
    /** To push on the beat when weapons are locked. */
    final float rhythm;
    /** Ticks from the time the first blow of an attack is seen to when it falls. */
    final int warns;
    /** Whether they learned a style, with its technique. */
    final boolean learned;

    DuelSkill(int health, int least, int most, int rest, float deflects, float guards, float dodges, float ripostes, float presses, float reds, float golds, float rhythm, int warns, boolean learned) {
        this.health = health;
        this.least = least;
        this.most = most;
        this.rest = rest;
        this.deflects = deflects;
        this.guards = guards;
        this.dodges = dodges;
        this.ripostes = ripostes;
        this.presses = presses;
        this.reds = reds;
        this.golds = golds;
        this.rhythm = rhythm;
        this.warns = warns;
        this.learned = learned;
    }

    /** How many blows an attack is made of. */
    int combo(RandomSource random) {
        return least + random.nextInt(most - least + 1);
    }

    /** What an attack starts with. @param more how many times more often it is announced */
    Signal signal(RandomSource random, float more) {
        float draw = random.nextFloat() / more;
        return draw < golds ? Signal.GOLD : draw < golds + reds ? Signal.RED : Signal.PLAIN;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
