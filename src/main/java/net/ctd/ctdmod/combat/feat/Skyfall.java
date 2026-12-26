package net.ctd.ctdmod.combat.feat;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SkyfallPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What was shot at the sky, until it has fallen. */
final class Skyfall implements Loose.Thing {
    /** How far it is told, and how far above the ground it still touches, in blocks. */
    private static final double SEEN = 160;
    private static final double HIGH = 6;

    private final Fighter fighter;
    private final StrikeAction blow;
    private final SkyfallFeat feat;
    private final ServerLevel level;
    @Nullable
    private final LivingEntity target;
    /** Which one it is, and how far from the one in the middle. */
    private final int column;
    private final Vec3 aside;
    private final int rains;
    private Vec3 place;
    private int age;

    Skyfall(Fighter fighter, StrikeAction blow, SkyfallFeat feat, int column) {
        this.fighter = fighter;
        this.blow = blow;
        this.feat = feat;
        level = (ServerLevel) fighter.body().level();
        this.column = column;
        aside = fighter.heading(90).scale((column % 2 == 0 ? -1 : 1) * ((column + 1) / 2) * feat.apart());
        rains = column == 0 ? feat.rains() : 0;
        LivingEntity seen = Aim.target(fighter, feat.range());
        target = seen != null ? seen : fighter.sighted(feat.range());
        place = beside(Aim.ground(fighter, feat.range()));
        tell();
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (fighter.body().level() != level || !fighter.body().isAlive()) {
            return false;
        }
        if (age < feat.delay() - feat.locks() && target != null && target.isAlive() && target.level() == level) {
            place = beside(Aim.floor(target, target.position().add(0, 0.5, 0)));
        } else if (age == feat.delay() - feat.locks()) {
            tell();
        }
        int since = age++ - feat.delay();
        if (since == 0) {
            Blows.around(fighter, place, feat.radius(), HIGH).forEach(enemy -> Blows.shoot(fighter, blow.flying(1, 1), enemy));
        } else if (since > 0 && rains > 0 && since % feat.every() == 0) {
            Blows.around(fighter, place, feat.rain(), HIGH).forEach(enemy -> Blows.shoot(fighter, blow.flying(feat.posture(), feat.force()), enemy));
        }
        return since < rains * feat.every();
    }

    private Vec3 beside(Vec3 middle) {
        return column == 0 ? middle : Aim.floor(fighter.body(), middle.add(aside).add(0, 0.5, 0));
    }

    private void tell() {
        CTDNetworking.sendNear(level, place, SEEN, new SkyfallPayload(fighter.body().getId(), target == null ? SkyfallPayload.NOBODY : target.getId(), place, feat.delay() - age, feat.locks(), feat.radius(),
                rains > 0 ? feat.rain() : feat.radius(), rains * feat.every(), column, aside));
    }
}
