package net.ctd.ctdmod.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;

/** What a {@link FormationRunner} asks the centre of its formation: which one to run, and on what energy. */
public interface FormationHost {
    /** The formation to run, or {@code null} if there is none. */
    @Nullable
    ResourceKey<Formation> planKey();

    /** What to tell the player when {@link #planKey()} is {@code null}. */
    Component noPlanMessage();

    /** Why there is no energy to start with, or empty if there is some. Also called on the client. */
    Optional<Component> energyProblem();

    /** Takes the energy needed to start. */
    void startEnergy();

    /** Takes the energy of this many ticks. Returns whether the formation can go on. */
    boolean useEnergy(int ticks);

    /** Whether the formation runs without using any energy. */
    boolean isPermanent();

    /** Grade of the fuel being used, or empty if the formation needs none. Also called on the client. */
    Optional<ItemGrade> fuelGrade();

    /** How long the formation will last, as the end of a sentence. */
    Component duration();

    /** Adds what the insight tooltip says about the energy. */
    void addEnergyInsight(InsightTooltip tooltip);
}
