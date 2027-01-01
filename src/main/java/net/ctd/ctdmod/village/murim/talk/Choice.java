package net.ctd.ctdmod.village.murim.talk;

import java.util.Optional;
import java.util.function.Supplier;

import net.ctd.ctdmod.village.murim.event.Gratitude;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Something that can be answered now.
 *
 * @param icon    nothing if it is empty
 * @param refusal why it cannot be chosen; what the player cannot pay is told besides
 * @param does    what it does, once it is known that the price can be paid
 */
public record Choice(Component text, ItemStack icon, Optional<Price> price, Optional<Component> refusal, Supplier<Outcome> does) {
    /**
     * @param isDone whether the price must be paid
     * @param line   said instead of what is on the page
     * @param page   that comes next; without one it ends the talk
     */
    public record Outcome(boolean isDone, Optional<Component> line, Optional<String> page) {
        public static Outcome end() {
            return new Outcome(true, Optional.empty(), Optional.empty());
        }

        public static Outcome page(String page) {
            return new Outcome(true, Optional.empty(), Optional.of(page));
        }

        public static Outcome say(Component line, String page) {
            return new Outcome(true, Optional.of(line), Optional.of(page));
        }

        /** Nothing is paid. */
        public static Outcome fail(Component line, String page) {
            return new Outcome(false, Optional.of(line), Optional.of(page));
        }
    }

    /** Those who helped the village pay less. */
    Choice cheaper(Scene scene) {
        return new Choice(text, icon, price.map(had -> new Price(had.item(), Gratitude.price(scene.village(), scene.player(), had.count()))), refusal, does);
    }

    public static Choice free(Component text, Supplier<Outcome> does) {
        return new Choice(text, ItemStack.EMPTY, Optional.empty(), Optional.empty(), does);
    }
}
