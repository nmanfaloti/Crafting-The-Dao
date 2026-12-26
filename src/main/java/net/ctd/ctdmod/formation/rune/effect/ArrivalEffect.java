package net.ctd.ctdmod.formation.rune.effect;

import net.minecraft.world.entity.LivingEntity;

/** What a rune of the formation that opened a rift does to those who go through it. */
public interface ArrivalEffect extends RuneEffect {
    /** Someone just arrived on the other side. */
    void onArrival(LivingEntity traveler, float strength);
}
