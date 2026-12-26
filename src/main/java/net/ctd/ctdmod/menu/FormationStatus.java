package net.ctd.ctdmod.menu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.formation.guest.Guest;
import net.ctd.ctdmod.formation.journal.FormationEvent;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What only the server knows of a formation, for its screen.
 *
 * @param paused  whether it waits for the energy of a formation that is not in the world now
 * @param alerts  whether its owner is told about what happens to it
 * @param problem what keeps it from starting
 * @param guests  those of its owner, empty for the others
 * @param events  the last ones, the newest first
 * @param notice  what the player was told last, or an empty text
 */
public record FormationStatus(boolean paused, boolean alerts, Optional<Component> problem, Map<UUID, Guest> guests,
        List<FormationEvent> events, Component notice) {
    static final FormationStatus UNKNOWN =
            new FormationStatus(false, true, Optional.empty(), Map.of(), List.of(), Component.empty());

    public static final StreamCodec<RegistryFriendlyByteBuf, FormationStatus> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, FormationStatus::paused,
            ByteBufCodecs.BOOL, FormationStatus::alerts,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, FormationStatus::problem,
            ByteBufCodecs.map(LinkedHashMap::new, UUIDUtil.STREAM_CODEC, Guest.STREAM_CODEC),
            FormationStatus::guests,
            FormationEvent.STREAM_CODEC.apply(ByteBufCodecs.list()), FormationStatus::events,
            ComponentSerialization.STREAM_CODEC, FormationStatus::notice,
            FormationStatus::new);
}
