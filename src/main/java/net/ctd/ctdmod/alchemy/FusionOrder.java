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

    /** The ingredients in the order of the recipe, with their counts. */
    private final List<ItemStack> order;
    /** Which ingredient floats at each place. */
    private final List<Integer> places = new ArrayList<>();
    /** Ingredients already sent back, in the order it was done. */
    private final List<Integer> history = new ArrayList<>();
    /** What happened since the host last looked. */
    private final Deque<Pick> news = new ArrayDeque<>();
    private int mistakes;

    public FusionOrder(List<ItemStack> order) {
        this.order = order.stream().map(ItemStack::copy).toList();
        for (int i = 0; i < order.size(); i++) {
            places.add(i);
        }
        Collections.shuffle(places, new Random());
    }

    /** With a single ingredient there is no order to follow. */
    public boolean isNeeded() {
        return order.size() > 1;
    }

    public boolean isComplete() {
        return history.size() == order.size();
    }

    public int mistakes() {
        return mistakes;
    }

    /** Sends back the ingredient floating at a place; nothing happens if there is none (any more). */
    public void pick(int place) {
        if (place < 0 || place >= places.size() || history.contains(places.get(place))) {
            return;
        }
        int ingredient = places.get(place);
        boolean right = ingredient == next();
        if (!right) {
            mistakes++;
        }
        history.add(ingredient);
        news.add(new Pick(order.get(ingredient), right));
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
            if (!history.contains(places.get(place))) {
                floating.add(new Floating(place, order.get(places.get(place))));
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

    /** The first ingredient of the recipe not sent back yet, or -1. */
    private int next() {
        Set<Integer> done = new HashSet<>(history);
        for (int i = 0; i < order.size(); i++) {
            if (!done.contains(i)) {
                return i;
            }
        }
        return -1;
    }
}
