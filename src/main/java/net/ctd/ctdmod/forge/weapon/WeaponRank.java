package net.ctd.ctdmod.forge.weapon;

import net.minecraft.network.chat.Component;

/** Ranks of the forged weapons. The first four are the grades of the mod, the last two only exist for weapons. */
public enum WeaponRank {
    MORTAL("mortal", 7, 4, 0xAAAAAA),
    EARTHLY("earthly", 10, 8, 0x55E06A),
    HEAVENLY("heavenly", 14, 14, 0x5AD8FF),
    DIVINE("divine", 20, 20, 0xFFC93C),
    IMMORTAL("immortal", 28, 30, 0xCFC8FF),
    PRIMORDIAL("primordial", 38, 40, 0xFF4B32);

    private final String id;
    private final float damage;
    private final int cooldownSeconds;
    private final int color;

    WeaponRank(String id, float damage, int cooldownSeconds, int color) {
        this.id = id;
        this.damage = damage;
        this.cooldownSeconds = cooldownSeconds;
        this.color = color;
    }

    public String id() {
        return id;
    }

    /** Damage of a strike with a sword. */
    public float damage() {
        return damage;
    }

    public int cooldownSeconds() {
        return cooldownSeconds;
    }

    public int color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("grade.ctdmod." + id).withColor(color);
    }

    /** Ticks of the whole animation of a power, then the tick where it strikes. The drawing follows the same clock. */
    public int powerTicks() {
        return 58 + 6 * ordinal();
    }

    public int strikeTick() {
        return 17 + 2 * ordinal();
    }
}
