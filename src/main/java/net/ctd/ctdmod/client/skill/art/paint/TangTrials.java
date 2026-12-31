package net.ctd.ctdmod.client.skill.art.paint;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.IronBrush.Matter;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.shape.HailShape;
import net.ctd.ctdmod.skill.art.shape.LanternsShape;
import net.ctd.ctdmod.skill.art.shape.WebShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static net.ctd.ctdmod.client.skill.art.ArtLight.*;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.*;

/** What the mother of a thousand needles does, alone: the garden is her web. */
final class TangTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "spider_legs", new Legs(),
            "great_web", new Web(),
            "thousand_hidden_hands", new Hail(),
            "lanterns_go_out", new Lanterns(),
            "needle_burst", new NeedleBurst(),
            "poison_bloom", new Bloom());

    private TangTrials() {
    }

    // ------------------------------------------------------------------ the spider
    /** Six legs of steel, higher than a house, arched from her back: each stabs in turn and stays there. */
    private static final class Legs implements ArtPainter {
        private static final int WHITE = 0xFFFFFF;
        /** Ticks to unfold, and to go down once it is over its prey. */
        private static final float UNFOLDS = 10;
        private static final float STABS = 3;
        private static final float FOLDS = 9;
        /** How high her knees are, and how much higher for each block to go. */
        private static final double KNEE = 3.6;
        private static final double KNEE_FAR = 0.34;
        private static final float THICK = 0.30f;
        /** How far over its prey a leg waits, in blocks. */
        private static final double OVER = 4.2;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.35f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Vec3 her = scene.author();
            for (Mark mark : scene.marks()) {
                boolean known = !scene.isVague(mark) && time >= mark.from();
                int side = mark.index() % 2 == 0 ? 1 : -1;
                Vec3 hip = up(her, 1.35).subtract(scene.heading().scale(0.35)).add(scene.aside().scale(0.25 * side));
                Vec3 rests = her.add(Score.turned(scene.heading(), side * (35 + 35 * (mark.index() / 2))).scale(3.4));
                float unfolds = ramp(time, 0, UNFOLDS);
                float goes = known ? ramp(time, mark.from(), mark.at() - mark.from() - STABS) : 0;
                float stabs = known ? Mth.clamp((time - mark.at() + STABS) / STABS, 0, 1) : 0;
                float folds = ramp(time, mark.until() - FOLDS, FOLDS);
                Vec3 over = up(rests, 1.6).lerp(up(mark.place(), OVER), known ? goes : 0);
                Vec3 foot = over.lerp(up(mark.place(), -0.35), stabs * stabs);
                foot = hip.lerp(foot, unfolds * (1 - folds));
                leg(light, hip, foot, scene.deep(), unfolds * (1 - ramp(time, mark.until() - 5, 5)));
                if (known) {
                    scene.announce(light, mark, time);
                    burst(scene, light, mark.place(), mark.size() * 1.4f, time - mark.at(), mark.index());
                    // the way it falls, faster than the eye
                    light.line(Light.SPARK, up(foot, 5 * stabs), foot, 0.5f, scene.deep(), stabs * fade(time, mark.at(), 5), mark.index());
                    light.line(Light.CUT, up(foot, 4 * stabs), foot, 0.16f, WHITE, stabs * fade(time, mark.at(), 4), mark.index());
                }
            }
        }

        /** Hip, knee, ankle and point. */
        private static void leg(ArtLight light, Vec3 hip, Vec3 foot, int glow, float shown) {
            double far = foot.subtract(hip).horizontalDistance();
            Vec3 knee = up(hip.lerp(foot, 0.36), KNEE + KNEE_FAR * far - 0.36 * (foot.y - hip.y));
            Vec3 ankle = up(knee.lerp(foot, 0.52), 0.55 + 0.05 * far).add(foot.subtract(hip).multiply(1, 0, 1).normalize().scale(0.5));
            limb(light, hip, knee, THICK * 0.7f, THICK * 1.25f, THICK * 0.8f, glow, shown);
            limb(light, knee, ankle, THICK * 0.8f, THICK * 1.1f, THICK * 0.6f, glow, shown);
            joint(light, hip, THICK * 1.0f, glow, shown);
            joint(light, knee, THICK * 1.45f, glow, shown);
            joint(light, ankle, THICK * 1.15f, glow, shown);
            // the last part is a blade
            Vec3 belly = ankle.lerp(foot, 0.25);
            light.bar(Matter.IRON, ankle, belly, THICK * 0.5f, THICK * 0.95f, 4, glow, shown);
            light.bar(Matter.NEEDLE, belly, foot, THICK * 0.90f, 0.01f, 4, glow, shown);
            // spines along the shin
            Vec3 back = knee.subtract(hip).normalize().add(0, 0.4, 0).normalize();
            for (int i = 1; i <= 3; i++) {
                Vec3 on = knee.lerp(ankle, 0.24 * i);
                light.bar(Matter.NEEDLE, on, on.add(back.scale(0.75 - 0.12 * i)), THICK * 0.35f, 0.005f, 4, glow, shown);
            }
            light.path(Light.CUT, new Vec3[] {hip, knee, ankle, foot}, 0.55f, glow, 0.16f * shown, false, 3);
        }

        private static void limb(ArtLight light, Vec3 from, Vec3 to, float start, float belly, float end, int glow, float shown) {
            Vec3 middle = from.lerp(to, 0.35);
            light.bar(Matter.IRON, from, middle, start, belly, 6, glow, shown);
            light.bar(Matter.IRON, middle, to, belly, end, 6, glow, shown);
        }

        private static void joint(ArtLight light, Vec3 at, float half, int glow, float shown) {
            light.bar(Matter.IRON, up(at, -half), at, half * 0.35f, half, 6, glow, shown);
            light.bar(Matter.IRON, at, up(at, half), half, half * 0.35f, 6, glow, shown);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            if (time == 1) {
                scene.sound(scene.author(), SoundEvents.SPIDER_AMBIENT, 4, 0.4f);
                scene.sound(scene.author(), SoundEvents.PISTON_EXTEND, 3, 0.6f);
            }
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.SPIDER_STEP, 3, 0.5f);
                }
                if (time == mark.at()) {
                    scene.quake(mark.place(), mark.size() * 1.2f);
                    scene.tremble(0.45f);
                    scatter(scene, mark.place(), mark.size(), 8, 0.25);
                    scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 3, 0.5f);
                    scene.sound(mark.place(), SoundEvents.ANVIL_LAND, 1, 1.3f);
                }
            }
        }
    }

    /** The web shoots over the ground, lifts, then all of it is torn to its middle. */
    private static final class Web implements ArtPainter {
        private static final float SHUTS = 6;
        private static final float SNAPS = 9;
        private static final double LIES = 0.10;
        private static final double LIFTED = 0.32;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark middle = scene.marks().getFirst();
            if (scene.isVague(middle)) {
                return;
            }
            Vec3 heart = middle.place();
            float whole = middle.length();
            float shut = ramp(time, middle.at() - 2, SHUTS);
            light.ground(Light.GROUND, heart, whole * 0.9f * (1 - shut), 0.4f, scene.deep(), 0.45f * during(time, middle.from(), middle.at() + 4, 10), 1);
            for (Mark mark : scene.marks()) {
                if (mark.index() == WebShape.MIDDLE) {
                    continue;
                }
                // it grows from its middle
                float spun = whole * ramp(time, mark.from(), mark.at() - mark.from() - 4) * 1.1f;
                Vec3 to = mark.place().add(mark.way().scale(mark.length()));
                double near = mark.place().distanceTo(heart);
                boolean ray = near < 0.1;
                float grown = ray ? Math.min(1, spun / mark.length()) : Mth.clamp((float) (spun - near) * 1.5f, 0, 1);
                if (grown <= 0) {
                    continue;
                }
                float tense = ramp(time, mark.at() - 2, 4);
                double high = Mth.lerp(tense, LIES, LIFTED);
                boolean cut = mark.until() < middle.at();
                if (time < mark.until() || !cut) {
                    float left = 1 - shut;
                    Vec3 a = up(heart.lerp(mark.place(), left), high + 2.2 * shut * (1 - shut) * 2);
                    Vec3 b = up(heart.lerp(mark.place().lerp(to, grown), left), high + 2.2 * shut * (1 - shut) * 2);
                    // a pulse runs along the rays to the middle
                    float pulse = ray ? 1 : 0.75f;
                    TangIron.thread(light, a, b, ray ? scene.deep() : scene.bright(), 0.02f * tense, time, (0.45f + 0.55f * tense) * pulse * (1 - ramp(time, middle.at() + SHUTS - 3, 3)), mark.index());
                    if (ray && tense > 0) {
                        float runs = Mth.frac(time * 0.05f + mark.index() * 0.37f);
                        light.facing(Light.STAR, b.lerp(a, runs), 0.30f, 0, scene.deep(), tense * left, mark.index());
                    } else if (tense > 0) {
                        light.facing(Light.STAR, a, 0.17f, time * 0.05f, scene.bright(), 0.8f * tense * left, mark.index());
                    }
                } else {
                    TangIron.snapped(light, up(mark.place(), high), up(to, high), scene.deep(), time - mark.until(), SNAPS, mark.index());
                }
            }
            burst(scene, light, heart, middle.size() * 1.8f, time - middle.at() - 2, 4);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark middle = scene.marks().getFirst();
            if (time == middle.from() + 1) {
                scene.sound(middle.place(), SoundEvents.SPIDER_AMBIENT, 3, 0.5f);
                scene.sound(middle.place(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 3, 0.6f);
            }
            if (time == scene.marks().get(1).at()) {
                scene.sound(middle.place(), SoundEvents.TRIPWIRE_ATTACH, 4, 0.7f);
            }
            if (time == middle.at()) {
                scene.quake(middle.place(), middle.size());
                scene.tremble(0.7f);
                scatter(scene, middle.place(), middle.size(), 36, 0.4);
                scene.sound(middle.place(), SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.6f);
                scene.sound(middle.place(), SoundEvents.TRIDENT_RETURN, 3, 0.6f);
            }
        }

        @Override
        public void lost(ArtScene scene, int part) {
            TangArts.snap(scene, scene.marks().stream().filter(mark -> mark.index() == part).findFirst().orElseThrow(), (float) LIFTED);
        }
    }

    // ------------------------------------------------------------------ the thousand needles
    /** Stakes of wood rise, then all the needles of the night come, wave after wave, each from another side. */
    private static final class Hail implements ArtPainter {
        private static final int ACROSS = 34;
        private static final float[] ROWS = {0.5f, 1.2f, 1.9f, 2.7f, 3.6f};
        private static final float LONG = 1.5f;
        private static final float POST = 3.4f;
        private static final int STUCK = 9;
        /** A pale gold, that is nowhere else in the art: what is safe. */
        private static final int SAFE = 0xFFE9B0;
        private static final int FLIES = 70;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.65f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Mark> waves = scene.marks().stream().filter(mark -> mark.index() < HailShape.STAKES).toList();
            List<Mark> posts = scene.marks().stream().filter(mark -> mark.index() >= HailShape.STAKES).toList();
            for (Mark post : posts) {
                post(scene, light, post, waves, time);
            }
            for (Mark wave : waves) {
                float told = ramp(time, wave.from(), 5) * (1 - ramp(time, wave.until(), 4));
                if (told > 0.01f) {
                    for (Mark post : posts) {
                        lee(light, post, wave, told);
                    }
                    wave(scene, light, wave, posts, time);
                }
            }
        }

        private static void post(ArtScene scene, ArtLight light, Mark post, List<Mark> waves, float time) {
            float out = ramp(time, post.from() + 2 * (post.index() % 5), 12);
            float shown = Math.min(1, 3 * out) * (1 - ramp(time, post.until() - 8, 8));
            float half = post.size() * 0.62f;
            Vec3 foot = up(post.place(), -0.3 - POST * (1 - out));
            Vec3 top = up(foot, POST + 0.3);
            light.bar(Matter.WOOD, foot, top, half, half * 0.92f, 9, scene.deep(), shown);
            light.bar(Matter.WOOD, top, up(top, 0.7), half * 0.92f, 0.04f, 9, scene.deep(), shown);
            for (float ring : new float[] {0.35f, 0.72f}) {
                Vec3 at = foot.lerp(top, ring);
                light.bar(Matter.IRON, at, up(at, 0.16), half * 1.10f, half * 1.10f, 9, scene.deep(), shown);
            }
            for (Mark wave : waves) {                               // what it has stopped stays in it
                float struck = time - wave.at() - 2;
                Vec3 side = aside(wave.way());
                for (int i = 0; i < STUCK && struck > 0; i++) {
                    double off = half * 0.8 * Mth.sin(i * 2.7f);
                    Vec3 on = up(post.place(), 0.5 + (POST - 0.9) * Mth.frac(i * 0.618f)).add(side.scale(off)).subtract(wave.way().scale(0.7 * Math.sqrt(half * half - off * off)));
                    TangIron.needle(light, on, wave.way(), LONG * 0.8f, scene.deep(), shown * Math.min(1, struck));
                }
            }
        }

        /** Where the stake protects: one clean shape on the ground. */
        private static void lee(ArtLight light, Mark post, Mark wave, float told) {
            Vec3 way = wave.way();
            Vec3 side = aside(way).scale(post.size());
            Vec3 from = up(post.place(), 0.08);
            Vec3 to = from.add(way.scale(post.length()));
            Vec3[] line = {from.add(side), to.add(side.scale(0.98)), to.add(way.scale(0.35)), to.subtract(side.scale(0.98)), from.subtract(side)};
            light.lying(Light.VEIL, post.place(), way, post.length(), post.size(), 0.02f, SAFE, 0.55f * told, 3);
            light.path(Light.CUT, line, 0.10f, SAFE, told, false, 4);
        }

        private static void wave(ArtScene scene, ArtLight light, Mark wave, List<Mark> posts, float time) {
            Vec3 side = aside(wave.way());
            Vec3 middle = wave.place().add(wave.way().scale(wave.size()));
            float lasts = wave.until() - wave.at();
            float since = time - wave.at();
            float there = ramp(time, wave.from(), 8);
            // they gather on the edge of the field, drawn back an instant before they leave
            float back = 1.6f * during(time, wave.at() - 7, wave.at() + 1, 5);
            for (int i = 0; i < ACROSS && since < lasts; i++) {
                double off = wave.size() * (2.0 * (i + 0.5) / ACROSS - 1);
                double depth = Math.sqrt(wave.size() * wave.size() - off * off);
                for (int row = 0; row < ROWS.length; row++) {
                    if ((i + row) % 2 == 0) {
                        float late = 2.5f * Mth.frac(i * 0.618f + row * 0.37f);
                        float gone = Mth.clamp((since - late) / (lasts - 3), 0, 1);
                        double far = 2 * depth * gone;
                        Vec3 head = up(middle.add(side.scale(off)).subtract(wave.way().scale(depth + back)), ROWS[row] + 0.05 * Mth.sin(time * 0.8f + i)).add(wave.way().scale(far));
                        if (far > 0 && isStopped(posts, wave, head)) {
                            continue;
                        }
                        int glow = (i + row) % 3 == 0 ? scene.bright() : scene.deep();
                        TangIron.needle(light, head, wave.way(), LONG, glow, there * (gone < 1 ? 1 : 0));
                        TangIron.wake(light, head, wave.way(), gone > 0 ? 5 : 0.9f, glow, gone > 0 ? (gone < 1 ? 1 : 0) : 0.35f * there, i);
                    }
                }
            }
            // and all those that nobody can count
            for (int i = 0; i < FLIES && since > 0 && since < lasts; i++) {
                double off = wave.size() * (2 * Mth.frac(i * 0.618f) - 1);
                double depth = Math.sqrt(wave.size() * wave.size() - off * off);
                float gone = Mth.frac(since * 0.24f + i * 0.271f);
                Vec3 head = up(middle.add(side.scale(off)), 0.4 + 4.2 * Mth.frac(i * 0.377f)).add(wave.way().scale(depth * (2 * gone - 1)));
                if (!isStopped(posts, wave, head)) {
                    TangIron.wake(light, head, wave.way(), 6, i % 3 == 0 ? scene.bright() : scene.deep(), during(since, 0, lasts, 3), i);
                }
            }
        }

        /** Whether a stake was in the way of a needle that is there now. */
        private static boolean isStopped(List<Mark> posts, Mark wave, Vec3 head) {
            for (Mark post : posts) {
                Vec3 off = head.subtract(post.place()).multiply(1, 0, 1);
                double along = off.dot(wave.way());
                if (along > 0 && along < post.length() && off.subtract(wave.way().scale(along)).length() < post.size() && head.y < post.place().y + POST) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                boolean post = mark.index() >= HailShape.STAKES;
                Vec3 middle = post ? mark.place() : mark.place().add(mark.way().scale(mark.size()));
                if (post && time == mark.from() + 2 * (mark.index() % 5) + 1) {
                    scene.quake(mark.place(), 1.4f);
                    scene.sound(mark.place(), SoundEvents.WOOD_BREAK, 3, 0.5f);
                    scene.tremble(0.25f);
                }
                if (!post && time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_RESONATE, 5, 0.5f + 0.15f * mark.index());
                    scene.sound(middle, SoundEvents.CROSSBOW_LOADING_END.value(), 4, 0.6f);
                }
                if (!post && time == mark.at()) {
                    scene.tremble(0.9f);
                    scene.sound(middle, SoundEvents.TRIDENT_RIPTIDE_3.value(), 5, 1.4f);
                    scene.sound(middle, SoundEvents.CROSSBOW_SHOOT, 5, 0.7f);
                }
                if (!post && time > mark.at() && time < mark.until() && time % 2 == 0) {
                    scene.sound(middle, SoundEvents.ARROW_HIT, 3, 0.9f + 0.1f * (time % 5));
                }
            }
        }
    }

    /** All around her at once: needles leave her sleeves. */
    private static final class NeedleBurst implements ArtPainter {
        private static final int COUNT = 40;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                if (since < 0) {
                    continue;
                }
                float shown = 1 - ramp(since, 5, 5);
                for (int i = 0; i < COUNT; i++) {
                    Vec3 way = Score.turned(mark.way(), 360f * i / COUNT);
                    double far = Math.min(mark.size() * 1.5, 1.7 * since + 0.6 * (i % 3));
                    Vec3 head = up(mark.place(), 0.7 + 0.45 * (i % 4)).add(way.scale(far));
                    TangIron.needle(light, head, way, 1, scene.deep(), shown);
                    TangIron.wake(light, head, way, 2.2f, i % 2 == 0 ? scene.deep() : scene.bright(), shown, i);
                }
                TangIron.mist(light, mark.place(), mark.size() * 0.7f, 10, scene.deep(), time * 4, 0.9f * (1 - ramp(since, 8, 10)));
                burst(scene, light, mark.place(), mark.size(), since, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            soundAt(scene, time, SoundEvents.TRIDENT_RIPTIDE_2.value(), 3, 1.5f);
            soundAt(scene, time, SoundEvents.CROSSBOW_SHOOT, 3, 0.8f);
        }
    }

    /** A flower of the garden opens under someone; it is not only a flower. */
    private static final class Bloom implements ArtPainter {
        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                scene.announce(light, mark, time);
                float buds = ramp(time, mark.from(), mark.at() - mark.from());
                float open = 0.25f * buds + 0.75f * ramp(time, mark.at() - 2, 4);
                float shown = Math.min(1, 4 * buds) * (1 - ramp(time, mark.at() + 8, 9));
                TangIron.flower(light, up(mark.place(), 0.05), UP, mark.size() * (0.5f + 0.75f * buds), open, mark.index(), scene.bright(), scene.deep(), shown);
                float since = time - mark.at();
                for (int i = 0; i < 12 && since > 0; i++) {
                    Vec3 way = new Vec3(Mth.cos(i * 2.4f) * 0.5, 1, Mth.sin(i * 2.4f) * 0.5).normalize();
                    Vec3 head = mark.place().add(way.scale(1.1 * since + 0.5));
                    TangIron.needle(light, head, way, 0.9f, scene.deep(), fade(since, 0, 8));
                    TangIron.wake(light, head, way, 1.8f, scene.deep(), fade(since, 0, 7), i);
                }
                burst(scene, light, mark.place(), mark.size() * 1.2f, since, mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from()) {
                    scene.sound(mark.place(), SoundEvents.CHORUS_FLOWER_GROW, 2, 0.7f);
                }
                if (time == mark.at()) {
                    scatter(scene, mark.place(), mark.size(), 16, 0.3);
                    scene.sound(mark.place(), SoundEvents.PUFFER_FISH_BLOW_OUT, 2, 0.6f);
                    scene.sound(mark.place(), SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 1);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the dark
    /** The garden goes dark and the dark is poison: only the lanterns keep it away, and she puts them out one by one. */
    private static final class Lanterns implements ArtPainter {
        private static final int AMBER = 0xFFB04A;
        private static final int DYING = 0xE0486A;
        private static final int NIGHT = 0x2B1B45;
        private static final float POLE = 3.6f;
        private static final float ARM = 0.9f;
        private static final int CLOUDS = 46;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.9f * during(time, 0, scene.length(), 20);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark dark = scene.marks().getFirst();
            float whole = during(time, 0, dark.until(), 10);
            List<Mark> lanterns = scene.marks().stream().filter(mark -> mark.index() != LanternsShape.DARK).toList();
            for (Mark mark : lanterns) {
                lantern(light, mark, dark, time, whole);
            }
            float falls = ramp(time, dark.at() - 14, 14) * whole;
            for (int i = 0; i < CLOUDS && falls > 0.01f; i++) {
                float angle = i * 2.4f + 0.004f * time * (i % 2 == 0 ? 1 : -1);
                float far = 0.95f * dark.size() * Mth.sqrt((i + 0.5f) / CLOUDS);
                Vec3 at = up(dark.place(), 0.5 + 0.5 * Mth.sin(time * 0.05f + i)).add(far * Mth.cos(angle), 0, far * Mth.sin(angle));
                double near = lanterns.stream().filter(mark -> time < mark.at()).mapToDouble(mark -> at.subtract(mark.place()).horizontalDistance() - mark.size()).min().orElse(9);
                float shown = falls * Mth.clamp((float) near / 1.6f, 0, 1);
                light.facing(Light.SMOKE, at, 2.1f, i + 0.01f * time, i % 3 == 0 ? NIGHT : scene.deep(), 0.62f * shown, i);
            }
            light.ground(Light.GROUND, dark.place(), dark.size(), 0.01f * time, scene.deep(), 0.45f * falls, 2);
        }

        private static void lantern(ArtLight light, Mark mark, Mark dark, float time, float whole) {
            boolean goes = mark.length() > 0;
            float dying = goes ? Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1) : 0;
            float flicker = dying <= 0 ? 1 : 0.55f + 0.45f * Mth.sin(time * (0.9f + 1.6f * dying) + mark.index());
            float lit = whole * (goes && time >= mark.at() ? Math.max(0, 1 - (time - mark.at()) / 3) : flicker);
            Vec3 in = dark.place().subtract(mark.place()).multiply(1, 0, 1).normalize();
            Vec3 foot = up(mark.place(), -0.2 - POLE * (1 - ramp(time, mark.index(), 10)));
            Vec3 top = up(foot, POLE + 0.2);
            Vec3 tip = up(top, 0.25).add(in.scale(ARM));
            light.bar(Matter.WOOD, foot, top, 0.13f, 0.10f, 6, AMBER, whole);
            light.bar(Matter.WOOD, up(top, -0.1).subtract(in.scale(0.35)), tip, 0.08f, 0.05f, 5, AMBER, whole);
            int rgb = dying > 0 ? DYING : AMBER;
            Vec3 hung = up(tip, -0.35);
            float half = 0.42f;
            light.bar(Matter.NEEDLE, tip, hung, 0.015f, 0.015f, 3, AMBER, whole);
            int paper = lit > 0.05f ? rgb : 0x2A2030;
            light.bar(Matter.WOOD, hung, up(hung, -0.08), half * 0.55f, half * 0.6f, 8, AMBER, whole);
            light.bar(Matter.PAPER, up(hung, -0.08), up(hung, -0.34), half * 0.6f, half, 12, paper, whole);
            light.bar(Matter.PAPER, up(hung, -0.34), up(hung, -0.62), half, half, 12, paper, whole);
            light.bar(Matter.PAPER, up(hung, -0.62), up(hung, -0.88), half, half * 0.6f, 12, paper, whole);
            light.bar(Matter.WOOD, up(hung, -0.88), up(hung, -0.96), half * 0.6f, half * 0.5f, 8, AMBER, whole);
            light.bar(Matter.PETAL, up(hung, -0.96), up(hung, -1.5), 0.05f, 0.015f, 4, rgb, whole);
            Vec3 heart = up(hung, -0.48);
            light.facing(Light.STAR, heart, 1.9f, 0, rgb, 0.55f * lit, 1);
            light.ground(Light.GROUND, mark.place(), mark.size() * 0.95f, mark.index(), rgb, 0.7f * lit, 60);
            // the only line that matters: up to where one is safe
            light.ring(up(mark.place(), 0.05), mark.size(), 0.11f, rgb, lit);
            for (int i = 0; i < 5; i++) {                           // moths of light around it
                float turn = time * (0.10f + 0.02f * i) + i * 1.3f;
                Vec3 at = heart.add(0.9 * Mth.cos(turn), 0.35 * Mth.sin(1.7f * turn), 0.9 * Mth.sin(turn));
                light.facing(Light.STAR, at, 0.12f, 0, rgb, 0.8f * lit, i);
            }
            float since = goes ? time - mark.at() : -1;
            for (int i = 0; i < 5 && since >= 0 && since < 18; i++) {
                light.facing(Light.SMOKE, up(heart, 0.09 * since + 0.15 * i), 0.4f + 0.05f * since, i, NIGHT, 1 - since / 18, i);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark dark = scene.marks().getFirst();
            if (time == 1) {
                scene.sound(dark.place(), SoundEvents.CANDLE_EXTINGUISH, 4, 0.5f);
                scene.sound(dark.place(), SoundEvents.FLINTANDSTEEL_USE, 3, 0.7f);
            }
            if (time == dark.at() - 14) {
                scene.sound(dark.place(), SoundEvents.WARDEN_AMBIENT, 4, 0.6f);
            }
            for (Mark mark : scene.marks()) {
                if (mark.index() == LanternsShape.DARK || mark.length() == 0) {
                    continue;
                }
                if (time > mark.from() && time < mark.at() && time % 5 == 0) {
                    scene.sound(mark.place(), SoundEvents.CANDLE_AMBIENT, 3, 1.6f);
                    scene.sound(mark.place(), SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 0.6f + 0.9f * (time - mark.from()) / (mark.at() - mark.from()));
                }
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.CANDLE_EXTINGUISH, 5, 0.6f);
                    scene.sound(mark.place(), SoundEvents.FIRE_EXTINGUISH, 2, 0.6f);
                    scatter(scene, up(mark.place(), 2.5), 0.4f, 12, 0.12);
                }
            }
        }
    }
}
