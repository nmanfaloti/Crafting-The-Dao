package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/** The creatures a flame can send (see {@link FlameSpirit}), and how they move. */
public enum SpiritKind implements StringRepresentable {
    /** Flutters through everything. */
    BUTTERFLY("butterfly", 0.35f, false, 1.2f, 0.5f, 0.16f, 0, 0, 0),
    /** Runs on the ground and leaps at its prey: a wolf, a tiger or a horned beast. */
    BEAST("beast", 0.35f, false, 0.1f, 0, 0.30f, 0.08f, 0.36f, 2.6f),
    /** Swims in the air, and through one enemy after another. */
    SERPENT("serpent", 0.9f, true, 1.4f, 0.7f, 0.14f, 0, 0, 0);

    public static final Codec<SpiritKind> CODEC = StringRepresentable.fromEnum(SpiritKind::values);

    private final String name;
    private final float reach;
    private final boolean piercing;
    private final float height;
    private final float sway;
    private final float agility;
    private final float gravity;
    private final float leap;
    private final float leapFrom;

    SpiritKind(String name, float reach, boolean piercing, float height, float sway, float agility, float gravity, float leap, float leapFrom) {
        this.name = name;
        this.reach = reach;
        this.piercing = piercing;
        this.height = height;
        this.sway = sway;
        this.agility = agility;
        this.gravity = gravity;
        this.leap = leap;
        this.leapFrom = leapFrom;
    }

    /** How close it must come to strike, in blocks. */
    public float reach() {
        return reach;
    }

    /** Whether it goes on through its prey to the next one, instead of stepping back after each blow. */
    public boolean piercing() {
        return piercing;
    }

    /** Height at which it moves on its round, in blocks above the feet of its owner. */
    public float height() {
        return height;
    }

    /** How much that height varies. */
    public float sway() {
        return sway;
    }

    /** How sharply it turns, 0 to 1. */
    public float agility() {
        return agility;
    }

    public boolean onGround() {
        return gravity > 0;
    }

    public float gravity() {
        return gravity;
    }

    /** Speed upwards of its leaps, in blocks per tick. */
    public float leap() {
        return leap;
    }

    /** Distance to its prey from which it leaps. */
    public float leapFrom() {
        return leapFrom;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
