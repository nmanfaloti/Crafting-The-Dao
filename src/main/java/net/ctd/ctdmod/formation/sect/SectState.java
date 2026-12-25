package net.ctd.ctdmod.formation.sect;

import java.util.function.IntFunction;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.journal.LowEnergyWatch;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** How a formation is doing, for the list of its owner. The most urgent first. */
public enum SectState implements StringRepresentable {
    BREACHED("breached"),
    NO_CORNERS("no_corners"),
    PAUSED("paused"),
    LOW_ENERGY("low_energy"),
    ACTIVE("active"),
    OFF("off");

    static final Codec<SectState> CODEC = StringRepresentable.fromEnum(SectState::values);
    private static final IntFunction<SectState> BY_ID =
            ByIdMap.continuous(SectState::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    static final StreamCodec<ByteBuf, SectState> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SectState::ordinal);

    private final String name;

    SectState(String name) {
        this.name = name;
    }

    static SectState of(FormationRunner formation) {
        if (formation.isBreached()) {
            return BREACHED;
        }
        if (formation.isPaused()) {
            return PAUSED;
        }
        if (formation.isActive()) {
            return isLow(formation) ? LOW_ENERGY : ACTIVE;
        }
        return formation.missingShape().isPresent() ? NO_CORNERS : OFF;
    }

    private static boolean isLow(FormationRunner formation) {
        return formation.needsFuel() && !formation.isFedBySource() && !formation.protector().isActive()
                && formation.minutesLeft() <= LowEnergyWatch.LOW_MINUTES;
    }

    public boolean isRunning() {
        return this == ACTIVE || this == LOW_ENERGY || this == PAUSED;
    }

    public boolean isProblem() {
        return ordinal() <= LOW_ENERGY.ordinal();
    }

    public Component label() {
        return Component.translatable("gui.ctdmod.sect.state." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
