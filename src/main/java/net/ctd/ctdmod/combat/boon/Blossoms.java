package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.BlossomPayload;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Their body is but petals for a moment: it strikes someone from side after side, and is there again behind them. */
public final class Blossoms extends Boon {
    public static final String KEY = "blossoms";
    /** From a side to the next one: a star around whom they strike, in degrees. */
    private static final float STAR = 144;
    /** How far from them each blow comes, and where they are again, in blocks. */
    private static final double FROM = 4;
    private static final double BEHIND = 2;
    private static final double SEEN = 64;

    private final BlossomsProfile profile;
    private int age;
    private int given;
    @Nullable
    private LivingEntity prey;

    Blossoms(BlossomsProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    @Override
    public boolean isAway() {
        return left() > 0;
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }

    @Override
    protected void tick(Fighter fighter) {
        if (!decides(fighter) || left() <= 0) {
            return;
        }
        age++;
        if (age < profile.first() || (age - profile.first()) % profile.every() != 0 || given >= profile.count()) {
            return;
        }
        LivingEntity body = fighter.body();
        if (prey == null || !prey.isAlive() || prey.level() != body.level()) {
            LivingEntity meant = fighter.sighted(profile.reach());
            prey = meant != null && Blows.mayHit(body, meant) ? meant : Blows.enemies(fighter, profile.reach()).stream().findFirst().orElse(null);
        }
        if (prey == null) {
            cut(fighter);
            return;
        }
        boolean last = ++given == profile.count();
        Vec3 off = body.position().subtract(prey.position()).multiply(1, 0, 1);
        Vec3 way = (off.lengthSqr() < 1e-4 ? fighter.ahead().reverse() : off.normalize()).yRot((given - 1) * STAR * Mth.DEG_TO_RAD);
        Vec3 heart = prey.position().add(0, prey.getBbHeight() * 0.6, 0);
        CTDNetworking.sendNear((ServerLevel) body.level(), heart, SEEN, new BlossomPayload(body.getId(), heart.add(way.scale(FROM)), heart, last));
        Blows.cut(fighter, StrikeAction.sudden(last ? profile.last() : profile.cut(), Signal.GOLD), prey);
    }

    @Override
    protected void ends(Fighter fighter) {
        if (!decides(fighter) || prey == null || !prey.isAlive()) {
            return;
        }
        LivingEntity body = fighter.body();
        Vec3 off = prey.position().subtract(body.position()).multiply(1, 0, 1);
        Vec3 way = off.lengthSqr() < 1e-4 ? fighter.ahead() : off.normalize();
        Reappear.near(body, prey.position().add(way.scale(BEHIND)), prey.position(), way.reverse());
    }
}
