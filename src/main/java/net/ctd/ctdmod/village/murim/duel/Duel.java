package net.ctd.ctdmod.village.murim.duel;

import java.util.Comparator;
import net.ctd.ctdmod.village.murim.folk.Rooms;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.notable.Notables;
import net.ctd.ctdmod.village.murim.post.Posts;
import net.ctd.ctdmod.village.murim.talk.Acquaintances;
import net.ctd.ctdmod.village.murim.talk.Talks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.phys.AABB;

/** A friendly one, between a player and a member of the sect of a village. Nobody dies of it. */
final class Duel {
    private enum Stage {
        /** They come to the court. */
        MEETING,
        COUNTING,
        FIGHTING,
        /** For a moment they still cannot hurt each other: a blow may be on its way. */
        OVER
    }

    private static final int SECOND = 20;
    private static final int CALM = 60;
    /** How near its middle the rival waits. */
    private static final double THERE = 2;
    private static final double SPEED = 0.9;
    /** Around the places where people stand in the court. */
    private static final int EDGE = 3;
    private static final double WATCHED = 24;
    /** How far from its edge people look on, and how long the two wait for them to go there, in ticks. */
    private static final int ASIDE = 3;
    private static final int CLEARING = 100;

    private final ServerLevel level;
    private final Village village;
    private final WanderingCultivator rival;
    private final ServerPlayer player;
    private final DuelRules rules;
    private final BlockPos middle;
    private final AABB court;
    private final List<BlockPos> around;
    private Stage stage = Stage.MEETING;
    private int time;
    @Nullable
    private LivingEntity loser;
    private boolean isBroken;

    /** @param places those of the court */
    Duel(ServerLevel level, Village village, WanderingCultivator rival, ServerPlayer player, DuelRules rules, List<BlockPos> places) {
        this.level = level;
        this.village = village;
        this.rival = rival;
        this.player = player;
        this.rules = rules;
        middle = places.get(places.size() / 2);
        court = places.stream().map(AABB::new).reduce(AABB::minmax).orElseThrow().inflate(EDGE);
        around = around();
        rival.stopRiding();
        say("duel.ctdmod.meet");
    }

    /** Where one can stand to look on. */
    private List<BlockPos> around() {
        AABB wide = court.inflate(ASIDE, 0, ASIDE);
        return BlockPos.betweenClosedStream(BlockPos.containing(wide.minX, middle.getY(), wide.minZ), BlockPos.containing(wide.maxX - 1, middle.getY(), wide.maxZ - 1))
                .filter(at -> !isIn(at) && Rooms.isRoom(level, at)).map(BlockPos::immutable).toList();
    }

    /** Whether it is where they fight. */
    boolean isIn(BlockPos at) {
        return court.contains(at.getCenter());
    }

    /** Where someone whose place is in the court goes until the end. */
    BlockPos aside(BlockPos place) {
        return around.stream().min(Comparator.comparingDouble(at -> at.distSqr(place))).orElse(place);
    }

    /** People of the village who are still in the way. */
    private List<PathfinderMob> crowd() {
        return level.getEntitiesOfClass(PathfinderMob.class, court, one -> one != rival && Villages.enrolled(one).isPresent());
    }

    /** Disciples go by themselves: see OnDutyGoal. */
    private void clear() {
        crowd().stream().filter(Villager.class::isInstance).forEach(one -> one.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(aside(one.blockPosition()), (float) SPEED, 0)));
    }

    Village village() {
        return village;
    }

    boolean has(LivingEntity one) {
        return one == rival || one == player;
    }

    /** From the first blow until they are healed: another one may come right after the last. */
    boolean spares() {
        return stage == Stage.FIGHTING;
    }

    boolean isFight() {
        return stage == Stage.FIGHTING && loser == null && !isBroken;
    }

    boolean isBetween(LivingEntity one, @Nullable LivingEntity other) {
        return other != null && one != other && has(one) && has(other);
    }

    float left() {
        return rules.left();
    }

    void lose(LivingEntity one) {
        if (loser == null && !isBroken) {
            loser = one;
        }
    }

    /** Someone else came in, and it was no game: nobody wins. */
    void interrupt() {
        isBroken = true;
    }

    /** @return whether it goes on */
    boolean tick() {
        time++;
        if (stage == Stage.OVER) {
            return time < CALM;
        }
        if (!rival.isAlive() || rival.isRemoved() || !player.isAlive() || player.isRemoved() || player.hasDisconnected() || player.level() != level) {
            stop();
            return false;
        }
        if (isBroken || !village.watch().foes().isEmpty()) {
            say("duel.ctdmod.interrupted");
            return over();
        }
        if (loser == null && stage != Stage.MEETING && !court.inflate(rules.leaves()).contains(player.position())) {
            say("duel.ctdmod.left");
            if (stage == Stage.COUNTING) {
                return over();
            }
            loser = player;
        }
        if (loser != null) {
            finish();
            return over();
        }
        level.getEntitiesOfClass(WanderingCultivator.class, court.inflate(WATCHED / 2), one -> one != rival && one.getTarget() == null && !one.isSleeping()).forEach(one -> one.getLookControl().setLookAt(player));
        if (time % SECOND == 0) {
            clear();
        }
        switch (stage) {
            case MEETING -> meet();
            case COUNTING -> count();
            default -> fight();
        }
        return true;
    }

    private void meet() {
        boolean isThere = middle.closerToCenterThan(rival.position(), THERE);
        if (isThere && court.contains(player.position()) && (time >= CLEARING || around.isEmpty() || crowd().isEmpty())) {
            stage = Stage.COUNTING;
            time = 0;
            count();
        } else if (time >= rules.meets()) {
            say("duel.ctdmod.too_long");
            over();
        } else if (!isThere && time % SECOND == 1) {
            rival.getNavigation().moveTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, SPEED);
        } else if (isThere) {
            face();
        }
    }

    private void count() {
        face();
        int left = rules.counts() - time;
        if (left <= 0) {
            title(Component.translatable("duel.ctdmod.begin"), 1.6f);
            stage = Stage.FIGHTING;
            time = 0;
        } else if (left % SECOND == 0) {
            title(Component.literal(String.valueOf(left / SECOND)), 1);
        }
    }

    private void face() {
        rival.getNavigation().stop();
        rival.lookAt(player, 30, 30);
        rival.getLookControl().setLookAt(player);
    }

    private void fight() {
        if (rival.getTarget() != player) {
            rival.setTarget(player);
        }
    }

    private void finish() {
        boolean isWon = loser == rival;
        Acquaintances known = Acquaintances.of(rival).rest(level.getGameTime() + rules.rests());
        rival.setData(CTDAttachments.ACQUAINTANCES, isWon ? known.respect(player.getUUID()) : known);
        title(Component.translatable(isWon ? "duel.ctdmod.won" : "duel.ctdmod.lost"), 0.8f);
        say(isWon ? "duel.ctdmod.beaten" : "duel.ctdmod.winner");
        heal(rival);
        heal(player);
        Talks.salute(rival);
    }

    private static void heal(LivingEntity one) {
        one.clearFire();
        List.copyOf(one.getActiveEffects()).stream().map(MobEffectInstance::getEffect).filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).forEach(one::removeEffect);
        one.setHealth(one.getMaxHealth());
        one.fallDistance = 0;
    }

    private boolean over() {
        stop();
        stage = Stage.OVER;
        time = 0;
        return true;
    }

    /** They bear no grudge: the goals of the game would take the fight up again. */
    void stop() {
        rival.targetSelector.getAvailableGoals().forEach(WrappedGoal::stop);
        rival.setTarget(null);
        rival.setLastHurtByMob(null);
        rival.getNavigation().stop();
    }

    private void title(Component text, float pitch) {
        if (player.connection != null) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 16, 6));
            player.connection.send(new ClientboundSetTitleTextPacket(text));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, 1, pitch);
    }

    /** By the rival. */
    private void say(String text) {
        player.displayClientMessage(Component.translatable("duel.ctdmod.says", Notables.name(level, rival), Component.translatable(text, player.getDisplayName())), false);
    }

    static Optional<List<BlockPos>> court(ServerLevel level, Village village) {
        return Posts.dojo(village).map(dojo -> village.watch().rooms(level, dojo).court()).filter(places -> !places.isEmpty());
    }
}
