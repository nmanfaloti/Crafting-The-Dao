package net.ctd.ctdmod.skill;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.util.ExtraCodecs;

/**
 * Blows of the weapon that go with a skill once it has taken effect: they are only seen, the skill is what hurts.
 *
 * @param style     whose movements they are
 * @param movements one after the other, again and again
 * @param after     ticks after the skill took effect before the first one, and {@code every} between two
 */
public record Flourish(String style, List<String> movements, int after, int every) {
    static final Codec<Flourish> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("style").forGetter(Flourish::style),
            ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("movements").forGetter(Flourish::movements),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after", 0).forGetter(Flourish::after),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(Flourish::every)).apply(in, Flourish::new));

    /** @param since ticks since the skill took effect. On the server only */
    void show(Fighter fighter, int since) {
        int gone = since - after;
        if (gone >= 0 && gone % every == 0) {
            fighter.show(CombatCue.once(style, movements.get(gone / every % movements.size())), true);
        }
    }
}
