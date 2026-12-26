package net.ctd.ctdmod.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;

/** What a {@link FormationRunner} asks the centre of its formation: which one to run, and on what energy. */
public interface FormationHost {
    /** The formation to run, or {@code null} if there is none. */
    @Nullable
    ResourceKey<Formation> planKey();

    /** What to tell the player when {@link #planKey()} is {@code null}. */
    Component noPlanMessage();

    /** Whether its plan is an item that is put inside, and not a drawing. Also called on the client. */
    default boolean keepsPlan() {
        return false;
    }

    /** Whether there is a plan to take back. Also called on the client. */
    default boolean hasPlan() {
        return false;
    }

    /** Gives a player the plan that is inside, which turns the formation off. */
    default void takePlan(ServerPlayer player) {
    }

    /** Why there is no energy to start with, or empty if there is some. Also called on the client. */
    Optional<Component> energyProblem();

    /** Takes the energy needed to start. */
    void startEnergy();

    /** Takes the energy of this many ticks. Returns whether the formation can go on. */
    boolean useEnergy(int ticks);

    /** Adds energy from the Qi of a player, for this many ticks. Returns whether there was room for it. */
    boolean addQi(int ticks);

    /** Whether there are crystals to take back. Also called on the client. */
    boolean hasCrystals();

    /** Gives a player the crystals that are inside. */
    void takeCrystals(ServerPlayer player);

    /** Energy left inside, in ticks of normal use for a novice. Also called on the client. */
    int ticksLeft();

    /** Grade of the fuel being used, or empty if it changes nothing. Also called on the client. */
    Optional<ItemGrade> fuelGrade();

    /** How long the formation will last, as the end of a sentence. */
    Component duration();

    /** Adds what the insight tooltip says about the energy. */
    void addEnergyInsight(InsightTooltip tooltip);
}
