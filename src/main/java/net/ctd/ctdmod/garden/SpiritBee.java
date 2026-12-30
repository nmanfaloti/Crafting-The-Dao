package net.ctd.ctdmod.garden;

import java.util.EnumSet;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A bee awakened by a {@link SpiritHiveBlock}. Before it goes home, it brings the pollen it gathered to an herb that can cross. */
public class SpiritBee extends Bee {
    /** Whether the pollen it has now was already brought somewhere, or had nowhere to go. */
    private boolean delivered;

    public SpiritBee(EntityType<? extends SpiritBee> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new CrossGoal());
    }

    @Override
    public SpiritBee getBreedOffspring(ServerLevel level, AgeableMob other) {
        return CTDGarden.SPIRIT_BEE.get().create(level);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!hasNectar()) {
            delivered = false;
        }
    }

    public boolean delivered() {
        return delivered;
    }

    /** Pollen falls behind it as it flies. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && hasNectar() && random.nextInt(3) == 0) {
            level().addParticle(CTDParticles.HERB_MOTE.get(), getRandomX(0.4), getY(0.3), getRandomZ(0.4), 0, 0, 0);
        }
    }

    /** The herb its pollen comes from. */
    private BlockState pollen() {
        return hasSavedFlowerPos() ? level().getBlockState(getSavedFlowerPos()) : Blocks.AIR.defaultBlockState();
    }

    private class CrossGoal extends Goal {
        private static final int LONGEST = 400;
        private static final int HOVER = 60;
        private static final double CLOSE = 1.2;
        private BlockPos herb;
        private int time;
        private int hovered;

        CrossGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (delivered || !hasNectar() || isAngry()) {
                return false;
            }
            herb = Crossing.mate(level(), blockPosition(), pollen()).orElse(null);
            delivered = herb == null;
            return !delivered;
        }

        @Override
        public boolean canContinueToUse() {
            return !delivered && hasNectar() && !isAngry() && Crossing.of(pollen(), level().getBlockState(herb)).isPresent();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            hovered = 0;
        }

        @Override
        public void stop() {
            delivered = true;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Vec3 over = Vec3.atBottomCenterOf(herb).add(0, 0.7, 0);
            if (position().distanceTo(over) > CLOSE) {
                if (time % 10 == 0) {
                    getNavigation().moveTo(over.x, over.y, over.z, 1.2);
                }
            } else {
                getMoveControl().setWantedPosition(over.x, over.y, over.z, 0.35);
                getLookControl().setLookAt(over.x, over.y - 0.4, over.z);
                if (hovered++ == 0) {
                    playSound(SoundEvents.BEE_POLLINATE, 1, 1.2f);
                }
                if (hovered > HOVER) {
                    Crossing.pollinate((ServerLevel) level(), herb, pollen(), random);
                    delivered = true;
                }
            }
            if (++time > LONGEST) {
                delivered = true;
            }
        }
    }
}
