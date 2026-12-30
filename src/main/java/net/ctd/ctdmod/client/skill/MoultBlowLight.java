package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.MoultBlowPayload;
import net.ctd.ctdmod.skill.effect.EmptySkin;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A palm on a back: two thin rings of the colour of the empty skin, and a few flakes of it. */
public final class MoultBlowLight implements WorldEffect {
    private static final int PALE = 0xF1EAD8;
    private static final float FADES = 7;
    private static final int KNOTS = 40;
    private static final int FLAKES = 14;
    /** How much before the body the rings are, in blocks: it does not hide them. */
    private static final double BEFORE = 0.12;

    private final Vec3 at;
    private final Vector3f aside;
    private final Vector3f up;
    private int age;

    private MoultBlowLight(Vec3 at, Vec3 way) {
        this.at = at;
        aside = way.toVector3f().cross(0, 1, 0).normalize();
        up = new Vector3f(aside).cross(way.toVector3f());
    }

    public static void show(MoultBlowPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || told.way().horizontalDistanceSqr() < 1e-4) {
            return;
        }
        Vec3 at = told.at().subtract(told.way().scale(BEFORE));
        WorldEffects.add(new MoultBlowLight(at, told.way()));
        WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8f, 1.3f);
        RandomSource random = minecraft.level.random;
        for (int i = 0; i < FLAKES; i++) {
            float turn = random.nextFloat() * Mth.TWO_PI;
            Vec3 there = at.add(-0.3 * told.way().z * Mth.cos(turn), 0.3 * Mth.sin(turn), 0.3 * told.way().x * Mth.cos(turn));
            minecraft.level.addParticle(EmptySkin.DUST, there.x, there.y, there.z, 0, 0, 0);
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= FADES;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float gone = Mth.clamp((age + partialTick) / FADES, 0, 1);
        Vector3f middle = fx.local(at);
        Veil veil = new Veil(fx.pose(), fx.buffers());
        ring(veil, middle, 0.10f + 0.16f * Mth.sqrt(gone), 0.013f, 1 - gone * gone);
        ring(veil, middle, 0.16f + 0.30f * Mth.sqrt(gone), 0.007f, 0.6f * (1 - gone));
    }

    private void ring(Veil veil, Vector3f middle, float radius, float half, float shown) {
        Vector3f[] line = new Vector3f[KNOTS + 1];
        int[] paints = new int[KNOTS + 1];
        for (int i = 0; i <= KNOTS; i++) {
            float angle = Mth.TWO_PI * i / KNOTS;
            line[i] = new Vector3f(middle).fma(radius * Mth.cos(angle), aside).fma(radius * Mth.sin(angle), up);
            paints[i] = Veil.paint(PALE, shown);
        }
        veil.line(line, half, paints);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 48;
    }
}
