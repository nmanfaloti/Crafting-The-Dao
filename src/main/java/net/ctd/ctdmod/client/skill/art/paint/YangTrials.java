package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.ctd.ctdmod.client.vfx.WarPikes;
import net.ctd.ctdmod.client.vfx.WarPikes.Model;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.shape.CoilShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the general of the seven spears does, alone: an army without a man in it, and the dragon that sleeps in his spear. */
final class YangTrials {
    static final Map<String, ArtPainter> LOOKS = Map.of(
            "iron_rank", new IronRank(),
            "dragon_spear", new DragonSpear(),
            "thousand_spears", new ThousandSpears(),
            "spear_charge", new SpearCharge(),
            "falling_spear", new FallingSpear(),
            "general_turn", new GeneralTurn());

    private YangTrials() {
    }

    // ------------------------------------------------------------------ out of the ground
    /** Twelve rows of points come out of the ground one after the other, sink, then strike again on their way back. */
    private static final class IronRank implements ArtPainter {
        private static final double[] ACROSS = {-0.72, 0, 0.72};
        private static final float SIZE = 1.3f;
        private static final float SINKS = 0.62f;
        /** How wide the ground breaks under a row, in blocks. */
        private static final float CLODS = 0.8f;
        /** How far they lean the way they go, and how high they fly once it is over. */
        private static final double LEANS = 0.42;
        private static final float LEAVES = 6;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            List<Mark> marks = scene.marks();
            if (scene.isVague(marks.getFirst())) {
                return;
            }
            int count = marks.size() / 2;
            lane(scene, light, marks.getFirst(), marks.get(count), count, time);
            for (int i = 0; i < count; i++) {
                Mark out = marks.get(i);
                Mark back = marks.get(count + i);
                for (int k = 0; k < ACROSS.length; k++) {
                    row(scene, light, out, back, time, ACROSS[k], k);
                }
                struck(scene, light, out, time);
                struck(scene, light, back, time);
            }
        }

        /** One strip, told until the last of them has come back over it. */
        private static void lane(ArtScene scene, ArtLight light, Mark first, Mark last, int count, float time) {
            float far = first.length();
            Vec3 from = up(first.place().subtract(first.way().scale(far / 2)), 0.08);
            Vec3 to = from.add(first.way().scale(far * count));
            Vec3 side = aside(first.way()).scale(first.size());
            float shown = ramp(time, first.from(), 4) * (1 - ramp(time, last.at(), 4));
            float come = Mth.clamp((time - first.from()) / Math.max(1, first.at() - first.from()), 0, 1);
            light.line(Light.CUT, from.add(side), to.add(side), 0.09f, scene.bright(), shown, 1);
            light.line(Light.CUT, from.subtract(side), to.subtract(side), 0.09f, scene.bright(), shown, 2);
            light.lying(Light.VEIL, from, first.way(), far * count * come, first.size(), 0, scene.deep(), 0.42f * shown, 3);
        }

        /** The strip itself flares where a row comes out: nothing is drawn over its edges. */
        private static void struck(ArtScene scene, ArtLight light, Mark mark, float time) {
            light.lying(Light.VEIL, mark.place().subtract(mark.way().scale(mark.length() / 2)), mark.way(), mark.length(), mark.size(), 0.02f, scene.bright(), 0.8f * fade(time, mark.at(), 7), 4);
        }

        private static void row(ArtScene scene, ArtLight light, Mark out, Mark back, float time, double across, int k) {
            float rises = ramp(time, out.at() - 1.5f, 2.5f);
            float again = ramp(time, back.at() - 1.5f, 2.5f);
            float waits = ramp(time, out.at() + 4, 5) * (1 - again);
            float gone = ramp(time, back.at() + 2, LEAVES);
            float turned = ramp(time, back.at() - 5, 4);
            Vec3 along = UP.add(out.way().scale(LEANS * (1 - 2 * turned))).add(aside(out.way()).scale(0.16 * across)).normalize();
            double under = WarPikes.HIGH * SIZE * (1 - rises * (1 - SINKS * waits)) + 0.3;
            Vec3 foot = out.place().add(aside(out.way()).scale(across * out.size())).add(out.way().scale(k == 1 ? 0.25 : -0.2))
                    .subtract(along.scale(under - 7 * gone * gone));
            light.pikes(Model.PIKE, foot, along, out.way(), SIZE, scene.deep(), 0.35f + 0.65f * Math.max(fade(time, out.at(), 6), again), ramp(time, out.at() - 2, 1) * (1 - gone));
            if (gone > 0 && gone < 1) {
                Vec3 tip = foot.add(along.scale(WarPikes.HIGH * SIZE));
                light.line(Light.CUT, tip.subtract(along.scale(4)), tip, 0.16f, scene.deep(), 1 - gone, k);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    boolean back = mark.index() >= scene.marks().size() / 2;
                    scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 2, 0.6f + 0.04f * (mark.index() % 12));
                    scene.sound(mark.place(), back ? SoundEvents.TRIDENT_THROW.value() : SoundEvents.ANVIL_LAND, 0.7f, back ? 1 : 1.3f);
                    scene.quake(mark.place(), CLODS);
                    scatter(scene, mark.place(), 0.8f, 3, 0.25);
                    scene.tremble(0.22f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the dragon
    /** It comes out of the point of the spear and winds itself all around him, is drawn back into it, then leaves by it and never turns again. */
    private static final class DragonSpear implements ArtPainter {
        private static final float AROUND = 0.95f;
        private static final float AHEAD = 1.25f;
        /** It is longer than the model: how much its body is drawn out behind its head, whose length is this, in blocks, and how thin it is there. */
        private static final float DRAWN_OUT = 2.1f;
        private static final float HEAD = 2.4f;
        private static final float THIN = 0.62f;
        private static final int LACQUER = 0xB01412;
        private static final int GOLD = 0xFFB648;
        /** Turns it makes while it is told, then in the blow itself. */
        private static final float SLOW = 0.75f;
        private static final float FAST = 1.15f;
        private static final float WHIPS = 6;
        /** Ticks it takes to come out of the spear whole. */
        private static final float LEAVES = 13;
        /** The point of the spear: how far before him, and how high. */
        private static final double POINT = 1.7;
        private static final double HEART = 1.5;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 12);
        }

        @Override
        public int stays() {
            return 16;
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            Mark around = scene.marks().get(CoilShape.AROUND);
            Mark ahead = scene.marks().get(CoilShape.AHEAD);
            boolean aimed = !scene.isVague(ahead);
            told(scene, light, around, time);
            if (aimed) {
                scene.announceStrip(light, ahead, time);
            }
            float gone = ramp(time, ahead.until() - 6, 10);
            float runs = ahead.until() - 16 - ahead.at();
            float went = ahead.length() * Math.max(0, time - ahead.at() + 1) / Math.max(1, runs);
            Vec3 point = up(around.place(), HEART).add((aimed ? ahead : around).way().scale(POINT));
            if (time < ahead.at() - 1) {
                coiled(light, around, ahead, point, time);
            } else {
                // what has not left yet is still in the spear
                light.dragon(behind -> flown(ahead, point, went - drawn(behind)), behind -> thick(behind) * Mth.clamp((went - drawn(behind)) / 3, 0, 1), AHEAD, LACQUER, GOLD, 1 - gone, 5);
            }
            whip(scene, light, around, time);
            if (aimed) {
                bursts(scene, light, ahead, time, went, gone);
            }
        }

        private static float drawn(float behind) {
            return behind < HEAD ? behind : HEAD + (behind - HEAD) * DRAWN_OUT;
        }

        private static float thick(float behind) {
            return Mth.lerp(ramp(behind, HEAD * 0.7f, HEAD), 1, THIN);
        }

        /** Its head on the circle, its tail in the spear, and between them a spiral that trails behind the way it turns. */
        private static void coiled(ArtLight light, Mark around, Mark ahead, Vec3 point, float time) {
            float whole = drawn((Spirit.DRAGON_LENGTH + HEAD) * AROUND);
            float back = ramp(time, around.at() + WHIPS, ahead.at() - around.at() - WHIPS - 1);
            float out = whole * ramp(time, 0, LEAVES) * (1 - back);
            float wide = (around.length() + around.size()) / 2;
            float turn = angle(around, time);
            light.dragon(behind -> {
                float at = drawn(behind);
                float left = out < 0.1f ? 0 : Mth.clamp(1 - at / out, 0, 1);
                float open = (float) Math.sqrt(left) * Math.min(1, out / whole * 1.6f);
                float angle = turn + at / (wide * 0.85f);
                Vec3 on = around.place().add(wide * Mth.cos(angle), HEART + 0.45 * Mth.sin(0.45f * at + 0.3f * time), wide * Mth.sin(angle));
                return point.lerp(on, open);
            }, behind -> thick(behind) * Mth.clamp((out - drawn(behind)) / 4, 0, 1), AROUND, LACQUER, GOLD, 1, 5);
        }

        private static Vec3 flown(Mark ahead, Vec3 point, float at) {
            float swims = Math.max(0, at);
            float free = Math.min(1, swims / 5);
            return point.add(ahead.way().scale(swims)).add(aside(ahead.way()).scale(0.5 * free * Mth.sin(0.5f * swims))).add(0, 0.4 * free * Mth.sin(0.5f * swims + 1.6f), 0);
        }

        private static float angle(Mark around, float time) {
            float told = Mth.clamp(time / around.at(), 0, 1);
            return -Mth.TWO_PI * (SLOW * told * told + FAST * ramp(time, around.at() - 2, WHIPS + 2) + 0.012f * Math.max(0, time - around.at()));
        }

        /** The ring where it will pass, one shape between two edges. */
        private static void told(ArtScene scene, ArtLight light, Mark around, float time) {
            float shown = ramp(time, 0, 4) * (1 - ramp(time, around.at(), 3));
            float come = Mth.clamp(time / around.at(), 0, 1);
            light.ring(around.place(), around.size(), 0.09f, scene.bright(), shown);
            light.ring(around.place(), around.length(), 0.09f, scene.bright(), shown);
            Vec3[] in = new Vec3[49];
            Vec3[] out = new Vec3[49];
            for (int i = 0; i < in.length; i++) {
                float angle = -Mth.TWO_PI * come * i / (in.length - 1);
                Vec3 way = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
                in[i] = up(around.place(), 0.07).add(way.scale(around.length()));
                out[i] = up(around.place(), 0.07).add(way.scale(around.size()));
            }
            light.sheet(Light.VEIL, in, out, scene.deep(), 0.45f * shown, 4);
        }

        private static void whip(ArtScene scene, ArtLight light, Mark around, float time) {
            float since = time - around.at() + 2;
            float shown = ramp(since, 0, 2) * (1 - ramp(since, WHIPS + 1, 5));
            if (shown < 0.01f) {
                return;
            }
            float head = angle(around, time);
            Vec3 middle = up(around.place(), 1.1);
            light.sweep(middle, new Vec3(1, 0, 0), new Vec3(0, 0, 1), around.length(), around.size(), head + 4.4f, head, scene.deep(), shown, 6);
            light.sweep(middle, new Vec3(1, 0, 0), new Vec3(0, 0, 1), around.size() * 0.93f, around.size() * 1.03f, head + 5.6f, head, scene.bright(), shown, 7);
            light.ground(Light.SHOCK, around.place(), around.size() * (0.7f + 0.5f * ramp(since, 0, 9)), 0, scene.deep(), shown, 8);
        }

        private static void bursts(ArtScene scene, ArtLight light, Mark ahead, float time, float went, float gone) {
            float since = time - ahead.at();
            if (since < 0) {
                return;
            }
            Vec3 heart = up(ahead.place(), HEART);
            float reach = Math.min(ahead.length() + 3, went);
            light.line(Light.CUT, heart.add(ahead.way().scale(reach * gone)), heart.add(ahead.way().scale(reach)), 1.5f * (1 - 0.7f * gone), scene.deep(), 0.7f * (1 - gone), 1);
            light.line(Light.CUT, heart.add(ahead.way().scale(reach * gone)), heart.add(ahead.way().scale(reach)), 0.45f * (1 - gone), scene.bright(), 1 - gone, 2);
            light.lying(Light.GROUND, ahead.place(), ahead.way(), Math.max(0.1f, reach), ahead.size() * 1.5f, 0, scene.deep(), 0.8f * (1 - gone), 3);
            light.facing(Light.STAR, heart.add(ahead.way().scale(1.5)), 2.4f, 0, scene.bright(), fade(since, 0, 6), 4);
            Vec3 side = aside(ahead.way());
            for (int i = 0; i < 6; i++) {
                float along = 2 + i * ahead.length() / 6;
                float own = (went - along) / ahead.length() * 0.45f;
                if (own > 0 && own < 1) {
                    float size = 1.2f + 3.2f * (float) Math.sqrt(own);
                    light.quad(Light.SHOCK, heart.add(ahead.way().scale(along)), side.scale(size), UP.scale(size), i % 2 == 0 ? scene.bright() : scene.deep(), 1 - own, i);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            Mark around = scene.marks().get(CoilShape.AROUND);
            Mark ahead = scene.marks().get(CoilShape.AHEAD);
            if (time == 1) {
                scene.sound(around.place(), SoundEvents.ENDER_DRAGON_GROWL, 2, 1.4f);
            }
            if (time == around.at()) {
                scene.sound(around.place(), SoundEvents.ENDER_DRAGON_FLAP, 4, 0.6f);
                scene.sound(around.place(), SoundEvents.TRIDENT_RIPTIDE_2.value(), 3, 0.7f);
                scene.tremble(0.6f);
                scatter(scene, around.place(), around.size(), 40, 0.35);
            }
            if (time == ahead.at()) {
                scene.sound(ahead.place(), SoundEvents.ENDER_DRAGON_GROWL, 5, 0.8f);
                scene.sound(ahead.place(), SoundEvents.TRIDENT_THUNDER.value(), 3, 1.1f);
                scene.tremble(0.9f);
                for (int i = 1; i < 6; i++) {
                    scene.quake(ahead.place().add(ahead.way().scale(i * ahead.length() / 6)), 1.8f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ out of the sky
    /** The sky is a ceiling of points. They come down by bands; the ground stays dark where they do not. */
    private static final class ThousandSpears implements ArtPainter {
        private static final float TILE = 4;
        private static final float HANGS = 19;
        private static final float FALLS = 5;
        private static final double DEEP = 1.0;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.6f * during(time, 0, scene.length(), 14);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (time < mark.from() || scene.isVague(mark)) {
                    continue;
                }
                scene.announceStrip(light, mark, time);
                float falls = Mth.clamp((time - mark.at() + FALLS) / FALLS, 0, 1);
                float shown = ramp(time, mark.from(), 7) * (1 - ramp(time, mark.at() + 3, 8));
                float wide = 2 * mark.size();
                float size = wide / TILE;
                int tiles = Math.round(mark.length() / wide);
                // they gather their strength up there before they fall
                double high = HANGS * (1 - falls * falls) + 1.6 * during(time, mark.at() - FALLS - 6, mark.at() - FALLS + 1, 3) - DEEP * falls;
                for (int i = 0; i < tiles; i++) {
                    Vec3 foot = mark.place().add(mark.way().scale((i + 0.5) * wide));
                    float shift = 1.2f * Mth.sin(i * 2.1f + mark.index()) * (1 - falls);
                    light.pikes(Model.RAIN, up(foot, high + shift), UP, i % 2 == 0 ? mark.way() : mark.way().reverse(), size, scene.deep(), 0.35f + 0.65f * falls, shown);
                    if (falls > 0 && falls < 1) {
                        light.standing(Light.PILLAR, up(foot, high + 2), mark.way(), wide * 0.35f, 10, scene.deep(), 0.5f * falls, i);
                    }
                }
                float since = time - mark.at();
                if (since >= 0) {
                    light.lying(Light.GROUND, mark.place(), mark.way(), mark.length(), mark.size() * 1.05f, 0, scene.deep(), fade(since, 0, 11), 3);
                    light.lying(Light.VEIL, mark.place(), mark.way(), mark.length(), mark.size(), 0.03f, scene.bright(), 0.8f * fade(since, 0, 5), 4);
                }
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            int last = -1;
            for (Mark mark : scene.marks()) {
                Vec3 middle = mark.place().add(mark.way().scale(mark.length() / 2));
                boolean first = mark.index() != last;
                last = mark.index();
                if (time == mark.from() && first) {
                    scene.sound(middle, SoundEvents.TRIDENT_RETURN, 4, 0.5f);
                }
                if (time == mark.at() - FALLS && first) {
                    scene.sound(scene.author(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 4, 0.8f);
                }
                if (time == mark.at()) {
                    if (first) {
                        scene.tremble(0.9f);
                        scene.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 4, 0.7f);
                    }
                    scene.sound(middle, SoundEvents.TRIDENT_HIT_GROUND, 3, (float) (0.7 + 0.1 * scene.petals().draw()));
                    scatter(scene, middle, 6, 8, 0.4);
                }
            }
        }
    }

    /** One of his spears comes down with its banner on where someone was. */
    private static final class FallingSpear implements ArtPainter {
        private static final float FROM = 20;
        private static final float FALLS = 6;
        private static final double LEANS = 0.28;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark)) {
                    continue;
                }
                scene.announce(light, mark, time);
                float falls = Mth.clamp((time - mark.at() + FALLS) / FALLS, 0, 1);
                float shown = ramp(time, mark.at() - FALLS, 2) * (1 - ramp(time, mark.at() + 9, 7));
                Vec3 along = scene.heading().scale(LEANS).add(0, -1, 0).normalize();
                Vec3 tip = mark.place().add(along.scale(0.7 - FROM * (1 - falls)));
                light.pikes(Model.PIKE, tip.subtract(along.scale(WarPikes.HIGH * 1.4)), along, scene.heading(), 1.4f, scene.deep(), 1 - 0.6f * ramp(time, mark.at(), 6), shown);
                if (falls < 1 && falls > 0) {
                    light.line(Light.CUT, tip.subtract(along.scale(11)), tip, 0.4f, scene.deep(), falls, 1);
                }
                burst(scene, light, mark.place(), mark.size(), time - mark.at(), mark.index());
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.quake(mark.place(), mark.size());
                    scene.sound(mark.place(), SoundEvents.TRIDENT_HIT_GROUND, 2.4f, 0.6f);
                    scatter(scene, mark.place(), mark.size(), 8, 0.3);
                }
            }
        }
    }

    // ------------------------------------------------------------------ across the field
    /** Rank after rank of lowered spears that nobody holds, with their banners and their dust. */
    private static final class SpearCharge implements ArtPainter {
        private static final float WIDE = 6;
        private static final int RISES = 9;
        private static final int GOES = 8;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.25f * during(time, 0, scene.length(), 12);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (int i = 0; i < scene.tracks().size(); i++) {
                Track track = scene.tracks().get(i);
                Mark mark = scene.marks().get(i);
                float shown = ramp(time, mark.from(), 4) * (1 - ramp(time, track.until(), GOES));
                if (shown < 0.01f || scene.isVague(mark)) {
                    continue;
                }
                float out = ramp(time, mark.from(), RISES);
                float runs = during(time, track.from(), track.until() + 3, 3);
                float back = 1.1f * during(time, track.from() - 8, track.from() + 2, 4);
                Vec3 foot = track.at(Math.max(time, track.from())).subtract(track.way().scale(back));
                double bounds = 0.14 * Math.abs(Mth.sin(0.9f * time + i * 1.7f)) * runs;
                light.pikes(Model.CHARGE, up(foot, bounds - 3.2 * (1 - out)), UP, track.way(), 2 * track.size() / WIDE, scene.deep(), 0.25f + 0.75f * runs, shown);
                Vec3 side = aside(track.way()).scale(track.size());
                light.line(Light.CUT, up(foot, 0.08).subtract(side), up(foot, 0.08).add(side), 0.12f, scene.bright(), shown, i);
                dust(light, foot, track, side, runs * shown, time, i);
            }
        }

        /** Light on the ground and dust behind them, as after horses. */
        private static void dust(ArtLight light, Vec3 foot, Track track, Vec3 side, float strong, float time, int seed) {
            if (strong < 0.01f) {
                return;
            }
            light.lying(Light.GROUND, foot.subtract(track.way().scale(7)), track.way(), 7, track.size(), 0, 0xF0322E, 0.7f * strong, seed);
            for (int k = 0; k < 5; k++) {
                float life = Mth.frac(time * 0.11f + k * 0.2f);
                Vec3 at = foot.subtract(track.way().scale(2.5 + 6 * life)).add(side.scale(0.8 * Mth.sin(k * 2.4f + seed)));
                light.facing(Light.SMOKE, up(at, 0.6 + 1.2 * life), 1.3f + 1.6f * life, k, 0xC08A5C, 0.55f * strong * (1 - life), k + seed);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            int last = -1;
            for (Mark mark : scene.marks()) {
                if (mark.index() == last) {
                    continue;                                        // the whole rank makes one sound
                }
                last = mark.index();
                Vec3 middle = mark.place().add(mark.way().scale(mark.length() / 2));
                if (time == mark.from()) {
                    scene.sound(middle, SoundEvents.RAID_HORN.value(), 6, 0.8f);
                }
                if (time == mark.at()) {
                    scene.sound(middle, SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.7f);
                    scene.tremble(0.5f);
                }
                if (time > mark.at() && time < mark.until() && time % 4 == 0) {
                    scene.sound(middle, SoundEvents.HORSE_GALLOP, 3, 0.7f);
                    scene.tremble(0.25f);
                }
            }
        }
    }

    /** His seven spears stand around him, then drive everyone away. */
    private static final class GeneralTurn implements ArtPainter {
        private static final int SPEARS = 7;

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                float since = time - mark.at();
                float go = ramp(since, 0, 8);
                float shown = ramp(since, -1, 2) * (1 - ramp(since, 7, 8));
                for (int i = 0; i < SPEARS; i++) {
                    Vec3 way = Score.turned(mark.way(), 360f * i / SPEARS + 30 * (1 - go));
                    Vec3 along = way.scale(0.35 + 0.65 * go).add(0, 1 - go, 0).normalize();
                    Vec3 foot = up(mark.place().add(way.scale(0.9 + go * (mark.size() - 3.5))), 0.1 + 1.1 * go);
                    light.pikes(Model.PIKE, foot, along, go > 0.5f ? UP : way.reverse(), 1, scene.deep(), 1, shown);
                    light.line(Light.CUT, foot.subtract(way.scale(4 * go)), foot.add(along.scale(3)), 0.22f, scene.deep(), 0.7f * shown * go, i);
                }
                burst(scene, light, mark.place(), mark.size(), since, 1);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.at()) {
                    scene.sound(mark.place(), SoundEvents.TRIDENT_THROW.value(), 4, 0.5f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 2, 0.8f);
                    scene.tremble(0.6f);
                }
            }
        }
    }
}
