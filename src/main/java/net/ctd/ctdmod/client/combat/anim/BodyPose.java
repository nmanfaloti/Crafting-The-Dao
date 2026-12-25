package net.ctd.ctdmod.client.combat.anim;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * How a body stands: the rotation of each bone in its parent, and the shift of the hips. In pixels, in the frame of the models of
 * the game: x to the left, y down, z back. The body turns around the waist, unlike the one of the game, that turns around the neck.
 */
public final class BodyPose {
    private static final float WAIST = 12;
    private static final float SHOULDER_X = 5;
    private static final float SHOULDER_Y = -10;
    private static final float HIP_X = 1.9f;
    private static final float ELBOW = 4;
    private static final float FOREARM = 5;
    /** Around the blade: the two edges of a sword are the same. */
    private static final Quaternionf HALF_TURN = new Quaternionf(0, 1, 0, 0);
    /** How much a knee bends when its leg is behind, as a share of the swing of the leg. */
    private static final float WALKING_KNEE = 0.7f;
    /** Share of the look up and down that the chest follows: the blows go where the player looks. */
    private static final float CHEST_FOLLOWS = 0.35f;
    /** Someone who crouches is drawn this much lower by the game. */
    private static final float CROUCH = 2;

    private final Quaternionf[] turns = new Quaternionf[Bone.ALL.length];
    private final Vector3f shift = new Vector3f();
    /** Height of the waist in the model. */
    private float waist = WAIST;

    public BodyPose() {
        for (int i = 0; i < turns.length; i++) {
            turns[i] = new Quaternionf();
        }
    }

    public Quaternionf turn(Bone bone) {
        return turns[bone.ordinal()];
    }

    Vector3f shift() {
        return shift;
    }

    public void set(BodyPose other) {
        for (Bone bone : Bone.ALL) {
            turn(bone).set(other.turn(bone));
        }
        shift.set(other.shift);
        waist = other.waist;
    }

    /** Goes towards another pose, 0 to 1. */
    public void mix(BodyPose to, float amount) {
        for (Bone bone : Bone.ALL) {
            Quaternionf target = new Quaternionf(to.turn(bone));
            if (bone == Bone.WEAPON) {
                Quaternionf other = new Quaternionf(target).mul(HALF_TURN);
                if (Math.abs(other.dot(turn(bone))) > Math.abs(target.dot(turn(bone)))) {
                    target = other;
                }
            }
            turn(bone).slerp(target, amount);
        }
        shift.lerp(to.shift, amount);
    }

    private static Quaternionf turnOf(ModelPart part) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    /**
     * The pose the game has just given to a player.
     *
     * @param lean how the game leans what they hold in the fist, in degrees
     */
    void read(PlayerModel<?> model, float lean) {
        Quaternionf chest = turnOf(model.body);
        Quaternionf in = new Quaternionf(chest).conjugate();
        turn(Bone.HIPS).identity();
        turn(Bone.TORSO).set(chest);
        turn(Bone.HEAD).set(in).mul(turnOf(model.head));
        turn(Bone.ARM_R).set(in).mul(turnOf(model.rightArm));
        turn(Bone.ARM_L).set(in).mul(turnOf(model.leftArm));
        turn(Bone.THIGH_R).set(turnOf(model.rightLeg));
        turn(Bone.THIGH_L).set(turnOf(model.leftLeg));
        for (Bone straight : new Bone[] {Bone.FORE_R, Bone.FORE_L, Bone.SHIN_R, Bone.SHIN_L}) {
            turn(straight).identity();
        }
        turn(Bone.WEAPON).rotationX(-Mth.HALF_PI).rotateY(Mth.PI).rotateX(lean * Mth.DEG_TO_RAD).rotateZ(-Mth.PI);
        shift.zero();
    }

    /** As the body aims a blow while it walks: only what the weapon depends on. Radians. */
    public BodyPose aimed(float pitch, float walk) {
        look(0, pitch);
        shift.mul(1 - CombatAnimator.walking(walk));
        return this;
    }

    /** Turns the head where the player looks, and some of the chest with it. Radians. */
    void look(float yaw, float pitch) {
        Quaternionf chest = new Quaternionf(turn(Bone.HIPS)).mul(turn(Bone.TORSO));
        Quaternionf head = new Quaternionf().rotationZYX(0, yaw, pitch).mul(chest).mul(turn(Bone.HEAD));
        chest.premul(new Quaternionf().rotationX(pitch * CHEST_FOLLOWS));
        turn(Bone.TORSO).set(new Quaternionf(turn(Bone.HIPS)).conjugate().mul(chest));
        turn(Bone.HEAD).set(chest.conjugate().mul(head));
    }

    /** Gives the legs back to the usual walk, 0 to 1, while the chest and the arms go on. */
    void walk(PlayerModel<?> model, float amount) {
        Quaternionf before = new Quaternionf(turn(Bone.HIPS));
        Quaternionf hips = turn(Bone.HIPS).slerp(new Quaternionf(), amount);
        Quaternionf in = new Quaternionf(hips).conjugate();
        turn(Bone.TORSO).premul(new Quaternionf(in).mul(before));
        leg(Bone.THIGH_R, Bone.SHIN_R, model.rightLeg, before, in, amount);
        leg(Bone.THIGH_L, Bone.SHIN_L, model.leftLeg, before, in, amount);
        shift.mul(1 - amount);
    }

    private void leg(Bone thigh, Bone shin, ModelPart usual, Quaternionf before, Quaternionf in, float amount) {
        Quaternionf now = new Quaternionf(before).mul(turn(thigh)).slerp(turnOf(usual), amount);
        turn(thigh).set(in).mul(now);
        turn(shin).slerp(new Quaternionf().rotationX(Math.max(0, usual.xRot) * WALKING_KNEE), amount);
    }

    private static void place(ModelPart part, Vector3f joint, Quaternionf turn) {
        Vector3f angles = turn.getEulerAnglesZYX(new Vector3f());
        part.setPos(joint.x, joint.y, joint.z);
        part.setRotation(angles.x, angles.y, angles.z);
    }

    /** Puts the parts of a model there. Its arms and its legs have no elbows nor knees: see {@link CombatBodyLayer}. */
    void apply(PlayerModel<?> model, boolean crouching) {
        waist = WAIST - (crouching ? CROUCH : 0);
        Vector3f middle = new Vector3f(0, waist, 0).add(shift);
        Quaternionf hips = turn(Bone.HIPS);
        Quaternionf chest = new Quaternionf(hips).mul(turn(Bone.TORSO));
        Vector3f neck = chest.transform(new Vector3f(0, -WAIST, 0)).add(middle);
        place(model.body, neck, chest);
        place(model.head, neck, new Quaternionf(chest).mul(turn(Bone.HEAD)));
        place(model.rightArm, chest.transform(new Vector3f(-SHOULDER_X, SHOULDER_Y, 0)).add(middle), new Quaternionf(chest).mul(turn(Bone.ARM_R)));
        place(model.leftArm, chest.transform(new Vector3f(SHOULDER_X, SHOULDER_Y, 0)).add(middle), new Quaternionf(chest).mul(turn(Bone.ARM_L)));
        place(model.rightLeg, hips.transform(new Vector3f(-HIP_X, 0, 0)).add(middle), new Quaternionf(hips).mul(turn(Bone.THIGH_R)));
        place(model.leftLeg, hips.transform(new Vector3f(HIP_X, 0, 0)).add(middle), new Quaternionf(hips).mul(turn(Bone.THIGH_L)));
    }

    /**
     * Where the weapon is held, in blocks, in the frame of the model: the blade goes along y, its edges along x.
     *
     * @param slim arms of three pixels
     */
    public Matrix4f weapon(boolean slim) {
        return elbow(-1, turn(Bone.ARM_R), slim).rotate(turn(Bone.FORE_R)).translate(0, FOREARM, 0).rotate(turn(Bone.WEAPON)).scale(16).rotateZ(Mth.PI).rotateY(Mth.HALF_PI);
    }

    private Matrix4f elbow(int side, Quaternionf arm, boolean slim) {
        Quaternionf chest = new Quaternionf(turn(Bone.HIPS)).mul(turn(Bone.TORSO));
        Vector3f shoulder = chest.transform(new Vector3f(side * SHOULDER_X, SHOULDER_Y, 0)).add(shift).add(0, waist, 0);
        return new Matrix4f().scale(1 / 16f).translate(shoulder).rotate(chest).rotate(arm).translate(side * (slim ? 0.5f : 1), ELBOW, 0);
    }

    /** Where the game draws what the left hand holds. */
    Matrix4f leftHand(boolean slim) {
        return elbow(1, turn(Bone.ARM_L), slim).rotate(turn(Bone.FORE_L)).translate(0, -ELBOW, 0).scale(16)
                .rotateX(-Mth.HALF_PI).rotateY(Mth.PI).translate(0, 0.125f, -0.625f);
    }
}
