package net.ctd.ctdmod.formation.puppet;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * What a Puppet Army saves with its formation, also known on the client.
 *
 * @param puppets one for each puppet it had, even those it may not use now
 * @param allowed how many it may use, see {@link PuppetArmyEffect#mostPerSect()}
 * @param size    height chosen by the owner, in blocks. 0 if they never did
 */
public record PuppetData(List<PuppetState> puppets, int allowed, float size) {
    private static final String TAG = "PuppetArmy";
    private static final PuppetData EMPTY = new PuppetData(List.of(), 0, 0);

    private static final Codec<PuppetData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PuppetState.CODEC.listOf().fieldOf("puppets").forGetter(PuppetData::puppets),
            Codec.INT.fieldOf("allowed").forGetter(PuppetData::allowed),
            Codec.FLOAT.fieldOf("size").forGetter(PuppetData::size)
    ).apply(instance, PuppetData::new));

    static PuppetData of(ActiveFormation formation) {
        return CODEC.parse(NbtOps.INSTANCE, formation.effectData().getCompound(TAG)).result().orElse(EMPTY);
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
        return new PuppetData(List.copyOf(changed), allowed, size);
    }

    PuppetData withAllowed(int count) {
        return new PuppetData(puppets, count, size);
    }

    PuppetData withSize(float blocks) {
        return new PuppetData(puppets, allowed, blocks);
    }
}
