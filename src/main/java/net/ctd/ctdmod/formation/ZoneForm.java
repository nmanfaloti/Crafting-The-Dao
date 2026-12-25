package net.ctd.ctdmod.formation;


import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** What the zone of a formation looks like from above. It always covers the whole square of its corners, and
 * may go further, see {@link Zone#margin}. */
public enum ZoneForm implements StringRepresentable {
    /** A circle around the corners. */
    ROUND("round", Mth.SQRT_OF_TWO) {
        @Override
        public double distance(double x, double z) {
            return Math.sqrt(x * x + z * z);
        }
    },
    SQUARE("square", 1) {
        @Override
        public double distance(double x, double z) {
            return Math.max(Math.abs(x), Math.abs(z));
        }
    };

    public static final StringRepresentable.EnumCodec<ZoneForm> CODEC = StringRepresentable.fromEnum(ZoneForm::values);

    private final String name;
    /** From the centre to its edge, compared to the distance of the corners along each axis. */
    private final float scale;

    ZoneForm(String name, float scale) {
        this.name = name;
        this.scale = scale;
    }

    /** How far a place is from the centre, to compare with {@link #reach}: all the edge is at the same distance. */
    public abstract double distance(double x, double z);

    /**
     * From the centre to the edge of a zone without margin, for corners at this distance along each axis. Their blocks
     * are in the zone.
     */
    public double reach(int radius) {
        return (radius + 0.5) * scale;
    }

    /** The same to the middle of the corners, where the circles are drawn. */
    double reachOfCorners(int radius) {
        return radius * scale;
    }

    /** The form and the size of a zone, for a text. */
    public Component describe(int side) {
        return Component.translatable("formation_zone.ctdmod." + name, side);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
