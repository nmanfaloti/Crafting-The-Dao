package net.ctd.ctdmod.village.murim.post;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** A disciple fights what threatens their village, but does not go far from it. */
public final class DefendGoal extends Goal {
    private final WanderingCultivator one;
    @Nullable
    private LivingEntity foe;
    private final Pursuit pursuit;

    public DefendGoal(WanderingCultivator one) {
        this.one = one;
        pursuit = new Pursuit(one);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        Optional<Village> village = Villages.of(one);
        if (one.getTarget() != null || village.isEmpty() || village.get().watch().foes().isEmpty()) {
            return false;
        }
        double hears = rules().hears();
        foe = village.get().watch().foes().stream().filter(other -> other.isAlive() && !pursuit.isLost(other) && other.distanceToSqr(one) < hears * hears && one.canAttack(other) && isIn(village.get(), other) && !isBehindWalls(village.get(), other))
                .min(Comparator.comparingDouble(other -> other.distanceToSqr(one))).orElse(null);
        return foe != null;
    }

    @Override
    public void start() {
        one.setTarget(foe);
        pursuit.begin(foe);
    }

    @Override
    public boolean canContinueToUse() {
        return foe != null && foe.isAlive() && one.getTarget() == foe && !pursuit.isVain(foe) && Villages.of(one).filter(village -> isIn(village, foe) && village.watch().foes().contains(foe) && !isBehindWalls(village, foe)).isPresent();
    }

    private boolean isIn(Village village, LivingEntity other) {
        int far = rules().chases();
        BlockPos at = other.blockPosition();
        return village.bounds().filter(box -> at.getX() >= box.minX() - far && at.getX() <= box.maxX() + far && at.getZ() >= box.minZ() - far && at.getZ() <= box.maxZ() + far).isPresent();
    }

    /** Those one rallies against: one goes to the gate first. */
    private boolean isBehindWalls(Village village, LivingEntity other) {
        return other.hasData(CTDAttachments.RAIDER) && Posts.gate(village, one.blockPosition(), other.blockPosition()).isPresent();
    }

    private VillageLife.Defense rules() {
        return VillageLife.of(one.registryAccess()).defense();
    }

    @Override
    public void stop() {
        if (one.getTarget() == foe) {
            one.setTarget(null);
        }
        foe = null;
    }
}
