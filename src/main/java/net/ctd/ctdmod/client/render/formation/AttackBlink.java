package net.ctd.ctdmod.client.render.formation;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Makes the light of a block of a formation blink while a player breaks it, or the block under it. */
final class AttackBlink {
    private static final int BLINK_TICKS = 4;

    private AttackBlink() {}

    /** Whether its light is out now. */
    static boolean isOut(BlockEntity part) {
        return part.getLevel().getGameTime() / BLINK_TICKS % 2 == 1 && isAttacked(part);
    }

    /** Whether a player breaks it now, or the block under it. */
    static boolean isAttacked(BlockEntity part) {
        return isBeingBroken(part.getBlockPos()) || isBeingBroken(part.getBlockPos().below());
    }

    private static boolean isBeingBroken(BlockPos pos) {
        return Minecraft.getInstance().levelRenderer.destructionProgress.containsKey(pos.asLong());
    }
}
