package net.ctd.ctdmod.client.alchemy.fx;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.client.alchemy.PotGeometry;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.network.RefiningPulsePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A refining seen from outside: the pot glows with its heat and draws in the Qi around it, more and more as the
 * refining goes on, in streams that take the colour of the pill. Each new stage sends out a shock wave.
 */
public final class BrewFx implements WorldEffect {
    private static final int EMBER = 0xFF3A08;
    private static final int FLAME = 0xFF9A2E;
    private static final int WHITE_HOT = 0xFFE6A8;
    private static final int ALARM = 0xFF2A18;
    private static final double REACH = 40;
    /** Ticks without news after which the refining is over. */
    private static final int PATIENCE = 12;
    private static final int WAVE_TIME = 16;
    private static final int MIN_STREAMS = 4;
    private static final int MAX_STREAMS = 14;
    private static final int STREAM_POINTS = 14;

    private record Wave(int since, float size) {
    }

    private final BlockPos pos;
    private final PotGeometry pot;
    private final Vec3 mouth;
    private final Vec3 foot;
    private final RandomSource random = RandomSource.create();
    private final List<Wave> waves = new ArrayList<>();
    private RefiningPulsePayload news;
    private Stage stage;
    private int age;
    private int silence;
    private float heat;
    private float heatBefore;
    private float progress;
    private float fade;
    private float fadeBefore;

    BrewFx(BlockPos pos) {
        this.pos = pos;
        this.pot = PotGeometry.at(pos);
        this.mouth = pot.mouthAt(pos);
        this.foot = pot.footAt(pos);
    }

    void accept(RefiningPulsePayload pulse) {
        news = pulse;
        silence = 0;
        if (pulse.stage() != stage) {
            if (stage != null) {
                changeStage(pulse.stage());
            }
            stage = pulse.stage();
        }
    }

    private void changeStage(Stage next) {
        waves.add(new Wave(age, next == Stage.OPENING ? 7 : 5));
        float pitch = 0.8f + 0.15f * next.ordinal();
        WorldEffects.sound(mouth, SoundEvents.BELL_RESONATE, 1.2f, pitch);
        WorldEffects.sound(mouth, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2f, pitch * 0.7f);
        WorldEffects.sound(mouth, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.6f, 0.7f);
    }

    @Override
    public void tick() {
        age++;
        silence++;
        heatBefore = heat;
        fadeBefore = fade;
        fade = Mth.approach(fade, silence > PATIENCE ? 0 : 1, 0.08f);
        if (news == null) {
            return;
        }
        heat = Mth.lerp(0.25f, heat, silence > PATIENCE ? 0 : news.temperature());
        progress = Mth.lerp(0.1f, progress, news.progress());
        waves.removeIf(wave -> age - wave.since() > WAVE_TIME);
        if (silence <= PATIENCE) {
            playSounds();
        }
    }

    private void playSounds() {
        if (age % 24 == 0) {
            WorldEffects.sound(mouth, SoundEvents.CAMPFIRE_CRACKLE, 0.8f, 0.8f + 0.4f * heat);
        }
        if (stage.isHeated() && random.nextFloat() < 0.05f + 0.16f * heat) {
            WorldEffects.sound(mouth, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.7f, 0.6f + 0.5f * heat + 0.2f * random.nextFloat());
        }
        if (age % 50 == 0) {
            WorldEffects.sound(mouth, SoundEvents.BEACON_AMBIENT, 0.35f + 0.5f * progress, 0.7f + 0.6f * progress);
        }
        if (news.danger() > 0 && age % 9 == 0) {
            WorldEffects.sound(mouth, SoundEvents.FIRE_EXTINGUISH, 0.15f + 0.5f * news.danger(), 1.4f + 0.6f * news.danger());
        }
        if (stage == Stage.OPENING && age % 6 == 0) {
            WorldEffects.sound(mouth, SoundEvents.COPPER_HIT, 0.35f, 0.7f + 0.5f * random.nextFloat());
        }
    }

    @Override
    public boolean isOver() {
        return silence > PATIENCE && fade == 0;
    }

    @Override
    public Vec3 center() {
        return mouth;
    }

    @Override
    public double reach() {
        return REACH;
    }

    @Override
    public float shake(float partialTick) {
        return news == null ? 0 : fade * (0.35f * news.danger() * news.danger() + (stage == Stage.OPENING ? 0.06f : 0));
    }

    // WHAT THE POT LOOKS LIKE

    /** How hot the pot looks, 0 to 1. */
    public float heat(float partialTick) {
        return Mth.lerp(partialTick, heatBefore, heat) * Mth.lerp(partialTick, fadeBefore, fade);
    }

    /** How far the refining is, 0 to 1. */
    public float progress() {
        return progress;
    }

    @Nullable
    public Stage stage() {
        return stage;
    }

    public static int heatColor(float heat) {
        return heat < 0.6f ? FxMath.mix(heat / 0.6f, EMBER, FLAME) : FxMath.mix((heat - 0.6f) / 0.4f, FLAME, WHITE_HOT);
    }

    /** How much the pot rattles, in blocks. */
    public float rattle() {
        if (news == null) {
            return 0;
        }
        return fade * (0.03f * news.danger() + (stage == Stage.OPENING ? 0.022f : stage == Stage.CONDENSATION ? 0.004f : 0));
    }

    /** The Qi, on its way from its own colour to that of the pill. */
    public int qiColor() {
        return news == null ? AlchemyFx.QI : FxMath.mix(0.15f + progress, AlchemyFx.QI, news.color());
    }

    // DRAWING

    @Override
    public void render(FxBrush brush, float partialTick) {
        if (news == null) {
            return;
        }
        float time = age + partialTick;
        float shown = Mth.lerp(partialTick, fadeBefore, fade);
        float warm = heat(partialTick);
        int qi = qiColor();
        boolean opening = stage == Stage.OPENING;

        brush.facing(Effect.GLOW, mouth.add(0, -0.35, 0), (float) pot.radius() * 2.6f, heatColor(warm), 0.75f * warm, 1);
        // it rests during the Fusion: nothing must seem to drag the floating ingredients in
        streams(brush, time, stage == Stage.FUSION ? 0.3f * shown : shown, qi);
        // the Qi filling the pot, up to its mouth
        float brimming = (0.35f + 0.65f * progress) * shown;
        brush.flat(Effect.GLOW, mouth.add(0, 0.05, 0), (float) pot.radius() * (1.2f + 0.5f * progress), qi, brimming, 2);
        brush.flat(Effect.WAVE, foot, (float) pot.radius() * 1.7f + 0.1f * Mth.sin(time * 0.1f), qi, 0.35f * shown * progress, 4);
        brush.facing(Effect.SPARKS, mouth.add(0, 0.4, 0), 1.6f + 1.2f * progress, qi, 0.8f * shown, 5);

        if (stage == Stage.CONDENSATION || opening) {
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + time * 0.012;
                brush.facing(Effect.MIST, mouth.add(Math.cos(a) * pot.radius() * 0.6, 0.55 + 0.15 * Mth.sin(time * 0.05f + i), Math.sin(a) * pot.radius() * 0.6),
                        1.1f, FxMath.mix(0.4f, 0xFFFFFF, qi), 0.55f * shown, 6 + i);
            }
        }
        if (opening) {
            float pulse = 0.75f + 0.25f * Mth.sin(time * 0.6f);
            brush.facing(Effect.RAYS, mouth.add(0, 0.2, 0), 2.6f, news.color(), pulse * shown, 11);
            brush.facing(Effect.GLOW, mouth, 1.7f, news.color(), pulse * shown, 12);
        }
        if (news.danger() > 0) {
            float alarm = news.danger() * (0.6f + 0.4f * Mth.sin(time * 1.1f)) * shown;
            brush.facing(Effect.GLOW, mouth.add(0, -0.2, 0), 2.6f, ALARM, alarm, 13);
            brush.facing(Effect.THREADS, mouth, 1.7f, ALARM, alarm, 14);
        }
        for (Wave wave : waves) {
            float t = (time - wave.since()) / WAVE_TIME;
            if (t < 1) {
                float grown = 1 - (1 - t) * (1 - t);
                brush.flat(Effect.WAVE, foot.add(0, 0.05, 0), 0.6f + wave.size() * grown, qi, 1 - t, 15);
                brush.facing(Effect.WAVE, mouth, 0.4f + wave.size() * 0.45f * grown, qi, 0.8f * (1 - t), 16);
                brush.facing(Effect.GLOW, mouth, 2.4f, qi, (1 - t) * (1 - t), 17);
            }
        }
    }

    /** Streams of Qi spiralling in from the surroundings to the mouth of the pot. */
    private void streams(FxBrush brush, float time, float shown, int qi) {
        int count = Math.round(Mth.lerp(progress, MIN_STREAMS, MAX_STREAMS));
        double far = 4 + 5 * progress;
        for (int i = 0; i < count; i++) {
            float life = 52 + 26 * FxMath.random(i, 1);
            float at = time / life + FxMath.random(i, 2);
            int turn = (int) at;
            float t = at - turn;
            double angle = FxMath.random(i, turn * 7 + 3) * Math.PI * 2;
            double distance = far * (0.7 + 0.5 * FxMath.random(i, turn * 7 + 4));
            double height = -0.6 + 3.2 * FxMath.random(i, turn * 7 + 5);
            double turns = 1.6 + 1.4 * FxMath.random(i, turn * 7 + 6);
            List<Vec3> points = FxMath.path(u -> {
                double in = Math.pow(1 - u, 1.25);
                double a = angle + u * turns * Math.PI;
                double arc = Math.sin(u * Math.PI) * 0.9;
                return mouth.add(Math.cos(a) * distance * in, height * in + arc * (1 - u * 0.4) + 0.05, Math.sin(a) * distance * in);
            }, Math.max(0, t * 1.35 - 0.35), Math.min(1, t * 1.35), STREAM_POINTS);
            float strength = shown * FxMath.window(t, 0, 0.18f, 0.86f, 1) * (0.55f + 0.45f * progress);
            brush.ribbon(Effect.RIBBON, points, along -> 0.03f + 0.10f * along, qi, along -> strength * along, 20 + i);
        }
    }
}
