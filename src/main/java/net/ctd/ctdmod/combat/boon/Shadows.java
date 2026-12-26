package net.ctd.ctdmod.combat.boon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.ShadowPayload;
import net.ctd.ctdmod.network.ShadowsFallPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Each blow that goes in leaves a shadow of whoever gives it, still, in the pose of that blow, somewhere around the one it struck. When the
 * time is over, or as soon as it is asked, all of them strike at the same instant.
 */
public final class Shadows extends Boon {
    public static final String KEY = "shadows";
    /** Where each of them stands around the one it was left for, in degrees from who strikes: never before their eyes. */
    private static final int[] PLACES = {180, 90, -90, 135, -135, 45, -45};
    /** How far from them, in blocks. */
    private static final double NEAR = 1.9;
    private static final double SEEN = 64;
    /** Ticks a creature gathers its gesture for, to be seen. */
    private static final int ANNOUNCED = 10;
    /** Ticks it may wait for a movement under way before it is lost. */
    private static final int WAITS = 60;

    private final ShadowsProfile profile;
    /** On the server, whom each was left for. */
    private final List<LivingEntity> prey = new ArrayList<>();
    /** How many there are; all that a client knows of them here. */
    private int count;
    private boolean sent;
    /** Ticks before they strike, once sent. */
    private int falls;
    private int waited;

    Shadows(ShadowsProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    @Override
    public int charge() {
        return count;
    }

    /** The client of who leaves them is told of one more. */
    public void add() {
        count++;
    }

    @Override
    public void landed(Fighter fighter, StrikeAction blow, LivingEntity target) {
        if (left() <= 0 || count >= profile.most()) {
            return;
        }
        LivingEntity body = fighter.body();
        Vec3 away = body.position().subtract(target.position()).multiply(1, 0, 1);
        Vec3 way = (away.lengthSqr() < 1e-4 ? fighter.ahead().reverse() : away.normalize()).yRot(PLACES[count % PLACES.length] * Mth.DEG_TO_RAD);
        float yaw = (float) (Mth.atan2(-way.z, -way.x) * Mth.RAD_TO_DEG) - 90;
        prey.add(target);
        count++;
        CTDNetworking.sendNear((ServerLevel) body.level(), body.position(), SEEN,
                new ShadowPayload(body.getId(), target.getId(), fighter.style() + "/" + blow.profile().movement(), target.position().add(way.scale(NEAR)), yaw));
        CombatSync.boon(fighter, this);
    }

    /** The key that called them sends them. */
    @Override
    public boolean takes(Fighter fighter, CombatInput input) {
        if (input != CombatInput.SECRET || left() <= 0) {
            return false;
        }
        if (count > 0) {
            cut(fighter);
        }
        return true;
    }

    @Override
    protected void tick(Fighter fighter) {
        if (left() > 0) {
            return;
        }
        if (sent) {
            if (falls > 0 && --falls == 0 && decides(fighter)) {
                strike(fighter);
            }
        } else if (count == 0) {
            sent = true;
        } else if (fighter.action() == null || fighter.action().yields(CombatInput.SECRET)) {
            send(fighter);
        } else {
            waited++;
        }
    }

    private void send(Fighter fighter) {
        LivingEntity body = fighter.body();
        int announced = body instanceof Player ? 0 : ANNOUNCED;
        sent = true;
        falls = announced + profile.finale().strike();
        fighter.beginTechnique(profile.finale(), announced);
        if (decides(fighter)) {
            CTDNetworking.sendNear((ServerLevel) body.level(), body.position(), SEEN, new ShadowsFallPayload(body.getId(), falls));
        }
    }

    private void strike(Fighter fighter) {
        LivingEntity other = Blows.enemies(fighter, profile.reach()).stream().findFirst().orElse(null);
        prey.stream().map(target -> target.isAlive() && target.level() == fighter.body().level() ? target : other).filter(Objects::nonNull)
                .collect(Collectors.groupingBy(target -> target, Collectors.counting()))
                .forEach((target, many) -> Blows.cut(fighter, StrikeAction.sudden(shared((float) many / profile.most()), Signal.GOLD), target));
    }

    private StrikeProfile shared(float part) {
        return profile.cut().with(profile.cut().posture() * part, profile.cut().force() * part);
    }

    @Override
    public boolean isOver() {
        return super.isOver() && (sent && falls <= 0 || waited > WAITS);
    }
}
