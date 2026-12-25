package net.ctd.ctdmod.combat.foe;

import java.util.Locale;

import net.ctd.ctdmod.combat.Signal;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** How well a cultivator fights: what they see coming, and how much they let their opponent breathe. Chances go from 0 to 1. */
public enum DuelSkill implements StringRepresentable {
    DISCIPLE(20, 2, 45, 0.10f, 0.35f, 0.10f, 0.25f, 0.10f, false),
    EXPERT(30, 4, 30, 0.30f, 0.35f, 0.20f, 0.30f, 0.20f, true),
    MASTER(40, 6, 16, 0.50f, 0.25f, 0.20f, 0.35f, 0.25f, true);

    public static final EnumCodec<DuelSkill> CODEC = StringRepresentable.fromEnum(DuelSkill::values);

    final int health;
    /** The most blows in a row. */
    final int combo;
    /** Ticks of rest between two attacks, more or less. */
    final int rest;
    final float deflects;
    final float guards;
    final float dodges;
    private final float reds;
    private final float golds;
    /** Whether they learned a style, with its technique. */
    final boolean learned;

    DuelSkill(int health, int combo, int rest, float deflects, float guards, float dodges, float reds, float golds, boolean learned) {
        this.health = health;
        this.combo = combo;
        this.rest = rest;
        this.deflects = deflects;
        this.guards = guards;
        this.dodges = dodges;
        this.reds = reds;
        this.golds = golds;
        this.learned = learned;
    }

    /** What an attack starts with. */
    Signal signal(RandomSource random) {
        float draw = random.nextFloat();
        return draw < golds ? Signal.GOLD : draw < golds + reds ? Signal.RED : Signal.NONE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
