package net.ctd.ctdmod.client.formation.sect;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.ctd.ctdmod.client.formation.OnlinePlayers;
import net.ctd.ctdmod.client.ui.UiSearch;
import net.ctd.ctdmod.formation.guest.Guest;

/** What the list of the guests knows and shows now: what the server sent, and what the player chose. */
final class GuestsView {
    /** A guest as they show. */
    record Shown(UUID id, Guest guest, boolean isOnline) {
    }

    private static final Comparator<Shown> ORDER = Comparator.comparing(Shown::isOnline).reversed()
            .thenComparing(shown -> shown.guest().name(), String.CASE_INSENSITIVE_ORDER);

    private final UiSearch search = new UiSearch();
    /** Empty until the server answers. */
    private Optional<Map<UUID, Guest>> guests = Optional.empty();
    private Optional<UUID> chosen = Optional.empty();
    /** Whether the player wants to invite someone, on a screen where that takes the place of the list. */
    private boolean inviting;

    // WHAT THE SERVER SENT

    void update(Map<UUID, Guest> sent) {
        guests = Optional.of(sent);
        chosen = chosen.filter(sent::containsKey);
    }

    boolean isKnown() {
        return guests.isPresent();
    }

    int count() {
        return guests.map(Map::size).orElse(0);
    }

    Set<UUID> ids() {
        return guests.orElse(Map.of()).keySet();
    }

    // WHAT THE PLAYER CHOSE

    void search(String text) {
        search.set(text);
    }

    void choose(UUID guest) {
        chosen = Optional.of(guest);
        inviting = false;
    }

    void invite() {
        chosen = Optional.empty();
        inviting = true;
    }

    void chooseNothing() {
        chosen = Optional.empty();
        inviting = false;
    }

    boolean isChosen(UUID guest) {
        return chosen.filter(guest::equals).isPresent();
    }

    Optional<Shown> chosen() {
        return chosen.map(id -> shownOf(id, guests.orElseThrow().get(id)));
    }

    /** Whether something else than the list is asked for. */
    boolean isAside() {
        return inviting || chosen.isPresent();
    }

    // THE LIST

    /** Those who are searched, the ones online first. */
    List<Shown> shown() {
        return guests.orElse(Map.of()).entrySet().stream()
                .filter(guest -> search.isIn(UiSearch.simplify(guest.getValue().name())))
                .map(guest -> shownOf(guest.getKey(), guest.getValue())).sorted(ORDER).toList();
    }

    private static Shown shownOf(UUID id, Guest guest) {
        return new Shown(id, guest, OnlinePlayers.isOnline(id));
    }
}
