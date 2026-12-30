package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Weaves banners, like the loom of the game. */
public record Weaving() implements Role {
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
            player.openMenu(new SimpleMenuProvider((id, inventory, weaver) -> new LoomMenu(id, inventory, access) {
                /** The game only knows its own loom. */
                @Override
                public boolean stillValid(Player player) {
                    return stillValid(access, player, state.getBlock());
                }
            }, state.getBlock().getName()));
            player.awardStat(Stats.INTERACT_WITH_LOOM);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
