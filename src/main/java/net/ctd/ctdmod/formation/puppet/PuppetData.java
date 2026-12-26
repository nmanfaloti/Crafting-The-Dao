package net.ctd.ctdmod.formation.puppet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * What a Puppet Army saves with its formation, also known on the client.
 *
 * @param puppets one for each puppet it had, even those it may not use now
 * @param allowed how many it may use, see {@link PuppetArmyEffect#mostPerSect()}
 * @param size    height chosen by the owner, in blocks. 0 if they never did
 * @param order   what they do when they have no enemy
 * @param post    the place the owner wants them to guard, if they ever did
 */
public record PuppetData(List<PuppetState> puppets, int allowed, float size, PuppetOrder order,
        Optional<BlockPos> post) {
    private static final String TAG = "PuppetArmy";
    private static final PuppetData EMPTY = new PuppetData(List.of(), 0, 0, PuppetOrder.PATROL, Optional.empty());

    private static final Codec<PuppetData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PuppetState.CODEC.listOf().fieldOf("puppets").forGetter(PuppetData::puppets),
            Codec.INT.fieldOf("allowed").forGetter(PuppetData::allowed),
            Codec.FLOAT.fieldOf("size").forGetter(PuppetData::size),
            PuppetOrder.CODEC.optionalFieldOf("order", PuppetOrder.PATROL).forGetter(PuppetData::order),
            BlockPos.CODEC.optionalFieldOf("post").forGetter(PuppetData::post)
    ).apply(instance, PuppetData::new));

    /** What was read, for as long as the data it comes from is there. It is never changed, only replaced. */
    private static final Map<CompoundTag, PuppetData> KNOWN = new MapMaker().weakKeys().makeMap();

    static PuppetData of(ActiveFormation formation) {
        return KNOWN.computeIfAbsent(formation.effectData(), PuppetData::read);
    }

    private static PuppetData read(CompoundTag data) {
        return CODEC.parse(NbtOps.INSTANCE, data.getCompound(TAG)).result().orElse(EMPTY);
    }

    void saveTo(ActiveFormation formation) {
        CompoundTag data = formation.effectData().copy();
        data.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
        formation.setEffectData(data);
    }

    /** The state of a puppet, even if it was never there. */
    PuppetState puppet(int index) {
        return index < puppets.size() ? puppets.get(index) : PuppetState.NEW;
    }

    PuppetData with(int index, PuppetState state) {
        List<PuppetState> changed = new ArrayList<>(puppets);
        while (changed.size() <= index) {
            changed.add(PuppetState.NEW);
        }
        changed.set(index, state);
        return new PuppetData(List.copyOf(changed), allowed, size, order, post);
    }

    PuppetData withAllowed(int count) {
        return new PuppetData(puppets, count, size, order, post);
    }

    PuppetData withSize(float blocks) {
        return new PuppetData(puppets, allowed, blocks, order, post);
    }

    PuppetData withOrder(PuppetOrder given) {
        return new PuppetData(puppets, allowed, size, given, post);
    }

    PuppetData guarding(BlockPos place) {
        return new PuppetData(puppets, allowed, size, PuppetOrder.GUARD, Optional.of(place));
    }
}
