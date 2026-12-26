package net.ctd.ctdmod.formation.fusion.room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** The secret rooms of all the players, saved with the world. None is ever taken away. */
public final class SecretRooms extends SavedData {
    private static final String FILE = "ctdmod_secret_rooms";
    private static final String TAG = "Rooms";
    private static final Codec<Map<UUID, List<OwnedRoom>>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, OwnedRoom.CODEC.listOf());

    /**
     * Tells a room from the others.
     *
     * @param index which one of the rooms of its owner, from 0
     */
    public record Key(UUID owner, int index) {
    }

    /** Ticks between two new rooms of a player, against a client that would ask without end. */
    private static final int CREATION_INTERVAL = 5;

    /** Each player who has some has at least one that is open. */
    private final Map<UUID, List<OwnedRoom>> byOwner = new HashMap<>();
    /** By number of the room. */
    private final Map<Integer, Key> keys = new HashMap<>();
    private final Map<UUID, Long> nextCreations = new HashMap<>();

    public static SecretRooms of(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(SecretRooms::new, SecretRooms::load), FILE);
    }

    // THE ROOMS OF A PLAYER

    /** All of them, in the order they were made. The first one is made here. */
    List<OwnedRoom> of(UUID owner) {
        if (!byOwner.containsKey(owner)) {
            add(owner, new OwnedRoom(keys.size()));
            setDirty();
        }
        return byOwner.get(owner);
    }

    /** Only gives it a place: it is built when someone comes to see it. Does nothing if one was just made. */
    void create(UUID owner, long gameTime) {
        if (gameTime >= nextCreations.getOrDefault(owner, Long.MIN_VALUE)) {
            nextCreations.put(owner, gameTime + CREATION_INTERVAL);
            of(owner);
            add(owner, new OwnedRoom(keys.size()));
            setDirty();
        }
    }

    int countOpen(UUID owner) {
        return (int) of(owner).stream().filter(OwnedRoom::isOpen).count();
    }

    /** The room a gate leads to: the one that is wanted, or the first one if that one is closed. */
    Key openRoom(UUID owner, int wanted) {
        List<OwnedRoom> own = of(owner);
        if (has(own, wanted) && own.get(wanted).isOpen()) {
            return new Key(owner, wanted);
        }
        return new Key(owner, IntStream.range(0, own.size()).filter(index -> own.get(index).isOpen()).findFirst()
                .orElseThrow());
    }

    void rename(Key key, String name) {
        change(key, room -> room.named(name));
    }

    /** Opens or closes one. The last one that is open stays so. */
    void setOpen(Key key, boolean open) {
        if (open || countOpen(key.owner()) > 1) {
            change(key, room -> room.opened(open));
        }
    }

    /** It became larger. */
    void replace(Key key, SecretRoom room) {
        change(key, before -> before.with(room));
    }

    private void change(Key key, UnaryOperator<OwnedRoom> change) {
        List<OwnedRoom> own = of(key.owner());
        if (has(own, key.index())) {
            own.set(key.index(), change.apply(own.get(key.index())));
            setDirty();
        }
    }

    private static boolean has(List<OwnedRoom> rooms, int index) {
        return index >= 0 && index < rooms.size();
    }

    SecretRoom get(Key key) {
        return of(key.owner()).get(key.index()).room();
    }

    private void add(UUID owner, OwnedRoom room) {
        List<OwnedRoom> own = byOwner.computeIfAbsent(owner, one -> new ArrayList<>());
        keys.put(room.room().number(), new Key(owner, own.size()));
        own.add(room);
    }

    // PLACES

    /** Whose room is at a position of the dimension, if one was made there. */
    public Optional<UUID> ownerAt(Vec3 position) {
        return keyAt(position).map(Key::owner);
    }

    public Optional<SecretRoom> at(Vec3 position) {
        return keyAt(position).map(this::get);
    }

    private Optional<Key> keyAt(Vec3 position) {
        return Optional.ofNullable(keys.get(SecretRoom.numberAt(position)));
    }

    // SAVING

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, byOwner).getOrThrow());
        return tag;
    }

    private static SecretRooms load(CompoundTag tag, HolderLookup.Provider registries) {
        SecretRooms loaded = new SecretRooms();
        CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG)).getOrThrow()
                .forEach((owner, rooms) -> rooms.forEach(room -> loaded.add(owner, room)));
        return loaded;
    }
}
