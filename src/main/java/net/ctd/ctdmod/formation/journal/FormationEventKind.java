package net.ctd.ctdmod.formation.journal;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** What can happen to a running formation that its owner should know. */
public enum FormationEventKind implements StringRepresentable {
    /** Detail: the minutes left. */
    LOW_ENERGY(false),
    OUT_OF_ENERGY(false),
    /** Detail: who attacks. */
    ATTACKED(true),
    /** Detail: who broke it. */
    CORNER_BROKEN(false),
    /** Its own effect broke it. */
    CORNER_SHATTERED(false),
    /** Detail: who looks for its eye, see {@link net.ctd.ctdmod.formation.breach.FormationBreach}. */
    PROBED(true),
    /** Detail: who did it. */
    BREACHED(false),
    /** Detail: a {@link Taking}. */
    TAKEN(false);

    public static final Codec<FormationEventKind> CODEC = StringRepresentable.fromEnum(FormationEventKind::values);

    /** Whether it goes on: the same thing again only makes the last event newer. */
    private final boolean lasting;

    FormationEventKind(boolean lasting) {
        this.lasting = lasting;
    }

    boolean isLasting() {
        return lasting;
    }

    /** How a journal tells it. */
    Component describe(String detail) {
        return this == TAKEN ? Taking.parse(detail).describe()
                : Component.translatable("gui.ctdmod.formation.event." + getSerializedName(), detail);
    }

    /** How its owner is told, wherever they are. */
    public Component alert(Component formation, Component place, String detail) {
        return Component.translatable("message.ctdmod.formation.event." + getSerializedName(), formation, place,
                detail);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
