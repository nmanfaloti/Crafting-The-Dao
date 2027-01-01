package net.ctd.ctdmod.village.murim.post;

import java.util.EnumSet;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.folk.Newcomers;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;

/** A disciple who fell in a cave or in deep water does not stay there: they come back by a street, if nobody sees them do it. */
public final class ClimbOutGoal extends Goal {
    private static final int LOOKS = 20;
    /** After so many looks in a row. */
    private static final int LONG = 10;
    /** Under the ground from this deep, in blocks. */
    private static final int DEEP = 3;

    private final WanderingCultivator one;
    private int looks;
    private int next;

    public ClimbOutGoal(WanderingCultivator one) {
        this.one = one;
        setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (one.tickCount < next) {
            return false;
        }
        next = one.tickCount + LOOKS;
        looks = Villages.of(one).filter(this::isSunk).isPresent() ? looks + 1 : 0;
        return looks >= LONG;
    }

    private boolean isSunk(Village village) {
        BlockPos at = one.blockPosition();
        return one.isInWater() || village.houses().stream().allMatch(house -> house.distance(at) > 0 || at.getY() <= house.ground() - DEEP)
                && one.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - at.getY() >= DEEP;
    }

    @Override
    public void start() {
        ServerLevel level = (ServerLevel) one.level();
        int unseen = VillageLife.of(level.registryAccess()).newcomers().unseen();
        if (Newcomers.isUnseen(level, one.blockPosition(), unseen)) {
            Villages.of(one).flatMap(village -> Newcomers.unseen(level, village, unseen)).ifPresent(at -> {
                one.getNavigation().stop();
                one.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                looks = 0;
            });
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
