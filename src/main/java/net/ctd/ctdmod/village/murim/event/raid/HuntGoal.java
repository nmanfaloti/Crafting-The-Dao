package net.ctd.ctdmod.village.murim.event.raid;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.post.Pursuit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** They fight the disciples, and those who come for the people go for them too. */
final class HuntGoal extends Goal {
    /** They notice them from this near, in blocks, and let them go from farther. */
    private static final double SEES = 16;
    private static final double CHASES = 28;

    private final WanderingCultivator one;
    @Nullable
    private LivingEntity prey;
    private final Pursuit pursuit;

    HuntGoal(WanderingCultivator one) {
        this.one = one;
        pursuit = new Pursuit(one);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    /** The nearest of those whom this one came for. */
    static Optional<LivingEntity> prey(WanderingCultivator one, Predicate<LivingEntity> which) {
        ServerLevel level = (ServerLevel) one.level();
        Optional<Raid> raid = Raids.of(one).filter(now -> !now.isOver());
        boolean huntsAll = raid.flatMap(now -> now.rules(level)).filter(rules -> rules.aim() == RaidRules.Aim.PEOPLE).isPresent();
        return raid.flatMap(now -> Raids.village(level, one.getData(CTDAttachments.RAIDER)))
                .flatMap(village -> Stream.<LivingEntity>concat(village.members(level).stream(), huntsAll ? village.residents(level).stream() : Stream.empty())
                        .filter(other -> other.isAlive() && which.test(other) && one.canAttack(other)).min(Comparator.comparingDouble(other -> other.distanceToSqr(one))));
    }

    @Override
    public boolean canUse() {
        if (one.getTarget() != null) {
            return false;
        }
        prey = prey(one, other -> other.distanceToSqr(one) < SEES * SEES && !pursuit.isLost(other)).orElse(null);
        return prey != null;
    }

    @Override
    public void start() {
        one.setTarget(prey);
        pursuit.begin(prey);
    }

    @Override
    public boolean canContinueToUse() {
        return prey != null && prey.isAlive() && one.getTarget() == prey && !pursuit.isVain(prey) && prey.distanceToSqr(one) < CHASES * CHASES;
    }

    @Override
    public void stop() {
        if (one.getTarget() == prey) {
            one.setTarget(null);
        }
        prey = null;
    }
}
