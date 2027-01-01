package net.ctd.ctdmod.village.murim.event;

import com.mojang.serialization.MapCodec;

/** A kind of {@link VillageEvent}. @param rules what its data tell @param state what a village remembers while it goes on */
public record EventType(MapCodec<? extends VillageEvent> rules, MapCodec<? extends Happening> state) {
}
