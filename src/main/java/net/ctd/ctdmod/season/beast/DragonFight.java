package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How the Azure Dragon fights. After each art it rests low, its head within reach. Twice, it plants lotuses that give it its life
 * back until they are cut. On the server only.
 */
public final class DragonFight {
    /** One thing it does; REST is after each of the others. */
    public enum Step {
        WANDER, DIVE, ROOTS, BREATH, REST
    }

    /** Roots on their way. */
    private record Rising(long bursts, Vec3 at) {
    }

    private static final List<Step> ARTS = List.of(Step.DIVE, Step.ROOTS, Step.BREATH);

    private final AzureDragon dragon;
    private final RandomSource random;
    private final ServerBossEvent bar;
    private final List<Rising> rising = new ArrayList<>();
    private final List<SpringBud> buds = new ArrayList<>();
    private final Set<LivingEntity> struck = new HashSet<>();
    private Step step = Step.WANDER;
    private Step last = Step.REST;
    /** Ticks since the step began, and since the fight did. */
    private int age;
    private long time;
    private int alone;
    private int planted;
    private int crowd = 1;
    /** Where the art goes; those on the ground are at the feet of who it is meant for. */
    private Vec3 aim = Vec3.ZERO;
    private Vec3 beyond = Vec3.ZERO;
    private boolean passed;

    DragonFight(AzureDragon dragon) {
        this.dragon = dragon;
        random = dragon.getRandom();
        bar = new ServerBossEvent(dragon.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    }

    public Step step() {
        return step;
    }

    /** How many times it planted its lotuses. */
    public int planted() {
        return planted;
    }

    private ServerLevel level() {
        return (ServerLevel) dragon.level();
    }

    private float share() {
        return dragon.getHealth() / dragon.getMaxHealth();
    }

    /** @return false once nobody has been there for a while */
    public boolean tick() {
        if (time++ % 10 == 0) {
            look();
        }
        bar.setProgress(share());
        burst();
        heal();
        LivingEntity enemy = dragon.getTarget();
        if (enemy == null) {
            dragon.roar(false);
            dragon.circle(dragon.head().subtract(dragon.getViewVector(1).multiply(8, 0, 8)), 12, 0.4);
            step = Step.WANDER;
            age = 0;
            return ++alone < DragonSettings.ALONE;
        }
        alone = 0;
        if (planted < DragonSettings.LOTUSES_AT.length && share() <= DragonSettings.LOTUSES_AT[planted]) {
            planted++;
            plant(enemy);
            begin(Step.ROOTS, enemy);
        }
        boolean isOver = switch (step) {
            case WANDER -> wander(enemy);
            case DIVE -> dive(enemy);
            case ROOTS -> roots(enemy);
            case BREATH -> breath();
            case REST -> rest(enemy);
        };
        age++;
        if (isOver) {
            begin(step == Step.WANDER ? next() : step == Step.REST ? Step.WANDER : Step.REST, enemy);
        }
        return true;
    }

    /** Who is there, and whom it fights. */
    private void look() {
        List<ServerPlayer> around = level().getPlayers(player -> !player.isSpectator() && player.isAlive() && player.distanceTo(dragon) < DragonSettings.ARENA);
        List.copyOf(bar.getPlayers()).stream().filter(player -> !around.contains(player)).forEach(bar::removePlayer);
        around.stream().filter(player -> player.connection != null).forEach(bar::addPlayer);
        List<ServerPlayer> enemies = around.stream().filter(player -> !player.isCreative()).toList();
        if (enemies.size() > crowd) {                                        // it grows with them, and keeps its wounds
            float share = share();
            crowd = enemies.size();
            dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(DragonSettings.HEALTH * (1 + DragonSettings.EACH_PLAYER_MORE * (crowd - 1)));
            dragon.setHealth(share * dragon.getMaxHealth());
        }
        if (!(dragon.getTarget() instanceof ServerPlayer now) || !enemies.contains(now) || random.nextInt(12) == 0) {
            dragon.setTarget(enemies.isEmpty() ? null : enemies.get(random.nextInt(enemies.size())));
        }
    }

    private Step next() {
        List<Step> others = ARTS.stream().filter(art -> art != last).toList();
        last = others.get(random.nextInt(others.size()));
        return last;
    }

    /** Starts something at once. */
    public void begin(Step next, LivingEntity enemy) {
        step = next;
        age = 0;
        passed = false;
        struck.clear();
        dragon.roar(false);
        switch (next) {
            case DIVE -> {
                Vec3 across = enemy.position().subtract(dragon.position()).multiply(1, 0, 1);
                across = across.lengthSqr() < 1 ? dragon.getViewVector(1).multiply(1, 0, 1) : across;
                aim = enemy.position();
                beyond = aim.add(across.normalize().scale(DragonSettings.DIVE_BEYOND));
                Vec3 from = new Vec3(dragon.getX(), aim.y, dragon.getZ());
                dragon.show(DragonArtPayload.Art.DIVE, from, beyond, DragonSettings.DIVE_WARNS, 24);
                dragon.playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, 1.1f);
            }
            case BREATH -> aim = null;
            default -> {
            }
        }
    }

    /** Turns around them, a little above. */
    private boolean wander(LivingEntity enemy) {
        dragon.circle(over(enemy, 5), 13, 0.65);
        boolean isClose = dragon.distanceTo(enemy) < DragonSettings.CLOSES_IN;
        return age > DragonSettings.WANDERS * (planted > 0 ? 0.6 : 1) && (isClose || age > DragonSettings.ALONE);
    }

    private Vec3 over(LivingEntity enemy, double high) {
        return new Vec3(enemy.getX(), Math.max(enemy.getY(), dragon.ground(dragon.getX(), dragon.getZ())) + high, enemy.getZ());
    }

    private boolean dive(LivingEntity enemy) {
        if (age < DragonSettings.DIVE_WARNS) {
            dragon.glide(dragon.head().add(0, 0.2, 0), 0.1, aim.add(0, 1, 0));
            return false;
        }
        dragon.roar(true);
        Vec3 way = beyond.subtract(aim).normalize();
        passed |= dragon.head().subtract(aim).dot(way) > 0;
        dragon.steer(passed ? beyond.add(way.scale(8)).add(0, 9, 0) : aim.add(0, 1.3, 0), DragonSettings.DIVE_SPEED, passed ? 6 : 14);
        for (LivingEntity body : bodies(new AABB(dragon.head(), dragon.head()).inflate(DragonSettings.DIVE_WIDTH))) {
            if (struck.add(body)) {
                strike(body, DragonSettings.DIVE_DAMAGE);
                body.push(way.x * 1.1, 0.55, way.z * 1.1);
                body.hurtMarked = true;
            }
        }
        return passed && dragon.head().subtract(beyond).dot(way) > 0 || age > DragonSettings.DIVE_WARNS + 60;
    }

    private boolean roots(LivingEntity enemy) {
        dragon.circle(over(enemy, 11), 12, 0.45);
        int waves = DragonSettings.ROOTS_WAVES + (planted > 0 ? 2 : 0);
        if (age % DragonSettings.ROOTS_EVERY == 0 && age / DragonSettings.ROOTS_EVERY < waves) {
            for (ServerPlayer player : level().getPlayers(player -> !player.isSpectator() && player.isAlive() && player.distanceTo(dragon) < DragonSettings.ARENA)) {
                raise(footing(player.position()));
                for (int i = 0; i < 2 * planted; i++) {
                    float angle = random.nextFloat() * Mth.TWO_PI;
                    double far = 4 + random.nextDouble() * 5;
                    raise(footing(player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
                }
            }
            dragon.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 3, 0.6f);
        }
        return age > waves * DragonSettings.ROOTS_EVERY + DragonSettings.ROOTS_WARN;
    }

    /** The ground under there; roots do not reach who flies high. */
    private Vec3 footing(Vec3 at) {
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

    private void raise(Vec3 at) {
        rising.add(new Rising(time + DragonSettings.ROOTS_WARN, at));
        dragon.show(DragonArtPayload.Art.ROOTS, at, at, DragonSettings.ROOTS_WARN, 16);
    }

    private void burst() {
        rising.removeIf(roots -> {
            if (time < roots.bursts) {
                return false;
            }
            double wide = DragonSettings.ROOTS_RADIUS;
            for (LivingEntity body : bodies(new AABB(roots.at, roots.at).inflate(wide, DragonSettings.ROOTS_HEIGHT, wide))) {
                if (Math.hypot(body.getX() - roots.at.x, body.getZ() - roots.at.z) < wide + body.getBbWidth() / 2 && strike(body, DragonSettings.ROOTS_DAMAGE)) {
                    Stuns.stun(body, DragonSettings.ROOTS_STUN);
                }
            }
            return true;
        });
    }

    /** It comes to face them, then breathes where they were. */
    private boolean breath() {
        LivingEntity enemy = dragon.getTarget();
        if (aim == null) {
            Vec3 aside = dragon.head().subtract(enemy.position()).multiply(1, 0, 1).normalize().scale(DragonSettings.BREATH_FROM);
            Vec3 goal = over(enemy, 3).add(aside);
            dragon.glide(goal, 0.7, enemy.getEyePosition());
            if (dragon.head().distanceTo(goal) > 2 && age < 60) {
                return false;
            }
            aim = enemy.position();
            beyond = dragon.head();
            age = 0;
            dragon.show(DragonArtPayload.Art.BREATH, new Vec3(beyond.x, aim.y, beyond.z), aim, DragonSettings.BREATH_WARNS, DragonSettings.BREATH_LASTS);
            dragon.playSound(SoundEvents.ENDER_DRAGON_AMBIENT, 4, 1.2f);
        }
        dragon.glide(beyond, 0.2, aim);
        if (age < DragonSettings.BREATH_WARNS) {
            return false;
        }
        dragon.roar(true);
        int since = age - DragonSettings.BREATH_WARNS;
        Vec3 way = aim.subtract(beyond).multiply(1, 0, 1).normalize();
        for (LivingEntity body : bodies(new AABB(beyond, beyond).inflate(DragonSettings.BREATH_REACH))) {
            Vec3 to = body.position().subtract(beyond).multiply(1, 0, 1);
            double far = to.length();
            if (Math.abs(body.getY() - aim.y) < 5 && far < DragonSettings.BREATH_REACH && to.dot(way) > far * Math.cos(DragonSettings.BREATH_WIDE)) {
                body.push(way.x * 0.08, 0, way.z * 0.08);
                body.hurtMarked = true;
                if (since % DragonSettings.BREATH_EVERY == 0) {
                    strike(body, DragonSettings.BREATH_DAMAGE);
                }
            }
        }
        return since >= DragonSettings.BREATH_LASTS;
    }

    /** Low and slow, close to them: the time to strike. */
    private boolean rest(LivingEntity enemy) {
        Vec3 aside = dragon.head().subtract(enemy.position()).multiply(1, 0, 1).normalize().scale(5);
        dragon.glide(over(enemy, 2 + 0.2 * Math.sin(age * 0.15)).add(aside), age < 25 ? 0.8 : 0.12, enemy.getEyePosition());
        return age > DragonSettings.RESTS * (planted > 1 ? 0.75 : 1) + 15;
    }

    private void plant(LivingEntity enemy) {
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < DragonSettings.BUDS; i++) {
            float angle = turn + Mth.TWO_PI * i / DragonSettings.BUDS;
            SpringBud bud = CTDDivineBeasts.SPRING_BUD.get().create(level());
            Vec3 at = footing(enemy.position().add(Math.cos(angle) * DragonSettings.BUDS_AWAY, 2, Math.sin(angle) * DragonSettings.BUDS_AWAY));
            bud.moveTo(at.x, at.y, at.z, angle * Mth.RAD_TO_DEG, 0);
            bud.feed(dragon);
            level().addFreshEntity(bud);
            buds.add(bud);
        }
        dragon.playSound(SoundEvents.ENDER_DRAGON_GROWL, 5, 0.6f);
    }

    private void heal() {
        buds.removeIf(bud -> !bud.isAlive());
        if (time % 20 == 0 && !buds.isEmpty()) {
            dragon.heal(dragon.getMaxHealth() * DragonSettings.BUD_HEALS * buds.size());
        }
    }

    private List<LivingEntity> bodies(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box, body -> body != dragon && !(body instanceof SpringBud) && body.isAlive()
                && !(body instanceof Player player && (player.isSpectator() || player.isCreative())));
    }

    private boolean strike(LivingEntity body, float damage) {
        return body.hurt(dragon.damageSources().mobAttack(dragon), damage);
    }

    void end() {
        bar.removeAllPlayers();
        buds.forEach(SpringBud::discard);
        buds.clear();
        rising.clear();
    }
}
