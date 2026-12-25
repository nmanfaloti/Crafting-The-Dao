package net.ctd.ctdmod.formation.teleportation;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * What ties a Teleportation formation to another one. Each of the two centres saves its own.
 *
 * @param frequency shared by the two formations. If they differ, one of them was linked again since
 * @param other     centre of the other formation
 * @param facing    side of this formation where its rift faces
 */
public record SpatialLink(UUID frequency, GlobalPos other, Direction facing) {
    private static final String TAG = "Link";

    private static final Codec<SpatialLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("frequency").forGetter(SpatialLink::frequency),
            GlobalPos.CODEC.fieldOf("other").forGetter(SpatialLink::other),
            Direction.CODEC.fieldOf("facing").forGetter(SpatialLink::facing)
    ).apply(instance, SpatialLink::new));

    /** The link of a formation, also known on the client. */
    public static Optional<SpatialLink> of(ActiveFormation formation) {
        CompoundTag data = formation.effectData();
        return data.contains(TAG) ? CODEC.parse(NbtOps.INSTANCE, data.get(TAG)).result() : Optional.empty();
    }

    public static boolean exists(ActiveFormation formation) {
        return formation.effectData().contains(TAG);
    }

    void saveTo(FormationRunner formation) {
        CompoundTag data = new CompoundTag();
        data.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
        formation.setEffectData(data);
    }

    static void removeFrom(FormationRunner formation) {
        formation.setEffectData(new CompoundTag());
    }
}
