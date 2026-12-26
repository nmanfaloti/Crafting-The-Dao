package net.ctd.ctdmod.formation.sect;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.journal.FormationEvent;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneUse;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

/**
 * What the owner of a formation sees of it once they choose it in their list.
 *
 * @param runes  in each of its places, empty while it is off
 * @param events the last ones of its journal
 */
public record SectDetail(List<Slot> runes, List<FormationEvent> events) {
    private static final int EVENTS = 5;

    /** @param works whether the formation uses the rune */
    public record Slot(Optional<ResourceKey<FormationRune>> rune, boolean works) {
        static final StreamCodec<RegistryFriendlyByteBuf, Slot> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(CTDRegistries.FORMATION_RUNE).apply(ByteBufCodecs::optional), Slot::rune,
                ByteBufCodecs.BOOL, Slot::works,
                Slot::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, SectDetail> STREAM_CODEC = StreamCodec.composite(
            Slot.STREAM_CODEC.apply(ByteBufCodecs.list()), SectDetail::runes,
            FormationEvent.STREAM_CODEC.apply(ByteBufCodecs.list()), SectDetail::events,
            SectDetail::new);

    public static SectDetail of(FormationRunner formation) {
        List<Slot> runes = formation.isActive() ? IntStream.range(0, FormationShape.RUNE_SLOTS)
                .mapToObj(slot -> slotOf(formation, slot)).toList() : List.of();
        List<FormationEvent> events = formation.journal().events();
        return new SectDetail(runes, events.subList(0, Math.min(EVENTS, events.size())));
    }

    private static Slot slotOf(FormationRunner formation, int slot) {
        Optional<ResourceKey<FormationRune>> rune = formation.runes().runeIn(slot);
        return new Slot(rune, rune.isPresent()
                && formation.runes().useOf(slot).status() == RuneUse.Status.ACTIVE);
    }
}
