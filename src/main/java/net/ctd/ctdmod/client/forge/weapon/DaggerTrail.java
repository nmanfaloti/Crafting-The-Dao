package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.ctd.ctdmod.client.combat.anim.FirstPersonFight;
import net.ctd.ctdmod.client.combat.anim.Swing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** What each of two short blades leaves: a few threads side by side, as claws would, the one of the point the longest to go. */
public final class DaggerTrail extends BladeTrail {
    /** Where the threads leave the blade, as a share of what cuts of it, how wide they are in blocks, and how bright. */
    private static final float[] FROM = {1, 0.72f, 0.44f, 0.16f};
    private static final float[] WIDE = {0.022f, 0.014f, 0.011f, 0.008f};
    private static final float[] BRIGHT = {0.95f, 0.7f, 0.5f, 0.35f};

    private final int[] hands;
    /** The hand whose trail is being drawn: each is seen in a frame of its own. */
    private int side;

    private DaggerTrail(LivingEntity body, CombatAnimation movement) {
        super(body, movement);
        hands = movement.fists();
    }

    private DaggerTrail(LivingEntity body, CombatAnimation movement, Swing swing) {
        super(body, movement, swing);
        hands = swing.fists();
    }

    /** Those of all the blows of a movement. */
    public static List<BladeTrail> of(LivingEntity body, CombatAnimation movement) {
        List<BladeTrail> all = new ArrayList<>();
        all.add(new DaggerTrail(body, movement));
        movement.swings().forEach(swing -> all.add(new DaggerTrail(body, movement, swing)));
        return all;
    }

    @Override
    protected BodyPose framed(BodyPose body, Vector3f further) {
        return FirstPersonFight.framed(body, side);
    }

    @Override
    void draw(LightBrush light, Sampler sampler, boolean slim, int rgb, float shown) {
        for (int hand : hands) {
            side = hand;
            for (int i = 0; i < FROM.length; i++) {
                float along = Mth.lerp(FROM[i], edge().from(), edge().to());
                float wide = WIDE[i];
                float bright = BRIGHT[i];
                float gone = (float) i / FROM.length * (1 - shown);
                Vector3f[] way = sampler.points((Matrix4f body, BodyPose pose) -> new Matrix4f(body).mul(pose.weapon(hand, slim)).transformPosition(new Vector3f(0, along, 0)));
                light.ribbon(LightBrush.Light.SLASH, way, k -> wide * (0.15f + 0.85f * k), rgb, k -> Math.max(0, bright * shown * Mth.sqrt(k) - gone), true, 3 + i);
            }
        }
    }
}
