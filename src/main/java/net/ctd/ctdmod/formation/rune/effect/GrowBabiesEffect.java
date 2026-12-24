package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.animal.Animal;

/**
 * Makes the baby animals of the zone grow faster. Overlapping zones do not add up: the strongest one counts.
 *
 * @param speed share of the normal speed added to it
 */
public record GrowBabiesEffect(float speed) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<GrowBabiesEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed")
            .xmap(GrowBabiesEffect::new, GrowBabiesEffect::speed);

    @Override
    public MapCodec<GrowBabiesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("grow_babies", RuneEffect.number(speed * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        float expected = TICKS_PER_SECOND * speed * strength * formation.efficiency();
        for (Animal baby : level.getEntitiesOfClass(Animal.class, formation.shape().bounds(), Animal::isBaby)) {
            if (FormationManager.isStrongestAt(formation, baby.position(), GrowBabiesEffect::powerOf)) {
                int ticks = (int) expected + (level.getRandom().nextFloat() < expected % 1 ? 1 : 0);
                baby.setAge(Math.min(0, baby.getAge() + ticks));
            }
        }
    }

    private static double powerOf(ActiveFormation formation) {
        return formation.efficiency() * formation.runes().effects(GrowBabiesEffect.class)
                .mapToDouble(applied -> applied.effect().speed() * applied.strength()).sum();
    }
}
