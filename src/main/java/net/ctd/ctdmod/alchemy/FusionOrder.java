package net.ctd.ctdmod.alchemy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * The Fusion: the ingredients go back into the pot one after the other, in the order of the recipe. An ingredient
 * added before its turn still counts, but is a mistake (one per ingredient, however many times it takes to add it).
 */
public final class FusionOrder {
    /** What becomes of an ingredient offered to the pot. */
    public enum Verdict {
        /** It was its turn. */
        RIGHT,
        /** It was added before its turn: a mistake. */
        TOO_EARLY,
        /** The recipe does not need it (any more). */
        REFUSED
    }

    /** @param amount how many items of the stack go into the pot */
    public record Offer(Verdict verdict, int amount) {
        private static final Offer REFUSED = new Offer(Verdict.REFUSED, 0);
    }

    /** One ingredient as a player sees it. {@code icon} is empty when they do not know what comes here. */
    public record Step(ItemStack icon, int required, int added) {
        public boolean isDone() {
            return added >= required;
        }
    }

    private final List<SizedIngredient> order;
    private final int[] added;
    /** Ingredients in the order they were really added. */
    private final List<Integer> history = new ArrayList<>();
    private int mistakes;

    public FusionOrder(List<SizedIngredient> order) {
        this.order = List.copyOf(order);
        this.added = new int[order.size()];
    }

    /** With a single ingredient there is no order to follow. */
    public boolean isNeeded() {
        return order.size() > 1;
    }

    public boolean isComplete() {
        return next() < 0;
    }

    public int mistakes() {
        return mistakes;
    }

    /** Adds as much of the stack as the recipe needs. The caller takes the items; the stack is not changed here. */
    public Offer offer(ItemStack stack) {
        int next = next();
        int index = next >= 0 && accepts(next, stack) ? next : firstAccepting(stack);
        if (index < 0) {
            return Offer.REFUSED;
        }
        boolean started = added[index] > 0;
        boolean early = index != next && !started;
        if (early) {
            mistakes++;
        }
        if (!started) {
            history.add(index);
        }
        int amount = Math.min(stack.getCount(), order.get(index).count() - added[index]);
        added[index] += amount;
        return new Offer(early ? Verdict.TOO_EARLY : Verdict.RIGHT, amount);
    }

    /**
     * The steps for a player: the whole order if they know the recipe, otherwise what was added so far and as many
     * unknown steps as ingredients are left.
     */
    public List<Step> steps(boolean knowsRecipe) {
        List<Step> steps = new ArrayList<>();
        if (knowsRecipe) {
            for (int i = 0; i < order.size(); i++) {
                steps.add(step(i));
            }
            return steps;
        }
        history.forEach(i -> steps.add(step(i)));
        while (steps.size() < order.size()) {
            steps.add(new Step(ItemStack.EMPTY, 1, 0));
        }
        return steps;
    }

    private Step step(int index) {
        return new Step(icon(order.get(index)), order.get(index).count(), added[index]);
    }

    /** An item that stands for the ingredient. */
    public static ItemStack icon(SizedIngredient ingredient) {
        ItemStack[] items = ingredient.ingredient().getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1);
    }

    /** The first ingredient still missing, or -1. */
    private int next() {
        for (int i = 0; i < added.length; i++) {
            if (isMissing(i)) {
                return i;
            }
        }
        return -1;
    }

    private int firstAccepting(ItemStack stack) {
        for (int i = 0; i < added.length; i++) {
            if (accepts(i, stack)) {
                return i;
            }
        }
        return -1;
    }

    private boolean accepts(int index, ItemStack stack) {
        return isMissing(index) && order.get(index).ingredient().test(stack);
    }

    private boolean isMissing(int index) {
        return added[index] < order.get(index).count();
    }
}
