package net.ctd.ctdmod.skill.effect;

import java.util.UUID;

import net.minecraft.Util;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * On a player who is in a sleeve. Their body does not leave its place, so that nothing can lose it: nobody sees it, nothing touches it, and
 * it does nothing. Never saved.
 *
 * @param caster whose sleeve
 * @param ticks  how long they stay at most
 */
public record SleeveStay(UUID caster, int ticks) {
    public static final StreamCodec<RegistryFriendlyByteBuf, SleeveStay> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SleeveStay::caster, ByteBufCodecs.VAR_INT, SleeveStay::ticks, SleeveStay::new);

    /** For the attachment, which wants a value to begin with. */
    public static SleeveStay nowhere() {
        return new SleeveStay(Util.NIL_UUID, 0);
    }
}
