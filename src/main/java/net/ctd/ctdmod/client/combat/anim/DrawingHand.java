package net.ctd.ctdmod.client.combat.anim;

import org.joml.Vector3f;

import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** The right hand before the eyes of who draws a formation in the air: it goes all around what they look at, and never before it. */
final class DrawingHand {
    private static final String DRAWS = "instant_formation";
    /** When it touches the air, when it has gone around, and when it is back where the body has it, in ticks. */
    private static final float FROM = 3;
    private static final float TO = 11.5f;
    private static final float BACK = 14;
    /** The round, in blocks from the eyes. */
    private static final Vector3f CENTER = new Vector3f(0, 0.04f, -0.95f);
    private static final float WIDE = 0.74f;
    private static final float HIGH = 0.40f;
    /** Where it begins and ends, in degrees from the right, up. */
    private static final float BEGINS = 192;
    private static final float ENDS = -38;
    /** It comes from above. */
    private static final float ABOVE = 0.9f;
    /** The arm goes over what is looked at, then comes down on the right. */
    private static final Vector3f ELBOW_OVER = new Vector3f(0.95f, 0.98f, -0.65f);
    private static final Vector3f ELBOW_DOWN = new Vector3f(1.05f, -0.75f, -0.25f);
    private static final float TURNS_FROM = 0.45f;
    private static final float TURNS_TO = 0.85f;

    private DrawingHand() {
    }

    /** Moves the hand and the elbow while they draw. @param lower how much lower than the eyes both are drawn: this gesture does not wait for that */
    static void lead(LocalPlayer player, Vector3f hand, Vector3f elbow, float lower, float partialTick) {
        SkillCaster caster = SkillCaster.of(player);
        if (!caster.isCasting() || !caster.cue().movement().equals(DRAWS)) {
            return;
        }
        float now = caster.age() + partialTick;
        float leaves = (float) Mth.smoothstep(Mth.clamp((now - TO) / (BACK - TO), 0, 1));
        float along = Mth.clamp((now - FROM) / (TO - FROM), 0, 1);
        float angle = Mth.lerp(along, BEGINS, ENDS) * Mth.DEG_TO_RAD;
        float above = lower + ABOVE * (1 - Mth.clamp(now / FROM, 0, 1));
        float turned = (float) Mth.smoothstep(Mth.clamp((along - TURNS_FROM) / (TURNS_TO - TURNS_FROM), 0, 1));
        new Vector3f(CENTER).add(WIDE * Mth.cos(angle), HIGH * Mth.sin(angle) + above, 0).lerp(hand, leaves, hand);
        new Vector3f(ELBOW_OVER).add(0, above, 0).lerp(ELBOW_DOWN, turned).lerp(elbow, leaves, elbow);
    }
}
