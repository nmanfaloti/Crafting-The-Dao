package net.ctd.ctdmod.formation.fusion.room;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * A room in the dimension of the grain of sand. All of them are in this dimension, too far from each other to be seen.
 * Its gate stands in the middle of its south side and never moves: the room grows on its three other sides.
 *
 * @param number tells where it is
 * @param size   what is already built
 */
public record SecretRoom(int number, RoomSize size) {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grain_of_sand"));
    /** Blocks between two rooms: more than what can be seen. */
    private static final int SPACING = 1024;
    private static final int ROOMS_PER_ROW = 1024;
    /** From the corner of its place to its gate. The largest room then stands on as few chunks as possible. */
    private static final int GATE_X = 16;
    private static final int GATE_Z = 32;
    /** Height of the feet of those who stand on its floor. */
    private static final int GROUND = 16;
    private static final int DOORSTEP_HEIGHT = 3;
    private static final Direction OUTWARD = Direction.SOUTH;

    static final MapCodec<SecretRoom> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("number").forGetter(SecretRoom::number),
            RoomSize.CODEC.fieldOf("size").forGetter(SecretRoom::size)
    ).apply(instance, SecretRoom::new));

    /** The number of the room whose place holds a position. */
    static int numberAt(Vec3 position) {
        return Math.floorDiv(Mth.floor(position.z), SPACING) * ROOMS_PER_ROW
                + Math.floorMod(Math.floorDiv(Mth.floor(position.x), SPACING), ROOMS_PER_ROW);
    }

    SecretRoom of(RoomSize newSize) {
        return new SecretRoom(number, newSize);
    }

    /** The first block out of the room, in front of the middle of its gate. */
    private BlockPos threshold() {
        return new BlockPos(number % ROOMS_PER_ROW * SPACING + GATE_X, GROUND,
                number / ROOMS_PER_ROW * SPACING + GATE_Z);
    }

    /** The gate as those who come in take it: its back is in the room. */
    public RiftPlane entrance() {
        return new RiftPlane(threshold().relative(OUTWARD), OUTWARD);
    }

    /** The gate as those in the room take it: its front is in the room. */
    public RiftPlane exit() {
        return entrance().turned();
    }

    /** Where one can be, without the floor. */
    public BoundingBox inside() {
        return inside(size);
    }

    BoundingBox inside(RoomSize wanted) {
        BlockPos gate = threshold();
        int side = wanted.width() / 2;
        return new BoundingBox(gate.getX() - side, GROUND, gate.getZ() - wanted.width(), gate.getX() + side,
                GROUND + wanted.height() - 1, gate.getZ() - 1);
    }

    /** The place in front of its gate, where nothing may be put. */
    BoundingBox doorstep() {
        BlockPos gate = threshold();
        return new BoundingBox(gate.getX() - 1, GROUND, gate.getZ() - 1, gate.getX() + 1,
                GROUND + DOORSTEP_HEIGHT - 1, gate.getZ() - 1);
    }

    boolean holds(Vec3 position) {
        return !size.equals(RoomSize.NONE) && inside().inflatedBy(1).isInside(BlockPos.containing(position));
    }

    /** All the chunks it needs, for a size. */
    Stream<ChunkPos> chunks(RoomSize wanted) {
        BoundingBox shell = inside(wanted).inflatedBy(1);
        return ChunkPos.rangeClosed(new ChunkPos(new BlockPos(shell.minX(), 0, shell.minZ())),
                new ChunkPos(new BlockPos(shell.maxX(), 0, shell.maxZ())));
    }
}
