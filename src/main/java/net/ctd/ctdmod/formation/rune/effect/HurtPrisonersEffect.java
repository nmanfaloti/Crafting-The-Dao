package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.trap.PrisonEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/**
 * Hurts the prisoners of a formation little by little.
 *
 * @param damage  given each time
 * @param seconds between two times
 */
public record HurtPrisonersEffect(float damage, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<HurtPrisonersEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(HurtPrisonersEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HurtPrisonersEffect::seconds)
    ).apply(instance, HurtPrisonersEffect::new));

    @Override
    public MapCodec<HurtPrisonersEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_prisoners", RuneEffect.number(damage * strength), seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % seconds == 0) {
            PrisonEffect.prisonersOf(formation).forEach(prisoner -> prisoner.hurt(
                    prisoner.damageSources().source(FormationStrike.PRESSURE),
                    FormationStrike.runeDamageOf(formation, damage * strength)));
        }
    }
}
