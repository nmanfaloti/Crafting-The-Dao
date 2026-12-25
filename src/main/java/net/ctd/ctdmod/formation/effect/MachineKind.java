package net.ctd.ctdmod.formation.effect;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** The machines whose speed runes can change on its own. */
enum MachineKind {
    BREWING_STAND(RuneValues.BREWING_SPEED),
    HOPPER(RuneValues.HOPPER_SPEED),
    OTHER(null);

    @Nullable
    private final ResourceLocation speed;

    MachineKind(@Nullable ResourceLocation speed) {
        this.speed = speed;
    }

    static MachineKind of(BlockEntity machine) {
        if (machine instanceof BrewingStandBlockEntity) {
            return BREWING_STAND;
        }
        return machine instanceof HopperBlockEntity ? HOPPER : OTHER;
    }

    /** What the runes multiply the speed of these machines by, on top of the one of all the machines. */
    float factorOf(ActiveRunes runes) {
        return speed == null ? 1 : runes.change(speed, 1, 1);
    }
}
