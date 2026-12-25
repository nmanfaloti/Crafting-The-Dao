package net.ctd.ctdmod.combat;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * What a body has to show.
 *
 * @param movement of {@code combat_anim/<style>}, or empty to go on with the one under way
 * @param after    what the body goes to once the movement is over
 * @param held     whether the movement waits where the blow is gathered, until another cue
 */
public record CombatCue(String style, String movement, String after, boolean held, Signal signal) {
    public static final String STANCE = "stance";
    public static final String GUARD = "guard";
    public static final String BROKEN = "broken";

    public static final StreamCodec<RegistryFriendlyByteBuf, CombatCue> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CombatCue::style, ByteBufCodecs.STRING_UTF8, CombatCue::movement, ByteBufCodecs.STRING_UTF8, CombatCue::after,
            ByteBufCodecs.BOOL, CombatCue::held, NeoForgeStreamCodecs.enumCodec(Signal.class), CombatCue::signal, CombatCue::new);

    public static CombatCue once(String style, String movement) {
        return new CombatCue(style, movement, STANCE, false, Signal.NONE);
    }

    public static CombatCue stay(String style, String pose) {
        return new CombatCue(style, pose, pose, false, Signal.NONE);
    }

    public static CombatCue rest(String style) {
        return new CombatCue(style, "", STANCE, false, Signal.NONE);
    }

    /** What was held goes on. */
    public static CombatCue release(String style) {
        return rest(style);
    }
}
