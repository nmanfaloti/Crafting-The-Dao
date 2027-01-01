package net.ctd.ctdmod.combat.foe.boss;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.foe.Flow;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.combat.foe.boss.world.Exile;
import net.ctd.ctdmod.combat.foe.boss.world.Passage;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.ArtAction;
import net.ctd.ctdmod.skill.art.QiArt;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The fight of the head of a sect: its phases, its place, its bar, and what happens when nobody is left. On the server only. */
public final class LeaderFight {
    /** Ticks between two looks around. */
    private static final int LOOK = 10;
    /** Rank of the arts they cast. */
    private static final int RANK = 1;
    private static final double GOES_BACK = 1;
    /** Ticks without anyone before they leave their own world, and those they let others look around it. */
    private static final int LEAVES = 60;
    private static final int ARRIVES = 40;

    private final Mob body;
    private final Leadership rules;
    private final ServerBossEvent bar;
    private final Vec3 home;
    /** Only in their own world. */
    @Nullable
    private final Exile exile;
    /** Ticks before everyone goes there. */
    private int passing;
    private int phase;
    private int crowd = 1;
    /** Ticks for which nothing can hurt them. */
    private int held;
    /** Ticks since the last ultimate art, and before the one under way falls. */
    private int gathered;
    private int falling;
    private int alone;
    /** Ticks of the phase, and those before the next trial, that do not pass while they are helpless. */
    private int phaseAge;
    private int untried;
    @Nullable
    private TrialRun trial;
    private int age;

    /** @param exile if they are in their own world */
    public LeaderFight(Mob body, Leadership rules, @Nullable Exile exile) {
        this.body = body;
        this.rules = rules;
        this.exile = exile;
        home = exile == null ? body.position() : exile.middle();
        held = exile == null ? 0 : ARRIVES;
        phase = rules.phaseAt(share());
        untried = firstTrial();
        // they may have been left in the air
        body.setNoGravity(false);
        bar = new ServerBossEvent(body.getDisplayName(), rules.bar(), BossEvent.BossBarOverlay.PROGRESS);
    }

    /** Gives someone the strength of a leader, once. */
    public static void crown(Mob body, Leadership rules) {
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(rules.vigor().health());
        body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(rules.vigor().steady());
        body.setHealth(body.getMaxHealth());
        body.setPersistenceRequired();
    }

    public int phase() {
        return phase;
    }

    /** Whether nothing can hurt them for now. */
    public boolean isUntouched() {
        return held > 0 || trial != null && duel().isEmpty();
    }

    /** Whether they do nothing of what they would do in a duel. */
    public boolean isStill() {
        return held > 0 || falling > 0 || trial != null && duel().isEmpty();
    }

    /** How they fight in the trial under way, if they do. */
    private Optional<Leadership.Duel> duel() {
        return trial == null ? Optional.empty() : trial.duel();
    }

    public int rest() {
        return duel().map(Leadership.Duel::rest).orElseGet(() -> rules.phases().get(phase).rest());
    }

    public Optional<Flow> flow() {
        return rules.phases().get(phase).flow();
    }

    public boolean isTrying() {
        return trial != null;
    }

    public List<Skill> arts() {
        return duel().map(Leadership.Duel::arts).orElseGet(() -> rules.artsIn(phase)).stream().flatMap(id -> Skills.get(body.registryAccess(), id).stream()).toList();
    }

    public Leadership rules() {
        return rules;
    }

    // ------------------------------------------------------------------ how it goes

    public void tick() {
        held = Math.max(0, held - 1);
        if (passing > 0 && --passing == 0) {
            pass();
        }
        if (body.isRemoved()) {
            return;
        }
        if (age == 0 && exile != null) {
            rules.turn().unleash(body, RANK, () -> { });
        }
        if (age++ % LOOK == 0) {
            look();
        }
        if (body.isRemoved()) {
            return;
        }
        bar.setProgress(share());
        int due = rules.phaseAt(share());
        // what they let loose goes on to its end: another phase waits for it
        if (due > phase && trial == null) {
            turn(due);
        }
        if (body.getTarget() != null) {
            changeGround();
        }
        if (trial != null) {
            trial = trial.tick() ? trial : null;
        } else if (tryThem()) {
            return;
        } else if (falling > 0) {
            if (--falling == 0) {
                Fighter.of(body).breakFor(rules.ultimate().opens());
            }
        } else if (!isStill() && share() <= rules.ultimate().from() && body.getTarget() != null) {
            gathered++;
            if (gathered >= rules.ultimate().every()) {
                strikeAll();
            }
        }
        if (isStill()) {
            body.getNavigation().stop();
        }
    }

    private int firstTrial() {
        return rules.phases().get(phase).trial().map(Leadership.Trial::first).orElse(0);
    }

    /** Begins a trial if it is time to. Tells whether it did. */
    private boolean tryThem() {
        Leadership.Trial next = rules.phases().get(phase).trial().orElse(null);
        Fighter fighter = Fighter.of(body);
        if (next == null || isStill() || body.getTarget() == null || fighter.isBroken() || --untried > 0 || !fighter.isFree() || !body.onGround() || fighter.boon() != null) {
            return false;
        }
        untried = next.every();
        trial = new TrialRun(body, next, RANK, home);
        return true;
    }

    private void changeGround() {
        rules.phases().get(phase).grounds().stream().filter(ground -> ground.comes(phaseAge)).forEach(ground -> ground.art().unleash(body, RANK, () -> { }));
        phaseAge++;
    }

    private void stopTrial() {
        if (trial != null) {
            trial.land();
            trial = null;
        }
    }

    /** Who is there, and whether they are still where they belong. */
    private void look() {
        List<ServerPlayer> there = around();
        List.copyOf(bar.getPlayers()).stream().filter(player -> !there.contains(player)).forEach(bar::removePlayer);
        there.forEach(bar::addPlayer);
        int fighting = (int) there.stream().filter(player -> player.gameMode.isSurvival()).count();
        if (fighting > crowd) {
            grow(fighting);
        }
        if (exile != null && body.getTarget() == null) {                 // whoever is there came to fight
            there.stream().filter(player -> player.gameMode.isSurvival() && body.canAttack(player)).min(Comparator.comparingDouble(body::distanceToSqr)).ifPresent(body::setTarget);
        }
        alone = fighting > 0 || share() >= 1 && phase == 0 ? 0 : alone + LOOK;
        if (alone >= (exile == null ? rules.arena().forgets() : LEAVES)) {
            startAgain();
            if (exile != null) {
                goBack();
                return;
            }
        }
        if (!body.position().closerThan(home, rules.arena().radius())) {
            body.setTarget(null);
            body.getNavigation().moveTo(home.x, home.y, home.z, GOES_BACK);
        }
    }

    private List<ServerPlayer> around() {
        return ((ServerLevel) body.level()).getPlayers(player -> player.isAlive() && player.position().closerThan(home, rules.arena().radius()));
    }

    /** Takes everyone to their own world: they go on there as someone else, see {@link WanderingCultivator#settle}. */
    private void pass() {
        rules.world().ifPresent(world -> Passage.enter(body, world, around(), (moved, place) -> {
            if (moved instanceof WanderingCultivator one) {
                one.settle(place);
            }
        }));
    }

    private void goBack() {
        if (Passage.leave(body, exile) instanceof WanderingCultivator one) {
            one.settle(null);
        } else {
            body.discard();
        }
    }

    private void grow(int players) {
        float share = share();
        crowd = players;
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(rules.vigor().against(players));
        body.setHealth(share * body.getMaxHealth());
    }

    private void turn(int next) {
        phase = next;
        phaseAge = 0;
        untried = firstTrial();
        held = rules.held();
        BossWorld world = rules.world().filter(one -> exile == null && next >= one.phase()).orElse(null);
        if (world != null) {
            passing = world.passes();
            held = Math.max(held, passing + 1);
            Passage.veil(around(), passing, world.dimension());
        }
        falling = 0;
        gathered = rules.ultimate().every() / 2;
        // what becomes of their place starts from its middle
        Reappear.near(body, home, body.position(), Vec3.directionFromRotation(0, body.getYRot()));
        rules.turn().unleash(body, RANK, () -> { });
    }

    private void strikeAll() {
        Fighter fighter = Fighter.of(body);
        Skill skill = Skills.get(body.registryAccess(), rules.ultimate().art()).orElse(null);
        if (skill != null && skill.effect() instanceof QiArt art && fighter.isFree() && !fighter.isBroken() && body.onGround()) {
            LivingEntity target = body.getTarget();
            body.lookAt(target, 360, 360);
            body.setYBodyRot(body.getYRot());
            fighter.begin(new ArtAction(skill.gesture(), art));
            falling = rules.ultimate().falls();
            gathered = 0;
        }
    }

    /** As if nobody had ever come. */
    private void startAgain() {
        crowd = 1;
        stopTrial();
        phase = 0;
        phaseAge = 0;
        untried = firstTrial();
        held = 0;
        falling = 0;
        passing = 0;
        gathered = 0;
        alone = 0;
        body.setTarget(null);
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(rules.vigor().health());
        body.setHealth(body.getMaxHealth());
        body.getNavigation().moveTo(home.x, home.y, home.z, GOES_BACK);
    }

    /** Those who see their bar. */
    public Collection<ServerPlayer> watchers() {
        return bar.getPlayers();
    }

    public void end() {
        bar.removeAllPlayers();
    }

    private float share() {
        return body.getHealth() / body.getMaxHealth();
    }
}
