package net.ctd.ctdmod.forge.weapon;

/** The kinds of forged weapons. */
public enum WeaponKind {
    SWORD("sword", 1f, 1.6f),
    SPEAR("spear", 1.05f, 1.3f),
    GAUNTLETS("gauntlets", 1.3f, 2.4f),
    KATANA("katana", 1.05f, 1.6f),
    SCYTHE("scythe", 1.2f, 1.1f),
    DAGGERS("daggers", 0.75f, 2.6f),
    BOW("bow", 1f, 1.2f),
    /** Wide and heavy, with one edge. */
    SABRE("sabre", 1.1f, 1.4f);

    private final String id;
    private final float strength;
    private final float speed;

    WeaponKind(String id, float strength, float speed) {
        this.id = id;
        this.strength = strength;
        this.speed = speed;
    }

    public String id() {
        return id;
    }

    /** Damage of a strike, compared to a sword of the same rank. */
    public float strength() {
        return strength;
    }

    /** Strikes per second. */
    public float speed() {
        return speed;
    }
}
