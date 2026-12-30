package net.ctd.ctdmod.season.beast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.ctd.ctdmod.season.beast.BlackTortoise.Act;
import net.ctd.ctdmod.season.beast.BlackTortoise.Coil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The arts of the Black Tortoise. After it strikes the ground it lies there: one can climb on its back, and fight its serpent until
 * it shakes them off.
 */
public final class TortoiseFight extends BeastFight {
    private static final List<Step> ARTS = List.of(Step.SWEEP, Step.TIDE, Step.STOMP);
    private static final int REACH = 32;

    private final BlackTortoise tortoise;
    private final Set<LivingEntity> met = new HashSet<>();
    /** Arts since it last lay down. */
    private int others;
    /** For how long someone has been on its back, and until its serpent bites again. */
    private int ridden;
    private int snaps = TortoiseSettings.SNAPS_EVERY;
    private int busy;
    private float angle;
    private float side;
    private int lasts;
    private int waves;

    TortoiseFight(BlackTortoise tortoise) {
        super(tortoise, BossEvent.BossBarColor.BLUE);
        this.tortoise = tortoise;
    }

    /** It lies down at least once in three arts. */
    @Override
    protected List<Step> arts() {
        return others >= 2 ? List.of(Step.STOMP) : ARTS;
    }

    private boolean isFurious() {
        return share() < TortoiseSettings.FURIOUS;
    }

    @Override
    protected int wanders() {
        return isFurious() ? BeastSettings.WANDERS / 2 : BeastSettings.WANDERS;
    }

    @Override
    public void begin(Step next, LivingEntity enemy) {
        super.begin(next, enemy);
        met.clear();
        tortoise.act(Act.NONE);
        tortoise.lie(next == Step.STUNNED);
        others = next == Step.STOMP ? 0 : next == Step.SWEEP || next == Step.TIDE ? others + 1 : others;
    }

    // BETWEEN ITS ARTS

    /** What it looks at: not at who is on its back. */
    private Vec3 front(LivingEntity enemy) {
        return tortoise.carries(enemy) ? tortoise.head().add(Vec3.directionFromRotation(0, tortoise.getYRot()).scale(20)) : enemy.getEyePosition();
    }

    private void stays(LivingEntity enemy) {
        tortoise.glide(tortoise.head(), 0.1, front(enemy));
    }

    @Override
    protected boolean wander(LivingEntity enemy) {
        double far = Math.hypot(enemy.getX() - tortoise.getX(), enemy.getZ() - tortoise.getZ());
        if (tortoise.carries(enemy)) {
            tortoise.circle(tortoise.head().subtract(tortoise.getViewVector(1).multiply(8, 0, 8)), 12, 0.4);
        } else if (far > 13) {
            tortoise.steer(enemy.getEyePosition(), 0.6, 3);
        } else {
            stays(enemy);
        }
        return age > wanders() && (far < BeastSettings.CLOSES_IN || age > BeastSettings.ALONE);
    }

    @Override
    protected boolean rest(LivingEntity enemy) {
        stays(enemy);
        return age > rests() / 2;
    }

    @Override
    protected void tickAlways(@Nullable LivingEntity enemy) {
        if (enemy == null) {
            tortoise.act(Act.NONE);
            tortoise.lie(false);
            return;
        }
        List<LivingEntity> riders = riders();
        ridden = riders.isEmpty() ? Math.max(0, ridden - 2) : ridden + 1;
        if (busy > 0) {
            busy--;
        } else if (step() != Step.SWEEP) {
            tortoise.coil(Coil.WATCHES);
            tortoise.gaze((riders.isEmpty() ? enemy : riders.getFirst()).getEyePosition());
        }
        snaps -= riders.isEmpty() || step() == Step.SHAKE ? 0 : isFurious() ? 2 : 1;
        if (snaps <= 0) {
            snaps = TortoiseSettings.SNAPS_EVERY;
            snap(riders.get(random.nextInt(riders.size())));
        }
        if (ridden > TortoiseSettings.BEARS && (step() == Step.WANDER || step() == Step.REST)) {
            ridden = 0;
            begin(Step.SHAKE, enemy);
        }
    }

    private List<LivingEntity> riders() {
        return bodies(tortoise.getBoundingBox().inflate(4, 6, 4)).stream().filter(tortoise::carries).toList();
    }

    @Override
    protected boolean art(Step step, LivingEntity enemy) {
        return switch (step) {
            case STOMP -> stomp(enemy);
            case SWEEP -> sweep(enemy);
            case TIDE -> tide(enemy);
            case SHAKE -> shake(enemy);
            default -> age > TortoiseSettings.LIES;
        };
    }

    private Vec3 foot() {
        return tortoise.position();
    }

    private static double far(LivingEntity body, Vec3 middle) {
        return Math.hypot(body.getX() - middle.x, body.getZ() - middle.z);
    }

    private static void pushed(LivingEntity body, Vec3 middle, double much, double up) {
        Vec3 way = body.position().subtract(middle).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
        body.push(way.x * much, up, way.z * much);
        body.hurtMarked = true;
    }

    /** Those around it who are no higher than this over the ground under them. */
    private List<LivingEntity> around(Vec3 middle, double high) {
        return bodies(new AABB(middle, middle).inflate(REACH, 6, REACH)).stream().filter(body -> !tortoise.carries(body) && body.getY() - footing(body.position()).y < high).toList();
    }

    // IT STRIKES THE GROUND

    /** Ice comes out in three rings, from it outwards: who waits near the second goes to the first once it is over. */
    private boolean stomp(LivingEntity enemy) {
        if (age == 0) {
            tortoise.act(Act.REARS);
            tortoise.roar(true);
            Vec3 middle = foot();
            int rings = TortoiseSettings.RINGS.length - 1;
            tortoise.show(BeastArtPayload.Art.STOMP, middle, middle.add(1, 0, 0), TortoiseSettings.STOMP_WARNS, rings * TortoiseSettings.RINGS_EVERY + 30);
            tortoise.playSound(tortoise.cry(), 5, 0.6f);
            for (int i = 0; i < rings; i++) {
                float from = TortoiseSettings.RINGS[i];
                float to = TortoiseSettings.RINGS[i + 1];
                after(TortoiseSettings.STOMP_WARNS + i * TortoiseSettings.RINGS_EVERY, () -> {
                    for (LivingEntity body : around(middle, 2)) {
                        if (far(body, middle) >= from && far(body, middle) < to && strike(body, TortoiseSettings.STOMP_DAMAGE)) {
                            pushed(body, middle, from == 0 ? 1.5 : 0.3, 0.6);
                        }
                    }
                });
            }
        }
        tortoise.glide(tortoise.head(), 0.1, front(enemy));
        if (age == TortoiseSettings.STOMP_WARNS - 5) {                                      // it takes it so long to fall
            tortoise.act(Act.NONE);
            tortoise.roar(false);
            tortoise.lie(true);
        }
        if (age > TortoiseSettings.STOMP_WARNS + 2 * TortoiseSettings.RINGS_EVERY) {
            begin(Step.STUNNED, enemy);
        }
        return false;
    }

    // ITS SERPENT

    /** A breath of frost that sweeps the ground, from one side to the other. */
    private boolean sweep(LivingEntity enemy) {
        if (aim == null) {
            lasts = TortoiseSettings.SWEEP_LASTS * (isFurious() ? 2 : 1);
            aim = foot();
            angle = (float) Math.atan2(enemy.getZ() - aim.z, enemy.getX() - aim.x);
            side = random.nextBoolean() ? 1 : -1;
            beyond = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            // the height of the second place says on which side it begins
            tortoise.show(BeastArtPayload.Art.SWEEP, aim, aim.add(beyond.x, side, beyond.z), TortoiseSettings.SWEEP_WARNS, lasts);
            tortoise.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 2, 0.8f);
            busy = TortoiseSettings.SWEEP_WARNS + lasts;
        }
        stays(enemy);
        int since = age - TortoiseSettings.SWEEP_WARNS;
        float now = angle + swept(Math.max(0, since), side);
        tortoise.coil(since < 0 ? Coil.RISES : Coil.BREATHES);
        tortoise.gaze(aim.add(Math.cos(now) * 15, 0, Math.sin(now) * 15));
        if (since == TortoiseSettings.SWEEP_LASTS) {
            met.clear();
        }
        if (since > 0) {
            float before = angle + swept(since - 1, side);
            for (LivingEntity body : around(aim, TortoiseSettings.SWEEP_HIGH)) {
                double far = far(body, aim);
                double at = Math.atan2(body.getZ() - aim.z, body.getX() - aim.x);
                double wide = (TortoiseSettings.SWEEP_WIDTH + body.getBbWidth() / 2) / Math.max(1, far);
                double off = turn(at - now);
                double offBefore = turn(at - before);
                boolean isMet = far < TortoiseSettings.SWEEP_REACH && (Math.abs(off) < wide || Math.abs(off) < 1 && off * offBefore < 0);
                if (isMet && met.add(body) && strike(body, TortoiseSettings.SWEEP_DAMAGE)) {
                    chill(body);
                }
            }
        }
        return since >= lasts;
    }

    /** Where its breath is, from who it is meant for; it comes back when it lasts longer. */
    public static float swept(float since, float side) {
        float part = since / TortoiseSettings.SWEEP_LASTS;
        return side * TortoiseSettings.SWEEP_ANGLE * (part <= 1 ? 2 * part - 1 : 3 - 2 * part);
    }

    private static double turn(double angle) {
        return Mth.wrapDegrees(angle * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    private static void chill(LivingEntity body) {
        body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TortoiseSettings.CHILLS, 1, false, false, true));
        body.setTicksFrozen(Math.max(body.getTicksFrozen(), body.getTicksRequiredToFreeze()));
    }

    /** It strikes who is on the shell, where they stand now. */
    private void snap(LivingEntity rider) {
        Vec3 at = rider.position();
        busy = TortoiseSettings.SNAP_WARNS + TortoiseSettings.SNAP_LASTS;
        tortoise.coil(Coil.RISES);
        tortoise.gaze(at);
        tortoise.show(BeastArtPayload.Art.SNAP, at, at, TortoiseSettings.SNAP_WARNS, TortoiseSettings.SNAP_LASTS);
        after(TortoiseSettings.SNAP_WARNS - 4, () -> tortoise.coil(Coil.BITES));
        after(TortoiseSettings.SNAP_WARNS, () -> {
            for (LivingEntity body : bodies(new AABB(at, at).inflate(TortoiseSettings.SNAP_RADIUS, 2, TortoiseSettings.SNAP_RADIUS))) {
                if (far(body, at) < TortoiseSettings.SNAP_RADIUS && strike(body, TortoiseSettings.SNAP_DAMAGE)) {
                    chill(body);
                }
            }
        });
    }

    // ITS TIDE

    /** A wave all around, with two ways through it. */
    private boolean tide(LivingEntity enemy) {
        if (age == 0) {
            waves = isFurious() ? 2 : 1;
            tortoise.act(Act.ROARS);
            Vec3 middle = foot();
            float way = (float) Math.atan2(enemy.getZ() - middle.z, enemy.getX() - middle.x) + (random.nextBoolean() ? 1 : -1) * Mth.lerp(random.nextFloat(), 0.45f, 0.95f);
            lasts = TortoiseSettings.TIDE_LASTS + (waves - 1) * TortoiseSettings.TIDE_AGAIN;
            tortoise.show(BeastArtPayload.Art.TIDE, middle, middle.add(Math.cos(way), 0, Math.sin(way)), TortoiseSettings.TIDE_WARNS, lasts);
            tortoise.playSound(tortoise.cry(), 5, 0.9f);
            for (int i = 0; i < waves; i++) {
                wave(middle, way + i * TortoiseSettings.TIDE_TURNS, TortoiseSettings.TIDE_WARNS + i * TortoiseSettings.TIDE_AGAIN);
            }
        }
        tortoise.roar(age > 12);
        stays(enemy);
        return age > TortoiseSettings.TIDE_WARNS + (waves - 1) * TortoiseSettings.TIDE_AGAIN + TortoiseSettings.TIDE_LASTS / 2;
    }

    private void wave(Vec3 middle, float way, int when) {
        Set<LivingEntity> wet = new HashSet<>();
        for (int t = 1; t <= TortoiseSettings.TIDE_LASTS; t++) {
            float radius = TortoiseSettings.TIDE_FROM + t * TortoiseSettings.TIDE_SPEED;
            after(when + t, () -> {
                for (LivingEntity body : around(middle, TortoiseSettings.TIDE_HIGH)) {
                    double at = Math.atan2(body.getZ() - middle.z, body.getX() - middle.x);
                    boolean isInWay = Math.abs(turn(at - way)) < TortoiseSettings.TIDE_GAP || Math.abs(turn(at - way - Math.PI)) < TortoiseSettings.TIDE_GAP;
                    if (!isInWay && Math.abs(far(body, middle) - radius) < TortoiseSettings.TIDE_WIDTH && wet.add(body) && strike(body, TortoiseSettings.TIDE_DAMAGE)) {
                        pushed(body, middle, 1.4, 0.5);
                    }
                }
            });
        }
    }

    // IT SHAKES THEM OFF

    private boolean shake(LivingEntity enemy) {
        if (age == 0) {
            tortoise.act(Act.SHAKES);
            Vec3 middle = tortoise.position();
            tortoise.show(BeastArtPayload.Art.SHAKE, middle, middle, TortoiseSettings.SHAKE_WARNS, 12);
            tortoise.playSound(SoundEvents.RAVAGER_STUNNED, 4, 0.5f);
        }
        if (age == TortoiseSettings.SHAKE_WARNS) {
            tortoise.playSound(tortoise.cry(), 5, 1);
            for (LivingEntity rider : riders()) {
                strike(rider, TortoiseSettings.SHAKE_DAMAGE);
                pushed(rider, tortoise.position(), 1.7, 0.7);
            }
        }
        return age > TortoiseSettings.SHAKE_WARNS + 12;
    }

    @Override
    protected void end() {
        super.end();
        tortoise.lie(false);
        tortoise.act(Act.NONE);
        tortoise.coil(Coil.WATCHES);
    }
}
