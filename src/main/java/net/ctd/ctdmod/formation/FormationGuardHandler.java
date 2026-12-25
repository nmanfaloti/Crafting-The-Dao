package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.journal.FormationEventKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import java.util.List;

/**
 * Applies {@link FormationGuard} to what breaks blocks. The time a player takes, water and pistons are in the mixins of
 * the game.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationGuardHandler {
    private FormationGuardHandler() {
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> FormationGuard.isProtected(event.getLevel(), pos));
    }

    /** The bosses that break what they go through. */
    @SubscribeEvent
    public static void onMobBreaking(LivingDestroyBlockEvent event) {
        if (FormationGuard.isProtected(event.getEntity().level(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    /** A protected rune stays when something else takes its floor away, but a player who broke the floor breaks it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBroken(BlockEvent.BreakEvent event) {
        BlockPos above = event.getPos().above();
        if (event.getLevel() instanceof Level level && FormationGuard.isProtected(level, event.getPos())
                && level.getBlockState(above).getBlock() instanceof FormationRuneBlock) {
            level.destroyBlock(above, true, event.getPlayer());
        }
    }

    /** Tells an owner that another player broke a corner, or the floor under it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCornerBroken(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        for (ActiveFormation formation : FormationGuard.protecting(event.getLevel(), event.getPos())) {
            List<BlockPos> corners = formation.shape().corners();
            if (!formation.canBeUsedBy(player)
                    && (corners.contains(event.getPos()) || corners.contains(event.getPos().above()))) {
                OwnerAlert.tellEvent(formation, FormationEventKind.CORNER_BROKEN, player.getGameProfile().getName());
            }
        }
    }

    @SubscribeEvent
    public static void onAttack(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide() && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
            FormationGuard.protecting(event.getLevel(), event.getPos()).stream()
                    .filter(formation -> FormationFriends.isStranger(formation, event.getEntity()))
                    .forEach(formation -> OwnerAlert.tellAttack(formation, event.getEntity()));
        }
    }
}
