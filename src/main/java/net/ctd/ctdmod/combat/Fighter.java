package net.ctd.ctdmod.combat;

import java.util.Comparator;
import net.minecraft.world.entity.Mob;
import net.ctd.ctdmod.combat.action.LeapAction;
import net.ctd.ctdmod.combat.boon.Boon;
import net.ctd.ctdmod.combat.style.GatherProfile;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.action.ChaseAction;
import net.ctd.ctdmod.combat.style.AerialProfile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.action.BrokenAction;
import net.ctd.ctdmod.combat.action.CombatAction;
import net.ctd.ctdmod.combat.action.DodgeAction;
import net.ctd.ctdmod.combat.action.ExecutedAction;
import net.ctd.ctdmod.combat.action.ExecutionAction;
import net.ctd.ctdmod.combat.action.GuardAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/**
 * Someone who fights: what they are doing, what they asked for, and how firmly they stand. A player has one on the server, that decides
 * of everything, and one on their own client, that goes through the same movements without waiting. The other clients only know its posture.
 */
public final class Fighter {
    /** Ticks a heavy blow gathers for, at most, and what it then takes more from a posture. */
    private static final int CHARGE = 20;
    private static final float CHARGE_BONUS = 0.5f;
    /** Qi it takes to gather it whole, as a share of all they can hold. */
    private static final float CHARGE_QI = 0.04f;
    private static final int BROKEN_PLAYER = 30;
    private static final int BROKEN_FOE = 60;
    /** Ticks after being broken during which a player cannot be again. */
    private static final int SPARED = 60;
    /** The worst of the connection that is forgiven, in ticks. */
    private static final int LATEST = 3;
    private static final float GUARD_EASE = 0.5f;
    /** Someone who overheats loses more of their posture, and finds back less. */
    private static final float OVERHEATED_LOSS = 1.5f;
    private static final float OVERHEATED_EASE = 0.5f;
    /** Slowness as strong as this holds in place. */
    private static final int ROOTED = 6;
    /** Someone who dodges leaves the ground just enough not to trip. */
    private static final double HOP = 0.08;
    /** How much a posture changes before the others are told. */
    private static final float TOLD_STEP = 1.5f;
    /** A blow never brings one nearer than this to someone, in blocks between the two middles. */
    private static final double CLOSE = 1.9;
    /** How far ahead one looks for them. */
    private static final double AHEAD = 4;
    private static final double ALOFT = 6;
    /** What the ground takes from a slide each tick: with it, a speed tells a distance. */
    private static final double GRIP = 0.45;
    /** How fast one gets to their place for an execution: share of the turn, and blocks, at each tick. */
    private static final float TURNS = 0.5f;
    private static final double FASTEST = 0.4;

    /** How near to where they look someone is to be meant, as a cosine, and what a block of distance is worth beside that. */
    private static final double SIGHT = 0.8;
    private static final double NEARER = 0.01;

    /** Someone slowed lives one tick out of this many. */
    public static final int SLOWNESS = 3;

    /** Something to show. @param forced whether the player themself does not know it yet */
    public record Shown(CombatCue cue, boolean forced) {
    }

    /** Something a blow has left for later. */
    public interface Awaited {
        /** At each tick, whatever its author does by then. Tells whether there is more to come. */
        boolean goesOn(Fighter fighter);
    }

    private final LivingEntity body;
    private final List<Awaited> awaited = new ArrayList<>();
    private final Posture posture = new Posture();
    private final DeflectWindow window = new DeflectWindow();
    private final DodgeSteps dodges = new DodgeSteps();
    private final Openings openings = new Openings();
    private final Flight flight = new Flight();
    private final Deque<Shown> shown = new ArrayDeque<>();
    private String style = CombatStyles.SWORD;
    @Nullable
    private Item weapon;
    @Nullable
    private CombatAction action;
    @Nullable
    private CombatInput wanted;
    @Nullable
    private StrikeAction landing;
    private boolean free;
    private boolean holdsAttack;
    private boolean holdsArt;
    private boolean holdsGuard;
    private int combo;
    /** Light blows that followed each other so far. */
    private int streak;
    /** Ticks before their techniques are ready again, by style and movement. */
    private final Map<String, Integer> tired = new HashMap<>();
    private int spared;
    /** Ticks during which their weapon turns aside what comes, without a guard. */
    private int turning;
    /** Ticks during which time goes slower for them. */
    private int slowed;
    private float told = Posture.MAX;
    @Nullable
    private WeaponTemper temper;
    /** What a technique left on them for a while. */
    @Nullable
    private Boon boon;

    public Fighter(LivingEntity body) {
        this.body = body;
    }

    /** The fighter someone is, or nothing for the creatures of the game, that have no posture. */
    @Nullable
    public static Fighter of(@Nullable Entity entity) {
        return entity instanceof Player || entity instanceof CombatFoe ? entity.getData(CTDAttachments.FIGHTER) : null;
    }

    // ------------------------------------------------------------------ who they are

    public LivingEntity body() {
        return body;
    }

    public String style() {
        return style;
    }

    @Nullable
    public CombatStyle rules() {
        return CombatStyles.get(body.registryAccess(), style);
    }

    public Posture posture() {
        return posture;
    }

    public Openings openings() {
        return openings;
    }

    public Flight flight() {
        return flight;
    }

    @Nullable
    public CombatAction action() {
        return action;
    }

    public boolean isBroken() {
        return action instanceof BrokenAction;
    }

    /** Whether they can be executed. A client only knows the posture of the others. */
    public boolean isOpen() {
        return body.level().isClientSide ? posture.value() <= 0 : isBroken() && !(action instanceof ExecutedAction);
    }

    public boolean holdsGuard() {
        return holdsGuard;
    }

    /** Whether the button of the techniques is still down, since the secret one was asked for. */
    public boolean holdsArt() {
        return holdsArt;
    }

    public boolean holdsAttack() {
        return holdsAttack;
    }

    /** Whether they can fight, as of the last tick. */
    public boolean isFree() {
        return free;
    }

    /** The flame they last put on a weapon; see {@link WeaponTemper#on}. */
    @Nullable
    public WeaponTemper temper() {
        return temper;
    }

    public void setTemper(WeaponTemper temper) {
        this.temper = temper;
    }

    @Nullable
    public Boon boon() {
        return boon;
    }

    public void grant(Boon given) {
        if (boon != null && !boon.key().equals(given.key())) {
            CombatSync.lose(this, boon);
        }
        boon = given;
        CombatSync.boon(this, given);
    }

    /** It goes on as long as they fight. */
    private void passBoon() {
        turning = Math.max(0, turning - 1);
        if (boon == null) {
            return;
        }
        Boon now = boon;
        if (!free && now.needsStyle() && !Grip.isStunned(body)) {
            boon = null;
            CombatSync.lose(this, now);
            return;
        }
        now.pass(this);
        if (boon == now && now.isOver()) {
            boon = null;
        }
    }

    /** On the server only. */
    public void await(Awaited later) {
        awaited.add(later);
    }

    public float pace() {
        return action == null ? 1 : action.pace();
    }

    /** On their feet, a weapon with a style in the right hand, and busy with nothing else. */
    public static boolean canFight(LivingEntity body) {
        if (!body.isAlive() || body.isPassenger() || body.isFallFlying() || body.isVisuallySwimming() || body.isSleeping() || body.isUsingItem()
                || body.isSpectator() || body.getMainArm() != HumanoidArm.RIGHT) {
            return false;
        }
        MobEffectInstance slowness = body.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return (slowness == null || slowness.getAmplifier() < ROOTED) && CombatStyles.of(body.getMainHandItem()).isPresent();
    }

    // ------------------------------------------------------------------ what they ask for

    /** Tells whether it is done, or will be as soon as it can. */
    public boolean press(CombatInput input) {
        switch (input) {
            case RELEASE -> holdsAttack = false;
            case UNGUARD -> {
                holdsGuard = false;
                wanted = wanted == CombatInput.GUARD ? null : wanted;
            }
            case HEAVY -> holdsAttack = true;
            case SECRET -> holdsArt = true;
            case LOOSE -> holdsArt = false;
            case GUARD -> {
                holdsGuard = true;
                if (rules() != null) {
                    window.open(rules().guard().window(), late());
                }
            }
            default -> {
            }
        }
        if (input == CombatInput.RELEASE || input == CombatInput.UNGUARD || input == CombatInput.LOOSE) {
            return true;
        }
        if (!free) {
            return false;
        }
        if (boon != null && boon.takes(this, input) || action != null && action.takes(this, input)) {
            return true;
        }
        if (input == CombatInput.STRIKE && (action == null || action.yields(input) || action.remembers(input, !body.level().isClientSide))) {
            holdsAttack = true;
        }
        if (action == null || action.yields(input)) {
            wanted = null;
            return start(input);
        }
        if (!action.remembers(input, !body.level().isClientSide)) {
            return false;
        }
        wanted = input;
        return true;
    }

    /** Ticks their connection takes, that they cannot help. */
    public int late() {
        return body instanceof ServerPlayer player && player.connection != null ? Math.min(LATEST, player.connection.latency() / 50) : 0;
    }

    /** Takes the style they chose, now that no movement of another one is under way. */
    private void restyle() {
        CombatStyles.of(body).filter(name -> !name.equals(style)).ifPresent(name -> {
            boolean sameWeapon = CombatStyles.weapon(name).equals(CombatStyles.weapon(style));
            style = name;
            endCombo();
            if (sameWeapon && action == null) {
                show(CombatCue.stay(style, CombatCue.STANCE), false);
            }
        });
    }

    private boolean start(CombatInput input) {
        restyle();
        CombatStyle rules = rules();
        if (rules == null) {
            return false;
        }
        switch (input) {
            case STRIKE -> {
                if (flight.isOn()) {
                    return strikeAloft(rules.aerial().orElse(null));
                }
                Fighter victim = Executions.victim(this);
                if (victim != null) {
                    endCombo();
                    begin(new ExecutionAction(rules.execution(), victim.body()));
                    return true;
                }
                if (rules.counter().isPresent() && openings.take(Opening.COUNTER)) {
                    endCombo();
                    begin(StrikeAction.sudden(rules.counter().get()));
                    return true;
                }
                combo = action instanceof StrikeAction ? combo % rules.strikes().size() + 1 : 1;
                streak = action instanceof StrikeAction ? streak + 1 : 1;
                begin(StrikeAction.light(rules.strikes().get(combo - 1)));
            }
            case HEAVY -> {
                if (flight.isOn()) {
                    endCombo();
                    rules.aerial().ifPresent(aerial -> begin(StrikeAction.sudden(aerial.slam())));
                    return rules.aerial().isPresent();
                }
                StrikeProfile blow = rules.ending(givenBlows());
                endCombo();
                int full = blow.gather().map(GatherProfile::full).orElse(CHARGE);
                int most = blow.gather().map(GatherProfile::most).orElse(CHARGE);
                begin(new StrikeAction(blow, Signal.NONE, (fighter, held) -> fighter.holdsAttack && held < most, full, CHARGE_BONUS, CHARGE_QI));
            }
            case GUARD -> {
                if (!(action instanceof GuardAction)) {
                    Deeds.tell(body, Deed.GUARD, null);
                    begin(new GuardAction());
                }
            }
            case DODGE_FRONT, DODGE_BACK, DODGE_LEFT, DODGE_RIGHT -> {
                if (!body.onGround() || Grip.isHeld(body) || !dodges.take()) {
                    return false;
                }
                Deeds.tell(body, Deed.EVADE, null);
                begin(DodgeAction.to(input));
            }
            case TECHNIQUE -> {
                return startTechnique(rules.technique().orElse(null));
            }
            case SECRET -> {
                return StyleMastery.opensSecret(body, style) && startTechnique(StyleMastery.secret(body, style, rules).orElse(null));
            }
            case CHASE -> {
                if (rules.aerial().isEmpty() || Grip.isHeld(body) || !openings.take(Opening.CHASE)) {
                    return false;
                }
                endCombo();
                begin(new ChaseAction());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Whole light blows of the string under way: the one that is still gathering is about to become something else. */
    private int givenBlows() {
        return !(action instanceof StrikeAction strike) ? 0 : strike.age() < strike.profile().from() ? Math.max(0, streak - 1) : streak;
    }

    private void endCombo() {
        combo = 0;
        streak = 0;
    }

    private boolean strikeAloft(@Nullable AerialProfile aerial) {
        if (aerial == null || flight.blows() >= aerial.strikes().size()) {
            return false;
        }
        endCombo();
        begin(StrikeAction.light(aerial.strikes().get(flight.next())));
        return true;
    }

    private boolean startTechnique(@Nullable TechniqueProfile technique) {
        if (technique == null || !body.onGround() || technique.leap().isPresent() && Grip.isHeld(body) || tired(technique) > (body.level().isClientSide ? 0 : LATEST) || !CombatQi.canPay(body, technique.qi())) {
            return false;
        }
        CombatQi.spend(body, technique.qi());
        beginTechnique(technique, 0);
        return true;
    }

    /** @param announced ticks it is held for, for the opponent to see it come */
    public void beginTechnique(TechniqueProfile technique, int announced) {
        endCombo();
        tired.put(name(technique), body instanceof Player player && player.hasInfiniteMaterials() ? technique.blow().length() : StyleMastery.rest(body, style, rules(), technique));
        begin(technique.leap().<CombatAction>map(leap -> new LeapAction(technique, leap, announced))
                .or(() -> technique.blow().gather().map(gather -> gathered(technique.blow(), gather))).orElseGet(() -> new TechniqueAction(technique, announced)));
    }

    /** A player holds it as long as they like; the others until it is whole. */
    private static StrikeAction gathered(StrikeProfile blow, GatherProfile gather) {
        return new StrikeAction(blow, Signal.GOLD, (fighter, held) -> fighter.body instanceof Player ? fighter.holdsArt && held < gather.most() : held < gather.full(), gather.full(), 0);
    }

    /** Ticks before this technique is ready again, 0 when it is. */
    public int tired(TechniqueProfile technique) {
        return tired.getOrDefault(name(technique), 0);
    }

    /** Those of two styles go by the same movements: each rests apart. */
    private String name(TechniqueProfile technique) {
        return CombatStyles.of(body).orElse(style) + "/" + technique.blow().movement();
    }

    /** Does this now, whatever they were doing. */
    public void begin(CombatAction next) {
        action = next;
        weapon = body.getMainHandItem().getItem();
        next.begin(this);
    }

    // ------------------------------------------------------------------ time

    /** @param idle whether nothing that a fighter does not know of, such as a power, holds them */
    public void tick(boolean idle) {
        if (slowed > 0 && --slowed % SLOWNESS != 0) {
            return;
        }
        List.copyOf(awaited).stream().filter(one -> !one.goesOn(this)).forEach(awaited::remove);
        openings.tick();
        window.tick();
        dodges.tick();
        spared = Math.max(0, spared - 1);
        tired.replaceAll((technique, ticks) -> ticks - 1);
        tired.values().removeIf(ticks -> ticks <= 0);
        flight.tick(body);
        boolean stunned = Grip.isStunned(body);
        free = idle && !stunned && canFight(body);
        // stunned, whoever is broken stays so: it must not give them their posture back
        if (!free && !(stunned && isBroken()) || action != null && weapon != body.getMainHandItem().getItem()) {
            stop();
        }
        if (free) {
            if (action == null) {
                restyle();
            }
            act();
        }
        passBoon();
        if (!isBroken()) {
            float health = body.getHealth() / body.getMaxHealth();
            posture.tick((0.5f + 0.5f * health) * (action instanceof GuardAction ? GUARD_EASE : 1) * (CombatQi.isOverheated(body) ? OVERHEATED_EASE : 1));
        }
    }

    private void act() {
        CombatAction now = action;
        if (now != null) {
            now.tick(this);
            // what they did may have thrown them into something else
            if (action == now && now.isOver(this)) {
                finish();
            }
        }
        CombatInput next = wanted == null && holdsGuard && action == null ? CombatInput.GUARD : wanted;
        if (next != null && (action == null || action.yields(next))) {
            wanted = null;
            start(next);
        }
    }

    private void finish() {
        boolean broken = isBroken();
        if (action.staysPosed()) {
            show(CombatCue.rest(style), false);
        }
        action = null;
        if (broken) {
            posture.set(Posture.MAX);
            spared = body instanceof Player ? SPARED : 0;
        }
    }

    /** Ends this, if it is still what they do. */
    public void giveUp(CombatAction done) {
        if (action == done) {
            finish();
        }
    }

    /** Gives up what they were doing. */
    private void stop() {
        wanted = null;
        flight.stop();
        if (action != null) {
            boolean broken = isBroken();
            action = null;
            show(CombatCue.rest(style), false);
            if (broken) {
                posture.set(Posture.MAX);
            }
        }
    }

    // ------------------------------------------------------------------ what happens to them

    /** Time goes slower for them, for this many ticks. */
    void slow(int ticks) {
        slowed = ticks;
    }

    /** Whether this tick goes by without them. */
    public boolean isLeftBehind() {
        return slowed > 0 && (slowed - 1) % SLOWNESS != 0;
    }

    public boolean isDeflecting() {
        return action instanceof GuardAction && window.isOpen();
    }

    public boolean isUntouched() {
        return action != null && action.isUntouched() || boon != null && boon.isAway();
    }

    /** For so many ticks, their weapon turns aside what comes from ahead. On the server only. */
    public void turn(int ticks) {
        turning = ticks;
    }

    public boolean turns() {
        return turning > 0;
    }

    /** They received a blow on their guard. */
    void received(boolean deflected) {
        if (deflected) {
            window.succeed();
        }
        if (action instanceof GuardAction guard) {
            guard.receive(this, deflected);
        }
    }

    /** Tells whether it broke them. */
    public boolean losePosture(float amount) {
        if (spared > 0 || isBroken() || boon != null && boon.stands() || !posture.lose(amount * (CombatQi.isOverheated(body) ? OVERHEATED_LOSS : 1))) {
            return false;
        }
        breakFor(body instanceof Player ? BROKEN_PLAYER : BROKEN_FOE);
        return true;
    }

    public void breakFor(int ticks) {
        wanted = null;
        posture.set(0);
        begin(new BrokenAction(ticks));
    }

    /** What the server tells to a player who may already know it. */
    public void stayBroken(int ticks) {
        if (action instanceof BrokenAction broken) {
            broken.last(ticks);
        } else {
            breakFor(ticks);
        }
    }

    /** The blow they are giving at this very moment. */
    @Nullable
    public StrikeAction landing() {
        return landing;
    }

    void setLanding(@Nullable StrikeAction blow) {
        landing = blow;
    }

    // ------------------------------------------------------------------ how they move and look

    public void show(CombatCue cue, boolean forced) {
        shown.add(new Shown(cue, forced));
    }

    /** The next thing to show, or nothing. */
    @Nullable
    public Shown nextShown() {
        return shown.poll();
    }

    /** Ticks left before someone broken stands again. */
    int brokenTicks() {
        return action instanceof BrokenAction broken ? broken.left() : 0;
    }

    /** Whether their posture changed enough since the last time for the others to be told. */
    boolean hasNewPosture() {
        float now = posture.value();
        if (now == told || Math.abs(now - told) < TOLD_STEP && now != Posture.MAX && now != 0) {
            return false;
        }
        told = now;
        return true;
    }

    /** Players move on their own client, the others on the server; whoever a flame holds does not move by themselves. */
    private boolean movesHere() {
        return !Grip.isHeld(body) && (body instanceof Player player ? player.isLocalPlayer() : !body.level().isClientSide);
    }

    /** Slides towards where one looks, and stops at a good distance of whoever is there; or slides back. */
    public void stepAhead(float speed) {
        if (movesHere() && body.onGround()) {
            double step = speed < 0 ? speed : Math.max(0, Math.min(speed, (roomAhead(0) - CLOSE) * GRIP));
            if (step != 0) {
                body.setDeltaMovement(body.getDeltaMovement().add(heading(0).scale(step)));
            }
        }
    }

    /** Turns to someone, and goes to this distance of them, in blocks. */
    public void face(LivingEntity other, float distance) {
        Vec3 way = other.position().subtract(body.position()).multiply(1, 0, 1);
        double far = way.length();
        if (!movesHere() || far < 1e-3) {
            return;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        body.setYRot(Mth.rotLerp(TURNS, body.getYRot(), yaw));
        double step = Mth.clamp((far - distance) * GRIP, -FASTEST, FASTEST);
        body.setDeltaMovement(way.scale(step / far).add(0, body.getDeltaMovement().y, 0));
    }

    /** @param high how far above or below them someone still counts, in blocks */
    private double roomAhead(double high) {
        Vec3 ahead = heading(0);
        double room = Double.MAX_VALUE;
        for (Entity other : body.level().getEntities(body, body.getBoundingBox().inflate(AHEAD, high, AHEAD), one -> one instanceof LivingEntity && one.isPickable())) {
            Vec3 way = other.position().subtract(body.position()).multiply(1, 0, 1);
            double along = way.dot(ahead);
            if (along > 0 && way.subtract(ahead.scale(along)).length() < other.getBbWidth() / 2 + body.getBbWidth()) {
                room = Math.min(room, along);
            }
        }
        return room;
    }

    /** Leaves the ground after whoever they threw in the air. */
    public void takeOff() {
        flight.start(late());
        if (movesHere()) {
            body.setDeltaMovement(Flight.leap(heading(0), gapAloft()));
            body.hasImpulse = true;
        }
        if (!body.level().isClientSide) {
            flight.hold(body);
        }
    }

    /** Stays up for the time of a blow, if they are in the air. */
    public void hover() {
        if (flight.isOn() && movesHere()) {
            body.setDeltaMovement(Flight.blow(heading(0), gapAloft(), false));
        }
    }

    /** Falls on whoever is under their weapon. */
    public void plunge() {
        if (flight.isOn() && movesHere()) {
            body.setDeltaMovement(Flight.blow(heading(0), gapAloft(), true));
        }
    }

    /** How far they still are from whoever is ahead up there, in blocks. */
    private double gapAloft() {
        double room = roomAhead(ALOFT);
        return room == Double.MAX_VALUE ? 0 : room - CLOSE;
    }

    /** @param angle to the right of where they look, in degrees */
    public void leap(float angle, float speed) {
        if (movesHere()) {
            body.setDeltaMovement(heading(angle).scale(speed).add(0, HOP, 0));
        }
    }

    /** Goes straight ahead; only walls stop them, or whoever is there if they do not go through. */
    public void rush(float speed, boolean through) {
        if (movesHere()) {
            double step = through ? speed : Mth.clamp(roomAhead(0) - CLOSE, 0, speed);
            body.setDeltaMovement(heading(0).scale(step).add(0, Math.min(0, body.getDeltaMovement().y), 0));
        }
    }

    /** Goes at this speed, whatever holds them down. */
    public void fly(Vec3 speed) {
        if (movesHere()) {
            body.setDeltaMovement(speed);
            body.hasImpulse = true;
        }
    }

    /** Whom they mean: the one a creature fights, or the nearest to where a player looks. */
    @Nullable
    public LivingEntity sighted(double reach) {
        if (body instanceof Mob mob) {
            return mob.getTarget();
        }
        return body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(reach), other -> other != body && other.isPickable() && other.isAlive()
                        && !other.isAlliedTo(body) && body.distanceTo(other) <= reach && way(other).dot(ahead()) > SIGHT && body.hasLineOfSight(other))
                .stream().max(Comparator.comparingDouble(other -> way(other).dot(ahead()) - body.distanceTo(other) * NEARER)).orElse(null);
    }

    private Vec3 way(LivingEntity other) {
        return other.position().subtract(body.position()).multiply(1, 0, 1).normalize();
    }

    /** Where they look, level. */
    public Vec3 ahead() {
        return heading(0);
    }

    public Vec3 heading(float angle) {
        float yaw = (body.getYRot() + angle) * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }
}
