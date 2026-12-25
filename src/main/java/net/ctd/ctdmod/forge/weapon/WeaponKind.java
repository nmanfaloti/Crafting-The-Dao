package net.ctd.ctdmod.forge.weapon;

/** The nine kinds of forged weapons. The order is the one of the drawn models. */
public enum WeaponKind {
    SWORD("sword", 1f, 1.6f),
    SPEAR("spear", 1.05f, 1.3f),
    SABRE("sabre", 1.1f, 1.5f),
    AXE("axe", 1.4f, 0.9f),
    BOW("bow", 0.6f, 1.6f),
    GAUNTLETS("gauntlets", 0.8f, 2.4f),
    DAGGER("dagger", 0.75f, 2.2f),
    FAN("fan", 0.75f, 1.8f),
    SCYTHE("scythe", 1.25f, 1.1f);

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
