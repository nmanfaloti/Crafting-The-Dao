package net.ctd.ctdmod.formation.puppet;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** What the owner asks of all the puppets of a formation, when they have no enemy. */
public enum PuppetOrder implements StringRepresentable {
    /** They walk around in the zones they defend. */
    PATROL("patrol"),
    /** They stand around a place, see {@link PuppetData#post()}. */
    GUARD("guard"),
    /** They go with their owner. */
    FOLLOW("follow");

    static final Codec<PuppetOrder> CODEC = StringRepresentable.fromEnum(PuppetOrder::values);

    private final String name;

    PuppetOrder(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    PuppetOrder next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Short enough for a button. */
    Component label() {
        return FormationEffect.line("puppet_army.order." + name);
    }

    Component description(Object... args) {
        return FormationEffect.line("puppet_army.order." + name + ".tip", args);
    }
}
