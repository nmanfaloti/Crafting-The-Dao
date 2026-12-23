package net.ctd.ctdmod.client.alchemy.fx;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.PotGeometry;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.look.ItemLooks;
import net.ctd.ctdmod.client.render.ItemPileRenderer;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.PillBirthPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A pill springs out of the pot, huge and raw. Over the pot it refines itself: beat after beat it shrinks and casts out
 * its impurities. Then colour wraps it, it is finished, and it goes back into the pot. What happens around it grows with
 * its grade and its rank:
 * <ul>
 * <li>Mortal: a glow, a few ribbons, a small wave;</li>
 * <li>Earthly: golden ribbons, turning rings, a pillar of light;</li>
 * <li>Heavenly: clouds gather, far lightning, and the spirit of the pill appears over it;</li>
 * <li>Divine: a tribulation: a storm covers the sky, lightning falls all around, and the last bolt strikes the pill,
 * which drinks it in.</li>
 * </ul>
 */
public final class PillBirthFx implements WorldEffect {
    private static final int GOLD = 0xFFC23A;
    private static final int BLUE_BOLT = 0x7FB4FF;
    private static final int VIOLET_BOLT = 0xB06CFF;
    private static final int IMPURITY = 0x1A1620;
    private static final int BURST = PillBirthPayload.BURST;
    private static final int RISE_END = 26;
    /** Ticks the colour takes to wrap the refined pill. */
    private static final int WRAP = 32;
    private static final int FIRST_BEAT = RISE_END + 6;
    /** Ticks between two beats, at least. */
    private static final int BEAT = 11;
    private static final int BANDS = 4;
    /** Part of a beat during which the pill shrinks; it rests for what is left. */
    private static final float SQUEEZE = 0.4f;
    /** Radius of a pill drawn at scale 1. */
    private static final float PILL_RADIUS = 0.27f;
    private static final int LANDING = 22;
    private static final int CLOUD_LAYERS = 9;
    /** Height at which the finished pill waits in the pot, and its size there (see the cauldron renderer). */
    private static final double REST_HEIGHT = 0.8;
    private static final float REST_SCALE = 0.3f;

    private final PillBirthPayload birth;
    private final PotGeometry pot;
    private final Vec3 mouth;
    private final Vec3 foot;
    private final int grade;
    private final int gradeColor;
    private final int color;
    /** Strength of the tribulation, 0 (none) to 1. */
    private final float storm;
    /** Size of everything else, about 1. */
    private final float power;
    private final int length;
    /** Times the pill shrinks: the better it is, the more it refines itself (4, 6, 8, 10). */
    private final int beats;
    /** Tick when the pill is refined; the last bolt strikes it then. */
    private final int climax;
    private final List<Bolt> bolts = new ArrayList<>();
    private int age;

    PillBirthFx(PillBirthPayload birth) {
        this.birth = birth;
        this.pot = PotGeometry.at(birth.pos());
        this.mouth = pot.mouthAt(birth.pos());
        this.foot = pot.footAt(birth.pos());
        this.grade = birth.grade();
        this.gradeColor = ItemGrade.fromLevel(grade).haloColor();
        this.color = birth.color();
        this.storm = birth.storm();
        this.power = 0.7f + 0.1f * birth.rank() + 0.15f * (grade - 1);
        this.beats = 2 + 2 * grade;
        this.length = Math.round(FIRST_BEAT + beats * BEAT + WRAP + LANDING + 130 * storm);
        this.climax = length - LANDING - WRAP;
        prepareBolts(RandomSource.create(birth.seed()));
    }

    private void prepareBolts(RandomSource random) {
        if (storm <= 0) {
            return;
        }
        int count = Math.round(2 + 16 * storm);
        for (int i = 0; i < count; i++) {
            int at = Math.round(Mth.lerp((i + random.nextFloat() * 0.8f) / count, RISE_END + 6, climax - 8));
            double angle = random.nextDouble() * Math.PI * 2;
            // a weak storm only flashes far away; a strong one closes in on the pot
            double distance = Mth.lerp(storm, 26, 9) * (0.45 + 0.9 * random.nextDouble()) + pot.radius() + 2;
            Vec3 ground = foot.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            Vec3 sky = foot.add(Math.cos(angle) * distance * 0.6 + random.nextGaussian() * 3, cloudHeight() + 1, Math.sin(angle) * distance * 0.6 + random.nextGaussian() * 3);
            bolts.add(new Bolt(random, at, sky, ground, random.nextBoolean() ? BLUE_BOLT : VIOLET_BOLT, 0.16f + 0.22f * storm));
        }
        bolts.add(new Bolt(random, climax, foot.add(0, cloudHeight() + 1, 0), pillAt(climax), FxMath.mix(0.35f, 0xFFFFFF, color), 0.28f + 0.5f * storm));
    }

    private double cloudHeight() {
        return 14 + 8 * storm;
    }

    @Override
    public void tick() {
        age++;
        if (age == 1) {
            WorldEffects.sound(mouth, SoundEvents.BEACON_ACTIVATE, 0.8f, 1.5f);
        }
        if (age == BURST) {
            // a gong, deeper for a better pill
            WorldEffects.sound(mouth, SoundEvents.BELL_BLOCK, 1.5f + grade, 1.05f - 0.16f * grade);
            WorldEffects.sound(mouth, SoundEvents.BELL_RESONATE, 1 + grade, 1.1f - 0.12f * grade);
            WorldEffects.sound(mouth, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.8f);
            if (grade >= 2) {
                WorldEffects.sound(mouth, SoundEvents.PLAYER_LEVELUP, 0.7f, 0.7f);
            }
        }
        if (age == RISE_END && storm > 0) {
            WorldEffects.sound(mouth, AlchemyFx.sound("tribulation.nuee"), 0.25f + storm, 1);
        }
        for (Bolt bolt : bolts) {
            if (age == bolt.at) {
                boolean last = bolt == bolts.getLast();
                WorldEffects.sound(bolt.to, AlchemyFx.sound("tribulation.foudre"), (0.25f + 0.8f * storm) * (last ? 1.4f : 0.8f),
                        last ? 0.85f : 0.9f + 0.25f * FxMath.random(bolt.at, 1));
            }
        }
        for (int beat = 0; beat < beats; beat++) {
            if (age == Math.round(beatAt(beat))) {
                WorldEffects.sound(mouth, SoundEvents.ANVIL_USE, 0.25f, 1.2f + 0.08f * beat);
                WorldEffects.sound(mouth, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.6f + 0.14f * beat);
                WorldEffects.sound(mouth, SoundEvents.FIRE_EXTINGUISH, 0.15f, 1.6f);
            }
        }
        if (age == climax) {
            WorldEffects.sound(mouth, SoundEvents.ILLUSIONER_CAST_SPELL, 0.8f, 1.2f);
        }
        if (age == climax + WRAP - 4) {
            WorldEffects.sound(mouth, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.5f);
            WorldEffects.sound(mouth, SoundEvents.BELL_RESONATE, 1, 1.6f);
        }
        if (age == climax && grade == ItemGrade.DIVINE.level()) {
            WorldEffects.sound(mouth, AlchemyFx.sound("tribulation.ascension"), 1, 1);
        }
        if (age == length - LANDING) {
            WorldEffects.sound(mouth, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 1.2f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= length;
    }

    @Override
    public Vec3 center() {
        return mouth;
    }

    @Override
    public double reach() {
        return Mth.lerp(storm, 26 + 6 * grade, PillBirthPayload.MAX_RADIUS);
    }

    @Override
    public float shake(float partialTick) {
        float time = age + partialTick;
        float shake = 0.12f * grade * FxMath.hit(time, BURST, 14);
        for (Bolt bolt : bolts) {
            shake = Math.max(shake, storm * (bolt == bolts.getLast() ? 1.1f : 0.45f) * FxMath.hit(time, bolt.at, bolt == bolts.getLast() ? 30 : 12));
        }
        // the ground rumbles under the storm
        return shake + 0.10f * storm * FxMath.window(time, RISE_END, RISE_END + 30, climax, climax + 20);
    }

    @Override
    public float flash(float partialTick) {
        float flash = 0;
        for (Bolt bolt : bolts) {
            flash = Math.max(flash, storm * (bolt == bolts.getLast() ? 0.38f : 0.09f) * bolt.light(age + partialTick));
        }
        return flash;
    }

    @Override
    public float gloom(float partialTick) {
        return Math.min(1, storm * 1.3f) * stormShown(age + partialTick) * 0.85f;
    }

    private float stormShown(float time) {
        return FxMath.window(time, 18, 55, length - 40, length - 4);
    }

    // DRAWING

    /** Where the pill is: it rises from the mouth, floats, and goes back to rest in the pot. */
    private Vec3 pillAt(float time) {
        double high = 0.9 + PILL_RADIUS * rawScale() + 1.6 * storm;
        float up = FxMath.ramp(time, BURST, RISE_END) * (1 - FxMath.ramp(time, length - LANDING, length));
        double rest = birth.pos().getY() + REST_HEIGHT;
        double y = Mth.lerp(up, time < RISE_END ? mouth.y - 0.4 : rest, mouth.y + high) + 0.06 * Mth.sin(time * 0.11f) * up;
        return new Vec3(mouth.x, y, mouth.z);
    }

    private float beatAt(int beat) {
        return Mth.lerp((float) beat / beats, FIRST_BEAT, climax);
    }

    /** Size of the pill when it springs out. */
    private float rawScale() {
        return 2.6f + 0.5f * power + 0.9f * storm;
    }

    /** Size of the pill: it bursts out huge, shrinks beat by beat, and is at its smallest back in the pot. */
    private float scaleAt(float time) {
        float refined = 1.75f - 0.2f * grade;                        // the better, the denser
        float t = Mth.clamp((time - BURST) / (RISE_END - BURST), 0, 1);
        if (time < RISE_END) {                                       // a little too far, then back
            float c = t - 1;
            return Math.max(REST_SCALE, rawScale() * (1 + 2.4f * c * c * c + 1.4f * c * c));
        }
        float done = Mth.clamp((time - beatAt(0)) / (climax - beatAt(0)), 0, 1) * beats;
        int whole = (int) done;
        float squeezed = (whole + FxMath.smooth((done - whole) / SQUEEZE)) / beats;
        float scale = rawScale() * (float) Math.pow(refined / rawScale(), Math.min(1, squeezed));
        return Mth.lerp(FxMath.ramp(time, length - LANDING, length), scale, REST_SCALE);
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float time = age + partialTick;
        Vec3 pill = pillAt(time);
        float alive = FxMath.window(time, BURST, BURST + 8, length - LANDING, length);
        int bright = FxMath.mix(0.5f, color, gradeColor);

        if (storm > 0) {
            clouds(brush, time);
            bolts.forEach(bolt -> bolt.render(brush, time));
        }
        gathering(brush, time);
        burst(brush, time, bright);

        // light around the pill
        float radius = PILL_RADIUS * scaleAt(time);
        brush.facing(Effect.GLOW, pill, radius * 2.2f + 0.3f * grade, color, 0.6f * alive, 2);
        refining(brush, pill, radius, time);
        if (grade >= 2) {
            float height = (float) (6 + 5 * power + 60 * storm);
            float width = (0.28f + 0.12f * grade + 0.45f * storm) * FxMath.ramp(time, BURST, BURST + 6);
            brush.beam(mouth.add(0, -0.3, 0), height, width, bright, alive * (0.5f + 0.06f * grade), 3);
            brush.facing(Effect.RAYS, pill, radius * 2 + 0.6f * grade, gradeColor, alive * 0.75f, 4);
            for (int i = 0; i < grade; i++) {                        // rings turning round it, each its own way
                float size = (radius * 1.5f + 0.25f + 0.35f * i) * FxMath.ramp(time, BURST + 6 + 4 * i, BURST + 24 + 4 * i);
                brush.tilted(Effect.WAVE, pill, size, 0.5f + 0.35f * i, time * (0.05f + 0.02f * i) * (i % 2 == 0 ? 1 : -1), i % 2 == 0 ? gradeColor : color, alive * 0.55f, 5 + i);
            }
        }
        if (grade >= 3) {
            spirit(brush, time);
        }
        float drink = FxMath.hit(time, climax, 26);
        if (storm > 0 && drink > 0) {                                // it drinks the last bolt in
            brush.facing(Effect.THREADS, pill, 1.5f * power + 1.5f * storm, BLUE_BOLT, drink, 12);
            brush.facing(Effect.GLOW, pill, 2.4f * power + 3.5f * storm, bright, drink, 13);
            float grown = 1 - drink;
            brush.flat(Effect.WAVE, foot.add(0, 0.12, 0), 1 + (6 + 26 * storm) * grown, bright, drink, 14);
            brush.facing(Effect.WAVE, pill, 0.5f + (3 + 10 * storm) * grown, bright, drink * 0.8f, 15);
        }
        brush.facing(Effect.SPARKS, pill, (1.1f + 0.45f * grade) * power, bright, alive, 16);
        drawPill(brush, pill, time);
        wrapping(brush, pill, radius, time, bright);                 // over the pill: it disappears inside
    }

    /** Before the burst, all the light is sucked into the pot. */
    private void gathering(FxBrush brush, float time) {
        if (time < BURST) {
            float t = time / BURST;
            brush.facing(Effect.WAVE, mouth, (2.5f + 0.6f * grade) * (1 - t) + 0.3f, color, t, 20);
            brush.facing(Effect.GLOW, mouth, 2.5f - 1.5f * t, 0xFFFFFF, 0.4f + 0.6f * t, 21);
        }
    }

    private void burst(FxBrush brush, float time, int bright) {
        float wave = FxMath.hit(time, BURST, 22);
        if (wave > 0) {
            float grown = 1 - wave;
            brush.flat(Effect.WAVE, foot.add(0, 0.06, 0), 0.8f + (3 + 2.2f * grade) * power * grown, bright, wave, 22);
            brush.facing(Effect.WAVE, mouth, 0.4f + (1 + 0.8f * grade) * power * grown, color, wave * 0.8f, 23);
            brush.facing(Effect.GLOW, mouth, 2 + grade, bright, wave, 24);
        }
        int ribbons = 5 + 7 * grade;                                  // jets of light arching out of the pot
        for (int i = 0; i < ribbons; i++) {
            float start = BURST + 14 * FxMath.random(i, 1);
            float t = (time - start) / (26 + 14 * FxMath.random(i, 2));
            if (t <= 0 || t >= 1) {
                continue;
            }
            double angle = Math.PI * 2 * (i + FxMath.random(i, 3)) / ribbons;
            double out = (1.6 + 1.1 * grade) * power * (0.6 + 0.7 * FxMath.random(i, 4));
            double up = (1.8 + 0.9 * grade) * power * (0.7 + 0.6 * FxMath.random(i, 5));
            List<Vec3> points = FxMath.path(u -> {
                double a = angle + u * 0.9;
                return mouth.add(Math.cos(a) * out * u, up * Math.sin(u * Math.PI * 0.85) + 0.05, Math.sin(a) * out * u);
            }, Math.max(0, t * 1.4 - 0.4), Math.min(1, t * 1.4), 14);
            float strength = FxMath.window(t, 0, 0.12f, 0.6f, 1);
            brush.ribbon(Effect.RIBBON, points, along -> (0.04f + 0.10f * along) * power, i % 3 == 0 ? color : grade >= 2 ? GOLD : gradeColor,
                    along -> strength * along, 30 + i);
        }
    }

    /** Between two beats it draws Qi in; at each beat it shrinks, rings, and casts out a dark smoke of impurities. */
    private void refining(FxBrush brush, Vec3 pill, float radius, float time) {
        float at = FxMath.window(time, RISE_END, RISE_END + 8, climax - 6, climax + 4);
        int streams = 5 + 2 * grade;
        for (int i = 0; i < streams && at > 0; i++) {
            float turn = time / (24 + 10 * FxMath.random(i, 11)) + FxMath.random(i, 12);
            int round = (int) turn;
            float t = turn - round;
            double angle = FxMath.random(i, round * 5 + 13) * Math.PI * 2;
            double height = (FxMath.random(i, round * 5 + 14) - 0.4) * 2.4;
            double far = 2 + 0.6 * grade;
            List<Vec3> points = FxMath.path(u -> {
                double out = radius * 0.8 + far * (1 - u) * (1 - u);
                return pill.add(Math.cos(angle + u * 2.6) * out, height * (1 - u), Math.sin(angle + u * 2.6) * out);
            }, Math.max(0, t * 1.4 - 0.4), Math.min(1, t * 1.4), 12);
            float strength = at * FxMath.window(t, 0, 0.2f, 0.8f, 1);
            brush.ribbon(Effect.RIBBON, points, along -> 0.02f + 0.07f * along, color, along -> strength * along, 60 + i);
        }
        for (int beat = 0; beat < beats; beat++) {
            float hit = FxMath.hit(time, beatAt(beat), 16);
            if (hit <= 0) {
                continue;
            }
            float gone = 1 - hit;
            brush.facing(Effect.WAVE, pill, radius + (0.9f + 0.3f * grade) * gone, color, hit, 80);
            brush.facing(Effect.GLOW, pill, radius * 2.6f, 0xFFFFFF, 0.7f * hit, 81);
            float before = PILL_RADIUS * scaleAt(beatAt(beat));
            for (int i = 0; i < 7; i++) {
                double angle = i * Math.PI * 2 / 7 + beat;
                double out = before * 0.8 + 0.9 * gone;
                brush.facing(Effect.MIST, pill.add(Math.cos(angle) * out, 0.5 * Math.sin(angle * 2 + beat) * out - 0.5 * gone, Math.sin(angle) * out),
                        0.3f + 0.45f * gone, IMPURITY, 0.8f * hit, 82 + i);
            }
        }
    }

    /** Refined at last: bands of colour wind round it from foot to head, close into a shell, and shine. */
    private void wrapping(FxBrush brush, Vec3 pill, float radius, float time, int bright) {
        float wound = FxMath.ramp(time, climax, climax + WRAP - 6);
        float shown = FxMath.window(time, climax, climax + 3, climax + WRAP - 5, climax + WRAP + 3);
        for (int band = 0; band < BANDS && shown > 0; band++) {
            double start = band * Math.PI * 2 / BANDS;
            List<Vec3> points = FxMath.path(u -> {
                double a = start + u * Math.PI * 3 + time * 0.15;
                double tall = -Math.cos(u * Math.PI);                 // -1 at the foot, 1 at the head
                double out = Math.sqrt(1 - tall * tall) * radius * 1.35;
                return pill.add(Math.cos(a) * out, tall * radius * 1.35, Math.sin(a) * out);
            }, 0, Math.max(0.05, wound), 26);
            int tone = band % 2 == 0 ? color : gradeColor;
            brush.ribbon(Effect.RIBBON, points, along -> radius * 0.42f, tone, along -> shown * (0.7f + 0.3f * along), 90 + band);
        }
        // a cocoon of light, that opens at the end
        float cocoon = FxMath.window(time, climax + 6, climax + WRAP - 10, climax + WRAP - 5, climax + WRAP + 4);
        brush.facing(Effect.GLOW, pill, radius * 2.0f, color, cocoon, 98);
        brush.facing(Effect.GLOW, pill, radius * 1.7f, bright, cocoon, 99);
        float shell = FxMath.window(time, climax + 6, climax + WRAP - 5, length - 8, length);
        brush.facing(Effect.GLASS, pill, radius * 1.3f, gradeColor, shell, 93);
        brush.facing(Effect.GLOW, pill, radius * 2.4f, gradeColor, shell * 0.8f, 94);
        float done = FxMath.hit(time, climax + WRAP - 5, 16);
        if (done > 0) {
            brush.facing(Effect.WAVE, pill, radius + (0.8f + 0.5f * grade) * (1 - done), gradeColor, done, 95);
            brush.facing(Effect.RAYS, pill, radius * 3 + 0.4f * grade, bright, done, 96);
            brush.facing(Effect.GLOW, pill, radius * 3.5f, color, done, 97);
        }
    }

    /** The spirit of the pill: its own aura, immense, over the cauldron. */
    private void spirit(FxBrush brush, float time) {
        float shown = FxMath.window(time, RISE_END, RISE_END + 26, length - 46, length - 14);
        if (shown <= 0) {
            return;
        }
        float size = (4.2f + 17 * storm) * (0.75f + 0.25f * shown);
        Vec3 at = mouth.add(0, 5.4 + 10.5 * storm, 0);
        PoseStack pose = brush.pose();
        Vector3f local = brush.local(at);
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        pose.scale(size, size, size);
        ItemLooks.drawSpirit(birth.pill(), pose, brush.buffers(), shown * 0.72f);
        pose.popPose();
    }

    private void clouds(FxBrush brush, float time) {
        float shown = stormShown(time);
        if (shown <= 0) {
            return;
        }
        float light = 0.08f;
        for (Bolt bolt : bolts) {
            light = Math.max(light, bolt.light(time) * 0.9f);
        }
        int inner = FxMath.mix(light, 0x000000, FxMath.mix(0.4f, BLUE_BOLT, color));
        float radius = (12 + 38 * storm) * (0.5f + 0.5f * shown);
        // the farthest layer from the eye first
        boolean below = brush.camera().y < foot.y + cloudHeight();
        for (int i = 0; i < CLOUD_LAYERS; i++) {
            int layer = below ? CLOUD_LAYERS - 1 - i : i;
            float up = (float) layer / (CLOUD_LAYERS - 1);
            brush.flat(Effect.CLOUD, foot.add(0, cloudHeight() + up * (2 + 3.5 * storm), 0), radius * (0.8f + 0.2f * Mth.sin(up * Mth.PI)),
                    inner, shown * (0.45f + 0.35f * storm), layer);
        }
    }

    private void drawPill(FxBrush brush, Vec3 at, float time) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean taken = age > 5 && minecraft.level.getBlockEntity(birth.pos()) instanceof AlchemyCauldronEntity cauldron
                && cauldron.getInventory().firstOutput().isEmpty() && !birth.preview();
        if (time < BURST || taken) {
            return;
        }
        float scale = scaleAt(time);
        Vector3f local = brush.local(at);
        PoseStack pose = brush.pose();
        pose.pushPose();
        pose.translate(local.x, local.y, local.z);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(scale, scale, scale);
        ItemPileRenderer.renderItem(minecraft.level, birth.pill(), pose, brush.buffers(), LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
