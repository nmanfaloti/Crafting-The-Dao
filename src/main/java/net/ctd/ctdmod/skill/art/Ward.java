package net.ctd.ctdmod.skill.art;

import net.minecraft.util.StringRepresentable;

/** What saves someone from an art of Qi, besides leaving its way. The higher the art, the less a weapon does. */
public enum Ward implements StringRepresentable {
    /** A weapon stops it: on guard, or deflected. */
    WEAPON("weapon"),
    /** A guard takes half of it, deflected or not. */
    GUARD("guard"),
    /** Nothing but a dodge. */
    DODGE("dodge");

    public static final EnumCodec<Ward> CODEC = StringRepresentable.fromEnum(Ward::values);

    private final String name;

    Ward(String name) {
        this.name = name;
    }

    boolean yieldsToWeapons() {
        return this != DODGE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
