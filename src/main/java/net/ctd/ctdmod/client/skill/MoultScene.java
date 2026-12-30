package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.network.MoultPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillGesture;
import net.ctd.ctdmod.skill.effect.EmptySkin;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A cicada that leaves its skin: what it looked like stays, and a thin trail goes from there to where it is. */
public final class MoultScene implements WorldEffect {
    private static final int PALE = 0xF1EAD8;
    private static final int BENDS = 20;
    private static final float FADES = 9;
    /** How high the trail is, and how far aside it swings, in blocks. */
    private static final float HIGH = 0.7f;
    private static final float SWINGS = 0.18f;
    private static final int SPECKS = 40;

    private final Vec3 from;
    private final Vec3 to;
    private int age;

    private MoultScene(Vec3 from, Vec3 to) {
        this.from = from;
        this.to = to;
    }

    public static void show(MoultPayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(told.caster()) instanceof LivingEntity body)) {
            return;
        }
        if (body == minecraft.player) {
            MoultFilm.ends(!told.missed());
        }
        if (told.missed()) {
            falls(body);
            return;
        }
        // before they are turned to whoever struck
        LikenessKeeper.take(body, told.skin(), 1);
        if (body instanceof Player player) {
            SkillCaster.of(player).finish();
        }
        CombatAnimator.play(body, CombatCue.once(SkillGesture.STYLE, told.strikes() ? "cicada_moult_strike" : "cicada_moult_land"));
        WorldEffects.sound(told.from(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.2f, 1.6f);
        WorldEffects.sound(told.to(), SoundEvents.PHANTOM_FLAP, 0.5f, 1.8f);
        if (told.from().distanceToSqr(told.to()) > 0.25) {
            WorldEffects.add(new MoultScene(told.from(), told.to()));
        }
    }

    /** No blow came: the film was for nothing. */
    private static void falls(LivingEntity body) {
        CombatAnimator.play(body, CombatCue.once(SkillGesture.STYLE, "cicada_moult_miss"));
        WorldEffects.sound(body.position(), SoundEvents.SAND_FALL, 0.8f, 1.3f);
        RandomSource random = body.getRandom();
        boolean own = body == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        for (int i = 0; i < SPECKS && !own; i++) {
            float turn = random.nextFloat() * Mth.TWO_PI;
            body.level().addParticle(EmptySkin.DUST, body.getX() + 0.4 * Mth.cos(turn), body.getY(random.nextFloat()), body.getZ() + 0.4 * Mth.sin(turn), 0, 0, 0);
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
        Vector3f start = fx.local(from.add(0, HIGH, 0));
        Vector3f way = fx.local(to.add(0, HIGH, 0)).sub(start);
        Vector3f aside = new Vector3f(way).cross(0, 1, 0);
        if (aside.lengthSquared() < 1e-6f) {
            return;
        }
        aside.normalize();
        Vector3f[] line = new Vector3f[BENDS + 1];
        int[] thin = new int[BENDS + 1];
        int[] wide = new int[BENDS + 1];
        for (int i = 0; i <= BENDS; i++) {
            float along = (float) i / BENDS;
            line[i] = new Vector3f(start).fma(along, way).fma(SWINGS * Mth.sin(Mth.PI * along), aside).add(0, -0.12f * Mth.sin(Mth.PI * along), 0);
            // the far end is the last to go
            float left = Mth.clamp(1.4f * along + 0.6f - 2 * gone, 0, 1);
            thin[i] = Veil.paint(PALE, 0.9f * left);
            wide[i] = Veil.paint(PALE, 0.22f * left);
        }
        Veil veil = new Veil(fx.pose(), fx.buffers());
        veil.line(line, 0.045f, wide);
        veil.line(line, 0.012f, thin);
    }

    @Override
    public Vec3 center() {
        return from.lerp(to, 0.5);
    }

    @Override
    public double reach() {
        return 48;
    }
}
