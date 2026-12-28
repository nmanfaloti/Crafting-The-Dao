package net.ctd.ctdmod.herb;

import net.minecraft.network.chat.Component;

/** How far a spirit herb has grown. */
public enum HerbStage {
    SPROUT(0, 0),
    YOUNG(100, 0),
    MATURE(500, 2),
    ANCESTRAL(1000, 4);

    private final int years;
    private final int aura;

    HerbStage(int years, int aura) {
        this.years = years;
        this.aura = aura;
    }

    /** Age it starts at. */
    public int years() {
        return years;
    }

    /** Strength of the aura of a picked herb, as the level of an {@link net.ctd.ctdmod.items.ItemGrade}, or 0 for none. */
    public int aura() {
        return aura;
    }

    public static HerbStage of(int years) {
        return years >= ANCESTRAL.years ? ANCESTRAL : years >= MATURE.years ? MATURE : years >= YOUNG.years ? YOUNG : SPROUT;
    }

    public Component displayName() {
        return Component.translatable("herb.ctdmod.stage." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
