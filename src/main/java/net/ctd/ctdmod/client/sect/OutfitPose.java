package net.ctd.ctdmod.client.sect;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.Bone;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** Where each {@link Joint} of a body has gone from where it is at rest, in blocks. */
final class OutfitPose {
    /** A body at rest, and what floats around it where it is sewn. */
    static final OutfitPose STILL = new OutfitPose(1, 0, CapeSwing.NONE);

    /** From this angle on, in radians, a limb is bent all the way. */
    private static final float BENT = 0.6f;
    /** With limbs bent less than this, from 0 to 1, nobody sees that they are. */
    private static final float STRAIGHT = 0.01f;
    /** Legs turned less than this from the chest, in radians, or away from it by less than this, in blocks, are those of someone who stands. */
    private static final float STANDING = 0.05f;

    private final Matrix4f[] moves = new Matrix4f[Joint.ALL.length];
    private final float[] bends = new float[Joint.ALL.length];

    /** What floats around it: from folded, 0, to open, 1, and for how long it has been floating, in seconds. */
    private final float open;
    private final float seconds;
    private final CapeSwing cape;

    private OutfitPose(float open, float seconds, CapeSwing cape) {
        this.open = open;
        this.seconds = seconds;
        this.cape = cape;
        for (int i = 0; i < moves.length; i++) {
            moves[i] = new Matrix4f();
        }
    }

    Matrix4f of(Joint joint) {
        return moves[joint.ordinal()];
    }

    Matrix4f of(OutfitFloat floating) {
        return floating.move(open, seconds);
    }

    CapeSwing cape() {
        return cape;
    }

    /** How bent this limb is, from 0 to 1. */
    float bent(Joint limb) {
        return bends[limb.ordinal()];
    }

    boolean hasStraightLimbs() {
        for (float bend : bends) {
            if (bend > STRAIGHT) {
                return false;
            }
        }
        return true;
    }

    /** Whether the legs go on right under the chest. */
    boolean isStanding() {
        return of(Joint.LEG_R).equals(of(Joint.CHEST), STANDING) && of(Joint.LEG_L).equals(of(Joint.CHEST), STANDING);
    }

    /** The pose the body of this one has just taken: their model tells it, but for elbows and knees, that it does not have. */
    static OutfitPose of(LivingEntity entity, HumanoidModel<?> model) {
        OutfitPose pose = new OutfitPose(OutfitReadiness.of(entity), OutfitReadiness.age(entity) / SharedConstants.TICKS_PER_SECOND, CapeSwing.of(entity));
        pose.read(Joint.HEAD, model.head);
        pose.read(Joint.CHEST, model.body);
        pose.read(Joint.ARM_R, model.rightArm);
        pose.read(Joint.ARM_L, model.leftArm);
        pose.read(Joint.LEG_R, model.rightLeg);
        pose.read(Joint.LEG_L, model.leftLeg);
        BodyPose fight = CombatAnimator.shown(entity);
        float seated = fight == null ? MeditationClient.assise(entity) : 0;
        pose.bend(Joint.ARM_R, fight != null ? fight.turn(Bone.FORE_R) : MeditationClient.coude(-1, seated));
        pose.bend(Joint.ARM_L, fight != null ? fight.turn(Bone.FORE_L) : MeditationClient.coude(1, seated));
        pose.bend(Joint.LEG_R, fight != null ? fight.turn(Bone.SHIN_R) : MeditationClient.genou(-1, seated));
        pose.bend(Joint.LEG_L, fight != null ? fight.turn(Bone.SHIN_L) : MeditationClient.genou(1, seated));
        return pose;
    }

    private void read(Joint joint, ModelPart part) {
        of(joint).translation(part.x / 16, part.y / 16, part.z / 16).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale)
                .translate(-joint.x / 16, -joint.y / 16, 0);
    }

    private void bend(Joint limb, Quaternionf turn) {
        Joint end = limb.end();
        bends[limb.ordinal()] = Math.min(1, 2 * (float) Math.acos(Math.min(1, Math.abs(turn.w))) / BENT);
        of(end).set(of(limb)).translate(end.x / 16, end.y / 16, 0).rotate(turn).translate(-end.x / 16, -end.y / 16, 0);
    }
}
