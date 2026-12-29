package net.ctd.ctdmod.cuisine;

/** How strong the fire under a pot is. Each {@link Dish} likes one. */
public enum Heat {
    GENTLE,
    STEADY,
    FIERCE;

    /** @param heat from 0 to {@link CookingSettings#HEAT_MOST} */
    public static Heat of(float heat) {
        return heat >= 2 ? FIERCE : heat >= 1 ? STEADY : GENTLE;
    }
}
