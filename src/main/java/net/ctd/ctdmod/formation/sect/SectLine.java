package net.ctd.ctdmod.formation.sect;

import java.util.Optional;

import net.ctd.ctdmod.formation.CenterAction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A formation in the list of its owner.
 *
 * @param core    its centre
 * @param isThere whether its place is loaded: it is shown as it is now and can be used, else as it was last known
 * @param order   the one given to what guards it, if it can be changed now
 * @param group   id of the group it is in, or {@link SectGroup#NONE}
 * @param given   the name its owner gave it, or an empty text
 */
public record SectLine(GlobalPos core, SectEntry entry, boolean isThere, Optional<CenterAction> order, int group,
        String given) {
    public static final StreamCodec<RegistryFriendlyByteBuf, SectLine> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, SectLine::core,
            SectEntry.STREAM_CODEC, SectLine::entry,
            ByteBufCodecs.BOOL, SectLine::isThere,
            CenterAction.STREAM_CODEC.apply(ByteBufCodecs::optional), SectLine::order,
            ByteBufCodecs.VAR_INT, SectLine::group,
            ByteBufCodecs.STRING_UTF8, SectLine::given,
            SectLine::new);

    static SectLine of(GlobalPos core, SectEntry entry, boolean isThere, Optional<CenterAction> order) {
        return new SectLine(core, entry, isThere, order, SectGroup.NONE, "");
    }

    SectLine with(int newGroup, String newName) {
        return new SectLine(core, entry, isThere, order, newGroup, newName);
    }

    /** The name its owner gave it, or else its usual one. */
    public Component name() {
        return given.isEmpty() ? entry.name() : Component.literal(given);
    }
}
