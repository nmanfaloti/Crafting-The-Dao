package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The arts of the Vermilion Bird. At the end of its strength it falls as an egg of embers: who breaks it in time wins, or else it is
 * born again, with less strength each time.
 */
public final class BirdFight extends BeastFight {
    private static final List<Step> ARTS = List.of(Step.DIVE, Step.FEATHERS, Step.WAVES);
    private static final int BURNS_EVERY = 10;

    /** Ground that burns, between two places. */
    private record Trail(Vec3 from, Vec3 to, long until) {
    }

    private final VermilionBird bird;
    private final List<Trail> trails = new ArrayList<>();
    private int reborn;
    private boolean landed;

    BirdFight(VermilionBird bird) {
        super(bird, BossEvent.BossBarColor.RED);
        this.bird = bird;
    }

    /** How many times it was born again. */
    public int reborn() {
        return reborn;
    }

    @Override
    protected List<Step> arts() {
        return ARTS;
    }

    @Override
    protected int wanders() {
        return reborn > 0 ? BeastSettings.WANDERS * 3 / 5 : BeastSettings.WANDERS;
    }

    @Override
    protected float progress() {
        return bird.isEgg() ? share() / BirdSettings.EGG_HEALTH : share();
    }

    @Override
    protected boolean strike(LivingEntity body, float damage) {
        boolean hurt = super.strike(body, damage);
        if (hurt) {
            body.igniteForSeconds(BirdSettings.BURNS);
        }
        return hurt;
    }

    @Override
    protected void tickAlways(LivingEntity enemy) {
        trails.removeIf(trail -> trail.until < time);
        if (time % BURNS_EVERY == 0) {
            for (Trail trail : trails) {
                bodies(new AABB(trail.from, trail.to).inflate(BirdSettings.TRAIL_WIDTH, 1, BirdSettings.TRAIL_WIDTH)).stream()
                        .filter(body -> aside(body.position(), trail) < BirdSettings.TRAIL_WIDTH).forEach(body -> strike(body, BirdSettings.TRAIL_DAMAGE));
            }
        }
        if (enemy == null && bird.isEgg()) {
            hatch();
        }
    }

    private static double aside(Vec3 at, Trail trail) {
        Vec3 way = trail.to.subtract(trail.from).multiply(1, 0, 1);
        Vec3 off = at.subtract(trail.from).multiply(1, 0, 1);
        double part = Mth.clamp(off.dot(way) / Math.max(0.01, way.lengthSqr()), 0, 1);
        return off.distanceTo(way.scale(part));
    }

    @Override
    protected void dived(Vec3 from, Vec3 to) {
        Vec3 start = from.subtract(to.subtract(from).normalize().scale(6));
        trails.add(new Trail(start, to, time + BirdSettings.TRAIL_LASTS));
        bird.show(BeastArtPayload.Art.BURNING, start, to, 0, BirdSettings.TRAIL_LASTS);
    }

    @Override
    protected boolean art(Step step, LivingEntity enemy) {
        return switch (step) {
            case FEATHERS -> feathers(enemy);
            case WAVES -> waves(enemy);
            default -> egg();
        };
    }

    /** It rains feathers of fire from high above. */
    private boolean feathers(LivingEntity enemy) {
        bird.circle(over(enemy, 12), 11, 0.45);
        int waves = BirdSettings.FEATHERS_WAVES + reborn;
        if (age % BirdSettings.FEATHERS_EVERY == 0 && age / BirdSettings.FEATHERS_EVERY < waves) {
            for (ServerPlayer player : enemies()) {
                feather(footing(player.position()));
                for (int i = 0; i < BirdSettings.FEATHERS_AROUND; i++) {
                    float angle = random.nextFloat() * Mth.TWO_PI;
                    double far = 3.5 + random.nextDouble() * 5;
                    feather(footing(player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
                }
            }
            bird.playSound(SoundEvents.PHANTOM_FLAP, 4, 0.5f);
        }
        return age > waves * BirdSettings.FEATHERS_EVERY + BirdSettings.FEATHERS_WARN;
    }

    private void feather(Vec3 at) {
        bird.show(BeastArtPayload.Art.FEATHER, at, at, BirdSettings.FEATHERS_WARN, 24);
        after(BirdSettings.FEATHERS_WARN, () -> blast(at, BirdSettings.FEATHER_RADIUS, 2.5, BirdSettings.FEATHER_DAMAGE));
    }

    private void blast(Vec3 at, double wide, double high, float damage) {
        for (LivingEntity body : bodies(new AABB(at, at).inflate(wide, high, wide))) {
            if (Math.hypot(body.getX() - at.x, body.getZ() - at.z) < wide + body.getBbWidth() / 2) {
                strike(body, damage);
            }
        }
    }

    /** It hovers in front of them, and beats its wings: each beat is a ring of fire to jump over. */
    private boolean waves(LivingEntity enemy) {
        boolean isSet = aim != null;
        if (!faces(enemy, BirdSettings.WAVES_FROM, 3.4)) {
            return false;
        }
        int rings = BirdSettings.WAVES + Math.min(reborn, 2);
        if (!isSet) {
            rings(new Vec3(beyond.x, bird.ground(beyond.x, beyond.z), beyond.z), BirdSettings.WAVES_WARN, rings);
            bird.playSound(bird.cry(), 4, 0.9f);
        }
        return age > BirdSettings.WAVES_WARN + BirdSettings.WAVES_EVERY * rings + 10;
    }

    private void rings(Vec3 from, int warns, int count) {
        int grows = Mth.ceil(BirdSettings.WAVE_REACH / BirdSettings.WAVE_SPEED);
        bird.show(BeastArtPayload.Art.WAVE, from, from, warns, BirdSettings.WAVES_EVERY * (count - 1) + grows);
        for (int i = 0; i < count; i++) {
            Set<LivingEntity> met = new HashSet<>();
            for (int t = 1; t <= grows; t++) {
                double far = t * BirdSettings.WAVE_SPEED;
                after(warns + i * BirdSettings.WAVES_EVERY + t, () -> ring(from, far, met));
            }
        }
    }

    private void ring(Vec3 from, double far, Set<LivingEntity> met) {
        for (LivingEntity body : bodies(new AABB(from, from).inflate(far + 1, 4, far + 1))) {
            double away = Math.hypot(body.getX() - from.x, body.getZ() - from.z);
            boolean isMet = away <= far && away > far - 2 * BirdSettings.WAVE_SPEED;
            if (isMet && body.getY() - footing(body.position()).y < BirdSettings.WAVE_HEIGHT && met.add(body) && strike(body, BirdSettings.WAVE_DAMAGE)) {
                Vec3 way = body.position().subtract(from).multiply(1, 0, 1).normalize();
                body.push(way.x * 0.5, 0.3, way.z * 0.5);
                body.hurtMarked = true;
            }
        }
    }

    // ITS EGG

    @Override
    protected boolean outlives() {
        if (bird.isEgg() || bird.getTarget() == null) {
            return false;
        }
        bird.egg(true);
        bird.setHealth(bird.getMaxHealth() * BirdSettings.EGG_HEALTH);
        bird.playSound(bird.cry(), 5, 0.6f);
        landed = false;
        begin(Step.EGG, bird.getTarget());
        return true;
    }

    private boolean egg() {
        bird.fall();
        if (!landed) {
            if (bird.getY() > bird.ground(bird.getX(), bird.getZ()) + 0.1 && age < 100) {
                return false;
            }
            landed = true;
            age = 0;
            bird.show(BeastArtPayload.Art.REBIRTH, bird.position(), bird.position(), BirdSettings.EGG_LASTS, 40);
        }
        if (age % BirdSettings.EGG_WAVES_EVERY == BirdSettings.EGG_WAVES_EVERY - 1 && age + BirdSettings.EGG_WAVES_EVERY < BirdSettings.EGG_LASTS) {
            rings(bird.position(), 12, 1);
        }
        if (age < BirdSettings.EGG_LASTS) {
            return false;
        }
        blast(bird.position(), BirdSettings.REBIRTH_RADIUS, 5, BirdSettings.REBIRTH_DAMAGE);
        hatch();
        bird.playSound(bird.cry(), 5, 0.8f);
        return true;
    }

    private void hatch() {
        bird.egg(false);
        bird.setHealth(bird.getMaxHealth() * BirdSettings.REBORN[Math.min(reborn, BirdSettings.REBORN.length - 1)]);
        reborn++;
    }

    @Override
    protected void end() {
        super.end();
        bird.egg(false);
        trails.clear();
    }
}
