package net.ctd.ctdmod.formation.sect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * All the formations of each player, running or not, with what was last known of those that are not loaded. Saved with
 * the world. The centres tell it about themselves.
 */
public final class SectRegistry extends SavedData {
    private static final String FILE = "ctdmod_formation_sects";
    private static final String TAG = "Owners";
    private static final String TAG_NOTES = "Notes";

    private record Saved(GlobalPos core, SectEntry entry) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("core").forGetter(Saved::core),
                SectEntry.CODEC.fieldOf("entry").forGetter(Saved::entry)
        ).apply(instance, Saved::new));
    }

    private static final Codec<Map<UUID, List<Saved>>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Saved.CODEC.listOf());
    private static final Codec<Map<UUID, SectNotes>> NOTES_CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, SectNotes.CODEC);

    private final Map<UUID, Map<GlobalPos, SectEntry>> byOwner = new HashMap<>();
    private final Map<UUID, SectNotes> notes = new HashMap<>();

    public static SectRegistry of(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(SectRegistry::new, SectRegistry::load), FILE);
    }

    private static GlobalPos positionOf(FormationRunner formation) {
        return GlobalPos.of(formation.level().dimension(), formation.core());
    }

    // WHAT THE CENTRES TELL

    /** Keeps what a formation is like now. One without a plan is not a formation yet. */
    public void update(FormationRunner formation) {
        if (formation.owner() == null) {
            return;
        }
        if (formation.effect() == null) {
            remove(formation);
            return;
        }
        SectEntry now = SectEntry.of(formation);
        SectEntry before = byOwner.computeIfAbsent(formation.owner(), owner -> new LinkedHashMap<>())
                .put(positionOf(formation), now);
        if (!now.equals(before)) {
            setDirty();
        }
        // It may have been renamed while it was not loaded
        formation.setGivenName(notesOf(formation.owner()).nameOf(positionOf(formation)));
    }

    public void remove(FormationRunner formation) {
        Map<GlobalPos, SectEntry> own = byOwner.get(formation.owner());
        if (own != null && own.remove(positionOf(formation)) != null) {
            notesOf(formation.owner()).forget(positionOf(formation));
            formation.setGivenName("");
            setDirty();
        }
    }

    private SectNotes notesOf(UUID owner) {
        return notes.computeIfAbsent(owner, key -> new SectNotes());
    }

    // WHAT THE OWNERS SEE

    /** The formations of a player. Forgets those that are gone without having told. */
    public List<SectLine> linesOf(ServerPlayer owner) {
        SectNotes own = notesOf(owner.getUUID());
        return findLines(owner).stream()
                .map(line -> line.with(own.groupOf(line.core()), own.nameOf(line.core()))).toList();
    }

    private List<SectLine> findLines(ServerPlayer owner) {
        Map<GlobalPos, SectEntry> own = byOwner.getOrDefault(owner.getUUID(), Map.of());
        List<SectLine> lines = new ArrayList<>();
        for (GlobalPos core : List.copyOf(own.keySet())) {
            if (!isLoaded(owner.server, core)) {
                lines.add(SectLine.of(core, own.get(core), false, Optional.empty()));
                continue;
            }
            Optional<FormationRunner> formation = find(owner, core);
            if (formation.isEmpty()) {
                own.remove(core);
                notesOf(owner.getUUID()).forget(core);
                setDirty();
            } else {
                formation.filter(runner -> runner.effect() != null)
                        .ifPresent(runner -> lines.add(
                                SectLine.of(core, SectEntry.of(runner), true, runner.order())));
            }
        }
        return lines;
    }

    private static boolean isLoaded(MinecraftServer server, GlobalPos core) {
        ServerLevel level = server.getLevel(core.dimension());
        return level != null && level.isLoaded(core.pos());
    }

    /** The formation of a player at a place, if it is loaded. */
    public static Optional<FormationRunner> find(ServerPlayer owner, GlobalPos core) {
        return isLoaded(owner.server, core)
                ? FormationCenter.runnerAt(owner.server.getLevel(core.dimension()), core.pos())
                        .filter(formation -> formation.isOwner(owner.getUUID()))
                : Optional.empty();
    }

    /** The groups of a player, in the order they chose. */
    public List<SectGroup> groupsOf(ServerPlayer owner) {
        return notesOf(owner.getUUID()).groups();
    }

    // WHAT THE OWNERS CHANGE

    Sect sectOf(ServerPlayer owner) {
        return new Sect(owner, notesOf(owner.getUUID()));
    }

    /** The formations of a player and what they wrote about them, for {@link SectEdit}. */
    final class Sect {
        private final ServerPlayer owner;
        private final SectNotes notes;

        private Sect(ServerPlayer owner, SectNotes notes) {
            this.owner = owner;
            this.notes = notes;
        }

        ServerPlayer owner() {
            return owner;
        }

        SectNotes notes() {
            return notes;
        }

        private Set<GlobalPos> cores() {
            return byOwner.getOrDefault(owner.getUUID(), Map.of()).keySet();
        }

        boolean owns(GlobalPos core) {
            return cores().contains(core);
        }

        List<GlobalPos> in(int group) {
            return cores().stream().filter(core -> notes.groupOf(core) == group).toList();
        }

        /** Does something with the name that was written, unless it cannot be kept. */
        Optional<Component> withName(SectEdit.Args asked, boolean canBeEmpty,
                Function<String, Optional<Component>> action) {
            Optional<String> name = SectEdit.cleanName(asked.name()).filter(clean -> canBeEmpty || !clean.isEmpty());
            return name.isPresent() ? action.apply(name.get()) : Optional.of(SectEdit.text("bad_name"));
        }

        void rename(GlobalPos core, String name) {
            notes.rename(core, name);
            find(owner, core).ifPresent(formation -> formation.setGivenName(name));
        }

        void keep() {
            setDirty();
        }
    }

    // SAVING

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Map<UUID, List<Saved>> saved = new HashMap<>();
        byOwner.forEach((owner, own) -> saved.put(owner, own.entrySet().stream()
                .map(entry -> new Saved(entry.getKey(), entry.getValue())).toList()));
        tag.put(TAG, CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), saved).getOrThrow());
        tag.put(TAG_NOTES, NOTES_CODEC.encodeStart(NbtOps.INSTANCE, notes).getOrThrow());
        return tag;
    }

    private static SectRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        SectRegistry loaded = new SectRegistry();
        CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.getCompound(TAG)).result()
                .ifPresent(saved -> saved.forEach((owner, own) -> {
                    Map<GlobalPos, SectEntry> entries = new LinkedHashMap<>();
                    own.forEach(one -> entries.put(one.core(), one.entry()));
                    loaded.byOwner.put(owner, entries);
                }));
        NOTES_CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG_NOTES)).result().ifPresent(loaded.notes::putAll);
        return loaded;
    }
}
