package net.ctd.ctdmod.garden;

import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the herbs around another do to it. One whose element feeds its own helps it, one whose element defeats its own harms it.
 * A sprout does neither.
 *
 * @param helping how many help
 * @param harming how many harm
 */
public record Neighbours(int helping, int harming) {
    public static Neighbours of(BlockGetter level, BlockPos pos, ForgeElement element) {
        int helping = 0;
        int harming = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            BlockState state = level.getBlockState(near);
            if (!near.equals(pos) && state.getBlock() instanceof HerbBlock herb && HerbBlock.years(state) >= HerbStage.YOUNG.years()) {
                helping += herb.element().feeds() == element ? 1 : 0;
                harming += herb.element().defeats() == element ? 1 : 0;
            }
        }
        return new Neighbours(helping, harming);
    }

    float speed() {
        return (1 + GardenSettings.HELP * Math.min(GardenSettings.COUNTED, helping)) * (1 - GardenSettings.HARM * Math.min(GardenSettings.COUNTED, harming));
    }
}
