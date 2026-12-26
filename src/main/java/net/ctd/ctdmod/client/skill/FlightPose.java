package net.ctd.ctdmod.client.skill;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.WeaponHold;
import net.ctd.ctdmod.skill.effect.FlyingSword;
import net.ctd.ctdmod.skill.effect.FlyingWeapon;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** How a weapon that flies is held by nobody: its length along y, its blade in the plane of x and y, around the place that follows its way. */
public final class FlightPose {
    /** So near its owner, in blocks, it begins to turn, and has turned: it comes into the hand by its handle, that takes it about three blocks away. */
    private static final float TURNS = 7;
    private static final float TURNED = 3.5f;
    /** How it leans in its turns: so many times what it turns in a tick, and no more than this, in degrees. */
    private static final float LEAN = 4;
    private static final float LEANEST = 70;
    /** Turns in a tick as it falls, in degrees. */
    private static final float TUMBLE = 24;

    private static final int RIGHT = 1;
    /** From the middle to each weapon of a pair as they come back to both hands, in blocks. */
    private static final float PARTED = 0.25f;

    private FlightPose() {
    }

    /**
     * A weapon, or one of the two of a pair.
     *
     * @param held from the weapon, its hand at the origin, to the world around its place
     * @param left whether it is that of the left hand
     */
    public record Piece(Matrix4f held, boolean left) {
    }

    public static List<Piece> pieces(FlyingSword sword, float partialTick) {
        FlyingWeapon weapon = sword.weapon();
        WeaponHold.Edge edge = WeaponHold.edge(sword.item());
        float middle = weapon == null ? (edge.from() + edge.to()) / 2 : weapon.middle().orElse((edge.from() + edge.to()) / 2);
        FlyingWeapon.Pair pair = pair(sword);
        if (pair == null) {
            return List.of(new Piece(new Matrix4f().rotation(turn(sword, partialTick)).translate(0, -middle, 0), false));
        }
        return List.of(piece(sword, pair, RIGHT, middle, partialTick), piece(sword, pair, -RIGHT, middle, partialTick));
    }

    private static Piece piece(FlyingSword sword, FlyingWeapon.Pair pair, int side, float middle, float partialTick) {
        if (pair.kind() == FlyingWeapon.Together.SIDE_BY_SIDE) {
            float ahead = pair.ahead() * lead(sword, pair, partialTick) * (1 - turned(sword, partialTick));
            return new Piece(new Matrix4f().rotation(turn(sword, partialTick)).translate(side * pair.apart(), side * ahead - middle, 0), side != RIGHT);
        }
        Matrix4f held = sword.state() == FlyingSword.State.FALLS ? new Matrix4f().rotation(turn(sword, partialTick)).rotateZ(side == RIGHT ? 0 : Mth.PI)
                : across(new Matrix4f().rotation(ahead(sword, partialTick)), sword, side, PARTED * turned(sword, partialTick), partialTick);
        return new Piece(held.translate(0, -middle, side * pair.apart()), side != RIGHT);
    }

    /** Lies across the way, and turns around it; near the hand it parts from the other one, and comes by its handle. */
    private static Matrix4f across(Matrix4f ahead, FlyingSword sword, int side, float parted, float partialTick) {
        float turned = turned(sword, partialTick);
        return ahead.rotateY(-angle(sword, partialTick) * Mth.DEG_TO_RAD).translate(-side * parted, 0, 0)
                .rotateZ(-side * Mth.HALF_PI * (1 + turned)).rotateY(side * Mth.HALF_PI * (1 - turned));
    }

    /** How far the right one of a pair is before the other, from -1 to 1. */
    private static float lead(FlyingSword sword, FlyingWeapon.Pair pair, float partialTick) {
        return Mth.sin(Mth.TWO_PI * (sword.tickCount + partialTick) / pair.beat());
    }

    /** From its place to where each line of light behind it begins, in blocks: one for each piece that flies on its own. */
    public static List<Vector3f> lines(FlyingSword sword, float partialTick) {
        FlyingWeapon.Pair pair = pair(sword);
        if (pair == null || pair.kind() != FlyingWeapon.Together.SIDE_BY_SIDE) {
            return List.of(new Vector3f());
        }
        Vector3f right = turn(sword, partialTick).transform(new Vector3f(pair.apart(), 0, 0));
        return List.of(right, new Vector3f(right).negate());
    }

    /** The one of these that is before the others. */
    public static Vector3f first(FlyingSword sword) {
        FlyingWeapon.Pair pair = pair(sword);
        List<Vector3f> lines = lines(sword, 1);
        return pair == null || lead(sword, pair, 1) >= 0 ? lines.getFirst() : lines.getLast();
    }

    /** From a weapon along y to how it is now; of a pair, the right one. */
    public static Quaternionf turn(FlyingSword sword, float partialTick) {
        FlyingWeapon.Spin spin = spin(sword);
        boolean wheel = spin != null && spin.axis() == FlyingWeapon.Axis.FLAT && !spin.passing();
        float turned = turned(sword, partialTick);
        Quaternionf turn = ahead(sword, partialTick, wheel ? turned : 1);
        if (sword.state() == FlyingSword.State.FALLS) {
            return turn.rotateZ(TUMBLE * (sword.tickCount + partialTick) * Mth.DEG_TO_RAD);
        }
        if (spin != null && spin.axis() == FlyingWeapon.Axis.WAY) {
            return across(new Matrix4f().rotation(turn), sword, RIGHT, 0, partialTick).getNormalizedRotation(new Quaternionf());
        }
        turn.rotateZ(Mth.PI * turned);
        float angle = angle(sword, partialTick) * Mth.DEG_TO_RAD;
        if (wheel) {
            return turn.rotateZ(angle);
        }
        if (!sword.state().isBack()) {
            turn.rotateY(Mth.clamp(-LEAN * Mth.wrapDegrees(sword.getYRot() - sword.yRotO), -LEANEST, LEANEST) * Mth.DEG_TO_RAD);
        }
        return spin != null && spin.axis() == FlyingWeapon.Axis.LENGTH ? turn.rotateY(angle) : turn.rotateZ(angle);
    }

    /** How much of its handle it already shows to the hand that waits for it, 0 to 1. */
    private static float turned(FlyingSword sword, float partialTick) {
        return sword.state().isBack() ? 1 - Mth.clamp((left(sword, partialTick) - TURNED) / (TURNS - TURNED), 0, 1) : 0;
    }

    /** From something along y to where the weapon points, before it turns in any way. */
    public static Quaternionf ahead(FlyingSword sword, float partialTick) {
        return ahead(sword, partialTick, 1);
    }

    /** @param steep how much of its climbs and dives it follows, 0 to 1: a wheel stays level */
    private static Quaternionf ahead(FlyingSword sword, float partialTick, float steep) {
        float yaw = Mth.rotLerp(partialTick, sword.yRotO, sword.getYRot());
        Vector3f way = Vec3.directionFromRotation(steep * Mth.lerp(partialTick, sword.xRotO, sword.getXRot()), yaw).toVector3f();
        Vector3f aside = Vec3.directionFromRotation(0, yaw + 90).toVector3f();
        return new Quaternionf().setFromNormalized(new Matrix3f(aside, way, new Vector3f(aside).cross(way)));
    }

    /** How far its spin brought it, in degrees. It ends as the weapon comes back to the hand. */
    private static float angle(FlyingSword sword, float partialTick) {
        FlyingWeapon.Spin spin = spin(sword);
        if (spin == null) {
            return 0;
        }
        if (spin.passing()) {
            float turned = sword.passedAt() == null ? 0 : spin.speed() * sword.sincePass(partialTick);
            return Math.abs(turned) < 360 ? turned : 0;
        }
        return spin.speed() * (sword.state().isBack() ? Math.max(0, left(sword, partialTick) - TURNS) : sword.tickCount + partialTick);
    }

    /** Whether it turns without end now. */
    public static boolean isSpinning(FlyingSword sword, float partialTick) {
        FlyingWeapon.Spin spin = spin(sword);
        return spin != null && !spin.passing() && sword.state() != FlyingSword.State.FALLS && (!sword.state().isBack() || left(sword, partialTick) > TURNS);
    }

    @Nullable
    private static FlyingWeapon.Pair pair(FlyingSword sword) {
        return sword.weapon() == null ? null : sword.weapon().pair().orElse(null);
    }

    @Nullable
    private static FlyingWeapon.Spin spin(FlyingSword sword) {
        return sword.weapon() == null ? null : sword.weapon().spin();
    }

    /** From it to its owner, in blocks. */
    private static float left(FlyingSword sword, float partialTick) {
        Entity owner = sword.level().getEntity(sword.owner());
        return owner == null ? TURNED : (float) sword.getPosition(partialTick).distanceTo(owner.getEyePosition(partialTick));
    }
}
