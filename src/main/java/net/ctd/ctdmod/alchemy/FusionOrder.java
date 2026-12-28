package net.ctd.ctdmod.alchemy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javax.annotation.Nullable;

import net.ctd.ctdmod.herb.HerbItem;
import net.minecraft.world.item.ItemStack;

/**
 * The Fusion: the ingredients float out of the pot, mixed up, and must be sent back one after the other in the order of
 * the recipe. One sent before its turn still goes in, but is a mistake.
 */
public final class FusionOrder {
    /** An ingredient floating over the pot. Its place says nothing about its turn. */
    public record Floating(int place, ItemStack stack) {
    }

    /** An ingredient a player just sent back. {@code right}: it was its turn. */
    public record Pick(ItemStack stack, boolean right) {
    }

    /** One ingredient as a player sees it. {@code stack} is empty when they do not know what comes here. */
    public record Step(ItemStack stack, boolean added) {
        private static final Step UNKNOWN = new Step(ItemStack.EMPTY, false);
    }

    /** The ingredients in the order of the recipe; the same item may come several times. */
    private final List<ItemStack> order;
    /** What floats at each place at first. */
    private final List<ItemStack> places;
    private final Set<Integer> emptied = new HashSet<>();
    /** Steps of the order already done, in the order it happened. */
    private final List<Integer> history = new ArrayList<>();
    /** What happened since the host last looked. */
    private final Deque<Pick> news = new ArrayDeque<>();
    private int mistakes;

    public FusionOrder(List<ItemStack> order) {
        this.order = order.stream().map(ItemStack::copy).toList();
        this.places = new ArrayList<>(this.order);
        Collections.shuffle(places, new Random());
    }

    /** With a single ingredient, however many of it, there is no order to follow. */
    public boolean isNeeded() {
        return order.stream().anyMatch(stack -> !isSame(stack, order.getFirst()));
    }

    public boolean isComplete() {
        return history.size() == order.size();
    }

    public int mistakes() {
        return mistakes;
    }

    /** Sends back the ingredient floating at a place; nothing happens if there is none (any more). */
    public void pick(int place) {
        if (place < 0 || place >= places.size() || !emptied.add(place)) {
            return;
        }
        ItemStack stack = places.get(place);
        int next = nextStep(null);
        // Two of the same item are worth each other, whichever floats where
        boolean right = isSame(order.get(next), stack);
        if (!right) {
            mistakes++;
        }
        history.add(right ? next : nextStep(stack));
        news.add(new Pick(stack, right));
    }

    /** The next pick the host has not seen yet, or {@code null}. */
    @Nullable
    public Pick pollNews() {
        return news.poll();
    }

    /** What still floats over the pot. */
    public List<Floating> floating() {
        List<Floating> floating = new ArrayList<>();
        for (int place = 0; place < places.size(); place++) {
            if (!emptied.contains(place)) {
                floating.add(new Floating(place, places.get(place)));
            }
        }
        return floating;
    }

    /** How many places there are, taken or not. */
    public int places() {
        return places.size();
    }

    /**
     * The steps for a player: the whole order if they know the recipe, otherwise what was sent back so far and as many
     * unknown steps as ingredients are left.
     */
    public List<Step> steps(boolean knowsRecipe) {
        List<Step> steps = new ArrayList<>();
        if (knowsRecipe) {
            for (int i = 0; i < order.size(); i++) {
                steps.add(new Step(order.get(i), history.contains(i)));
            }
        } else {
            history.forEach(i -> steps.add(new Step(order.get(i), true)));
            while (steps.size() < order.size()) {
                steps.add(Step.UNKNOWN);
            }
        }
        return steps;
    }

    /** The first step not done yet, among those that ask for {@code stack} if it is given. */
    private int nextStep(@Nullable ItemStack stack) {
        for (int i = 0; i < order.size(); i++) {
            if (!history.contains(i) && (stack == null || isSame(order.get(i), stack))) {
                return i;
            }
        }
        throw new IllegalStateException("Nothing left to add");
    }

    /** Nobody is asked to tell herbs of 100 and 200 years apart. */
    private static boolean isSame(ItemStack a, ItemStack b) {
        return a.getItem() instanceof HerbItem ? a.is(b.getItem()) : ItemStack.isSameItemSameComponents(a, b);
    }
}
