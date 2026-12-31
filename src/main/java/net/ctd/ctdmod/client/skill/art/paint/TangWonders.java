package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.IronBrush.Matter;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.Perch;
import net.ctd.ctdmod.skill.art.shape.SpiderShape;
import net.ctd.ctdmod.skill.art.shape.TideShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The two great moments of the head of the Tang: the tide of poison and its flowers, and the spider of steel and jade. */
final class TangWonders {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "poison_tide", new Tide(),
            "giant_spider", new Spider());
    private static final int NIGHT = 0x8A4BE0;

    /** What is nearer to the viewer than this fades, down to a shade, in blocks. */
    private static final double CLEAR = 3.5;
    private static final float SHADE = 0.12f;

    private TangWonders() {
    }

    /** How much of something is shown for the viewer to see past it. @param far from its surface to the viewer, in blocks */
    private static float clear(double far) {
        return Mth.clampedLerp(SHADE, 1, (float) (far / CLEAR));
    }

    /** The same for something between two places. */
    private static float clear(ArtLight light, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        double on = Mth.clamp(light.eye().subtract(from).dot(along) / Math.max(1e-6, along.lengthSqr()), 0, 1);
        return clear(from.add(along.scale(on)).distanceTo(light.eye()) - 0.5);
    }

    // ------------------------------------------------------------------ the tide

    /** A breaking wave of poison from one side to the other; giant flowers come out of the ground, their petals as steps. */
    private static final class Tide implements ArtPainter {
        /** A cut through the wave, from its foot over its crest and down its back: how far before its front, how high, in blocks. */
        private static final double[][] CUT = {{0.1, 0}, {-0.5, 0.9}, {-0.4, 1.9}, {0.2, 2.7}, {0.9, 3.0}, {0.3, 3.5}, {-0.9, 3.3}, {-2.1, 2.0}, {-3.6, 0}};
        private static final int CREST = 5;
        /** Width of a part of it, in blocks. */
        private static final double PART = 2.2;
        private static final float RISES = 26;
        private static final float GROWS = 12;
        private static final float WITHERS = 6;
        private static final int PETALS = 9;
        private static final int KNOTS = 7;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (mark.index() >= TideShape.PERCHES) {
                    perch(scene, light, mark, time);
                } else {
                    wave(scene, light, mark, time);
                }
            }
        }

        private static float gone(Mark tide, float time) {
            return tide.length() * Mth.clamp((time - tide.at()) / (tide.until() - tide.at()), 0, 1);
        }

        private static void wave(ArtScene scene, ArtLight light, Mark tide, float time) {
            float high = ramp(time, tide.at() - RISES, RISES) * (1 - ramp(time, tide.until() - WITHERS, WITHERS));
            float told = during(time, tide.from(), tide.at(), 8);
            Vec3 side = Touches.aside(tide.way());
            Vec3 middle = tide.place().add(tide.way().scale(tide.size()));
            if (told > 0) {
                // where it will come from, and where to
                for (int i = 0; i < 3; i++) {
                    float on = Mth.frac((time - tide.from()) / 30 + i / 3f);
                    Vec3 at = tide.place().add(tide.way().scale(2 + 16 * on));
                    double half = 0.8 * chord(tide.size(), tide.size() - 2 - 16 * on);
                    light.path(Light.CUT, new Vec3[] {up(at.subtract(side.scale(half)), 0.12), up(at.add(tide.way().scale(1.5)), 0.12), up(at.add(side.scale(half)), 0.12)}, 0.45f, NIGHT, told * Mth.sin(on * Mth.PI), true, i);
                }
            }
            if (high < 0.02f) {
                return;
            }
            float far = gone(tide, time);
            Vec3 front = tide.place().add(tide.way().scale(far));
            double wide = Math.max(3, chord(tide.size(), tide.size() - far + 1.5));
            int parts = Math.max(4, (int) Math.ceil(2 * wide / PART));
            Vec3[][] cuts = new Vec3[parts + 1][];
            Vec3[] crest = new Vec3[parts + 1];
            for (int i = 0; i <= parts; i++) {
                double on = 2.0 * i / parts - 1;
                cuts[i] = cut(front.add(side.scale(on * wide)), tide.way(), high * Mth.sqrt((float) Math.max(0.02, 1 - Math.pow(on, 6))), on * wide, time);
                crest[i] = cuts[i][CREST];
            }
            for (int i = 0; i < parts; i++) {
                light.leaf(Matter.VENOM, cuts[i], cuts[i + 1], scene.deep(), 0.96f);
            }
            light.path(Light.SURF, crest, 0.55f, scene.deep(), 0.7f * high, true, tide.index());
            light.lying(Light.GROUND, front, tide.way(), 3.4f, (float) wide, 0.07f, scene.deep(), 0.8f * high, tide.index());
            light.lying(Light.GROUND, front.subtract(tide.way().scale(8)), tide.way(), 7, (float) wide, 0.06f, NIGHT, 0.6f * high, tide.index() + 5);
            for (int i = 1; i < parts; i += 2) {
                float puff = Mth.frac(time * 0.05f + i * 0.37f);
                light.facing(Light.SMOKE, up(crest[i], 1.2 * puff).subtract(tide.way().scale(1.5 * puff)), 1 + 1.2f * puff, i, i % 4 == 1 ? NIGHT : scene.deep(), 0.7f * high * Mth.sin(puff * Mth.PI), i);
            }
        }

        /** Half of what a line that far from the middle of a circle has in it. */
        private static double chord(double radius, double off) {
            return Math.sqrt(Math.max(0, radius * radius - off * off));
        }

        private static Vec3[] cut(Vec3 foot, Vec3 way, float high, double along, float time) {
            float swell = 1 + 0.13f * Mth.sin((float) along * 0.55f + time * 0.16f) + 0.06f * Mth.sin((float) along * 1.7f - time * 0.3f);
            float lags = 0.5f * Mth.sin((float) along * 0.4f - time * 0.11f);
            Vec3[] places = new Vec3[CUT.length];
            for (int k = 0; k < CUT.length; k++) {
                places[k] = foot.add(way.scale(CUT[k][0] * high + lags * CUT[k][1] / 3)).add(0, CUT[k][1] * high * swell - 0.05, 0);
            }
            return places;
        }

        /** Petals lie one row over the other, as wide as the steps they are. */
        private static void perch(ArtScene scene, ArtLight light, Mark mark, float time) {
            float grown = ramp(time, mark.from(), GROWS) * (1 - ramp(time, mark.until() - WITHERS, WITHERS));
            if (grown < 0.02f) {
                return;
            }
            float open = 1 - (1 - grown) * (1 - grown);
            Vec3 foot = mark.place();
            Vec3 off = light.eye().subtract(foot);
            float shown = off.y > Perch.HIGH ? 1 : clear(off.horizontalDistance() - Perch.half(0));
            light.bar(Matter.PETAL, up(foot, -0.2), up(foot, (Perch.HIGH - 0.3) * open), 1.0f, 1.25f, 12, 0x2F9A58, shown);
            for (int step = 0; step < Perch.HIGH; step++) {
                double half = (Perch.half(step) + 0.35) * open;
                double top = (step + 1) * open;
                for (int i = 0; i < PETALS; i++) {
                    petal(light, foot, Mth.TWO_PI * (i + 0.5f * (step % 2)) / PETALS + step, half, top, step == Perch.HIGH - 1 ? scene.bright() : NIGHT, shown);
                }
            }
            Vec3 top = up(foot, Perch.HIGH * open);
            light.ground(Light.LOTUS, up(top, 0.05), 1.5f * open, 0.02f * time, scene.deep(), 0.9f * grown, mark.index());
            light.ring(foot, (float) Perch.half(0) + 0.6f, 0.08f, scene.deep(), grown);
            light.pillar(top, 16, 0.7f, scene.deep(), 0.55f * during(time, mark.from(), mark.at(), 10));
        }

        private static void petal(ArtLight light, Vec3 foot, float angle, double half, double top, int rgb, float shown) {
            Vec3 out = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
            Vec3 across = new Vec3(-out.z, 0, out.x);
            Vec3[] left = new Vec3[KNOTS];
            Vec3[] right = new Vec3[KNOTS];
            for (int k = 0; k < KNOTS; k++) {
                float on = (float) k / (KNOTS - 1);
                double wide = 1.5 * half * Math.sin(Math.PI / PETALS) * Math.pow(Mth.sin(Mth.PI * (0.06f + 0.92f * (float) Math.pow(on, 1.5))), 0.6);
                Vec3 at = up(foot.add(out.scale(half * 1.1 * on)), top + 0.04 - 0.35 * Math.pow(on, 6) - 0.12 * (1 - on));
                left[k] = at.subtract(across.scale(wide));
                right[k] = at.add(across.scale(wide));
            }
            light.leaf(Matter.PETAL, left, right, rgb, shown);
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                boolean tide = mark.index() < TideShape.PERCHES;
                if (time == mark.from() + 1) {
                    if (tide) {
                        scene.sound(scene.origin(), SoundEvents.ELDER_GUARDIAN_AMBIENT, 4, 0.5f);
                    } else {
                        scene.sound(mark.place(), SoundEvents.BIG_DRIPLEAF_TILT_UP, 2.5f, 0.5f);
                        scatter(scene, mark.place(), mark.size(), 10, 0.3);
                    }
                }
                if (tide && time >= mark.at() - 10 && time < mark.until() && time % 6 == 0) {
                    Vec3 front = mark.place().add(mark.way().scale(gone(mark, time)));
                    scene.sound(front, SoundEvents.GENERIC_SPLASH, 3, 0.45f);
                    scene.sound(front, SoundEvents.LAVA_AMBIENT, 2, 0.6f);
                    scene.tremble(0.16f);
                    scatter(scene, front, 7, 10, 0.4);
                }
                if (tide && time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 5, 0.5f);
                    scene.tremble(0.4f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the spider

    /** Its body hangs from a thread of the web, its eight legs strike four by four, and all of it falls in the end. */
    private static final class Spider implements ArtPainter {
        private static final int WEB = 10;
        private static final double THIGH = 1.5;
        private static final double KNEE = 4.2;
        private static final double LIFTS = 6;
        private static final float STABS = 4;
        private static final float THICK = 0.40f;
        /** After it has fallen, ticks before it goes up again. */
        private static final float LIES = 16;
        private static final int RINGS = 9;
        private static final int SIDES = 12;

        @Override
        public Light motes() {
            return Light.PETAL;
        }

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.55f * during(time, 0, scene.length(), 16);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark fall = scene.marks().getLast();
            float comes = scene.marks().getFirst().from();
            Track walk = scene.tracks().getFirst();
            double high = SpiderShape.height(time, comes, fall.at());
            Vec3 heart = up(walk.at(time), high);
            Vec3 ahead = scene.heading();
            float shown = ramp(time, 0, 6) * (1 - ramp(time, scene.length() - 8, 8));
            web(scene, light, walk.at(0), time, shown);
            body(light, heart, ahead, scene.deep(), scene.bright(), shown, time);
            for (int leg = 0; leg < SpiderShape.LEGS; leg++) {
                Vec3 way = SpiderShape.way(ahead, leg);
                Vec3 foot = foot(scene, walk, leg, way, high, time, fall.at());
                leg(light, heart.add(way.scale(THIGH)), foot, way, scene.deep(), shown);
            }
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                scene.announce(light, mark, time);
                burst(scene, light, mark.place(), mark.size() * 1.3f, time - mark.at(), mark.index() + mark.at());
            }
            if (time >= fall.at()) {
                float since = time - fall.at();
                light.round(Light.GUST, fall.place(), 6 * ramp(since, 0, 5), up -> fall.size() * (0.5f + 0.8f * ramp(since, 0, 8)) * (1 - 0.3f * up), scene.deep(), fade(since, 0, 12), 5);
                TangIron.mist(light, fall.place(), fall.size(), 14, NIGHT, time, fade(since, 0, 26));
            }
        }

        /** Where a leg stands, or is on its way to. */
        private static Vec3 foot(ArtScene scene, Track walk, int leg, Vec3 way, double high, float time, float falls) {
            Vec3 stands = walk.at(0).add(way.scale(walk.size()));
            double hangs = time < falls ? Math.max(0, high - SpiderShape.BELLY) : 0;
            Vec3 foot = up(walk.at(0).add(way.scale(walk.size() * (1 - 0.5 * Math.min(1, hangs / 10)))), hangs);
            for (Mark mark : scene.marks()) {
                if (mark.index() != leg || scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float goes = ramp(time, mark.from(), mark.at() - mark.from() - STABS);
                float stabs = Mth.clamp((time - mark.at() + STABS) / STABS, 0, 1);
                Vec3 over = up(foot.lerp(mark.place(), goes), LIFTS * Mth.sin(goes * Mth.HALF_PI));
                foot = over.lerp(up(mark.place(), -0.4), stabs * stabs * stabs);
                stands = mark.place();
            }
            double leaves = time > falls + LIES ? Math.max(0, high - SpiderShape.BELLY) : 0;
            return leaves > 0 ? up(stands.lerp(walk.at(time), Math.min(0.6, leaves / 12)), leaves) : foot;
        }

        private static void leg(ArtLight light, Vec3 hip, Vec3 foot, Vec3 way, int jade, float whole) {
            Vec3 knee = up(hip.lerp(foot, 0.42).add(way.scale(0.6)), KNEE - 0.42 * (foot.y - hip.y) * 0.4);
            Vec3 ankle = up(knee.lerp(foot, 0.58).add(way.scale(0.9)), 0.4);
            float shown = whole * Math.min(clear(light, hip, knee), Math.min(clear(light, knee, ankle), clear(light, ankle, foot)));
            light.bar(Matter.IRON, hip, hip.lerp(knee, 0.4), THICK * 0.9f, THICK * 1.45f, 6, jade, shown);
            light.bar(Matter.IRON, hip.lerp(knee, 0.4), knee, THICK * 1.45f, THICK * 0.8f, 6, jade, shown);
            light.bar(Matter.IRON, knee, ankle, THICK * 1.15f, THICK * 0.6f, 6, jade, shown);
            light.bar(Matter.NEEDLE, ankle, ankle.lerp(foot, 0.3), THICK * 0.6f, THICK * 1.0f, 4, jade, shown);
            light.bar(Matter.NEEDLE, ankle.lerp(foot, 0.3), foot, THICK * 1.0f, 0.01f, 4, jade, shown);
            egg(light, Matter.JADE, hip, way, THICK * 1.5f, THICK * 1.5f, jade, shown);
            egg(light, Matter.JADE, knee, UP, THICK * 1.9f, THICK * 1.6f, jade, shown);
            egg(light, Matter.JADE, ankle, UP, THICK * 1.1f, THICK * 1.0f, jade, shown);
            Vec3 spine = way.add(0, 0.9, 0).normalize();
            for (int i = 1; i <= 4; i++) {
                Vec3 on = knee.lerp(ankle, 0.2 * i);
                light.bar(Matter.NEEDLE, on, on.add(spine.scale(1.2 - 0.16 * i)), THICK * 0.35f, 0.005f, 4, jade, shown);
            }
        }

        private static void body(ArtLight light, Vec3 heart, Vec3 ahead, int jade, int bright, float whole, float time) {
            float shown = whole * clear(light.eye().distanceTo(heart.subtract(ahead.scale(2))) - 4);
            Vec3 side = Touches.aside(ahead);
            Vec3 back = ahead.scale(-1).add(0, 0.30, 0).normalize();
            Vec3 belly = heart.add(back.scale(4.6));
            egg(light, Matter.IRON, heart, ahead, 2.3f, 1.75f, jade, shown);
            egg(light, Matter.IRON, belly, back, 3.6f, 2.7f, jade, shown);
            egg(light, Matter.IRON, heart.add(ahead.scale(2.5)), ahead, 1.2f, 1.05f, jade, shown);
            // a ridge of jade on its back, larger in the middle, and a thorn beside each
            Vec3 over = back.cross(side).normalize();
            Vec3 ridge = over.y < 0 ? over.scale(-1) : over;
            for (int i = 0; i < 5; i++) {
                double on = -2.4 + 1.2 * i;
                double out = 2.7 * Math.sqrt(1 - on * on / 13);
                float size = 0.95f - 0.17f * Math.abs(i - 2);
                Vec3 at = belly.add(back.scale(on));
                egg(light, Matter.JADE, at.add(ridge.scale(out - 0.15)), back, size, size * 0.75f, jade, shown);
                light.facing(Light.STAR, at.add(ridge.scale(out + 0.6)), 0.9f * size, 0, jade, 0.5f * shown, i);
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 thorn = ridge.scale(0.72).add(side.scale(0.70 * s)).normalize();
                    light.bar(Matter.NEEDLE, at.add(thorn.scale(out - 0.2)), at.add(thorn.scale(out + 1.5 * size)).add(back.scale(0.5)), 0.24f, 0.01f, 4, bright, shown);
                }
            }
            // jewels set in its brow, and two hooked fangs that drip
            Vec3 brow = heart.add(ahead.scale(3.3));
            for (int i = 0; i < 3; i++) {
                for (int s = -1; s <= 1; s += 2) {
                    egg(light, Matter.JADE, up(brow.add(side.scale(s * (0.22 + 0.24 * i))).subtract(ahead.scale(0.10 + 0.16 * i)), 0.35 + 0.16 * i), ahead, 0.20f, 0.17f, jade, shown);
                }
            }
            for (int s = -1; s <= 1; s += 2) {
                float bites = 0.15f * Mth.sin(time * 0.35f);
                Vec3 root = up(brow.add(side.scale(0.45 * s)), -0.35);
                Vec3 bend = up(root.add(ahead.scale(0.8)).add(side.scale((0.35 + bites) * s)), -0.6);
                Vec3 tip = up(bend.subtract(side.scale((0.45 + bites) * s)), -1.5);
                light.bar(Matter.IRON, root, bend, 0.32f, 0.30f, 6, jade, shown);
                light.bar(Matter.NEEDLE, bend, tip, 0.28f, 0.01f, 5, jade, shown);
                light.facing(Light.STAR, tip, 0.45f, time * 0.1f, jade, 0.8f * shown, s + 9);
            }
            TangIron.thread(light, belly.add(back.scale(3.4)), up(heart.subtract(ahead.scale(2)), SpiderShape.SKY + 8), jade, 0.05f, time, shown, 2);
        }

        /** Something round. @param half of its length */
        private static void egg(ArtLight light, Matter matter, Vec3 heart, Vec3 axis, float half, float wide, int rgb, float shown) {
            for (int i = 0; i < RINGS; i++) {
                float a = Mth.PI * i / RINGS;
                float b = Mth.PI * (i + 1) / RINGS;
                light.bar(matter, heart.subtract(axis.scale(half * Mth.cos(a))), heart.subtract(axis.scale(half * Mth.cos(b))), wide * Mth.sin(a), wide * Mth.sin(b), SIDES, rgb, shown);
            }
        }

        /** Over the whole place, where it comes from. */
        private static void web(ArtScene scene, ArtLight light, Vec3 middle, float time, float shown) {
            float shot = ramp(time, 0, 12);
            Vec3 heart = up(middle, 22);
            for (int i = 0; i < WEB; i++) {
                Vec3 ray = Score.turned(scene.heading(), 360f * i / WEB);
                Vec3 next = Score.turned(scene.heading(), 360f * (i + 1) / WEB);
                TangIron.thread(light, heart, up(heart.add(ray.scale(26 * shot)), -5 * shot), scene.deep(), 0.1f, time, shown, i);
                for (int ring = 1; ring <= 4; ring++) {
                    float far = 26 * shot * ring / 5;
                    double low = -5.0 * shot * ring / 5;
                    TangIron.thread(light, up(heart.add(ray.scale(far)), low), up(heart.add(next.scale(far)), low), scene.deep(), 0.12f, time, 0.8f * shown, i + ring);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            List<Mark> marks = scene.marks();
            Mark fall = marks.getLast();
            if (time == 1) {
                scene.sound(scene.origin(), SoundEvents.SPIDER_AMBIENT, 6, 0.3f);
                scene.sound(scene.origin(), SoundEvents.CROSSBOW_LOADING_END.value(), 4, 0.5f);
            }
            if (time == marks.getFirst().from()) {
                scene.sound(scene.origin(), SoundEvents.RAVAGER_ROAR, 4, 0.6f);
                scene.tremble(0.4f);
            }
            if (time == fall.at() - SpiderShape.DROPS - 6) {
                scene.sound(fall.place(), SoundEvents.SPIDER_DEATH, 6, 0.4f);
            }
            for (Mark mark : marks) {
                if (time != mark.at() || scene.isVague(mark)) {
                    continue;
                }
                boolean body = mark.index() == SpiderShape.BODY;
                scene.quake(mark.place(), mark.size() * 1.2f);
                scene.tremble(body ? 1 : 0.35f);
                scatter(scene, mark.place(), mark.size(), body ? 50 : 8, body ? 0.6 : 0.3);
                scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 3, 0.4f);
                scene.sound(mark.place(), SoundEvents.ANVIL_LAND, body ? 3 : 1, body ? 0.5f : 1.1f);
                if (body) {
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.6f);
                }
            }
        }
    }
}
