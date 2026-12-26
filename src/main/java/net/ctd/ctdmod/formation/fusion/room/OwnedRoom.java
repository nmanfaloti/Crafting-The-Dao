package net.ctd.ctdmod.formation.fusion.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A secret room as its owner arranged it.
 *
 * @param name   empty if they gave none
 * @param isOpen whether gates can lead to it. A closed one costs nothing, and keeps what it holds
 */
record OwnedRoom(SecretRoom room, String name, boolean isOpen) {
    static final Codec<OwnedRoom> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SecretRoom.CODEC.forGetter(OwnedRoom::room),
            Codec.STRING.optionalFieldOf("name", "").forGetter(OwnedRoom::name),
            Codec.BOOL.optionalFieldOf("open", true).forGetter(OwnedRoom::isOpen)
    ).apply(instance, OwnedRoom::new));

    /** A new one, that nobody saw yet. */
    OwnedRoom(int number) {
        this(new SecretRoom(number, RoomSize.NONE), "", true);
    }

    boolean isBuilt() {
        return !room.size().equals(RoomSize.NONE);
    }

    OwnedRoom with(SecretRoom newRoom) {
        return new OwnedRoom(newRoom, name, isOpen);
    }

    OwnedRoom named(String newName) {
        return new OwnedRoom(room, newName, isOpen);
    }

    OwnedRoom opened(boolean open) {
        return new OwnedRoom(room, name, open);
    }
}
