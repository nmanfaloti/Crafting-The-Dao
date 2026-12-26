package net.ctd.ctdmod.formation.fusion.room;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The secret rooms of a player, for their screen.
 *
 * @param chosen the one the gate leads to, from 0
 */
public record RoomList(int chosen, List<Entry> rooms) {
    /**
     * One of them.
     *
     * @param name  empty if it has none
     * @param width 0 if nobody saw it yet
     */
    public record Entry(String name, boolean isOpen, int width) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Entry::name,
                ByteBufCodecs.BOOL, Entry::isOpen,
                ByteBufCodecs.VAR_INT, Entry::width,
                Entry::new);

        static Entry of(OwnedRoom owned) {
            return new Entry(owned.name(), owned.isOpen(), owned.room().size().width());
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RoomList> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RoomList::chosen,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), RoomList::rooms,
            RoomList::new);

    public int countOpen() {
        return (int) rooms.stream().filter(Entry::isOpen).count();
    }
}
