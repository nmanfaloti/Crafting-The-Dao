package net.ctd.ctdmod.combat.foe.boss;

import java.util.List;

import net.ctd.ctdmod.combat.Fighter;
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

    private final Mob body;
    private final Leadership rules;
    private final ServerBossEvent bar;
    private final Vec3 home;
    private int phase;
    private int crowd = 1;
    /** Ticks for which nothing can hurt them. */
    private int held;
    /** Ticks since the last ultimate art, and before the one under way falls. */
    private int gathered;
    private int falling;
    private int alone;
    private int age;

    public LeaderFight(Mob body, Leadership rules) {
        this.body = body;
        this.rules = rules;
        home = body.position();
        phase = rules.phaseAt(share());
        bar = new ServerBossEvent(body.getDisplayName(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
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
        return held > 0;
    }

    /** Whether they do nothing of what they would do in a duel. */
    public boolean isStill() {
        return held > 0 || falling > 0;
    }

    public int rest() {
        return rules.phases().get(phase).rest();
    }

    public List<Skill> arts() {
        return rules.artsIn(phase).stream().flatMap(id -> Skills.get(body.registryAccess(), id).stream()).toList();
    }

    public Leadership rules() {
        return rules;
    }

    // ------------------------------------------------------------------ how it goes

    public void tick() {
        held = Math.max(0, held - 1);
        if (age++ % LOOK == 0) {
            look();
        }
        bar.setProgress(share());
        int due = rules.phaseAt(share());
        if (due > phase) {
            turn(due);
        }
        if (falling > 0) {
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

    /** Who is there, and whether they are still where they belong. */
    private void look() {
        ServerLevel level = (ServerLevel) body.level();
        List<ServerPlayer> there = level.getPlayers(player -> player.isAlive() && player.position().closerThan(home, rules.arena().radius()));
        List.copyOf(bar.getPlayers()).stream().filter(player -> !there.contains(player)).forEach(bar::removePlayer);
        there.forEach(bar::addPlayer);
        int fighting = (int) there.stream().filter(player -> !player.isSpectator() && !player.isCreative()).count();
        if (fighting > crowd) {
            grow(fighting);
        }
        alone = fighting > 0 || share() >= 1 && phase == 0 ? 0 : alone + LOOK;
        if (alone >= rules.arena().forgets()) {
            startAgain();
        }
        if (!body.position().closerThan(home, rules.arena().radius())) {
            body.setTarget(null);
            body.getNavigation().moveTo(home.x, home.y, home.z, GOES_BACK);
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
        held = rules.held();
        falling = 0;
        gathered = rules.ultimate().every() / 2;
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
        phase = 0;
        held = 0;
        falling = 0;
        gathered = 0;
        alone = 0;
        body.setTarget(null);
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(rules.vigor().health());
        body.setHealth(body.getMaxHealth());
        body.getNavigation().moveTo(home.x, home.y, home.z, GOES_BACK);
    }

    public void end() {
        bar.removeAllPlayers();
    }

    private float share() {
        return body.getHealth() / body.getMaxHealth();
    }
}
