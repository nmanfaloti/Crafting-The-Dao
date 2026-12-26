package net.ctd.ctdmod.formation.teleportation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * The links of a Teleportation formation, oldest first. If it loses a level, the last ones wait for it to come back.
 */
public record SpatialLinks(List<SpatialLink> all) {
    static final SpatialLinks NONE = new SpatialLinks(List.of());

    private static final String TAG = "Links";
    /** Where the only link was saved when there could not be more. */
    private static final String OLD_TAG = "Link";
    private static final Codec<List<SpatialLink>> CODEC = SpatialLink.CODEC.listOf();

    /** What was read, for as long as the data it comes from is there. It is never changed, only replaced. */
    private static final Map<CompoundTag, SpatialLinks> KNOWN = new MapMaker().weakKeys().makeMap();

    /** Those of a formation, also known on the client. */
    public static SpatialLinks of(ActiveFormation formation) {
        return KNOWN.computeIfAbsent(formation.effectData(), SpatialLinks::read);
    }

    private static SpatialLinks read(CompoundTag data) {
        if (data.contains(OLD_TAG)) {
            return new SpatialLinks(SpatialLink.CODEC.parse(NbtOps.INSTANCE, data.get(OLD_TAG)).result().stream()
                    .toList());
        }
        return data.contains(TAG) ? CODEC.parse(NbtOps.INSTANCE, data.get(TAG)).result().map(SpatialLinks::new)
                .orElse(NONE) : NONE;
    }

    /** Whether a formation has some, without reading them. */
    public static boolean exist(ActiveFormation formation) {
        return formation.effectData().contains(TAG) || formation.effectData().contains(OLD_TAG);
    }

    void saveTo(ActiveFormation formation) {
        CompoundTag data = formation.effectData().copy();
        data.remove(OLD_TAG);
        if (all.isEmpty()) {
            data.remove(TAG);
        } else {
            data.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow());
        }
        formation.setEffectData(data);
    }

    Optional<SpatialLink> find(UUID frequency) {
        return all.stream().filter(link -> link.frequency().equals(frequency)).findFirst();
    }

    /** Whether a link is not one too many for a formation with this many places. */
    boolean isUsable(SpatialLink link, int places) {
        return all.indexOf(link) < places;
    }

    /** Whether another link can be added. With a single place, it replaces the one there. */
    boolean hasRoom(int places) {
        return places == 1 || all.size() < places;
    }

    SpatialLinks with(SpatialLink link, int places) {
        List<SpatialLink> changed = new ArrayList<>(all);
        if (places == 1 && !all.isEmpty()) {
            changed.set(0, link);
        } else {
            changed.add(link);
        }
        return new SpatialLinks(List.copyOf(changed));
    }

    SpatialLinks without(UUID frequency) {
        return new SpatialLinks(all.stream().filter(link -> !link.frequency().equals(frequency)).toList());
    }

    SpatialLinks withoutLinkTo(GlobalPos other) {
        return new SpatialLinks(all.stream().filter(link -> !link.other().equals(other)).toList());
    }

    /** The other side of a link is gone. The owner can see it among several ones, but a single one is forgotten. */
    SpatialLinks losing(UUID frequency) {
        return all.size() > 1 ? changing(frequency, SpatialLink::lost) : without(frequency);
    }

    SpatialLinks changing(UUID frequency, UnaryOperator<SpatialLink> change) {
        return new SpatialLinks(all.stream()
                .map(link -> link.frequency().equals(frequency) ? change.apply(link) : link).toList());
    }
}
