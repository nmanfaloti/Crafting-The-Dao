package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.arc;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.isTalisman;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.paper;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.rumble;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.talisman;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.thunder;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.NorthStarShape;
import net.ctd.ctdmod.skill.art.shape.YuStepsShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the head of the Taoists alone does: the seal on someone, the walk on the stars, and the North Star that falls. */
final class TaoistWonders {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "seal", new Seal(),
            "yu_steps", new YuSteps(),
            "north_star", new NorthStar());
    private static final double SKY = 26;

    private TaoistWonders() {
    }

    // ------------------------------------------------------------------ the seal

    /** A talisman on someone, that beats faster and faster under a ring that closes on them; it leaves them, and lightning falls there. */
    private static final class Seal implements ArtPainter {
        private static final float FLIES = 8;
        private static final int BEAT = 14;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 8);
        }

        /** Who carries it: the one nearest to where it was aimed. */
        private static LivingEntity bearer(ArtScene scene) {
            LivingEntity body = scene.body();
            return body == null ? null : scene.level().getNearestPlayer(scene.place().x, scene.place().y, scene.place().z, 48, one -> one != body && !one.isSpectator()) instanceof LivingEntity one ? one : null;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark mark = scene.marks().getFirst();
            LivingEntity bearer = scene.isVague(mark) ? bearer(scene) : null;
            Vec3 foot = scene.isVague(mark) ? bearer == null ? scene.place() : bearer.getPosition(Mth.frac(time)) : mark.place();
            float flown = ramp(time, 0, FLIES);
            float shown = 1 - ramp(time, mark.at(), 3);
            float come = Mth.clamp(time / mark.at(), 0, 1);
            if (shown > 0.01f) {
                float pulse = Mth.abs(Mth.sin(come * come * 34));
                Vec3 at = up(scene.origin(), 1.3).lerp(up(foot, 3.1), flown);
                float turn = 0.08f * time;
                light.quad(Light.TALISMAN, at, new Vec3(Mth.cos(turn), 0, Mth.sin(turn)).scale(0.55), UP.scale(1), LightningTint.CINNABAR, shown, 1);
                light.facing(Light.STAR, at, 1.1f + pulse, 0, scene.deep(), (0.3f + 0.6f * pulse) * shown, 2);
                float wide = mark.size();
                light.ring(up(foot, 0.06), wide, 0.08f, LightningTint.CINNABAR, flown * shown * (0.55f + 0.45f * pulse));
                light.ring(up(foot, 0.07), wide * (1.02f - come), 0.06f, scene.bright(), flown * shown);
                light.ground(Light.SEAL, foot, wide * 0.96f, 0.02f * time, scene.deep(), flown * shown * (0.25f + 0.6f * come), 1);
            }
            scene.announce(light, mark, time);
            thunder(scene, light, up(mark.place(), SKY).add(3, 0, 1), mark.place(), mark.size(), time - mark.at(), 3);
            float after = time - mark.at();
            for (int i = 0; i < 8 && after >= 0; i++) {              // the eight trigrams of its edge, struck one after the other
                float angle = i * Mth.TWO_PI / 8;
                Vec3 at = mark.place().add(0.92 * mark.size() * Mth.cos(angle), 0, 0.92 * mark.size() * Mth.sin(angle));
                arc(scene, light, up(at, 9), at, 0.28f, 0.6f, time, fade(after, 0.4f * i, 7), 40 + i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark mark = scene.marks().getFirst();
            int left = mark.at() - time;
            if (left > 0 && left % Math.max(3, Math.min(BEAT, left / 3)) == 0) {
                LivingEntity bearer = bearer(scene);
                scene.sound(bearer == null ? scene.place() : bearer.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.6f, 1.7f - left / 80f);
            }
            if (left == 0) {
                rumble(scene, mark.place(), mark.size(), 0.6f);
                scene.tremble(0.6f);
            }
        }
    }

    // ------------------------------------------------------------------ the walk

    /** A star lights up under each step, tied to the one before; a bolt falls on it, and in the end the whole walk burns. */
    private static final class YuSteps implements ArtPainter {
        private static final double HIGH = 3;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.5f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float left = 1 - ramp(time, mark.until() - 8, 8);
                if (mark.index() >= YuStepsShape.WALK) {
                    walk(scene, light, mark, time, left);
                } else {
                    scene.announce(light, mark, time);
                    float since = time - mark.at();
                    float shown = ramp(time, mark.from(), 4) * left;
                    light.ground(Light.SIGIL, mark.place(), 1.5f + 0.6f * fade(since, 0, 8), 0.4f * mark.index(), scene.deep(), shown, mark.index());
                    light.facing(Light.STAR, up(mark.place(), 0.4), 1.2f + 1.8f * fade(since, 0, 8), 0, scene.bright(), shown, mark.index());
                    thunder(scene, light, up(mark.place(), SKY).add(3 * Mth.sin(mark.index() * 2), 0, 3 * Mth.cos(mark.index() * 3)), mark.place(), mark.size(), since, mark.index() + 1);
                }
            }
            for (Track track : scene.tracks()) {
                if (time >= track.from() && time <= track.until() + 4) {
                    Vec3 on = up(track.at(Math.min(time, track.until())), 1);
                    light.line(Light.CUT, up(track.points().getFirst(), 1), on, 0.7f, scene.deep(), 1 - ramp(time, track.until(), 4), track.index());
                    light.facing(Light.STAR, on, 1.6f, time, scene.bright(), 1 - ramp(time, track.until(), 3), 1);
                }
            }
        }

        private static void walk(ArtScene scene, ArtLight light, Mark mark, float time, float left) {
            Vec3 to = mark.place().add(mark.way().scale(mark.length()));
            scene.announceStrip(light, mark, time);
            light.line(Light.CUT, up(mark.place(), 0.12), up(to, 0.12), 0.12f, scene.deep(), left, mark.index());
            float shown = time < mark.at() ? 0 : 1 - ramp(time, mark.at() + 4, 7);
            if (shown > 0.01f) {
                Vec3 middle = mark.place().lerp(to, 0.5);
                light.quad(Light.VEIL, up(middle, HIGH / 2), mark.way().scale(mark.length() / 2), UP.scale(HIGH / 2), scene.deep(), 0.8f * shown, mark.index());
                arc(scene, light, up(mark.place(), 0.4), up(to, 0.4), 0.45f, 0.6f, time, shown, mark.index());
                arc(scene, light, up(mark.place(), 1.9), up(to, 1.9), 0.35f, 0.7f, time, shown, mark.index() + 30);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    if (mark.index() < YuStepsShape.WALK) {
                        rumble(scene, mark.place(), mark.size(), 0.7f + 0.09f * mark.index());
                        scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.7f + 0.13f * mark.index());
                    } else if (mark.index() == YuStepsShape.WALK) {
                        scene.sound(scene.author(), SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 1.3f);
                        scene.tremble(0.7f);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ the North Star

    /** A star of crystal comes down, fed by the talismans: with each one torn, it is smaller. */
    private static final class NorthStar implements ArtPainter {
        /** Where its spikes point: up, down, and in rings between. */
        private static final int SPIKES = 8;
        private static final float CORE = 0.36f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.7f * during(time, 0, scene.length(), 20);
        }

        private static Mark star(ArtScene scene) {
            return scene.marks().stream().filter(mark -> mark.index() == NorthStarShape.STAR).findFirst().orElseThrow();
        }

        /** Where its middle is: it hangs for long, then dives. */
        private static Vec3 middle(Mark star, float time) {
            float on = Mth.clamp((time - star.from()) / (star.at() - star.from()), 0, 1);
            return up(star.place(), NorthStarShape.SKY * (1 - 0.35 * on - 0.65 * Math.pow(on, 7)));
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark star = star(scene);
            Vec3 heart = middle(star, time);
            for (Mark mark : scene.marks()) {
                if (isTalisman(mark)) {
                    talisman(scene, light, mark, time, 0.5f + 0.5f * Mth.sin(0.3f * time + mark.index()));
                    float feeds = during(time, Math.max(star.from(), mark.from() + 6), mark.until(), 5);
                    if (feeds > 0.01f) {
                        Vec3 from = paper(mark, time);
                        light.line(Light.CUT, from, heart, 0.35f, scene.deep(), 0.55f * feeds, mark.index());
                        float on = Mth.frac(0.05f * time + 0.37f * mark.index());
                        light.line(Light.SPARK, from.lerp(heart, on), from.lerp(heart, Math.min(1, on + 0.12)), 0.22f, scene.bright(), feeds, mark.index());
                    }
                } else if (mark.index() != NorthStarShape.STAR) {
                    piece(scene, light, mark, time);
                }
            }
            told(scene, light, star, time);
            float shown = ramp(time, star.from() - 12, 14) * (1 - ramp(time, star.at() + 1, 5));
            if (shown > 0.01f) {
                crystal(scene, light, heart, 0.30f * star.size() + 0.8f, time, shown);
            }
            fallen(scene, light, star, time);
        }

        /** What it will crush: one circle, that fills up. */
        private static void told(ArtScene scene, ArtLight light, Mark star, float time) {
            float shown = during(time, star.from(), star.at(), 6);
            if (shown > 0.01f) {
                float on = Mth.clamp((time - star.from()) / (star.at() - star.from()), 0, 1);
                light.ring(up(star.place(), 0.06), star.size(), 0.16f, scene.bright(), shown);
                light.ring(up(star.place(), 0.06), star.size() * on, 0.10f, scene.deep(), shown);
                light.ground(Light.SEAL, star.place(), star.size(), 0.004f * time, scene.deep(), shown * (0.25f + 0.5f * on), 7);
                light.ground(Light.GROUND, star.place(), star.size() * on, 0, scene.deep(), 0.5f * shown, 3);
            }
        }

        /** Its branches go through its heart, thin at both ends. */
        private static void crystal(ArtScene scene, ArtLight light, Vec3 at, float size, float time, float shown) {
            float turn = 0.03f * time;
            for (int i = 0; i < SPIKES / 2; i++) {
                float angle = turn + i * Mth.TWO_PI / SPIKES;
                boolean great = i % 2 == 0;
                branch(scene, light, at, new Vec3(Mth.cos(angle), great ? 0 : 0.7 * (i == 1 ? 1 : -1), Mth.sin(angle)).normalize().scale(size * (great ? 2.1 : 1.4)), 0.42f * size, shown, i);
            }
            branch(scene, light, up(at, -0.4 * size), UP.scale(2.9 * size), 0.52f * size, shown, 40);
            light.facing(Light.STAR, at, size * 2.1f, 0.4f * turn, LightningTint.NIGHT, 0.55f * shown, 3);
            light.facing(Light.STAR, at, size * CORE * 3.4f, -turn, scene.bright(), shown, 4);
            for (int i = 0; i < 3; i++) {
                float angle = i * 2.1f + turn;
                Vec3 off = new Vec3(Mth.cos(angle), Mth.sin(3 * angle), Mth.sin(angle)).scale(size * 1.3);
                arc(scene, light, at, at.add(off), 0.10f * size, 0.18f * size, time, 0.7f * shown, 60 + i);
            }
        }

        private static void branch(ArtScene scene, ArtLight light, Vec3 at, Vec3 out, float half, float shown, int seed) {
            light.line(Light.CUT, at.subtract(out), at.add(out), half, scene.deep(), shown, seed);
            light.line(Light.CUT, at.subtract(out.scale(0.8)), at.add(out.scale(0.8)), 0.4f * half, LightningTint.WHITE, shown, seed + 20);
        }

        private static void piece(ArtScene scene, ArtLight light, Mark mark, float time) {
            scene.announce(light, mark, time);
            if (scene.isVague(mark)) {
                return;
            }
            float falls = 1 - ramp(time, mark.at() - 6, 6);
            float shown = ramp(time, mark.at() - 7, 2) * (1 - ramp(time, mark.at() + 2, 5));
            Vec3 at = mark.place().add(7 * falls, 26 * falls, 4 * falls);
            Vec3 tail = mark.place().add(7 * falls + 1.8, 26 * falls + 6.5, 4 * falls + 1);
            light.line(Light.CUT, tail, at, 0.8f, scene.deep(), shown, mark.index());
            light.line(Light.CUT, tail.lerp(at, 0.4), at, 0.35f, LightningTint.WHITE, shown, mark.index());
            burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
        }

        private static void fallen(ArtScene scene, ArtLight light, Mark star, float time) {
            float since = time - star.at();
            if (since < 0) {
                return;
            }
            float left = 1 - ramp(since, 24, 16);
            light.pillar(star.place(), 60, star.size() * 0.55f, scene.deep(), fade(since, 0, 18));
            light.pillar(star.place(), 60, star.size() * 0.2f, LightningTint.WHITE, fade(since, 0, 12));
            for (int i = 0; i < 3; i++) {
                float far = star.size() * Mth.clamp((since - 3 * i) / 9, 0, 1);
                if (far > 0.1f && far < star.size()) {
                    light.ring(up(star.place(), 0.1), far, 0.5f, i == 0 ? scene.bright() : scene.deep(), 1);
                    light.round(Light.PILLAR, star.place(), 4, up -> far + 0.6f * up, scene.deep(), 0.7f, i);
                }
            }
            light.ground(Light.SEAL, star.place(), star.size(), 0, scene.deep(), left, 7);
            int bolts = 12;
            for (int i = 0; i < bolts; i++) {
                float angle = i * Mth.TWO_PI / bolts;
                Vec3 edge = star.place().add(0.95 * star.size() * Mth.cos(angle), 0.2, 0.95 * star.size() * Mth.sin(angle));
                arc(scene, light, up(star.place(), 0.3), edge, 0.5f, 1.1f, time, 1 - ramp(since, 5, 12), 80 + i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark star = star(scene);
            if (time == star.from()) {
                scene.sound(star.place(), SoundEvents.BEACON_ACTIVATE, 5, 0.6f);
            }
            if (time > star.from() && time < star.at() && (time - star.from()) % 20 == 0) {
                scene.sound(star.place(), SoundEvents.BELL_RESONATE, 4, 0.5f + 0.5f * (time - star.from()) / (star.at() - star.from()));
            }
            if (time == star.at() - 14) {
                scene.sound(star.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 5, 0.5f);
            }
            if (time == star.at()) {
                scene.sound(star.place(), SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5f);
                scene.sound(star.place(), SoundEvents.LIGHTNING_BOLT_THUNDER, 6, 0.6f);
                scatter(scene, up(star.place(), 1), star.size() * 0.6f, 70, 0.9);
                scene.quake(star.place(), star.size() * 0.6f);
                scene.tremble(1);
            }
            for (Mark mark : scene.marks()) {
                if (!isTalisman(mark) && mark != star && time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 0.6f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.4f);
                    scatter(scene, mark.place(), mark.size(), 12, 0.4);
                }
            }
        }

        @Override
        public void lost(ArtScene scene, int part) {
            TaoistSigns.torn(scene, part);
            scene.sound(star(scene).place(), SoundEvents.GLASS_BREAK, 4, 0.6f);
        }

        @Override
        public int stays() {
            return 16;
        }
    }
}
