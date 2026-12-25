package net.ctd.ctdmod.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Ticks a player has been floating: servers that forbid flight kick them out after a while. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingAccessor {
    @Accessor("aboveGroundTickCount")
    void ctdmod$setFloatingTicks(int ticks);
}
