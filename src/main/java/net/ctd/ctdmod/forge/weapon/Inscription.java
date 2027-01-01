package net.ctd.ctdmod.forge.weapon;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** What the Qi of the place may engrave in a weapon while it is forged: two per element. Names and values stay in the saves. */
public enum Inscription implements StringRepresentable {
    LIFESTEAL("lifesteal", ForgeElement.WOOD, 0.03f, 0.08f),
    VIGOUR("vigour", ForgeElement.WOOD, 2, 6),
    EMBERS("embers", ForgeElement.FIRE, 0.10f, 0.25f),
    FURY("fury", ForgeElement.FIRE, 0.12f, 0.30f),
    BULWARK("bulwark", ForgeElement.EARTH, 1, 4),
    CRUSHING("crushing", ForgeElement.EARTH, 0.4f, 1.2f),
    CRITICAL("critical", ForgeElement.METAL, 0.08f, 0.20f),
    PIERCING("piercing", ForgeElement.METAL, 0.10f, 0.25f),
    SWIFTNESS("swiftness", ForgeElement.WATER, 0.05f, 0.12f),
    FLOW("flow", ForgeElement.WATER, 0.06f, 0.15f);

    public static final Codec<Inscription> CODEC = StringRepresentable.fromEnum(Inscription::values);

    private final String name;
    private final ForgeElement element;
    final float least;
    final float most;

    Inscription(String name, ForgeElement element, float least, float most) {
        this.name = name;
        this.element = element;
        this.least = least;
        this.most = most;
    }

    /** How likely it is, against the others: the element of the weapon calls its own, and so does the place. */
    int weight(ForgeElement quenchedIn, Climate climate) {
        boolean place = switch (climate) {
            case HOT -> element == ForgeElement.FIRE;
            case COLD_OR_WET -> element == ForgeElement.WATER;
            case TEMPERATE -> element == ForgeElement.WOOD || element == ForgeElement.EARTH;
        };
        return 2 + (element == quenchedIn ? 8 : 0) + (place ? 3 : 0);
    }

    /** In words, with its value. */
    public Component describe(float value) {
        Object shown = least < 1 && this != CRUSHING ? Math.round(value * 100) : Workmanship.number(value);
        return Component.translatable("inscription.ctdmod." + name, shown).withColor(element.color());
    }

    public Component displayName() {
        return Component.translatable("inscription.ctdmod." + name + ".name").withColor(element.color());
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
