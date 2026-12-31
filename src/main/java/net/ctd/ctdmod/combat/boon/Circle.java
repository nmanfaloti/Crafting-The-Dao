package net.ctd.ctdmod.combat.boon;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatSync;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.CombatInput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The circle without an end: nothing that is given in it goes in. When it opens, a wave gives it all back, the higher and the farther the more it took. */
public final class Circle extends Boon {
    public static final String KEY = "circle";
    /** How far the wave goes, in blocks: alone, for each blow it gives back, and at most. */
    private static final float SIZE = 5;
    private static final float MORE = 0.6f;
    private static final float LARGEST = 11;
    /** Blocks per tick. */
    public static final float SPEED = 0.8f;
    /** Over the ground, in blocks: a jump goes over it. */
    private static final double HIGH = 1;
    private static final double SEEN = 3;

    private final CircleProfile profile;
    private int taken;

    Circle(CircleProfile profile) {
        super(KEY, profile.ticks());
        this.profile = profile;
    }

    public static float size(int taken) {
        return Math.min(LARGEST, SIZE + MORE * taken);
    }

    @Override
    public int charge() {
        return taken;
    }

    @Override
    public boolean absorbs(Incoming blow) {
        return left() > 0 && blow.stoppable() && blow.signal() != Signal.GOLD;
    }

    @Override
    public void absorbed(Fighter fighter, Incoming blow) {
        taken = Math.min(profile.most(), taken + profile.gains());
        Deeds.tell(fighter.body(), Deed.DEFLECT, blow.attacker());
        CombatSync.boon(fighter, this);
    }

    @Override
    protected void ends(Fighter fighter) {
        if (decides(fighter) && !fighter.isBroken()) {
            Loose.add(new Wave(fighter));
        }
    }

    @Override
    public boolean stands() {
        return left() > 0;
    }

    @Override
    public boolean takes(Fighter fighter, CombatInput input) {
        return input == CombatInput.TECHNIQUE && left() > 0;
    }

    private final class Wave implements Loose.Thing {
        private final Fighter fighter;
        private final ServerLevel level;
        private final Vec3 middle;
        private final StrikeAction blow;
        /** Those it has passed, touched or not. */
        private final Set<Entity> passed = new HashSet<>();
        private float open;

        private Wave(Fighter fighter) {
            this.fighter = fighter;
            level = (ServerLevel) fighter.body().level();
            middle = fighter.body().position();
            float power = 1 + profile.power() * taken;
            blow = StrikeAction.sudden(profile.back(), Signal.GOLD).flying(power, power).asTremor();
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
            open = Math.min(size(taken), open + SPEED);
            for (LivingEntity target : Blows.around(fighter, middle, open, SEEN)) {
                if (passed.add(target) && target.getY() - middle.y < HIGH) {
                    Blows.shoot(fighter, blow, target);
                }
            }
            return open < size(taken);
        }
    }
}
