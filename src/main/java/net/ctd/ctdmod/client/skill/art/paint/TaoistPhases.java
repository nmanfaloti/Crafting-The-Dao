package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.during;
import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.arc;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.rumble;
import static net.ctd.ctdmod.client.skill.art.paint.TaoistSigns.thunder;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import java.util.Map;

import net.ctd.ctdmod.client.vfx.IronBrush;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtPainter;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.shape.FivePhasesShape;
import net.ctd.ctdmod.skill.art.shape.FivePhasesShape.Phase;
import net.ctd.ctdmod.skill.art.shape.HuntingThunderShape;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the head of the Taoists writes to those who only step aside: lightning that goes ahead of them, and the five phases, each to be answered its own way. */
final class TaoistPhases {
    static final Map<String, ArtPainter> LOOKS = Map.of("hunting_thunder", new Hunt(), "five_phases", new Phases());
    private static final double SKY = 26;

    private TaoistPhases() {
    }

    private static final class Hunt implements ArtPainter {
        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.45f * during(time, 0, scene.length(), 8);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                scene.announce(light, mark, time);
                thunder(scene, light, up(mark.place(), SKY).add(3, 0, 2), mark.place(), mark.size(), time - mark.at(), mark.index() + 1);
                if (mark.index() >= HuntingThunderShape.AHEAD) {
                    chase(scene, light, mark, time);
                }
            }
        }

        /** A spark runs from where they are to where they are going. */
        private static void chase(ArtScene scene, ArtLight light, Mark ahead, float time) {
            scene.marks().stream().filter(one -> one.index() == ahead.index() - HuntingThunderShape.AHEAD).findFirst().ifPresent(from -> {
                float shown = during(time, ahead.from(), ahead.at() + 4, 3);
                Vec3 to = from.place().lerp(ahead.place(), ramp(time, ahead.from(), 5));
                arc(scene, light, up(from.place(), 0.3), up(to, 0.3), 0.22f, 0.5f, time, 0.8f * shown, ahead.index());
            });
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (time == mark.from() && mark.index() < HuntingThunderShape.AHEAD) {
                    scene.sound(mark.place(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.5f, 0.8f + 0.1f * mark.index());
                }
                if (time == mark.at()) {
                    rumble(scene, mark.place(), mark.size(), 0.8f);
                    scene.tremble(0.3f);
                }
            }
        }
    }

    private static final class Phases implements ArtPainter {
        private static final Map<Phase, Integer> TINTS = Map.of(Phase.WOOD, 0x4FD06A, Phase.FIRE, 0xFF4A22, Phase.EARTH, 0xE0A23C, Phase.METAL, 0xEAF2FF, Phase.WATER, 0x3E8BFF);
        private static final int ROCK = 0xA8692A;
        private static final int ROCKS = 14;
        private static final int THORNS = 9;
        private static final int TONGUES = 16;
        private static final float PAPER = 0.55f;

        @Override
        public float gloom(ArtScene scene, float time) {
            return 0.5f * during(time, 0, scene.length(), 10);
        }

        @Override
        public void paint(ArtScene scene, ArtLight light, float time) {
            for (Mark mark : scene.marks()) {
                Phase phase = FivePhasesShape.phase(mark.index());
                int tint = TINTS.get(phase);
                if (mark.index() % FivePhasesShape.EACH < Phase.values().length) {
                    paper(scene, light, mark, tint, time);
                }
                if (scene.isVague(mark) || time < mark.from()) {
                    continue;
                }
                float come = Mth.clamp((time - mark.from()) / (mark.at() - mark.from()), 0, 1);
                float told = ramp(time, mark.from(), 3) * (1 - ramp(time, mark.at(), 2));
                float since = time - mark.at();
                float struck = since < 0 ? 0 : 1 - ramp(since, 3, 8);
                switch (phase) {
                    case WOOD -> wood(light, mark, tint, come, told, since, struck);
                    case FIRE -> fire(light, mark, tint, come, told, since, struck);
                    case EARTH -> earth(light, mark, tint, come, told, since, struck);
                    case METAL -> metal(light, mark, tint, come, told, since, struck);
                    case WATER -> water(light, mark, tint, time, told, since, struck);
                }
            }
        }

        /** The five papers turn around their author, each in its colour: the next one to burn is the one in front of them. */
        private static void paper(ArtScene scene, ArtLight light, Mark mark, int tint, float time) {
            int which = mark.index() / FivePhasesShape.EACH;
            float shown = ramp(time, 2 * which, 6) * (1 - ramp(time, mark.at(), 4));
            if (shown < 0.01f) {
                return;
            }
            float angle = which * Mth.TWO_PI / Phase.values().length + 0.05f * time;
            Vec3 out = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
            float calls = during(time, mark.from(), mark.at() + 2, 3);
            Vec3 at = up(scene.author(), 2.6 + 1.1 * calls).add(out.scale(1.7));
            float size = PAPER * (1 + 0.9f * calls);
            light.quad(Light.TALISMAN, at, new Vec3(-out.z, 0, out.x).scale(0.62 * size), UP.scale(size), tint, shown, which);
            light.facing(Light.STAR, at, 0.8f + 1.8f * calls, 0.02f * time, tint, shown * (0.35f + 0.5f * calls), which);
        }

        /** Two roots cross under them; thorns as high as a house come out. */
        private static void wood(ArtLight light, Mark mark, int tint, float come, float told, float since, float struck) {
            Vec3 aside = Touches.aside(mark.way()).scale(mark.size());
            for (int side = -1; side <= 1; side += 2) {
                light.lying(Light.CUT, mark.place().add(aside.scale(side)), mark.way(), mark.length(), 0.10f, 0.08f, tint, told, side + 2);
            }
            light.lying(Light.VEIL, mark.place(), mark.way(), mark.length() * come, mark.size(), 0.05f, tint, 0.55f * told, 3);
            for (int i = 0; i < THORNS && struck > 0.01f; i++) {
                Vec3 foot = mark.place().add(mark.way().scale(mark.length() * (i + 0.5) / THORNS));
                Vec3 lean = aside.scale(i % 2 == 0 ? 0.6 : -0.6);
                double high = (3.6 + 1.4 * Mth.sin(i * 2.1f)) * ramp(since, -1, 3);
                light.bar(IronBrush.Matter.WOOD, foot.subtract(lean), up(foot.add(lean), high), 0.45f * Math.min(1, 2 * struck), 0.03f, 6, tint, 1);
                light.line(Light.CUT, foot.subtract(lean), up(foot.add(lean), high * 1.05), 0.22f, tint, struck, i);
            }
        }

        private static void fire(ArtLight light, Mark mark, int tint, float come, float told, float since, float struck) {
            light.ring(mark.place(), mark.size(), 0.12f, tint, told);
            light.ring(mark.place(), mark.size() * (1.02f - come), 0.08f, tint, told);
            light.ground(Light.GROUND, mark.place(), mark.size(), 0, tint, told * come, 1);
            if (struck > 0.01f) {
                light.ground(Light.GROUND, mark.place(), mark.size() * 1.3f, 1, tint, struck, 2);
                for (int i = 0; i < TONGUES; i++) {
                    float angle = i * 2.4f;
                    float off = mark.size() * 0.9f * Mth.sqrt((i + 0.5f) / TONGUES);
                    Vec3 foot = mark.place().add(off * Mth.cos(angle), 0, off * Mth.sin(angle));
                    light.upright(Light.FLAME, foot, 1.3f, (7 - 1.1f * off) * ramp(since, -1, 4), tint, struck, i);
                }
                light.pillar(mark.place(), 14, mark.size() * 0.5f, tint, fade(since, 0, 7));
            }
        }

        /** The one round that is left alone shines; stones stand up everywhere else. */
        private static void earth(ArtLight light, Mark mark, int tint, float come, float told, float since, float struck) {
            light.round(Light.NIGHT, up(mark.place(), 0.05), 0.02f, up -> Mth.lerp(up, mark.length(), mark.size()), tint, 0.5f * told * come, 1);
            light.ring(mark.place(), mark.size(), 0.10f, tint, told);
            light.ring(mark.place(), mark.length(), 0.16f, 0xFFFFFF, told);
            light.ground(Light.SEAL, mark.place(), mark.length(), 0, 0xFFF0C0, 0.9f * told, 2);
            for (int i = 0; i < 2 * ROCKS && struck > 0.01f; i++) {
                float angle = i * 2.4f;
                float off = Mth.lerp(Mth.sqrt((i + 0.5f) / (2 * ROCKS)), mark.length() + 0.7f, mark.size());
                Vec3 foot = mark.place().add(off * Mth.cos(angle), 0, off * Mth.sin(angle));
                double high = (2.4 + 2.4 * Mth.sin(i * 1.7f) * Mth.sin(i * 1.7f)) * ramp(since, -1, 3) * struck;
                light.bar(IronBrush.Matter.JADE, up(foot, -0.4), up(foot, high).add(0.9 * Mth.cos(angle), 0, 0.9 * Mth.sin(angle)), 0.75f, 0.12f, 5, ROCK, 1);
            }
            light.ring(up(mark.place(), 0.2), mark.length() + 0.6f * since, 0.3f, tint, struck);
        }

        /** Thin rings of steel, just over the ground, go all the way out. */
        private static void metal(ArtLight light, Mark mark, int tint, float come, float told, float since, float struck) {
            light.ground(Light.SIGIL, up(mark.place(), 0.06), 3.5f, 2.5f * come, tint, told, 1);
            for (int i = 1; i <= 4; i++) {
                light.ring(up(mark.place(), 0.35), mark.size() * i / 4 * come, 0.07f, tint, 0.8f * told);
            }
            light.ring(mark.place(), mark.size(), 0.14f, tint, told);
            for (int i = 0; i < 4 && struck > 0.01f; i++) {
                float far = mark.size() * Mth.clamp((since + 1 - 0.5f * i) / 3, 0, 1);
                light.ring(up(mark.place(), 0.4), far, 0.35f, tint, struck);
                light.round(Light.VEIL, up(mark.place(), 0.35), 0.1f, up -> far * (0.6f + 0.4f * up), tint, 0.5f * struck, i);
            }
        }

        private static void water(ArtLight light, Mark mark, int tint, float time, float told, float since, float struck) {
            for (int i = 0; i < 5; i++) {
                float in = Mth.frac(-time * 0.06f + i * 0.2f);
                light.ring(up(mark.place(), 0.10), 14 * in + 0.3f, 0.12f, tint, told * Mth.sin(in * Mth.PI));
            }
            light.ring(mark.place(), mark.size(), 0.16f, 0xFFFFFF, told);
            light.ground(Light.GROUND, mark.place(), mark.size(), -0.1f * time, tint, told, 1);
            if (struck > 0.01f) {
                float far = mark.size() * Mth.clamp((since + 1) / 3, 0, 1);
                light.round(Light.GUST, mark.place(), 6, up -> far * (0.8f + 0.35f * up), tint, struck, 2);
                light.pillar(mark.place(), 16, 1.4f, tint, fade(since, 0, 8));
                light.ring(up(mark.place(), 0.15), far, 0.35f, 0xFFFFFF, struck);
            }
        }

        @Override
        public void tick(ArtScene scene, int time) {
            for (Mark mark : scene.marks()) {
                if (mark.index() % FivePhasesShape.EACH >= Phase.values().length) {
                    continue;
                }
                Phase phase = FivePhasesShape.phase(mark.index());
                if (time == mark.from()) {
                    scene.sound(scene.author(), SoundEvents.BOOK_PAGE_TURN, 2, 1);
                    scene.sound(scene.author(), SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.6f + 0.2f * phase.ordinal());
                }
                if (time == mark.at()) {
                    scene.tremble(0.4f);
                    scatter(scene, mark.place(), Math.min(6, mark.size()), 16, 0.35);
                    scene.sound(mark.place(), switch (phase) {
                        case WOOD -> SoundEvents.CHERRY_WOOD_BREAK;
                        case FIRE -> SoundEvents.FIRECHARGE_USE;
                        case EARTH -> SoundEvents.DEEPSLATE_BREAK;
                        case METAL -> SoundEvents.TRIDENT_RETURN;
                        case WATER -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
                    }, 3, 0.6f);
                    scene.sound(mark.place(), SoundEvents.GENERIC_EXPLODE.value(), 1, 1.1f);
                }
            }
        }
    }
}
