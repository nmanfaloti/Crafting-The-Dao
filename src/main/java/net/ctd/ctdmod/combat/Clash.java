package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.combat.action.ClashAction;
import net.ctd.ctdmod.combat.action.StaggerAction;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.network.ClashPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Two great blows that met: both push on their weapon, in rhythm, until one gives way. On the server only. */
public final class Clash {
    /** Ticks between two beats, and how many there are. */
    public static final int BEAT = 10;
    private static final int BEATS = 4;
    /** So many ahead, it is already won. */
    public static final int WINS = 3;
    /** Ticks around a beat that count for it. */
    private static final int LENIENT = 2;
    /** Ticks before it falls from which a great blow is met by another. One gathered for longer than that is not. */
    private static final int MEETS = 4;
    /** How far aside of where they look the other may be, in degrees. */
    private static final float FACING = 60;
    private static final float COST = 45;
    private static final double RECOIL = 0.7;
    private static final int SPARKS = 12;

    private final Fighter first;
    private final Fighter second;
    private final ClashAction left;
    private final ClashAction right;
    /** How far ahead the first one is. */
    private int lead;
    private boolean over;

    private Clash(Fighter first, Fighter second) {
        this.first = first;
        this.second = second;
        left = new ClashAction(second.body(), this);
        right = new ClashAction(first.body(), this);
    }

    /** Whether a blow meets that of whom it was about to touch. If so, the clash has begun. */
    static boolean meets(Fighter striker, StrikeAction blow, LivingEntity target) {
        Fighter other = Fighter.of(target);
        if (other == null || striker.action() != blow || !isHeavy(striker, blow) || !(other.action() instanceof StrikeAction answer) || !isHeavy(other, answer)
                || answer.age() < answer.profile().from() - MEETS || answer.age() > answer.profile().to() || answer.held() > MEETS || !looksAt(other, striker.body())) {
            return false;
        }
        Clash clash = new Clash(striker, other);
        striker.begin(clash.left);
        other.begin(clash.right);
        clash.tell();
        clash.ring(1.1f);
        return true;
    }

    private static boolean isHeavy(Fighter fighter, StrikeAction blow) {
        CombatStyle rules = fighter.rules();
        return rules != null && rules.isHeavy(blow.profile()) && !fighter.flight().isOn();
    }

    private static boolean looksAt(Fighter fighter, LivingEntity other) {
        Vec3 way = other.position().subtract(fighter.body().position());
        return Math.abs(Mth.wrapDegrees((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90 - fighter.body().getYRot())) <= FACING;
    }

    /** Whether a click this long after the start falls on a beat. */
    public static boolean isOnBeat(int age) {
        int beat = beat(age);
        return beat >= 1 && beat <= BEATS && Math.abs(age - beat * BEAT) <= LENIENT;
    }

    /** The nearest beat, from 1. */
    public static int beat(int age) {
        return Math.round((float) age / BEAT);
    }

    /** Someone pushed: on the beat they gain ground, aside of it they lose some. */
    public void push(ClashAction side, boolean well) {
        if (over) {
            return;
        }
        lead += (side == left ? 1 : -1) * (well ? 1 : -1);
        if (well) {
            ring(1.5f);
        }
        tell();
    }

    /** The time goes with that of the first one. */
    public void tick(ClashAction side) {
        if (over || side != left) {
            return;
        }
        if (first.action() != left || second.action() != right || !first.body().isAlive() || !second.body().isAlive()) {
            finish(false);
        } else if (Math.abs(lead) >= WINS || left.age() > BEATS * BEAT + LENIENT + Math.max(first.late(), second.late())) {
            finish(true);
        }
    }

    private void finish(boolean decided) {
        over = true;
        tell();
        first.giveUp(left);
        second.giveUp(right);
        if (!decided) {
            return;
        }
        if (lead <= 0) {
            giveWay(first, second, lead < 0);
        }
        if (lead >= 0) {
            giveWay(second, first, lead > 0);
        }
        Impact.GREAT_BLOW.tell(first.body(), second.body());
        ring(0.8f);
    }

    /** One gives way before the other. @param lost whether they were beaten, and not only pushed */
    private void giveWay(Fighter loser, Fighter winner, boolean lost) {
        LivingEntity body = loser.body();
        if (lost && loser.losePosture(COST)) {
            Deeds.tell(winner.body(), Deed.BREAK, body);
            Impact.BREAK.tell(winner.body(), body);
        }
        Vec3 way = body.position().subtract(winner.body().position()).multiply(1, 0, 1).normalize();
        Aftermath.fling(body, way.scale(RECOIL).add(0, body.getDeltaMovement().y, 0));
        if (!(body instanceof Player) && !loser.isBroken()) {
            loser.begin(new StaggerAction());
        }
    }

    private void tell() {
        tell(first, second, left.age(), lead);
        tell(second, first, right.age(), -lead);
    }

    private void tell(Fighter fighter, Fighter other, int age, int lead) {
        if (fighter.body() instanceof ServerPlayer player && player.connection != null && player.connection.hasChannel(ClashPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new ClashPayload(other.body().getId(), age, lead, over));
        }
    }

    private void ring(float pitch) {
        Vec3 at = first.body().getEyePosition().add(second.body().getEyePosition()).scale(0.5).subtract(0, 0.2, 0);
        ServerLevel level = (ServerLevel) first.body().level();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, first.body().getSoundSource(), 0.35f, pitch);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, SPARKS, 0.1, 0.1, 0.1, 0.4);
    }
}
