package net.ctd.ctdmod.client.render.formation.phantom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A phantom block, as this client shows it. */
final class PhantomCell {
    /** How long it takes to vanish or to come back, in ticks. */
    static final int FADE_TICKS = 4;

    final BlockPos pos;
    final BlockState state;
    /** What the server has there. */
    BlockState real;
    /** Whether it is in the world of the client, in the place of what is real. */
    boolean placed;
    /** Whether the player is too close to it. */
    boolean vanished;
    /** When it last vanished or came back. */
    long changed;

    /** @param time it already looks as it did for long */
    PhantomCell(BlockPos pos, BlockState state, BlockState real, long time) {
        this.pos = pos;
        this.state = state;
        this.real = real;
        this.changed = time - FADE_TICKS;
    }

    boolean isFading(long time) {
        return time - changed < FADE_TICKS;
    }

    void setVanished(boolean value, long time) {
        // Halfway, it goes back from where it is
        long left = Math.max(0, FADE_TICKS - (time - changed));
        vanished = value;
        changed = time - left;
    }

    /** How visible it is, from 0 to 1. */
    float alpha(long time, float partialTick) {
        float progress = Math.clamp((time - changed + partialTick) / FADE_TICKS, 0, 1);
        return vanished ? 1 - progress : progress;
    }
}
