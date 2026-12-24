package net.ctd.ctdmod.client.alchemy.fx;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.PillBirthPayload;
import net.ctd.ctdmod.network.RefiningFailurePayload;
import net.ctd.ctdmod.network.RefiningPulsePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Starts the effects of alchemy when the server says so, and tells the cauldron renderer what they do to the pot. */
public final class AlchemyFx {
    /** Colour of Qi before it takes the colour of a pill. */
    public static final int QI = Pill.PLAIN_QI;

    private static final Map<BlockPos, BrewFx> BREWS = new HashMap<>();
    private static final Map<BlockPos, PillBirthFx> BIRTHS = new HashMap<>();
    private static final Map<BlockPos, FailureFx> FAILURES = new HashMap<>();

    private AlchemyFx() {
    }

    public static void onPulse(RefiningPulsePayload pulse) {
        BREWS.values().removeIf(BrewFx::isOver);
        BrewFx brew = BREWS.computeIfAbsent(pulse.pos(), pos -> {
            BrewFx started = new BrewFx(pos);
            WorldEffects.add(started);
            return started;
        });
        brew.accept(pulse);
    }

    public static void onBirth(PillBirthPayload birth) {
        BIRTHS.values().removeIf(PillBirthFx::isOver);
        PillBirthFx started = new PillBirthFx(birth);
        BIRTHS.put(birth.pos(), started);
        WorldEffects.add(started);
    }

    public static void onFailure(RefiningFailurePayload failure) {
        FAILURES.values().removeIf(FailureFx::isOver);
        FailureFx started = new FailureFx(failure);
        FAILURES.put(failure.pos(), started);
        WorldEffects.add(started);
    }

    /** The refining going on in this cauldron, as last heard of. */
    @Nullable
    public static BrewFx brew(BlockPos pos) {
        BrewFx brew = BREWS.get(pos);
        return brew == null || brew.isOver() ? null : brew;
    }

    /** Whether an effect shows the finished pill, so that the cauldron must not. */
    public static boolean showsPill(BlockPos pos) {
        PillBirthFx birth = BIRTHS.get(pos);
        return birth != null && !birth.isOver();
    }

    /** Whether the lid was blown away and has not come back yet. */
    public static boolean isLidFlying(BlockPos pos) {
        FailureFx failure = FAILURES.get(pos);
        return failure != null && !failure.isOver() && failure.isLidFlying();
    }

    static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }
}
