package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * Someone who entered the zone of a {@link CelestialEyeEffect}. The last ones are saved with the formation.
 *
 * @param time of the game
 */
record Visit(Component name, long time) {
    private static final String TAG = "Visits";

    private static final Codec<List<Visit>> LIST_CODEC = RecordCodecBuilder.<Visit>create(instance -> instance.group(
            ComponentSerialization.FLAT_CODEC.fieldOf("name").forGetter(Visit::name),
            Codec.LONG.fieldOf("time").forGetter(Visit::time)
    ).apply(instance, Visit::new)).listOf();

    /** The last visits, the newest first. Also known on the client. */
    static List<Visit> listOf(ActiveFormation formation) {
        CompoundTag data = formation.effectData();
        return data.contains(TAG) ? LIST_CODEC.parse(NbtOps.INSTANCE, data.get(TAG)).result().orElse(List.of())
                : List.of();
    }

    /** Saves this visit, and forgets the oldest ones over a number. */
    void saveTo(ActiveFormation formation, int kept) {
        List<Visit> visits = new ArrayList<>(listOf(formation));
        visits.addFirst(this);
        CompoundTag data = new CompoundTag();
        data.put(TAG, LIST_CODEC.encodeStart(NbtOps.INSTANCE, visits.subList(0, Math.min(kept, visits.size())))
                .getOrThrow());
        formation.setEffectData(data);
    }
}
