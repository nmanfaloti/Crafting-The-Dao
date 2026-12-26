package net.ctd.ctdmod.formation.build;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** Places the missing corners of a formation from the inventory of its owner, where the preview shows them. */
public final class CornerPlacer {
    private static final String MESSAGE = "message.ctdmod.formation.corners.";

    private CornerPlacer() {
    }

    /** Places what can be, and tells the player what is still missing. */
    public static void place(FormationRunner formation, ServerPlayer player) {
        Optional<FormationShape> shape = formation.missingShape();
        if (shape.isEmpty()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        FormationSupport support = formation.support();
        CornerSupply supply = CornerSupply.of(support);
        List<BlockPos> missing = shape.get().corners().stream()
                .filter(corner -> !level.isLoaded(corner) || !support.isCorner(level.getBlockState(corner))).toList();
        int placed = 0;
        int blocked = 0;
        for (BlockPos corner : missing) {
            ItemStack source = supply.find(player);
            if (source.isEmpty() && !player.hasInfiniteMaterials()) {
                break;
            }
            if (placeOne(level, player, support.cornerState(), corner, source)) {
                supply.use(source, player, corner);
                placed++;
            } else {
                blocked++;
            }
        }
        FormationRunner.tell(player, result(supply, placed, blocked, missing.size() - placed - blocked));
    }

    /** Follows the same rules as a player who places the block by hand. */
    private static boolean placeOne(ServerLevel level, ServerPlayer player, BlockState corner, BlockPos pos,
            ItemStack source) {
        if (!level.isLoaded(pos) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, Direction.UP, source)
                || !level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()
                || !corner.canSurvive(level, pos) || !level.isUnobstructed(corner, pos, CollisionContext.of(player))) {
            return false;
        }
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        if (!level.setBlockAndUpdate(pos, corner)) {
            return false;
        }
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore();
            return false;
        }
        return true;
    }

    private static Component result(CornerSupply supply, int placed, int blocked, int lacking) {
        if (blocked == 0 && lacking == 0) {
            return Component.translatable(MESSAGE + "done");
        }
        MutableComponent message = Component.translatable(MESSAGE + "placed", placed);
        if (blocked > 0) {
            message.append(Component.translatable(MESSAGE + "blocked", blocked));
        }
        if (lacking > 0) {
            message.append(Component.translatable(MESSAGE + "lacking." + supply.getSerializedName(), lacking));
        }
        return message;
    }
}
