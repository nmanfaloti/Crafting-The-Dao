package net.ctd.ctdmod.client.formation.sect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.ctd.ctdmod.formation.sect.SectDetail;
import net.ctd.ctdmod.formation.sect.SectGroup;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectDetailPayload;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;

/** What the list of the formations knows and shows now: what the server sent, and what the player chose. */
final class SectView {
    /** @param isUnder whether it is shown under the formation protecting it */
    record Row(SectLine line, boolean isUnder) {
    }

    /**
     * A group in the list.
     *
     * @param count of all its formations, also those that do not show
     */
    record Block(SectGroup group, List<Row> rows, int count, boolean hasProblem, boolean isFolded) {
    }

    /** A formation or a group the player clicked on. */
    record Choice(Optional<GlobalPos> core, int group) {
        static Choice of(SectLine line) {
            return new Choice(Optional.of(line.core()), line.group());
        }

        static Choice of(SectGroup group) {
            return new Choice(Optional.empty(), group.id());
        }

        /** Whether it is the same thing, even if it changed group. */
        boolean isSame(Choice other) {
            return core.isPresent() ? core.equals(other.core) : other.core.isEmpty() && group == other.group;
        }
    }

    /** Kept until the game is closed. */
    private static final Set<Integer> FOLDED = new HashSet<>();

    final SectFilter filter = new SectFilter();
    /** Empty until the server answers. */
    private Optional<List<SectLine>> lines = Optional.empty();
    private List<SectGroup> groups = List.of();
    private List<SectGroup> allGroups = withNone(groups);
    private Optional<Choice> choice = Optional.empty();
    /** What {@link #choice} is now. Only one of them is there. */
    private Optional<SectLine> chosenLine = Optional.empty();
    private Optional<SectGroup> chosenGroup = Optional.empty();
    /** The last one the server sent: it does not send it again while it stays the same. */
    private Optional<SectDetailPayload> detail = Optional.empty();
    private List<Block> blocks = List.of();

    // WHAT THE SERVER SENT

    void update(List<SectLine> newLines, List<SectGroup> newGroups) {
        lines = Optional.of(newLines);
        groups = newGroups;
        allGroups = withNone(newGroups);
        findChoice();
        if (chosenLine.isEmpty() && chosenGroup.isEmpty()) {
            choice = Optional.empty();
        }
        sort();
    }

    void update(SectDetailPayload newDetail) {
        detail = Optional.of(newDetail);
    }

    boolean isKnown() {
        return lines.isPresent();
    }

    List<SectLine> lines() {
        return lines.orElse(List.of());
    }

    /** Those the player made. */
    List<SectGroup> groups() {
        return groups;
    }

    /** With the place of the formations that are in no group, after the others. */
    List<SectGroup> allGroups() {
        return allGroups;
    }

    private static List<SectGroup> withNone(List<SectGroup> groups) {
        return Stream.concat(groups.stream(),
                Stream.of(new SectGroup(SectGroup.NONE, SectScreen.text("group.none").getString()))).toList();
    }

    Component groupName(int id) {
        return allGroups().stream().filter(group -> group.id() == id).findFirst()
                .<Component>map(group -> Component.literal(group.name())).orElse(Component.empty());
    }

    Optional<SectLine> lineAt(GlobalPos core) {
        return lines().stream().filter(line -> line.core().equals(core)).findFirst();
    }

    /** The formation protecting another one. */
    Optional<SectLine> protectorOf(SectLine line) {
        return line.entry().protector().flatMap(pos -> lineAt(GlobalPos.of(line.core().dimension(), pos)));
    }

    // WHAT THE PLAYER CHOSE

    void choose(Choice chosen) {
        choice = Optional.of(chosen);
        findChoice();
    }

    private void findChoice() {
        chosenLine = choice.flatMap(Choice::core).flatMap(this::lineAt);
        chosenGroup = choice.filter(chosen -> chosen.core().isEmpty()).flatMap(chosen -> allGroups.stream()
                .filter(group -> group.id() == chosen.group()).findFirst());
    }

    void chooseNothing() {
        choice = Optional.empty();
        findChoice();
    }

    boolean isChosen(Choice other) {
        return choice.filter(other::isSame).isPresent();
    }

    Optional<Choice> choice() {
        return choice;
    }

    Optional<SectLine> chosenLine() {
        return chosenLine;
    }

    Optional<SectGroup> chosenGroup() {
        return chosenGroup;
    }

    /** More about the formation that is chosen, once the server told it. */
    Optional<SectDetail> detail() {
        return detail.filter(sent -> choice.flatMap(Choice::core).filter(sent.core()::equals).isPresent())
                .map(SectDetailPayload::detail);
    }

    void toggleFold(int group) {
        if (!FOLDED.remove(group)) {
            FOLDED.add(group);
        }
        sort();
    }

    void unfold(int group) {
        if (FOLDED.remove(group)) {
            sort();
        }
    }

    // THE LIST

    List<Block> blocks() {
        return blocks;
    }

    /** Chooses again what shows, and where. */
    void sort() {
        Map<Integer, List<SectLine>> byGroup = lines().stream().collect(Collectors.groupingBy(SectLine::group));
        blocks = allGroups().stream().map(group -> blockOf(group, byGroup.getOrDefault(group.id(), List.of())))
                .filter(block -> !block.rows().isEmpty() || filter.isOff()).toList();
    }

    private Block blockOf(SectGroup group, List<SectLine> all) {
        Component name = Component.literal(group.name());
        return new Block(group, rowsOf(all.stream().filter(line -> filter.accepts(line, name)).toList()), all.size(),
                all.stream().anyMatch(line -> line.entry().state().isProblem()),
                FOLDED.contains(group.id()) && !filter.isSearching());
    }

    /** The formations with those they protect under them. One comes as early as the first of those it is with. */
    private static List<Row> rowsOf(List<SectLine> shown) {
        Set<GlobalPos> places = shown.stream().map(SectLine::core).collect(Collectors.toSet());
        Map<GlobalPos, List<SectLine>> units = new HashMap<>();
        Comparator<SectLine> order = SectFilter.comparator();
        for (SectLine line : shown.stream().sorted(order).toList()) {
            GlobalPos head = line.entry().protector().map(pos -> GlobalPos.of(line.core().dimension(), pos))
                    .filter(places::contains).orElse(line.core());
            units.computeIfAbsent(head, key -> new ArrayList<>()).add(line);
        }
        List<Row> rows = new ArrayList<>();
        units.entrySet().stream().sorted(Comparator.comparing(unit -> unit.getValue().getFirst(), order))
                .forEach(unit -> {
                    unit.getValue().stream().filter(line -> line.core().equals(unit.getKey()))
                            .forEach(line -> rows.add(new Row(line, false)));
                    unit.getValue().stream().filter(line -> !line.core().equals(unit.getKey()))
                            .forEach(line -> rows.add(new Row(line, true)));
                });
        return List.copyOf(rows);
    }
}
