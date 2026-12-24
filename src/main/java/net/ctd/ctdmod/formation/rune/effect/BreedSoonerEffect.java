package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;

/**
 * The animals of the zone can have babies again sooner. Overlapping zones do not add up: the strongest one counts.
 *
 * @param share of the wait taken away
 */
public record BreedSoonerEffect(float share) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;
    /** Stays under the whole time, whatever the strength of the rune. */
    private static final float MAX_SHARE = 0.5f;

    public static final MapCodec<BreedSoonerEffect> CODEC = Codec.floatRange(0, MAX_SHARE).fieldOf("share")
            .xmap(BreedSoonerEffect::new, BreedSoonerEffect::share);

    @Override
    public MapCodec<BreedSoonerEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("breed_sooner", RuneEffect.number(share * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        float removed = share * strength * formation.efficiency();
        // To wait for a part of the time only, each second must count as more than one
        float expected = TICKS_PER_SECOND * removed / (1 - removed);
        for (Animal animal : level.getEntitiesOfClass(Animal.class, formation.shape().bounds(),
                one -> one.getAge() > 0)) {
            if (FormationManager.isStrongestAt(formation, animal.position(), BreedSoonerEffect::powerOf)) {
                int ticks = (int) expected + (level.getRandom().nextFloat() < expected % 1 ? 1 : 0);
                animal.setAge(Math.max(0, animal.getAge() - ticks));
            }
        }
    }

    private static double powerOf(ActiveFormation formation) {
        return formation.efficiency() * formation.runes().effects(BreedSoonerEffect.class)
                .mapToDouble(applied -> applied.effect().share() * applied.strength()).sum();
    }
}
