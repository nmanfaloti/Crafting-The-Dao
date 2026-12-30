package net.ctd.ctdmod.season;

import java.util.Locale;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** The four seasons. The herbs of its element are at their best in each one; those of the Earth, at the centre, have none. */
public enum Season implements StringRepresentable {
    SPRING(ForgeElement.WOOD),
    SUMMER(ForgeElement.FIRE),
    AUTUMN(ForgeElement.METAL),
    WINTER(ForgeElement.WATER);

    private final ForgeElement element;

    Season(ForgeElement element) {
        this.element = element;
    }

    public ForgeElement element() {
        return element;
    }

    public Season next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public Component displayName() {
        return Component.translatable("season.ctdmod." + id());
    }

    /** How fast the herbs of an element grow in the open. */
    public float speed(ForgeElement herb) {
        if (herb == element) {
            return SeasonSettings.OWN_SEASON;
        }
        return this == WINTER ? SeasonSettings.WINTER : 1;
    }
}
