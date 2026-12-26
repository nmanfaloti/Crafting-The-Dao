package net.ctd.ctdmod.client.combat.anim;

import java.util.Locale;

/** The joints of a body that fights, as named in the animations. The parent of each is told in {@link BodyPose}. */
public enum Bone {
    HIPS, TORSO, HEAD, ARM_R, FORE_R, ARM_L, FORE_L, THIGH_R, SHIN_R, THIGH_L, SHIN_L, WEAPON,
    /** What the left hand holds, for a weapon that is a pair; the movements of the others do not tell it. */
    WEAPON_L;

    static final Bone[] ALL = values();

    String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
