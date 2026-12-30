package net.ctd.ctdmod.client.skill;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.ctd.ctdmod.network.BriefFormationPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What the fingers leave in the air while they draw a formation: one great stroke of light. */
public final class DrawnFormation implements WorldEffect {
    /** When the brush touches the air and when it leaves it, in ticks. */
    private static final float FROM = 3.2f;
    private static final float TO = 12.5f;
    /** Ticks a part of the stroke takes to go out. */
    private static final float FADES = 9;
    private static final float WIDE = 0.030f;
    private static final float HALO = 0.095f;
    private static final float TIP = 0.10f;
    /** Two places of the hand are at least this far apart, in blocks. */
    private static final double STEP = 0.02;
    /** Between two places of the hand. */
    private static final int BENDS = 4;
    private static final int BLUE = 0x5AA9FF;
    private static final int WHITE = 0xEAF6FF;
    /** Before the eyes, everything is thinner. */
    private static final float OWN = 0.5f;
    /** Hairs of the brush, aside of the stroke as a share of its width. */
    private static final float[] HAIRS = {-2.1f, -1.5f, 1.4f, 2.2f};
    private static final double REACH = 64;

    /** A place of the hand, from the feet of the caster, and when it was there. */
    private record Place(Vec3 at, float when) {
    }

    private final Player caster;
    private final BriefCenter formation;
    private final List<Place> places = new ArrayList<>();
    private int age;

    private DrawnFormation(Player caster, BriefCenter formation) {
        this.caster = caster;
        this.formation = formation;
        // their own gesture began before the server told of it
        age = isOwn() ? SkillCaster.of(caster).age() : 0;
    }

    public static void show(BriefFormationPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        BriefCenter drawn = BriefFormations.read(minecraft.level, told);
        Player caster = drawn == null || !drawn.isDrawn() || drawn.runner().owner() == null ? null : minecraft.level.getPlayerByUUID(drawn.runner().owner());
        if (caster != null) {
            WorldEffects.add(new DrawnFormation(caster, drawn));
            WorldEffects.sound(caster.getEyePosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 1.5f);
        }
    }

    private boolean isOwn() {
        return caster == Minecraft.getInstance().player;
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age > TO + FADES || caster.isRemoved() || caster.level() != Minecraft.getInstance().level;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float now = age + partialTick;
        Vec3 feet = caster.getPosition(partialTick);
        boolean draws = now >= FROM && now <= TO && !formation.isOver();
        if (draws) {
            Vec3 hand = Hands.at(caster, Hands.RIGHT, partialTick).subtract(feet);
            if (places.isEmpty() || places.getLast().at.distanceTo(hand) > STEP) {
                places.add(new Place(hand, now));
            }
        }
        StarInk ink = new StarInk(new Matrix4f(fx.pose().last().pose()), fx.buffers());
        float size = CombatAnimator.isOnlyHands(caster) ? OWN : 1;
        if (places.size() > 1) {
            stroke(fx, ink, feet, now, size);
        }
        if (draws) {
            Vector3f tip = fx.local(feet.add(places.getLast().at));
            Vector3f[] facing = ink.facing(tip);
            ink.disc(tip, facing, TIP * size, 3, BLUE, 0.45f);
            ink.disc(tip, facing, TIP * 0.5f * size, 4, WHITE, 0.95f);
        }
    }

    private void stroke(FxBrush fx, StarInk ink, Vec3 feet, float now, float size) {
        int parts = (places.size() - 1) * BENDS;
        Vector3f[] line = new Vector3f[parts + 1];
        float[] left = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            int one = Math.min(i / BENDS, places.size() - 2);
            float between = (float) (i - one * BENDS) / BENDS;
            line[i] = fx.local(feet.add(bend(one, between)));
            left[i] = Mth.clamp(1 - (now - Mth.lerp(between, places.get(one).when, places.get(one + 1).when)) / FADES, 0, 1);
        }
        StarInk.Along fades = k -> left[Math.round(k * parts)];
        // thin where the brush came down
        StarInk.Along wide = k -> size * Math.min(1, 0.15f + 3 * k) * (0.35f + 0.65f * fades.at(k));
        ink.ribbon(line, k -> HALO * wide.at(k), 0, BLUE, k -> 0.16f * fades.at(k));
        ink.ribbon(line, k -> 1.6f * WIDE * wide.at(k), 1, BLUE, k -> 0.85f * fades.at(k));
        ink.ribbon(line, k -> 0.8f * WIDE * wide.at(k), 2, WHITE, k -> 0.95f * fades.at(k));
        for (float aside : HAIRS) {
            ink.ribbon(beside(ink, line, k -> aside * WIDE * wide.at(k)), k -> 0.12f * WIDE * wide.at(k), 2, WHITE, k -> 0.7f * fades.at(k));
        }
    }

    /** The same line, aside of it as it is seen. */
    private static Vector3f[] beside(StarInk ink, Vector3f[] line, StarInk.Along aside) {
        int last = line.length - 1;
        Vector3f[] moved = new Vector3f[line.length];
        for (int i = 0; i <= last; i++) {
            Vector3f way = new Vector3f(line[Math.min(last, i + 1)]).sub(line[Math.max(0, i - 1)]);
            Vector3f[] facing = ink.facing(line[i]);
            float x = way.dot(facing[0]), y = way.dot(facing[1]);
            float length = Math.max(1e-5f, Mth.sqrt(x * x + y * y));
            float by = aside.at((float) i / last) / length;
            moved[i] = new Vector3f(line[i]).fma(-y * by, facing[0]).fma(x * by, facing[1]);
        }
        return moved;
    }

    /** Through the places of the hand, without corners. */
    private Vec3 bend(int from, float between) {
        Vec3 a = places.get(Math.max(0, from - 1)).at;
        Vec3 b = places.get(from).at;
        Vec3 c = places.get(from + 1).at;
        Vec3 d = places.get(Math.min(places.size() - 1, from + 2)).at;
        return new Vec3(Mth.catmullrom(between, (float) a.x, (float) b.x, (float) c.x, (float) d.x), Mth.catmullrom(between, (float) a.y, (float) b.y, (float) c.y, (float) d.y),
                Mth.catmullrom(between, (float) a.z, (float) b.z, (float) c.z, (float) d.z));
    }

    @Override
    public Vec3 center() {
        return caster.position();
    }

    @Override
    public double reach() {
        return REACH;
    }
}
