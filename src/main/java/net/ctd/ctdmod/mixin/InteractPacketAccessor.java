package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;

@Mixin(ServerboundInteractPacket.class)
public interface InteractPacketAccessor {
    @Accessor("entityId")
    int ctdmod$entityId();
}
