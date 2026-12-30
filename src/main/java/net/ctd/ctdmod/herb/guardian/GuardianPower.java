package net.ctd.ctdmod.herb.guardian;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.insect.Venom;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The great blow of a guardian. It gathers its strength first, and where the blow will fall is shown on the ground: one who
 * moves in time is not touched.
 */
public final class GuardianPower extends Goal {
    private final HerbGuardian guardian;
    /** Ticks since it began. */
    private int age = -1;
    private long readyAt;
    private Vec3 foot = Vec3.ZERO;
    private Vec3 aim = Vec3.ZERO;
    /** Where the lightning will fall, bolt after bolt. */
    private final Vec3[] marks = new Vec3[GuardianSettings.BOLTS];
    /** Who has been hit, and when. */
    private final Map<LivingEntity, Integer> touched = new HashMap<>();

    GuardianPower(HerbGuardian guardian) {
        this.guardian = guardian;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        wait(GuardianSettings.POWER_FIRST);
    }

    private void wait(int ticks) {
        readyAt = guardian.level().getGameTime() + ticks;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = guardian.getTarget();
        if (target == null || !target.isAlive() || guardian.level().getGameTime() < readyAt || !guardian.onGround()) {
            return false;
        }
        return guardian.distanceTo(target) <= guardian.kind().farthest() && guardian.hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        return age >= 0 && age < GuardianSettings.GATHERS + guardian.kind().lasts();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        begin(guardian.getTarget());
    }

    /** Gathers its strength against this enemy. */
    public void begin(LivingEntity enemy) {
        age = 0;
        touched.clear();
        guardian.getNavigation().stop();
        foot = guardian.position();
        aim = enemy.position();
        guardian.playSound(guardian.getAmbientSound(), 2, 0.6f);
        if (guardian.kind() != GuardianKind.THUNDER_QILIN) {
            show(aim, GuardianSettings.GATHERS);
        }
    }

    private void show(Vec3 where, int before) {
        PacketDistributor.sendToPlayersTrackingEntity(guardian, new GuardianPowerPayload(guardian.getId(), guardian.kind(), foot, where, before));
    }

    @Override
    public void stop() {
        age = -1;
        wait(GuardianSettings.POWER_EVERY + guardian.getRandom().nextInt(GuardianSettings.POWER_EVERY / 2));
    }

    @Override
    public void tick() {
        guardian.getLookControl().setLookAt(aim.x, aim.y + 1, aim.z);
        if (age < GuardianSettings.GATHERS) {
            guardian.setYRot((float) Math.toDegrees(Math.atan2(foot.x - aim.x, aim.z - foot.z)));
            guardian.yBodyRot = guardian.getYRot();
        }
        int since = age - GuardianSettings.GATHERS;
        switch (guardian.kind()) {
            case WHITE_TIGER -> leap(since);
            case JADE_SERPENT -> breathe(since);
            case FROST_WOLF -> howl(since);
            case THUNDER_QILIN -> judge();
            case EMBER_LION -> roar(since);
        }
        age++;
    }

    // THE FIVE BLOWS

    /** High in the air, and down on the enemy: the ground breaks. */
    private void leap(int since) {
        int flight = GuardianSettings.LEAP_TICKS;
        if (since < 0 || since > flight) {
            return;
        }
        float part = (float) since / flight;
        Vec3 to = foot.lerp(aim, part).add(0, GuardianSettings.LEAP_HEIGHT * 4 * part * (1 - part), 0);
        guardian.setDeltaMovement(Vec3.ZERO);
        guardian.move(MoverType.SELF, to.subtract(guardian.position()));
        guardian.resetFallDistance();
        if (since == flight && guardian.position().closerThan(aim, GuardianSettings.LEAP_RADIUS)) {
            for (LivingEntity victim : around(aim, GuardianSettings.LEAP_RADIUS)) {
                if (flat(victim.position(), aim) <= GuardianSettings.LEAP_RADIUS && Math.abs(victim.getY() - aim.y) < 2 && strike(victim, 1.5f)) {
                    victim.push(0, 0.55, 0);
                    victim.hurtMarked = true;
                }
            }
        }
    }

    /** A cloud of venom out of its jaws. */
    private void breathe(int since) {
        if (since < 0) {
            return;
        }
        double reach = GuardianSettings.BREATH_REACH * Math.min(1, (since + 1) / 8.0);
        Vec3 ahead = towards();
        for (LivingEntity victim : around(foot, reach + 1)) {
            Vec3 way = victim.position().subtract(foot).multiply(1, 0, 1);
            if (way.length() <= reach && way.normalize().dot(ahead) >= GuardianSettings.BREATH_NARROW && Math.abs(victim.getY() - foot.y) < 3
                    && guardian.hasLineOfSight(victim) && strike(victim, 0.5f)) {
                new Venom(InsectKind.BLACK_SCORPION, guardian.stage()).strike(victim, guardian);
            }
        }
    }

    /** A wave of frost that runs over the ground. */
    private void howl(int since) {
        if (since < 0) {
            return;
        }
        double wave = GuardianSettings.HOWL_REACH * (since + 1.0) / guardian.kind().lasts();
        for (LivingEntity victim : around(foot, wave + 1)) {
            double far = flat(victim.position(), foot);
            double above = victim.getY() - foot.y;
            if (far <= wave && far > wave - 1.6 && above > -2 && above < GuardianSettings.HOWL_HEIGHT && strike(victim, 1)) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GuardianSettings.COLD_TICKS, 2), guardian);
                if (victim.canFreeze()) {
                    victim.setTicksFrozen(victim.getTicksFrozen() + 2 * GuardianSettings.COLD_TICKS);
                }
            }
        }
    }

    /** Bolt after bolt out of the sky, each where the enemy stood a moment before. */
    private void judge() {
        int step = GuardianSettings.BOLT_EVERY;
        for (int i = 0; i < marks.length; i++) {
            if (age == i * step) {
                LivingEntity target = guardian.getTarget();
                marks[i] = target == null ? aim : target.position();
                show(marks[i], GuardianSettings.GATHERS);
            } else if (age == i * step + GuardianSettings.GATHERS) {
                touched.clear();
                for (LivingEntity victim : around(marks[i], GuardianSettings.BOLT_RADIUS)) {
                    if (flat(victim.position(), marks[i]) <= GuardianSettings.BOLT_RADIUS && Math.abs(victim.getY() - marks[i].y) < 4 && strike(victim, 1)) {
                        Stuns.stun(victim, GuardianSettings.STUN_TICKS);
                    }
                }
            }
        }
    }

    /** Three furrows of fire that open before it. */
    private void roar(int since) {
        if (since < 0) {
            return;
        }
        double front = GuardianSettings.ROAR_REACH * (since + 1.0) / guardian.kind().lasts();
        Vec3 ahead = towards();
        for (LivingEntity victim : around(foot, front + 1)) {
            Vec3 way = victim.position().subtract(foot).multiply(1, 0, 1);
            for (int i = -1; i <= 1; i++) {
                Vec3 furrow = ahead.yRot(i * GuardianSettings.ROAR_SPREAD);
                double along = way.dot(furrow);
                if (along >= 0 && along <= front && way.subtract(furrow.scale(along)).length() <= GuardianSettings.ROAR_WIDTH
                        && Math.abs(victim.getY() - foot.y) < 2 && strike(victim, 1.2f)) {
                    victim.igniteForSeconds(GuardianSettings.FIRE_SECONDS + 2);
                }
            }
        }
    }

    // WHOM IT HITS

    private Vec3 towards() {
        Vec3 way = aim.subtract(foot).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, guardian.getYRot()) : way.normalize();
    }

    private static double flat(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    /** Its enemies there; not the beasts that have nothing to do with it. */
    private Iterable<LivingEntity> around(Vec3 where, double radius) {
        return guardian.level().getEntitiesOfClass(LivingEntity.class, new AABB(where, where).inflate(radius, 4, radius),
                near -> near != guardian && near.isAlive() && (near instanceof Player || near == guardian.getTarget() || near instanceof Mob mob && mob.getTarget() == guardian));
    }

    /** Hurts one it has not touched for half a second. */
    private boolean strike(LivingEntity victim, float strength) {
        Integer last = touched.get(victim);
        if (last != null && (guardian.kind() != GuardianKind.JADE_SERPENT || age - last < 10)) {
            return false;
        }
        touched.put(victim, age);
        return victim.hurt(guardian.damageSources().mobAttack(guardian), (float) guardian.getAttributeValue(Attributes.ATTACK_DAMAGE) * strength);
    }
}
