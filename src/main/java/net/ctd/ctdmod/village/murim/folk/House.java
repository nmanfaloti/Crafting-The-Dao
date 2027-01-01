package net.ctd.ctdmod.village.murim.folk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Any building of a village.
 *
 * @param kind   its kind in the style of the village
 * @param front  the side where one comes in
 * @param ground the height of the ground it is on
 */
public record House(String kind, BoundingBox box, Direction front, int ground) {
    public static final Codec<House> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("kind").forGetter(House::kind),
            BoundingBox.CODEC.fieldOf("box").forGetter(House::box),
            Direction.CODEC.fieldOf("front").forGetter(House::front),
            Codec.INT.fieldOf("ground").forGetter(House::ground)).apply(in, House::new));

    /** Before its door. @param aside to the right of whoever comes out, in blocks */
    public BlockPos before(int aside) {
        BlockPos middle = box.getCenter().atY(ground + 1);
        int deep = front.getAxis() == Direction.Axis.X ? box.getXSpan() : box.getZSpan();
        return middle.relative(front, deep / 2 + 1).relative(front.getClockWise(), aside);
    }

    /** From its walls, flat. */
    public double distance(BlockPos at) {
        int x = Math.max(0, Math.max(box.minX() - at.getX(), at.getX() - box.maxX()));
        int z = Math.max(0, Math.max(box.minZ() - at.getZ(), at.getZ() - box.maxZ()));
        return Math.sqrt(x * x + z * z);
    }
}
