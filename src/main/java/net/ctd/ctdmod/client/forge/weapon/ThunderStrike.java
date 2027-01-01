package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.LightningTint;
import net.ctd.ctdmod.network.ThunderPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lightning called by a sword: stars light up over the places it is called on, tied as a constellation, and a bolt comes from each. Those that one
 * calls while walking are tied to each other as well, on the ground.
 */
public final class ThunderStrike implements WorldEffect {
    /** How high the stars are, in blocks. */
    private static final double SKY = 15;
    /** Ticks a bolt is seen, and all the rest once the last one fell. */
    private static final float FLASH = 7;
    private static final float STAYS = 16;
    /** Ticks after which the next step is not tied to the last one any more. */
    private static final int FORGETS = 14;
    private static final float WIDE = 0.20f;
    private static final int TWIGS = 3;
    private static final int SPARKS = 7;
    private static final float SHAKE = 0.09f;

    /** Where someone last called one, and when. */
    private record Step(Vec3 at, long when) {
    }

    private static final Map<Integer, Step> LAST = new HashMap<>();

    private final Level level;
    private final List<ThunderPayload.Strike> strikes;
    @Nullable
    private final Vec3 before;
    private final int seed;
    private final int last;
    private int age;

    private ThunderStrike(Level level, List<ThunderPayload.Strike> strikes, @Nullable Vec3 before) {
        this.level = level;
        this.strikes = strikes;
        this.before = before;
        seed = RandomSource.create().nextInt(1 << 12);
        last = strikes.stream().mapToInt(ThunderPayload.Strike::after).max().orElse(0);
        falls(0);
    }

    public static void call(Level level, ThunderPayload told) {
        if (told.strikes().isEmpty()) {
            return;
        }
        Step step = LAST.get(told.author());
        boolean ties = step != null && level.getGameTime() - step.when >= 0 && level.getGameTime() - step.when < FORGETS;
        WorldEffects.add(new ThunderStrike(level, told.strikes(), ties ? step.at : null));
        LAST.put(told.author(), new Step(told.strikes().getLast().at(), level.getGameTime()));
    }

    private void falls(int now) {
        for (ThunderPayload.Strike strike : strikes) {
            if (strike.after() == now) {
                WorldEffects.sound(strike.at(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7f + 0.2f * strike.radius(), 1.5f - 0.12f * strike.radius());
                WorldEffects.sound(strike.at(), SoundEvents.TRIDENT_THUNDER.value(), 0.25f * strike.radius(), 1.3f);
                BlockPos under = BlockPos.containing(strike.at().subtract(0, 0.2, 0));
                if (!level.getBlockState(under).isAir()) {
                    WorldEffects.add(new QuakeShock(level, strike.at(), under, 0.55f * strike.radius(), LightningTint.PALE, LightningTint.GOLD));
                }
            }
        }
    }

    @Override
    public void tick() {
        falls(++age);
    }

    @Override
    public boolean isOver() {
        return age > last + STAYS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float left = Mth.clamp((last + STAYS - time) / 8, 0, 1);
        LightBrush light = new LightBrush(new Matrix4f());
        Vector3f tied = null;
        Vector3f from = before == null ? null : fx.local(before).add(0, 0.12f, 0);
        for (int i = 0; i < strikes.size(); i++) {
            ThunderPayload.Strike strike = strikes.get(i);
            Vector3f foot = fx.local(strike.at());
            Vector3f star = fx.local(strike.at().add(0, SKY, 0));
            float since = time - strike.after();
            float lit = Mth.clamp(1 + since / 3, 0, 1) * left;
            float flash = since < 0 ? 0 : Math.max(0, 1 - since / FLASH);
            light.facing(LightBrush.Light.STAR, star, 0.9f + 0.5f * strike.radius() * (0.5f + flash), 0, LightningTint.PALE, lit, seed + i);
            if (tied != null) {
                light.line(LightBrush.Light.CUT, tied, star, 0.10f, LightningTint.GOLD, 0.9f * lit, seed + i);
            }
            tied = star;
            if (since < 0) {
                light.ground(LightBrush.Light.GROUND, foot.x, foot.y + 0.05f, foot.z, strike.radius(), LightningTint.GOLD, 0.5f * lit, i);
                continue;
            }
            bolt(light, star, foot, strike.radius(), time, flash, i);
            float open = Mth.sqrt(Math.min(1, since / 9));
            light.ground(LightBrush.Light.SHOCK, foot.x, foot.y + 0.07f, foot.z, strike.radius() * (0.4f + 0.8f * open), LightningTint.PALE, Math.max(0, 1 - since / 9), i);
            light.ground(LightBrush.Light.GROUND, foot.x, foot.y + 0.05f, foot.z, strike.radius() * 1.1f, LightningTint.GOLD, left * Math.max(0, 1 - since / STAYS), i);
            Vector3f mark = new Vector3f(foot).add(0, 0.12f, 0);
            light.facing(LightBrush.Light.STAR, mark, 0.35f + 0.25f * strike.radius(), i, LightningTint.PALE, 0.9f * left, seed - i);
            if (from != null) {
                Bolts.draw(light, Bolts.line(from, mark, 0.06f, Bolts.shape(seed, time) + 40 + i), 0.08f, LightningTint.GOLD, LightningTint.WHITE, left);
            }
            from = strikes.size() == 1 ? null : mark;
        }
        light.paint();
    }

    /** One great line that jumps, its twigs, and what runs over the ground. */
    private void bolt(LightBrush light, Vector3f star, Vector3f foot, float radius, float time, float flash, int which) {
        if (flash <= 0) {
            return;
        }
        int shape = Bolts.shape(seed + 7 * which, time);
        Vector3f[] line = Bolts.line(star, foot, 0.07f, shape);
        Bolts.draw(light, line, WIDE * (0.7f + 0.3f * radius), LightningTint.GOLD, LightningTint.WHITE, flash);
        RandomSource random = RandomSource.create(shape);
        for (int i = 0; i < TWIGS; i++) {
            Vector3f root = line[4 + random.nextInt(line.length - 6)];
            Bolts.draw(light, Bolts.line(root, Bolts.any(random).mul(2.2f, 1.2f, 2.2f).add(root).sub(0, 1.8f, 0), 0.14f, shape + 1 + i), 0.4f * WIDE, LightningTint.GOLD, LightningTint.WHITE, 0.8f * flash);
        }
        for (int i = 0; i < SPARKS; i++) {
            float angle = Mth.TWO_PI * (i + random.nextFloat()) / SPARKS;
            Vector3f to = new Vector3f(foot).add(radius * Mth.cos(angle), 0.1f + 0.5f * random.nextFloat(), radius * Mth.sin(angle));
            Bolts.draw(light, Bolts.line(new Vector3f(foot).add(0, 0.1f, 0), to, 0.14f, shape + 10 + i), 0.35f * WIDE, LightningTint.GOLD, LightningTint.WHITE, flash);
        }
        light.facing(LightBrush.Light.STAR, new Vector3f(foot).add(0, 0.6f, 0), radius * (0.7f + 0.5f * flash), which, LightningTint.PALE, flash, seed);
    }

    @Override
    public float shake(float partialTick) {
        float most = 0;
        for (ThunderPayload.Strike strike : strikes) {
            float since = age + partialTick - strike.after();
            most = since < 0 ? most : Math.max(most, SHAKE * strike.radius() * (1 - since / 7));
        }
        return most;
    }

    @Override
    public Vec3 center() {
        return strikes.getFirst().at();
    }

    @Override
    public double reach() {
        return 64;
    }
}
