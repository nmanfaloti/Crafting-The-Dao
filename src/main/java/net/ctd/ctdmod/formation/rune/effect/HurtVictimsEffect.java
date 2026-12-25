package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/**
 * The false monsters really hurt the player who sees them.
 *
 * @param damage  given each time
 * @param seconds between two times, however many monsters attack
 */
public record HurtVictimsEffect(float damage, int seconds) implements IllusionEffect {
    private static final int TICKS_PER_SECOND = 20;
    public static final MapCodec<HurtVictimsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(HurtVictimsEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HurtVictimsEffect::seconds)
    ).apply(instance, HurtVictimsEffect::new));

    @Override
    public MapCodec<HurtVictimsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_victims", RuneEffect.number(damage * strength), seconds);
    }

    @Override
    public void onAttack(ActiveFormation formation, ServerPlayer victim, float strength) {
        if (Cooldowns.start(formation, victim, "illusion", seconds * TICKS_PER_SECOND)) {
            victim.hurt(victim.damageSources().source(FormationStrike.PRESSURE),
                    FormationStrike.runeDamageOf(formation, damage * strength));
        }
    }
}
