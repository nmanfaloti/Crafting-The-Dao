package net.ctd.ctdmod.formation.fusion.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;

/**
 * Where a player in a secret room came from.
 *
 * @param core of one of the two formations of the gate they took
 * @param gate where it stood
 */
public record RoomVisit(GlobalPos core, RiftPlane gate) {
    static final Codec<RiftPlane> GATE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("center").forGetter(RiftPlane::center),
            Direction.CODEC.fieldOf("facing").forGetter(RiftPlane::facing)
    ).apply(instance, RiftPlane::new));
    public static final Codec<RoomVisit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("core").forGetter(RoomVisit::core),
            GATE_CODEC.fieldOf("gate").forGetter(RoomVisit::gate)
    ).apply(instance, RoomVisit::new));
}
