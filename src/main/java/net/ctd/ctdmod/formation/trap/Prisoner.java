package net.ctd.ctdmod.formation.trap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * Someone held by a {@link PrisonEffect}. They are saved with the formation.
 *
 * @param player whether it is a player, whose time stops while they are away
 * @param away   whether they left the game
 * @param time   when they will be free, or how long is left while they are away, in ticks
 */
record Prisoner(UUID id, boolean player, boolean away, long time) {
    private static final String TAG = "Prisoners";

    private static final Codec<List<Prisoner>> LIST_CODEC = RecordCodecBuilder.<Prisoner>create(
            instance -> instance.group(
                    UUIDUtil.CODEC.fieldOf("id").forGetter(Prisoner::id),
                    Codec.BOOL.fieldOf("player").forGetter(Prisoner::player),
                    Codec.BOOL.fieldOf("away").forGetter(Prisoner::away),
                    Codec.LONG.fieldOf("time").forGetter(Prisoner::time)
            ).apply(instance, Prisoner::new)).listOf();

    /** What was read, for as long as the data it comes from is there. It is never changed, only replaced. */
    private static final Map<CompoundTag, List<Prisoner>> KNOWN = new MapMaker().weakKeys().makeMap();

    /** The prisoners of a formation. Also known on the client. */
    static List<Prisoner> listOf(ActiveFormation formation) {
        return KNOWN.computeIfAbsent(formation.effectData(), Prisoner::read);
    }

    private static List<Prisoner> read(CompoundTag data) {
        return data.contains(TAG) ? LIST_CODEC.parse(NbtOps.INSTANCE, data.get(TAG)).result().orElse(List.of())
                : List.of();
    }

    /** Writes the prisoners in the data of a formation. */
    static void save(CompoundTag data, List<Prisoner> prisoners) {
        data.put(TAG, LIST_CODEC.encodeStart(NbtOps.INSTANCE, prisoners).getOrThrow());
    }

    /** Forgets a prisoner. */
    static void remove(ActiveFormation formation, UUID id) {
        List<Prisoner> left = new ArrayList<>(listOf(formation));
        if (left.removeIf(prisoner -> prisoner.id().equals(id))) {
            saveTo(formation, left);
        }
    }

    static void saveTo(ActiveFormation formation, List<Prisoner> prisoners) {
        CompoundTag data = formation.effectData().copy();
        save(data, prisoners);
        formation.setEffectData(data);
    }

    boolean isHeldAt(long now) {
        return away || now < time;
    }

    Prisoner leaving(long now) {
        return away ? this : new Prisoner(id, player, true, time - now);
    }

    Prisoner back(long now) {
        return away ? new Prisoner(id, player, false, now + time) : this;
    }
}
