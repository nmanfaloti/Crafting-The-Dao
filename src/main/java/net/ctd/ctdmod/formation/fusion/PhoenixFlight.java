package net.ctd.ctdmod.formation.fusion;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The way of the bird of a {@link GuardianPhoenixPower}: an 8 over both zones. Both sides find the same one, so that
 * nothing has to be sent while it flies.
 */
public record PhoenixFlight(Vec3 middle, Vec3 along, Vec3 aside) {
    /** How long a dive takes, and when it hurts. */
    public static final int DIVE_TICKS = 30;
    static final int IMPACT_TICK = 15;
    private static final int TURN_TICKS = 160;
    /** Share of the zones it goes to. */
    private static final double SPAN = 0.6;
    private static final double SWAY = 0.6;
    /** How far from the ground a dive goes. */
    private static final double LOWEST = 1.6;

    public static PhoenixFlight over(MergedZones zones, float height) {
        Vec3 first = MergedZones.centerOf(zones.first());
        Vec3 way = MergedZones.centerOf(zones.second()).subtract(first).multiply(1, 0, 1).normalize();
        double least = Math.min(zones.first().reach(), zones.second().reach());
        double length = MergedZones.centerOf(zones.second()).distanceTo(first) / 2 + least * SPAN;
        return new PhoenixFlight(first.lerp(MergedZones.centerOf(zones.second()), 0.5).add(0, height, 0),
                way.scale(length), new Vec3(-way.z, 0, way.x).scale(least * SPAN));
    }

    /** Where it is this long after it came out, when it does not dive. */
    public Vec3 at(double age) {
        double turn = age / TURN_TICKS * Mth.TWO_PI;
        return middle.add(along.scale(Math.sin(turn))).add(aside.scale(Math.sin(2 * turn)))
                .add(0, SWAY * Math.sin(3 * turn), 0);
    }

    /** The same while it dives to a place. */
    public Vec3 diving(double age, Vec3 target, double diveAge) {
        double close = Mth.square(Math.sin(Math.PI * Mth.clamp(diveAge / DIVE_TICKS, 0, 1)));
        return at(age).lerp(target.add(0, LOWEST, 0), close);
    }
}
