package net.ctd.ctdmod.season.beast;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How a divine beast fights: it turns around who it fights, plays one of its arts, then rests low, its head within reach. On the
 * server only.
 */
public abstract class BeastFight {
    /** One thing it does; REST is after each of the others. */
    public enum Step {
        WANDER, DIVE, ROOTS, BREATH, FEATHERS, WAVES, EGG, POUNCE, CLAWS, BLADES, STOMP, SWEEP, TIDE, SHAKE, STUNNED, REST
    }

    /** What will happen in a moment. */
    private record Later(long when, Runnable what) {
    }

    protected final RandomSource random;
    private final DivineBeast beast;
    private final ServerBossEvent bar;
    private final Queue<Later> later = new PriorityQueue<>(Comparator.comparingLong(Later::when));
    private final Set<LivingEntity> struck = new HashSet<>();
    private Step step = Step.WANDER;
    private Step last = Step.REST;
    /** Ticks since the step began, and since the fight did. */
    protected int age;
    protected long time;
    private int alone;
    private int crowd = 1;
    /** Where the art goes; those on the ground are at the feet of who it is meant for. */
    protected Vec3 aim = Vec3.ZERO;
    protected Vec3 beyond = Vec3.ZERO;
    private boolean passed;

    protected BeastFight(DivineBeast beast, BossEvent.BossBarColor color) {
        this.beast = beast;
        random = beast.getRandom();
        bar = new ServerBossEvent(beast.getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
    }

    protected abstract List<Step> arts();

    /** Plays one of its own arts for a tick. @return true once it is over */
    protected abstract boolean art(Step step, LivingEntity enemy);

    protected void tickAlways(@Nullable LivingEntity enemy) {
    }

    /** At the end of its strength: whether it has something left, and does it. */
    protected boolean outlives() {
        return false;
    }

    protected int wanders() {
        return BeastSettings.WANDERS;
    }

    protected int rests() {
        return BeastSettings.RESTS;
    }

    protected float progress() {
        return share();
    }

    public final Step step() {
        return step;
    }

    protected final ServerLevel level() {
        return (ServerLevel) beast.level();
    }

    protected final float share() {
        return beast.getHealth() / beast.getMaxHealth();
    }

    protected final void after(int ticks, Runnable what) {
        later.add(new Later(time + ticks, what));
    }

    /** @return false once nobody has been there for a while */
    public final boolean tick() {
        if (time++ % 10 == 0) {
            look();
        }
        bar.setProgress(Mth.clamp(progress(), 0, 1));
        while (!later.isEmpty() && later.peek().when <= time) {
            later.remove().what.run();
        }
        LivingEntity enemy = beast.getTarget();
        tickAlways(enemy);
        if (enemy == null) {
            beast.roar(false);
            beast.circle(beast.head().subtract(beast.getViewVector(1).multiply(8, 0, 8)), 12, 0.4);
            step = Step.WANDER;
            age = 0;
            return ++alone < BeastSettings.ALONE;
        }
        alone = 0;
        boolean isOver = switch (step) {
            case WANDER -> wander(enemy);
            case DIVE -> dive(enemy);
            case REST -> rest(enemy);
            default -> art(step, enemy);
        };
        age++;
        if (isOver) {
            begin(step == Step.WANDER ? next() : step == Step.REST || step == Step.EGG || step == Step.STUNNED ? Step.WANDER : Step.REST, enemy);
        }
        return true;
    }

    /** Who is there, and whom it fights. */
    private void look() {
        List<ServerPlayer> around = level().getPlayers(player -> !player.isSpectator() && player.isAlive() && player.distanceTo(beast) < BeastSettings.ARENA);
        List.copyOf(bar.getPlayers()).stream().filter(player -> !around.contains(player)).forEach(bar::removePlayer);
        around.stream().filter(player -> player.connection != null).forEach(bar::addPlayer);
        List<ServerPlayer> enemies = around.stream().filter(player -> !player.isCreative()).toList();
        if (enemies.size() > crowd) {                                        // it grows with them, and keeps its wounds
            float share = share();
            crowd = enemies.size();
            beast.getAttribute(Attributes.MAX_HEALTH).setBaseValue(BeastSettings.HEALTH * (1 + BeastSettings.EACH_PLAYER_MORE * (crowd - 1)));
            beast.setHealth(share * beast.getMaxHealth());
        }
        if (!(beast.getTarget() instanceof ServerPlayer now) || !enemies.contains(now) || random.nextInt(12) == 0) {
            beast.setTarget(enemies.isEmpty() ? null : enemies.get(random.nextInt(enemies.size())));
        }
    }

    private Step next() {
        List<Step> others = arts().stream().filter(art -> art != last).toList();
        last = others.get(random.nextInt(others.size()));
        return last;
    }

    /** Starts something at once. */
    public void begin(Step next, LivingEntity enemy) {
        step = next;
        age = 0;
        passed = false;
        aim = null;
        struck.clear();
        beast.roar(false);
        if (next == Step.DIVE) {
            Vec3 across = enemy.position().subtract(beast.position()).multiply(1, 0, 1);
            across = across.lengthSqr() < 1 ? beast.getViewVector(1).multiply(1, 0, 1) : across;
            aim = enemy.position();
            beyond = aim.add(across.normalize().scale(BeastSettings.DIVE_BEYOND));
            beast.show(BeastArtPayload.Art.DIVE, new Vec3(beast.getX(), aim.y, beast.getZ()), beyond, BeastSettings.DIVE_WARNS, 24);
            beast.playSound(beast.cry(), 4, 1.1f);
        }
    }

    /** Turns around them, a little above. */
    protected boolean wander(LivingEntity enemy) {
        beast.circle(over(enemy, 5), 13, 0.65);
        return age > wanders() && (beast.distanceTo(enemy) < BeastSettings.CLOSES_IN || age > BeastSettings.ALONE);
    }

    protected final Vec3 over(LivingEntity enemy, double high) {
        return new Vec3(enemy.getX(), Math.max(enemy.getY(), beast.ground(beast.getX(), beast.getZ())) + high, enemy.getZ());
    }

    private boolean dive(LivingEntity enemy) {
        if (age < BeastSettings.DIVE_WARNS) {
            beast.glide(beast.head().add(0, 0.2, 0), 0.1, aim.add(0, 1, 0));
            return false;
        }
        beast.roar(true);
        Vec3 way = beyond.subtract(aim).normalize();
        passed |= beast.head().subtract(aim).dot(way) > 0;
        beast.steer(passed ? beyond.add(way.scale(8)).add(0, 9, 0) : aim.add(0, 1.3, 0), BeastSettings.DIVE_SPEED, passed ? 6 : 14);
        for (LivingEntity body : bodies(new AABB(beast.head(), beast.head()).inflate(BeastSettings.DIVE_WIDTH))) {
            if (struck.add(body)) {
                strike(body, BeastSettings.DIVE_DAMAGE);
                body.push(way.x * 1.1, 0.55, way.z * 1.1);
                body.hurtMarked = true;
            }
        }
        boolean isOver = passed && beast.head().subtract(beyond).dot(way) > 0 || age > BeastSettings.DIVE_WARNS + 60;
        if (isOver) {
            dived(aim, beyond);
        }
        return isOver;
    }

    /** It has just swept from there to there. */
    protected void dived(Vec3 from, Vec3 to) {
    }

    /** It comes to face them from this far, and holds there. @return true once it is there; {@link #aim} is where they were */
    protected final boolean faces(LivingEntity enemy, double from, double high) {
        if (aim == null) {
            Vec3 aside = beast.head().subtract(enemy.position()).multiply(1, 0, 1).normalize().scale(from);
            Vec3 goal = over(enemy, high).add(aside);
            beast.glide(goal, 0.7, enemy.getEyePosition());
            if (beast.head().distanceTo(goal) > 2 && age < 60) {
                return false;
            }
            aim = enemy.position();
            beyond = beast.head();
            age = 0;
        }
        beast.glide(beyond, 0.2, aim);
        return true;
    }

    /** The ground under there; roots do not reach who flies high. */
    protected final Vec3 footing(Vec3 at) {
        double y = at.y;
        for (int down = 0; down < 6; down++) {
            BlockPos below = BlockPos.containing(at.x, y - 0.05, at.z);
            if (!level().getBlockState(below).getCollisionShape(level(), below).isEmpty()) {
                break;
            }
            y = Math.ceil(y) - 1;
        }
        return new Vec3(at.x, y, at.z);
    }

    /** Low and slow, close to them: the time to strike. */
    protected boolean rest(LivingEntity enemy) {
        Vec3 aside = beast.head().subtract(enemy.position()).multiply(1, 0, 1).normalize().scale(5);
        beast.glide(over(enemy, 2 + 0.2 * Math.sin(age * 0.15)).add(aside), age < 25 ? 0.8 : 0.12, enemy.getEyePosition());
        return age > rests() + 15;
    }

    protected final List<ServerPlayer> enemies() {
        return level().getPlayers(player -> !player.isSpectator() && player.isAlive() && player.distanceTo(beast) < BeastSettings.ARENA);
    }

    protected final List<LivingEntity> bodies(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box, body -> body != beast && !(body instanceof SpringBud) && body.isAlive()
                && !(body instanceof Player player && (player.isSpectator() || player.isCreative())));
    }

    protected boolean strike(LivingEntity body, float damage) {
        return body.hurt(beast.damageSources().mobAttack(beast), damage);
    }

    protected void end() {
        bar.removeAllPlayers();
        later.clear();
    }
}
