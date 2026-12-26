package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.vfx.Joints;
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
    /** How much further than the hips the chest turns while walking, in radians: more, and the body would look cut in two. */
    private static final float WAIST_TWIST = 34 * Mth.DEG_TO_RAD;
    /** How far the hips turn to where they walk, in radians, and how long a step aside is for one ahead. */
    private static final float HIPS_FOLLOW = 42 * Mth.DEG_TO_RAD;
    private static final float STEP_ASIDE = 0.55f;
    private static final float STRAIN = 6 * Mth.DEG_TO_RAD;
    private static final float CROUCH_KNEE = 34 * Mth.DEG_TO_RAD;
    private static final float CROUCH_LEAN = 14 * Mth.DEG_TO_RAD;

    private final Quaternionf[] turns = new Quaternionf[Bone.ALL.length];
    private final Vector3f shift = new Vector3f();
    /** How far behind the middle of the weapon the right fist holds it, in pixels: a spear is held near its end. */
    private float along;
    /** How far in its scabbard the blade is, 0 to 1. */
    private float sheath;
    /** Whether the blade is on its way out of it, all of it. */
    private boolean draws;
    private float away;
    /** How much higher the hands are shown to the one who has this body, in pixels. */
    private float seen;

    /** The string of the bow in their left hand; nothing for who holds another weapon, in the right one. */
    @Nullable
    private BowString.State string;

    /** How far the whole body has turned to its left and rolled ahead, as one piece. The hips are already turned so. Degrees. */
    private float spin;
    private float flip;
    /** Whether it turned so around someone who stays ahead of it, and not on itself. */
    private boolean circles;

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

    float seen() {
        return seen;
    }

    void seen(float higher) {
        seen = higher;
    }

    public float sheath() {
        return sheath;
    }

    /** How much further than usual the one who moves sees their hands, in blocks. */
    float away() {
        return away;
    }

    void away(float blocks) {
        away = blocks;
    }

    void sheath(float deep, boolean out) {
        sheath = deep;
        draws = out;
    }

    public boolean draws() {
        return draws;
    }

    float along() {
        return along;
    }

    void along(float pixels) {
        along = pixels;
    }

    void string(@Nullable BowString.State now) {
        string = now;
    }

    @Nullable
    public BowString.State string() {
        return string;
    }

    void tumble(float toLeft, float ahead) {
        spin = Mth.wrapDegrees(toLeft);
        flip = Mth.wrapDegrees(ahead);
    }

    void circles(boolean aroundSomeone) {
        circles = aroundSomeone;
    }

    /** The body as if it did not turn as one piece. */
    void steady() {
        turn(Bone.HIPS).premul(new Quaternionf().rotationY(-spin * Mth.DEG_TO_RAD).rotateX(flip * Mth.DEG_TO_RAD).conjugate());
    }

    /** Only its spin again, around its own middle. */
    void spinAgain() {
        if (circles) {
            return;
        }
        Quaternionf around = new Quaternionf().rotationY(-spin * Mth.DEG_TO_RAD);
        turn(Bone.HIPS).premul(around);
        around.transform(shift);
    }

    public void set(BodyPose other) {
        for (Bone bone : Bone.ALL) {
            turn(bone).set(other.turn(bone));
        }
        shift.set(other.shift);
        seen = other.seen;
        along = other.along;
        sheath = other.sheath;
        draws = other.draws;
        away = other.away;
        string = other.string;
        spin = other.spin;
        flip = other.flip;
        circles = other.circles;
    }

    /** Goes towards another pose, 0 to 1. */
    public void mix(BodyPose to, float amount) {
        mix(to, amount, true);
    }

    /** @param twoEdges whether the weapon is the same once turned over in the hand */
    void mix(BodyPose to, float amount, boolean twoEdges) {
        for (Bone bone : Bone.ALL) {
            Quaternionf target = new Quaternionf(to.turn(bone));
            if (twoEdges && string == null && (bone == Bone.WEAPON || bone == Bone.WEAPON_L)) {
                Quaternionf other = new Quaternionf(target).mul(HALF_TURN);
                if (Math.abs(other.dot(turn(bone))) > Math.abs(target.dot(turn(bone)))) {
                    target = other;
                }
            }
            turn(bone).slerp(target, amount);
        }
        shift.lerp(to.shift, amount);
        seen = Mth.lerp(amount, seen, to.seen);
        along = Mth.lerp(amount, along, to.along);
        sheath = Mth.lerp(amount, sheath, to.sheath);
        draws = to.draws;
        away = Mth.lerp(amount, away, to.away);
        string = BowString.mix(string, to.string, amount);
        spin = Mth.rotLerp(amount, spin, to.spin);
        flip = Mth.rotLerp(amount, flip, to.flip);
        circles = to.circles;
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
        turn(Bone.WEAPON).set(carried(lean));
        turn(Bone.WEAPON_L).set(carried(lean)).rotateX(Mth.PI);
        shift.zero();
        seen = 0;
        along = 0;
        sheath = 0;
        draws = false;
        away = 0;
        string = null;
        spin = 0;
        flip = 0;
        circles = false;
    }

    /** How a fist holds a handle out of a fight. @param lean how the game leans it, in degrees */
    private static Quaternionf carried(float lean) {
        return new Quaternionf().rotationX(-Mth.HALF_PI).rotateY(Mth.PI).rotateX(lean * Mth.DEG_TO_RAD).rotateZ(-Mth.PI);
    }

    /** From the middle of a left fist at the end of an arm along y to the second weapon of a pair, its blade under the fist, out of a fight. */
    static Matrix4f carriedLeft(float lean) {
        return new Matrix4f().rotate(carried(lean).rotateX(Mth.PI)).rotateZ(Mth.PI).rotateY(Mth.HALF_PI);
    }

    /** The chest turned less than it is, by this share: the eyes do not turn with it, and would lose sight of the hands. */
    public BodyPose facing(float share) {
        Vector3f ahead = new Quaternionf(turn(Bone.HIPS)).mul(turn(Bone.TORSO)).transform(new Vector3f(0, 0, -1));
        turn(Bone.HIPS).premul(new Quaternionf().rotationY(-share * (float) Math.atan2(-ahead.x, -ahead.z)));
        return this;
    }

    /** Bends back a little more than it does, as someone who holds a blow back. */
    void strain(float amount) {
        turn(Bone.TORSO).rotateX(-STRAIN * amount);
    }

    /** Where an elbow or a fist is, in blocks, in the frame of the model. @param side -1 for the right arm, 1 for the left one */
    public Vector3f elbowAt(int side, boolean slim) {
        return elbow(side, turn(side < 0 ? Bone.ARM_R : Bone.ARM_L), slim).getTranslation(new Vector3f());
    }

    public Vector3f fistAt(int side, boolean slim) {
        return elbow(side, turn(side < 0 ? Bone.ARM_R : Bone.ARM_L), slim).rotate(turn(side < 0 ? Bone.FORE_R : Bone.FORE_L)).translate(0, FOREARM, 0)
                .getTranslation(new Vector3f());
    }

    /** As the body aims a blow while it walks: only what the weapon depends on. Radians. */
    public BodyPose aimed(float pitch, float walk, boolean crouching) {
        look(0, pitch);
        shift.mul(1 - CombatAnimator.walking(walk));
        if (crouching) {
            crouch(1);
        }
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

    /**
     * Gives the legs back to the usual walk, while the chest and the arms go on.
     *
     * @param amount 0 to 1
     * @param way    where they walk, in radians to the right of where they look: the hips turn that way as far as the chest lets
     *               them, and the legs swing along it
     */
    void walk(PlayerModel<?> model, float amount, float way) {
        Quaternionf before = new Quaternionf(turn(Bone.HIPS));
        Vector3f ahead = new Quaternionf(before).mul(turn(Bone.TORSO)).transform(new Vector3f(0, 0, -1));
        float chest = (float) Math.atan2(-ahead.x, -ahead.z);
        float yaw = Mth.clamp(Mth.clamp(way, -HIPS_FOLLOW, HIPS_FOLLOW), chest - WAIST_TWIST, chest + WAIST_TWIST);
        Quaternionf hips = turn(Bone.HIPS).slerp(new Quaternionf().rotationY(yaw), amount);
        turn(Bone.TORSO).premul(new Quaternionf(hips).conjugate().mul(before));
        leg(Bone.THIGH_R, Bone.SHIN_R, model.rightLeg, amount, way - yaw);
        leg(Bone.THIGH_L, Bone.SHIN_L, model.leftLeg, amount, way - yaw);
        shift.mul(1 - amount);
    }

    private void leg(Bone thigh, Bone shin, ModelPart usual, float amount, float aside) {
        // short steps aside: the legs would go through each other
        float swing = usual.xRot * Mth.lerp(Math.abs(Mth.sin(aside)), 1, STEP_ASIDE);
        turn(thigh).slerp(new Quaternionf().rotationY(aside).rotateX(swing).rotateY(-aside), amount);
        turn(shin).slerp(new Quaternionf().rotationX(Math.max(0, usual.xRot) * WALKING_KNEE), amount);
    }

    /** The game draws someone who crouches lower: the knees bend as much, and the chest leans. From 0 to 1. */
    void crouch(float amount) {
        turn(Bone.TORSO).premul(new Quaternionf().rotationX(amount * CROUCH_LEAN));
        for (Bone thigh : new Bone[] {Bone.THIGH_R, Bone.THIGH_L}) {
            turn(thigh).premul(new Quaternionf().rotationX(-amount * CROUCH_KNEE));
        }
        for (Bone shin : new Bone[] {Bone.SHIN_R, Bone.SHIN_L}) {
            turn(shin).rotateX(2 * amount * CROUCH_KNEE);
        }
    }

    private static void place(ModelPart part, Vector3f joint, Quaternionf turn) {
        part.setPos(joint.x, joint.y, joint.z);
        Joints.turn(part, turn);
    }

    /** Puts the parts of a model there. Its arms and its legs have no elbows nor knees: see {@link CombatBodyLayer}. */
    void apply(PlayerModel<?> model) {
        Vector3f middle = new Vector3f(0, WAIST, 0).add(shift);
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
     * The fist that holds the weapon, in blocks, in the frame of the model: the blade goes along y, its edges along x.
     *
     * @param slim arms of three pixels
     */
    public Matrix4f weapon(boolean slim) {
        return string == null ? weapon(-1, slim) : fist(1, slim).rotate(turn(Bone.WEAPON)).scale(16).rotateZ(Mth.PI).rotateY(Mth.HALF_PI);
    }

    /** The same for either weapon of a pair. @param side -1 for the right hand, 1 for the left one */
    public Matrix4f weapon(int side, boolean slim) {
        return fist(side, slim).rotate(turn(side < 0 ? Bone.WEAPON : Bone.WEAPON_L)).scale(16).rotateZ(Mth.PI).rotateY(Mth.HALF_PI);
    }

    private Matrix4f fist(int side, boolean slim) {
        return elbow(side, turn(side < 0 ? Bone.ARM_R : Bone.ARM_L), slim).rotate(turn(side < 0 ? Bone.FORE_R : Bone.FORE_L)).translate(0, FOREARM, 0);
    }

    /** The chest, in blocks, in the frame of the model: from the neck, y down. */
    Matrix4f chest() {
        return new Matrix4f().scale(1 / 16f).translate(shift).translate(0, WAIST, 0).rotate(turn(Bone.HIPS)).rotate(turn(Bone.TORSO)).translate(0, -WAIST, 0).scale(16);
    }

    /** The same frame, from the middle of the weapon: it slides in the fist. */
    public Matrix4f held(boolean slim) {
        return weapon(slim).translate(0, along / 16, 0);
    }

    private Matrix4f elbow(int side, Quaternionf arm, boolean slim) {
        Quaternionf chest = new Quaternionf(turn(Bone.HIPS)).mul(turn(Bone.TORSO));
        Vector3f shoulder = chest.transform(new Vector3f(side * SHOULDER_X, SHOULDER_Y, 0)).add(shift).add(0, WAIST, 0);
        return new Matrix4f().scale(1 / 16f).translate(shoulder).rotate(chest).rotate(arm).translate(side * (slim ? 0.5f : 1), ELBOW, 0);
    }

    /** Where the game draws what a hand holds, or wears. @param side -1 for the right one, 1 for the left one */
    Matrix4f hand(int side, boolean slim) {
        return elbow(side, turn(side < 0 ? Bone.ARM_R : Bone.ARM_L), slim).rotate(turn(side < 0 ? Bone.FORE_R : Bone.FORE_L)).translate(0, FOREARM, 0).scale(16).mul(wornAtFist());
    }

    /** The same from the middle of a fist at the end of an arm along y. */
    static Matrix4f wornAtFist() {
        return new Matrix4f().rotateX(-Mth.HALF_PI).rotateY(Mth.PI).translate(0, 0.125f, -0.0625f);
    }
}
