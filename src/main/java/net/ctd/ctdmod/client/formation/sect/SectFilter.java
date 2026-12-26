package net.ctd.ctdmod.client.formation.sect;

import java.util.Comparator;
import java.util.Locale;
import java.util.function.Predicate;

import net.ctd.ctdmod.client.ui.UiSearch;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.minecraft.client.Minecraft;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Which formations of the list show and in what order. The kind and the order are kept until the game is closed. */
final class SectFilter {
    enum Kind {
        ALL(line -> true),
        PROBLEMS(line -> line.entry().state().isProblem()),
        ON(line -> line.entry().state().isRunning()),
        OFF(line -> !line.entry().state().isRunning());

        private final Predicate<SectLine> condition;

        Kind(Predicate<SectLine> condition) {
            this.condition = condition;
        }
    }

    enum Order {
        URGENCY(Comparator.comparing(line -> line.entry().state())),
        NAME(Comparator.comparing(SectFilter::sortedName)),
        DISTANCE(Comparator.comparingDouble(line -> distanceTo(line.core())));

        private final Comparator<SectLine> comparator;

        Order(Comparator<SectLine> comparator) {
            this.comparator = comparator;
        }
    }

    /** Distance of what is in another dimension, after all the others. */
    static final double AWAY = Double.MAX_VALUE;

    private static Kind kind = Kind.ALL;
    private static Order order = Order.URGENCY;

    private final UiSearch search = new UiSearch();

    static double distanceTo(GlobalPos place) {
        Player player = Minecraft.getInstance().player;
        return player.level().dimension().equals(place.dimension())
                ? Math.sqrt(place.pos().distToCenterSqr(player.position())) : AWAY;
    }

    private static String sortedName(SectLine line) {
        return UiSearch.simplify(line.name().getString());
    }

    void search(String text) {
        search.set(text);
    }

    boolean isSearching() {
        return !search.isEmpty();
    }

    /** Whether everything shows. */
    boolean isOff() {
        return search.isEmpty() && kind == Kind.ALL;
    }

    static boolean followsPlayer() {
        return order == Order.DISTANCE;
    }

    static void nextKind() {
        kind = Kind.values()[(kind.ordinal() + 1) % Kind.values().length];
    }

    static void nextOrder() {
        order = Order.values()[(order.ordinal() + 1) % Order.values().length];
    }

    static Component kindName() {
        return SectScreen.text("filter." + kind.name().toLowerCase(Locale.ROOT));
    }

    static Component orderName() {
        return SectScreen.text("order." + order.name().toLowerCase(Locale.ROOT));
    }

    /** The first in the list first. */
    static Comparator<SectLine> comparator() {
        return order.comparator.thenComparing(SectFilter::sortedName);
    }

    boolean accepts(SectLine line, Component group) {
        return kind.condition.test(line) && (search.isEmpty() || isIn(line.name()) || isIn(line.entry().name())
                || isIn(group) || isIn(TeleportationInsight.placeName(line.core())));
    }

    private boolean isIn(Component text) {
        return search.isIn(UiSearch.simplify(text.getString()));
    }
}
