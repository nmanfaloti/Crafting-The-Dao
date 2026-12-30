package net.ctd.ctdmod.village.murim.furniture;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What a piece of furniture takes up: boxes in sixteenths of a block, seen from the south, where its front is. It can go past its block. */
public final class Outline {
    private static final double BLOCK = 16;

    /** Its low corner, then its high one. */
    private record Box(double x0, double y0, double z0, double x1, double y1, double z1) {
        VoxelShape towards(Direction front) {
            return switch (front) {
                case WEST -> Block.box(BLOCK - z1, y0, x0, BLOCK - z0, y1, x1);
                case NORTH -> Block.box(BLOCK - x1, y0, BLOCK - z1, BLOCK - x0, y1, BLOCK - z0);
                case EAST -> Block.box(z0, y0, BLOCK - x1, z1, y1, BLOCK - x0);
                default -> Block.box(x0, y0, z0, x1, y1, z1);
            };
        }
    }

    private final List<Box> boxes;

    private Outline(List<Box> boxes) {
        this.boxes = List.copyOf(boxes);
    }

    public static Outline box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new Outline(List.of(new Box(x0, y0, z0, x1, y1, z1)));
    }

    public Outline and(double x0, double y0, double z0, double x1, double y1, double z1) {
        List<Box> more = new ArrayList<>(boxes);
        more.add(new Box(x0, y0, z0, x1, y1, z1));
        return new Outline(more);
    }

    Outline lowered(double by) {
        return new Outline(boxes.stream().map(b -> new Box(b.x0, b.y0 - by, b.z0, b.x1, b.y1 - by, b.z1)).toList());
    }

    /** What is in the block that starts at this height, as seen from that block. */
    Outline cut(double from) {
        return new Outline(boxes.stream().filter(b -> b.y1 > from && b.y0 < from + BLOCK)
                .map(b -> new Box(b.x0, Math.max(b.y0 - from, 0), b.z0, b.x1, Math.min(b.y1 - from, BLOCK), b.z1)).toList());
    }

    double top() {
        return boxes.stream().map(Box::y1).max(Comparator.naturalOrder()).orElse(0.0);
    }

    VoxelShape towards(Direction front) {
        return boxes.stream().map(box -> box.towards(front)).reduce(Shapes.empty(), Shapes::or);
    }
}
