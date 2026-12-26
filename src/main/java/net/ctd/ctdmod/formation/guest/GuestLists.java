package net.ctd.ctdmod.formation.guest;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** The guests of each player, saved with the world: they are friends of all the formations of this player. */
public final class GuestLists extends SavedData {
    private static final String FILE = "ctdmod_formation_guests";
    private static final String TAG = "Lists";

    /**
     * The guests of one player.
     *
     * @param ownerName last known name of this player
     */
    private record GuestList(String ownerName, Map<UUID, Guest> guests) {
        static final GuestList EMPTY = new GuestList("", Map.of());
        static final Codec<GuestList> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("owner_name").forGetter(GuestList::ownerName),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Guest.CODEC).fieldOf("guests").forGetter(GuestList::guests)
        ).apply(instance, GuestList::new));

        GuestList with(UUID id, Guest guest) {
            Map<UUID, Guest> changed = new LinkedHashMap<>(guests);
            changed.put(id, guest);
            return new GuestList(ownerName, changed);
        }

        GuestList without(UUID id) {
            Map<UUID, Guest> changed = new LinkedHashMap<>(guests);
            changed.remove(id);
            return new GuestList(ownerName, changed);
        }
    }

    private static final Codec<Map<UUID, GuestList>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, GuestList.CODEC);

    private final Map<UUID, GuestList> lists = new HashMap<>();

    public static GuestLists of(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(GuestLists::new, GuestLists::load), FILE);
    }

    private GuestList listOf(UUID owner) {
        return lists.getOrDefault(owner, GuestList.EMPTY);
    }

    /** The guests of a player. */
    public Map<UUID, Guest> guestsOf(UUID owner) {
        return Collections.unmodifiableMap(listOf(owner).guests());
    }

    /** Last known name of a player who has or had guests. */
    String ownerName(UUID owner) {
        return listOf(owner).ownerName();
    }

    /** Those who invite a player. */
    Stream<UUID> hostsOf(UUID guest) {
        return lists.entrySet().stream().filter(entry -> entry.getValue().guests().containsKey(guest))
                .map(Map.Entry::getKey);
    }

    void add(UUID owner, String ownerName, UUID guest, String guestName) {
        lists.put(owner, new GuestList(ownerName, listOf(owner).guests()).with(guest, new Guest(guestName)));
        setDirty();
    }

    void remove(UUID owner, UUID guest) {
        lists.put(owner, listOf(owner).without(guest));
        setDirty();
    }

    /** Gives a right to a guest, or takes it back. */
    void toggle(UUID owner, UUID guest, GuestRight right) {
        GuestList list = listOf(owner);
        lists.put(owner, list.with(guest, list.guests().get(guest).toggled(right)));
        setDirty();
    }

    /** Follows the name of a player, who may have changed it, in all the lists. */
    void rename(UUID player, String name) {
        lists.replaceAll((owner, list) -> {
            GuestList renamed = owner.equals(player) ? new GuestList(name, list.guests()) : list;
            return renamed.guests().containsKey(player) ? renamed.with(player, renamed.guests().get(player).named(name))
                    : renamed;
        });
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(TAG, CODEC.encodeStart(NbtOps.INSTANCE, lists).getOrThrow());
        return tag;
    }

    private static GuestLists load(CompoundTag tag, HolderLookup.Provider registries) {
        GuestLists saved = new GuestLists();
        CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG)).result().ifPresent(saved.lists::putAll);
        return saved;
    }
}
