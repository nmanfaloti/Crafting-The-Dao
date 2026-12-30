package net.ctd.ctdmod.skill;

import java.util.Locale;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.network.CombatCuePayload;
import net.ctd.ctdmod.network.LetGoSkillPayload;
import net.ctd.ctdmod.skill.effect.SoulDeparture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Casts the skills of a player: whether they can, what it costs, and when it strikes. There is one on the server, that decides, and one on
 * their own client, that makes the gesture at once.
 */
public final class SkillCaster {
    /** Farther than this, in blocks, nobody makes out a gesture. */
    private static final double SEEN = 64;

    /** Ticks a press that comes too early is kept. */
    private static final int PATIENCE = 5;
    private static final int NOTHING = -1;
    /** Ticks between two changes of set. */
    public static final int SET_DELAY = 20;
    /** How many of them the server forgives: what a player sends does not always take the same time to come. */
    private static final int SET_EARLY = 5;

    /** Why a skill is not cast. Someone who is busy knows it already: they are not told. */
    public enum Refusal {
        EMPTY, BUSY, REALM, WEAPON, QI, SEALED, OBSTACLE;

        public Optional<Component> message(Object... details) {
            return this == BUSY ? Optional.empty()
                    : Optional.of(Component.translatable("message.ctdmod.skill." + name().toLowerCase(Locale.ROOT), details));
        }
    }

    /** @param gesture the one of the skill, or the one that ends it @param callsBack whether it ends what goes on already @param way where they wanted to go, see {@link #way} */
    private record Cast(ResourceLocation id, Skill skill, SkillGesture gesture, boolean callsBack, int rank, float way, @Nullable SkillAction action) {
    }

    private final Player body;
    @Nullable
    private Cast cast;
    /** Ticks since the gesture began. */
    private int age;
    /** The slot that is to be cast as soon as it can, and for how many ticks more. */
    private int wanted = NOTHING;
    private float wantedWay;
    private int patience;
    /** How long the gesture has been held, and whether its key was let go. */
    private int held;
    private boolean letGo;
    /** The same for the one that is still wanted. */
    private boolean letGoEarly;

    /** Ticks before the set can change again. */
    private int settles;

    public SkillCaster(Player body) {
        this.body = body;
    }

    public static SkillCaster of(Player player) {
        return player.getData(CTDAttachments.SKILL_CASTER);
    }

    /** What is in a slot, if it still exists. */
    public static Optional<Skill> inSlot(Player player, int slot) {
        return SkillKnowledge.of(player).at(slot).flatMap(id -> Skills.get(player.registryAccess(), id));
    }

    // ------------------------------------------------------------------ the sets

    public boolean canChangeSet() {
        return settles <= (body instanceof ServerPlayer ? SET_EARLY : 0);
    }

    /** Takes another set at hand, a second after the last one at the soonest. The skill under way goes on. Tells whether it changed. */
    public boolean changeSet(int set) {
        PlayerSkills skills = SkillKnowledge.of(body);
        if (!PlayerSkills.isSet(set) || set == skills.set() || !canChangeSet()) {
            return false;
        }
        body.setData(CTDAttachments.SKILLS, skills.use(set));
        settles = SET_DELAY;
        // it was asked from the other set
        wanted = NOTHING;
        return true;
    }

    // ------------------------------------------------------------------ whether they can

    /** Why the skill of a slot cannot be cast now, or empty when it can. */
    public Optional<Refusal> refusal(int slot) {
        Skill skill = inSlot(body, slot).orElse(null);
        if (skill == null) {
            return Optional.of(Refusal.EMPTY);
        }
        if (Seal.isSealed(body)) {
            return Optional.of(Refusal.SEALED);
        }
        if (isBusy()) {
            return Optional.of(Refusal.BUSY);
        }
        if (callsBack(skill)) {
            return Optional.empty();
        }
        if (SoulDeparture.isAway(body)) {
            return Optional.of(Refusal.BUSY);
        }
        if (!body.hasInfiniteMaterials()
                && CultivationTier.getTierIndexFromSublevel(body.getData(CTDAttachments.CULTIVATION).level()) < skill.realm()) {
            return Optional.of(Refusal.REALM);
        }
        if (!skill.effect().isArmed(body)) {
            return Optional.of(Refusal.WEAPON);
        }
        int rank = SkillKnowledge.rank(body, SkillKnowledge.of(body).at(slot).orElseThrow(), skill);
        if (!CombatQi.canPay(body, skill.cost(body, rank))) {
            return Optional.of(Refusal.QI);
        }
        return skill.effect().obstacle(body, rank).map(any -> Refusal.OBSTACLE);
    }

    /** What {@link Refusal#OBSTACLE} is about. */
    public Optional<Component> obstacle(int slot) {
        return inSlot(body, slot).flatMap(skill -> skill.effect().obstacle(body, SkillKnowledge.rank(body, SkillKnowledge.of(body).at(slot).orElseThrow(), skill)));
    }

    private boolean callsBack(Skill skill) {
        return skill.again().isPresent() && skill.effect().isUnderWay(body);
    }

    private boolean isBusy() {
        Fighter fighter = Fighter.of(body);
        return isCasting() || cannotAct() || body.isPassenger() && !ArtifactFlight.isRiding(body) || body.isFallFlying() || body.isVisuallySwimming() || body.isUsingItem()
                || fighter.action() != null && !fighter.action().yields(CombatInput.TECHNIQUE)
                || body instanceof ServerPlayer player && (MeditationServerHandler.estEnMeditation(player) || MiniGameManager.isPlaying(player) || WeaponPowers.casts(player));
    }

    /** What also ends a gesture under way. */
    private boolean cannotAct() {
        return !body.isAlive() || body.isSpectator() || body.isSleeping() || Grip.isStunned(body) || Fighter.of(body).isBroken() || Seal.isSealed(body);
    }

    // ------------------------------------------------------------------ the gesture

    public boolean isCasting() {
        return cast != null;
    }

    /** Ticks since the gesture under way began. */
    public int age() {
        return age;
    }

    /** How fast the caster walks, 1 as usual. */
    public float pace() {
        return cast == null ? 1 : cast.gesture.pace();
    }

    /** Where the caster wanted to go when they cast, in degrees to the right of where they look: ahead if they stood still. */
    public float way() {
        return cast == null ? 0 : cast.way;
    }

    /** Casts the skill of a slot now, or in a moment if the caster is still busy: they are a little ahead of the server. */
    public void ask(int slot, float way) {
        wanted = NOTHING;
        if (!cast(slot, way) && refusal(slot).filter(Refusal.BUSY::equals).isPresent()) {
            wanted = slot;
            letGoEarly = false;
            wantedWay = way;
            patience = PATIENCE;
        } else if (body instanceof ServerPlayer player && !isCasting() && refusal(slot).filter(Refusal.OBSTACLE::equals).isPresent()) {
            obstacle(slot).ifPresent(told -> player.displayClientMessage(told, true));
        }
    }

    /** Pays for the skill of a slot and begins its gesture. Tells whether it could. */
    public boolean cast(int slot, float way) {
        if (refusal(slot).isPresent()) {
            return false;
        }
        ResourceLocation id = SkillKnowledge.of(body).at(slot).orElseThrow();
        Skill skill = inSlot(body, slot).orElseThrow();
        int rank = SkillKnowledge.rank(body, id, skill);
        boolean back = callsBack(skill);
        if (!back) {
            CombatQi.spend(body, skill.cost(body, rank));
        }
        // someone who holds a weapon does nothing else with it meanwhile
        Fighter fighter = Fighter.of(body);
        SkillAction action = fighter.isFree() ? new SkillAction(this) : null;
        cast = new Cast(id, skill, back ? skill.again().orElseThrow() : skill.effect().gesture(body, skill.gesture()), back, rank, way, action);
        age = 0;
        held = 0;
        letGo = false;
        if (action != null) {
            fighter.begin(action);
        }
        if (body instanceof ServerPlayer player) {
            show(player, cue());
            if (back) {
                skill.effect().beginBack(player);
            } else {
                skill.effect().begin(player, cast.gesture, rank);
            }
        }
        return true;
    }

    /** What the gesture under way looks like. */
    public CombatCue cue() {
        return cast == null ? CombatCue.stay(SkillGesture.STYLE, CombatCue.STANCE)
                : new CombatCue(SkillGesture.STYLE, cast.gesture.movement(), CombatCue.STANCE, cast.gesture.hold().isPresent(), Signal.NONE);
    }

    /** The skill itself is about to change what they hold: the gesture goes on, and does not hold their weapon any more. */
    void freeHands() {
        if (cast != null && cast.action != null) {
            SkillAction done = cast.action;
            cast = new Cast(cast.id, cast.skill, cast.gesture, cast.callsBack, cast.rank, cast.way, null);
            Fighter.of(body).giveUp(done);
        }
    }

    /** Share of the costs of the first rank that they pay for the skill under way. */
    public float paid() {
        return cast == null ? 1 : cast.skill.mastery().costAt(cast.rank);
    }

    /** For a skill that serves later: tells that the one under way did. */
    public Runnable served() {
        Cast now = cast;
        return () -> {
            if (now != null && body instanceof ServerPlayer player) {
                SkillKnowledge.used(player, now.id, now.skill);
            }
        };
    }

    // ------------------------------------------------------------------ a gesture that is held

    /** Whether the gesture under way waits for its key. */
    public boolean isHeld() {
        return cast != null && cast.gesture.hold().isPresent() && !letGo;
    }

    /** The key is not held any more, or cannot be. */
    public void letGo() {
        letGoEarly = wanted != NOTHING;
        if (!isHeld()) {
            return;
        }
        letGo = true;
        if (body instanceof ServerPlayer player) {
            show(player, CombatCue.release(SkillGesture.STYLE));
        }
    }

    /** Takes Qi for something more that the skill does: a share of all they can hold, at the first rank. Tells whether there was enough. */
    public boolean pay(float share) {
        float cost = share * paid();
        if (!CombatQi.canPay(body, cost)) {
            return false;
        }
        CombatQi.spend(body, cost);
        return true;
    }

    /** Gives back what the skill under way cost: it could not be done after all. */
    public void refund() {
        if (cast != null && body instanceof ServerPlayer player && !player.hasInfiniteMaterials()) {
            ReserveQi.rendre(player, cast.skill.cost(body, cast.rank) * ReserveQi.max(player));
        }
    }

    /** To the others: the caster already sees it. */
    private static void show(ServerPlayer caster, CombatCue cue) {
        CombatCuePayload payload = new CombatCuePayload(caster.getId(), cue);
        for (ServerPlayer player : caster.serverLevel().players()) {
            if (player != caster && player.closerThan(caster, SEEN) && player.connection != null && player.connection.hasChannel(payload.type())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public void tick() {
        settles = Math.max(0, settles - 1);
        advance();
        if (wanted == NOTHING) {
            return;
        }
        if (cast(wanted, wantedWay)) {
            wanted = NOTHING;
            if (letGoEarly) {
                letGo();
            }
        } else if (--patience <= 0) {
            wanted = NOTHING;
        }
    }

    /** Ends the gesture, before its time or not. */
    private void stop() {
        Cast over = cast;
        cast = null;
        if (over != null && body instanceof ServerPlayer player) {
            over.skill.effect().end(player);
        }
    }

    /** What it was for is done: they are free at once. On both sides. */
    public void finish() {
        if (cast != null) {
            SkillAction done = cast.action;
            stop();
            if (done != null) {
                Fighter.of(body).giveUp(done);
            }
        }
    }

    private void advance() {
        if (cast == null) {
            return;
        }
        Cast now = cast;
        // broken, thrown or changing weapons: the skill and its Qi are lost
        if (cannotAct() || now.action != null && Fighter.of(body).action() != now.action) {
            if (isHeld() && body instanceof ServerPlayer player) {
                show(player, CombatCue.stay(SkillGesture.STYLE, CombatCue.STANCE));
            }
            stop();
            return;
        }
        int strike = now.gesture.strike();
        if (isHeld() && age == strike) {
            held++;
            boolean goesOn = !(body instanceof ServerPlayer player) || now.skill.effect().hold(player, now.rank, held);
            if (!goesOn && body instanceof ServerPlayer player && player.connection != null && player.connection.hasChannel(LetGoSkillPayload.TYPE)) {
                // their own client believes the key is still held
                PacketDistributor.sendToPlayer(player, LetGoSkillPayload.INSTANCE);
            }
            if (!goesOn || held >= now.gesture.hold().orElseThrow().limit()) {
                letGo();
            }
            return;
        }
        age++;
        int since = age - strike;
        if (since >= 0 && body instanceof ServerPlayer player) {
            now.gesture.goesOn(Fighter.of(body), age);
            boolean served = false;
            if (now.callsBack()) {
                if (since == 0) {
                    now.skill.effect().callBack(player);
                }
            } else if (since == 0) {
                served = now.skill.effect().strike(player, now.rank);
            } else if (now.gesture.hold().filter(hold -> hold.release() == since).isPresent()) {
                served = now.skill.effect().release(player, now.rank);
            } else {
                now.skill.effect().follow(player, now.rank, since);
            }
            if (served) {
                SkillKnowledge.used(player, now.id, now.skill);
            }
        }
        if (age >= now.gesture.length()) {
            stop();
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Time {
        private Time() {
        }

        @SubscribeEvent
        static void onTick(PlayerTickEvent.Post event) {
            event.getEntity().getExistingData(CTDAttachments.SKILL_CASTER).ifPresent(SkillCaster::tick);
        }

        @SubscribeEvent
        static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
            event.getEntity().getExistingData(CTDAttachments.SKILL_CASTER).ifPresent(SkillCaster::stop);
        }

        @SubscribeEvent
        static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            event.getEntity().getExistingData(CTDAttachments.SKILL_CASTER).ifPresent(SkillCaster::stop);
        }
    }
}
