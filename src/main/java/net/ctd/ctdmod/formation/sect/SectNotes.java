package net.ctd.ctdmod.formation.sect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;

/** What a player wrote about their formations: the names they gave them, and the groups they sorted them in. */
final class SectNotes {
    private record Note(GlobalPos core, int group, String name) {
        static final Codec<Note> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("core").forGetter(Note::core),
                Codec.INT.optionalFieldOf("group", SectGroup.NONE).forGetter(Note::group),
                Codec.STRING.optionalFieldOf("name", "").forGetter(Note::name)
        ).apply(instance, Note::new));
    }

    static final Codec<SectNotes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SectGroup.CODEC.listOf().fieldOf("groups").forGetter(notes -> notes.groups),
            Codec.INT.fieldOf("next_group").forGetter(notes -> notes.nextGroup),
            Note.CODEC.listOf().fieldOf("formations").forGetter(notes -> List.copyOf(notes.formations.values()))
    ).apply(instance, SectNotes::new));

    /** In the order the player chose. */
    private final List<SectGroup> groups;
    private int nextGroup;
    /** Only those with a name or a group. */
    private final Map<GlobalPos, Note> formations = new HashMap<>();

    SectNotes() {
        this(List.of(), SectGroup.NONE + 1, List.of());
    }

    private SectNotes(List<SectGroup> groups, int nextGroup, List<Note> formations) {
        this.groups = new ArrayList<>(groups);
        this.nextGroup = nextGroup;
        formations.forEach(note -> this.formations.put(note.core(), note));
    }

    /** A name as it can be kept, or nothing if it is too long. It is empty if nothing is written in it. */
    static Optional<String> clean(String written) {
        String name = StringUtil.filterText(written).strip();
        return name.length() > SectEdit.MAX_NAME_LENGTH ? Optional.empty() : Optional.of(name);
    }

    // FORMATIONS

    private Note noteOf(GlobalPos core) {
        return formations.getOrDefault(core, new Note(core, SectGroup.NONE, ""));
    }

    private void keep(Note note) {
        if (note.group() == SectGroup.NONE && note.name().isEmpty()) {
            formations.remove(note.core());
        } else {
            formations.put(note.core(), note);
        }
    }

    String nameOf(GlobalPos core) {
        return noteOf(core).name();
    }

    int groupOf(GlobalPos core) {
        return noteOf(core).group();
    }

    void rename(GlobalPos core, String name) {
        keep(new Note(core, groupOf(core), name));
    }

    void put(GlobalPos core, int group) {
        if (group == SectGroup.NONE || indexOf(group) >= 0) {
            keep(new Note(core, group, nameOf(core)));
        }
    }

    /** Returns whether something was written about it. */
    boolean forget(GlobalPos core) {
        return formations.remove(core) != null;
    }

    // GROUPS

    List<SectGroup> groups() {
        return List.copyOf(groups);
    }

    private int indexOf(int id) {
        for (int i = 0; i < groups.size(); i++) {
            if (groups.get(i).id() == id) {
                return i;
            }
        }
        return -1;
    }

    /** Returns whether there was room for one more. */
    boolean addGroup(String name) {
        if (groups.size() >= SectEdit.MAX_GROUPS) {
            return false;
        }
        groups.add(new SectGroup(nextGroup++, name));
        return true;
    }

    void renameGroup(int id, String name) {
        int index = indexOf(id);
        if (index >= 0) {
            groups.set(index, new SectGroup(id, name));
        }
    }

    /** Its formations are then in no group. */
    void removeGroup(int id) {
        groups.removeIf(group -> group.id() == id);
        List.copyOf(formations.values()).stream().filter(note -> note.group() == id)
                .forEach(note -> put(note.core(), SectGroup.NONE));
    }

    /** @param place among the other groups */
    void moveGroup(int id, int place) {
        int index = indexOf(id);
        if (index >= 0) {
            SectGroup moved = groups.remove(index);
            groups.add(Mth.clamp(place, 0, groups.size()), moved);
        }
    }
}
