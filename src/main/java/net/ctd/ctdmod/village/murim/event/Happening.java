package net.ctd.ctdmod.village.murim.event;

import java.util.Optional;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.server.level.ServerLevel;

/** A {@link VillageEvent} that goes on. */
public interface Happening {
    Codec<Happening> CODEC = Codec.lazyInitialized(() -> CTDRegistries.VILLAGE_EVENT_TYPES.byNameCodec().dispatch(Happening::type, EventType::state));

    EventType type();

    /** Once a second while someone is near. @return whether it is over */
    boolean look(ServerLevel level, Village village);

    /** Everybody went away before the end. */
    Optional<Aftermath> leave(ServerLevel level, Village village);
}
