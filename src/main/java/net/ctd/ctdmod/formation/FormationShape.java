package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The square of a formation: its centre, and the blocks of its {@link FormationSupport} at the corners, at the
 * same height.
 *
 * @param radius distance from the core to the corners along each axis, in blocks
 * @param height the zone goes up to this many blocks over the core
 * @param depth  the zone goes down to this many blocks under the core
 * @param margin the zone goes this many blocks beyond the corners
 */
public record FormationShape(BlockPos core, int radius, int height, int depth, ZoneForm form, int margin) implements Zone {
    /** The zone normally starts this many blocks under the core. */
    public static final int NORMAL_DEPTH = 1;
    /** Height of the lowest zones, and of all those saved without their height. */
    public static final int LOWEST_HEIGHT = 4;

    /** How many runes can be added to a formation, see {@link #runeSlots()}. */
    public static final int RUNE_SLOTS = 4;

    /** Two zones with less than this between them touch. */
    private static final double TOUCH = 0.5;

    public FormationShape(BlockPos core, int radius, int height, ZoneForm form, int margin) {
        this(core, radius, height, NORMAL_DEPTH, form, margin);
    }

    /** For when only the corners matter. */
    public FormationShape(BlockPos core, int radius) {
        this(core, radius, LOWEST_HEIGHT, ZoneForm.SQUARE, 0);
    }

    /** The largest square of corners around the core, up to {@code maxRadius}. */
    public static Optional<FormationShape> find(Level level, BlockPos core, int maxRadius, int height,
            ZoneForm form, int margin, FormationSupport support) {
        for (int radius = maxRadius; radius > 0; radius--) {
            FormationShape shape = new FormationShape(core, radius, height, form, margin);
            if (shape.corners().stream().allMatch(corner -> level.isLoaded(corner)
                    && support.isCorner(level.getBlockState(corner)))) {
                return Optional.of(shape);
            }
        }
        return Optional.empty();
    }

    /**
     * The square a player began to build: of the same formation or smaller, with the most corners in place. This one
     * when there is none yet.
     */
    public FormationShape begun(Level level, FormationSupport support) {
        FormationShape best = this;
        long most = 0;
        for (int smaller = radius; smaller > 0; smaller--) {
            FormationShape shape = new FormationShape(core, smaller, height, form, margin);
            long placed = shape.corners().stream().filter(corner -> level.isLoaded(corner)
                    && support.isUnusedCorner(level.getBlockState(corner))).count();
            if (placed > most) {
                best = shape;
                most = placed;
            }
        }
        return best;
    }

    /** Whether no corner is missing. A corner in an unloaded chunk is not missing. */
    public boolean isIntact(Level level, FormationSupport support) {
        return corners().stream().allMatch(corner -> !level.isLoaded(corner)
                || support.isCorner(level.getBlockState(corner)));
    }

    public List<BlockPos> corners() {
        return List.of(
                core.offset(-radius, 0, -radius),
                core.offset(-radius, 0, radius),
                core.offset(radius, 0, -radius),
                core.offset(radius, 0, radius));
    }

    /** The middles of the sides, where runes can be added: north, east, south and west. */
    public List<BlockPos> runeSlots() {
        return List.of(core.north(radius), core.east(radius), core.south(radius), core.west(radius));
    }

    /** A block of the box around the zone, which may be out of the zone. */
    public BlockPos randomPosition(RandomSource random) {
        return core.offset(random.nextInt(side()) - blockReach(), random.nextInt(layers()) - depth,
                random.nextInt(side()) - blockReach());
    }

    /** Blocks in the box around the zone. */
    public int volume() {
        return side() * side() * layers();
    }

    /** Blocks from its bottom to its top. */
    private int layers() {
        return depth + 1 + height;
    }

    @Override
    public AABB bounds() {
        double sides = reach() - 0.5; // The block of the core already covers the rest
        return new AABB(core).inflate(sides, 0, sides).expandTowards(0, height, 0)
                .expandTowards(0, -depth, 0);
    }

    /** The same with another form and another margin. */
    public FormationShape as(ZoneForm other, int otherMargin) {
        return new FormationShape(core, radius, height, depth, other, otherMargin);
    }

    /** The same, going some blocks higher. */
    public FormationShape higher(int blocks) {
        return blocks == 0 ? this : new FormationShape(core, radius, height + blocks, depth, form, margin);
    }

    /** Whether both zones share a place, or have nothing between them. */
    public boolean touches(FormationShape other) {
        boolean near = form != ZoneForm.ROUND || other.form != ZoneForm.ROUND || form.distance(
                other.core.getX() - core.getX(), other.core.getZ() - core.getZ()) < reach() + other.reach() + TOUCH;
        return near && isNear(other.bounds(), TOUCH) && other.isNear(bounds(), TOUCH);
    }

    /** Whether both zones share a place. For zones of different forms, whether their boxes do. */
    public boolean overlaps(FormationShape other) {
        boolean near = form != ZoneForm.ROUND || other.form != ZoneForm.ROUND || form.distance(
                other.core.getX() - core.getX(), other.core.getZ() - core.getZ()) < reach() + other.reach();
        return near && bounds().intersects(other.bounds());
    }

    @Override
    public boolean contains(Vec3 position) {
        return containsDeeply(position, 0);
    }

    /** Whether a position is in the zone, at least this many blocks away from its sides. */
    public boolean containsDeeply(Vec3 position, double margin) {
        return distanceFromCore(position.x, position.z) <= reach() - margin
                && position.y >= core.getY() - depth
                && position.y < core.getY() + height + 1;
    }

    /** How far a position is from the core: 0 in the centre, 1 from the corners on. */
    public double distanceRatio(Vec3 position) {
        return Math.min(1, distanceFromCore(position.x, position.z) / form.reachOfCorners(radius));
    }

    /** Its form and its width, for a text. */
    public Component describe() {
        return form.describe(side());
    }
}
