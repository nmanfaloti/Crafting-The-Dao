package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.Serenity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/**
 * Those who meditate for long enough in a Serene Heart walk faster afterwards.
 *
 * @param share   of their speed added to it
 * @param after   seconds of meditation without moving
 * @param seconds how long it lasts once they stop
 */
public record HastenCalmEffect(float share, int after, int seconds) implements RuneEffect {
    public static final MapCodec<HastenCalmEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(HastenCalmEffect::share),
            ExtraCodecs.POSITIVE_INT.fieldOf("after").forGetter(HastenCalmEffect::after),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HastenCalmEffect::seconds)
    ).apply(instance, HastenCalmEffect::new));

    @Override
    public MapCodec<HastenCalmEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hasten_calm", after, RuneEffect.number(share * strength * 100), seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        Serenity.calmFor(formation, level, after).forEach(player -> CTDMobEffects.give(player, CTDMobEffects.HASTENED,
                share * strength * formation.efficiency(), CTDMobEffects.ticks(seconds)));
    }
}
