package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.Talismans;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the arts of the Taoists are written with: paper that hangs in the air, and lightning that goes from one place to another. */
final class TaoistSigns {
    /** How high the middle of a talisman hangs, and half its height, in blocks. */
    static final double HANGS = 2.5;
    static final float PAPER = 1.15f;
    /** Ticks lightning keeps its shape. */
    private static final float FLICKER = 2;
    private static final float COMES = 7;

    private TaoistSigns() {
    }

    static boolean isTalisman(Mark mark) {
        return mark.index() >= Talismans.FIRST;
    }

    /** Where the middle of a talisman is. */
    static Vec3 paper(Mark mark, float time) {
        return up(mark.place(), HANGS + 0.14 * Mth.sin(time * 0.16f + mark.index() * 2.1f));
    }

    /** A sheet of paper that turns slowly on itself, over a seal on the ground. It comes from its author's hand. */
    static void talisman(ArtScene scene, ArtLight light, Mark mark, float time, float charge) {
        float flown = ramp(time, mark.from(), COMES);
        float shown = flown * (1 - ramp(time, mark.until(), 3));
        if (shown < 0.01f) {
            return;
        }
        Vec3 at = up(scene.origin(), 1.2).lerp(paper(mark, time), flown);
        float turn = 0.05f * time * (1 + 2 * (1 - flown)) + mark.index() * 1.3f;
        Vec3 u = new Vec3(Mth.cos(turn), 0, Mth.sin(turn));
        light.quad(Light.TALISMAN, at, u.scale(0.62 * PAPER), UP.scale(PAPER), LightningTint.CINNABAR, shown, mark.index());
        light.facing(Light.STAR, at, 0.9f + 1.4f * charge, 0.02f * time, scene.deep(), 0.35f * shown + 0.5f * charge * shown, mark.index());
        light.ground(Light.SEAL, mark.place(), 1.25f, 0.02f * time, scene.deep(), 0.7f * shown, 1);
        light.line(Light.CUT, up(mark.place(), 0.1), up(at, -PAPER), 0.05f, scene.deep(), 0.5f * shown, 2);
    }

    /** One was torn: its two halves and sparks. */
    static void torn(ArtScene scene, int part) {
        for (Mark mark : scene.marks()) {
            if (mark.index() == Talismans.FIRST + part) {
                Vec3 at = up(mark.place(), HANGS);
                scatter(scene, at, 0.5f, 26, 0.5);
                scene.sound(at, SoundEvents.BOOK_PAGE_TURN, 2.5f, 0.6f);
                scene.sound(at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.8f);
            }
        }
    }

    static int flicker(int seed, float time) {
        return seed * 31 + (int) (time / FLICKER) * 7;
    }

    /** Lightning between two places, with a thinner one that strays from it. */
    static void arc(ArtScene scene, ArtLight light, Vec3 from, Vec3 to, float half, float crooked, float time, float shown, int seed) {
        int shape = flicker(seed, time);
        light.bolt(from, to, half * 1.7f, crooked, LightningTint.NIGHT, 0.35f * shown, shape + 3);
        light.bolt(from, to, half, crooked, scene.deep(), shown, shape);
        light.bolt(from, to, half * 0.55f, crooked * 1.8f, scene.bright(), 0.7f * shown, shape + 11);
    }

    /** A bolt from the sky, that runs over the ground where it falls. @param since ticks after it struck */
    static void thunder(ArtScene scene, ArtLight light, Vec3 from, Vec3 at, float size, float since, int seed) {
        float shown = since < 0 ? 0 : 1 - ramp(since, 3, 7);
        if (shown > 0.01f) {
            arc(scene, light, from, at, 0.40f + 0.22f * size, 1.5f, since, shown, seed);
            light.pillar(at, 14, 0.35f * size, scene.deep(), 0.5f * fade(since, 0, 5));
            int runs = 7;
            for (int i = 0; i < runs; i++) {
                float angle = seed + i * Mth.TWO_PI / runs;
                light.bolt(up(at, 0.15), at.add(size * 1.05 * Mth.cos(angle), 0.15, size * 1.05 * Mth.sin(angle)), 0.22f, 0.35f, scene.bright(), shown, flicker(seed + i, since));
            }
        }
        Touches.burst(scene, light, at, size, since, seed);
    }

    static void rumble(ArtScene scene, Vec3 at, float size, float pitch) {
        scene.sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.2f, pitch);
        scene.sound(at, SoundEvents.TRIDENT_THUNDER.value(), 1.4f, pitch + 0.25f);
        scatter(scene, at, size, 10, 0.3);
        scene.quake(at, size);
    }
}
